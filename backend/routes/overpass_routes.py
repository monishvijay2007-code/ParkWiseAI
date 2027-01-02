import json
import math
import os
import time
import urllib.error
import urllib.parse
import urllib.request
from datetime import datetime, timezone
from flask import Blueprint, jsonify, request

overpass_bp = Blueprint("overpass", __name__)

OVERPASS_API_URL = os.getenv("OVERPASS_API_URL", "https://overpass-api.de/api/interpreter")
MAP_USER_AGENT = os.getenv("MAP_USER_AGENT", "ParkWiseAI-SmartMobility/3.0 (contact@parkwise.local)")
MAX_RADIUS_METRES = int(os.getenv("OVERPASS_MAX_RADIUS_M", "25000"))
CACHE_TTL_SECONDS = int(os.getenv("OVERPASS_CACHE_TTL_S", "1200"))  # 20 minutes
MIN_REQUEST_INTERVAL_S = 1.5

_last_overpass_ts = 0.0
_spatial_cache = {}
_place_cache = {}


def _haversine_km(lat1: float, lng1: float, lat2: float, lng2: float) -> float:
    r = 6371.0
    p1, p2 = math.radians(lat1), math.radians(lat2)
    dp = math.radians(lat2 - lat1)
    dl = math.radians(lng2 - lng1)
    a = math.sin(dp / 2.0) ** 2 + math.cos(p1) * math.cos(p2) * math.sin(dl / 2.0) ** 2
    return round(2.0 * r * math.atan2(math.sqrt(a), math.sqrt(max(0.0, 1.0 - a))), 2)


def _truthy_osm(val) -> bool | None:
    if val is None:
        return None
    s = str(val).strip().lower()
    if s in ("yes", "true", "1", "designated", "official"):
        return True
    if s in ("no", "false", "0"):
        return False
    return None


def _parse_connectors_and_power(tags: dict):
    connectors = []
    powers = []
    has_ac = False
    has_dc = False

    def add_socket(tag_key: str, label: str, is_dc: bool):
        nonlocal has_ac, has_dc
        raw = tags.get(tag_key)
        if raw and str(raw).strip().lower() not in ("0", "no", "false"):
            connectors.append(label)
            if is_dc:
                has_dc = True
            else:
                has_ac = True
            out = tags.get(f"{tag_key}:output")
            if out:
                powers.append(str(out).strip())

    add_socket("socket:type2", "Type 2", is_dc=False)
    add_socket("socket:type2_combo", "CCS2", is_dc=True)
    add_socket("socket:chademo", "CHAdeMO", is_dc=True)
    add_socket("socket:type2_cable", "Type 2 Cable", is_dc=False)
    add_socket("socket:gb_dc", "GB/T DC", is_dc=True)

    power_kw = powers[0] if powers else (tags.get("charging_station:output") or tags.get("output"))
    charging_type = None
    if has_ac and has_dc:
        charging_type = "AC/DC"
    elif has_dc:
        charging_type = "DC"
    elif has_ac:
        charging_type = "AC"

    return connectors, (str(power_kw).strip() if power_kw else None), charging_type


def _normalize_osm_element(el: dict, origin_lat: float, origin_lng: float):
    osm_type = el.get("type", "node")
    osm_id = el.get("id")
    if osm_id is None:
        return None

    lat = el.get("lat")
    lng = el.get("lon")
    if lat is None or lng is None:
        center = el.get("center") or {}
        lat = center.get("lat")
        lng = center.get("lon")
    if lat is None or lng is None:
        return None

    tags = el.get("tags") or {}
    amenity = (tags.get("amenity") or "").lower()
    shop = (tags.get("shop") or "").lower()

    if amenity == "charging_station":
        category = "ev_charging"
    elif amenity == "fuel":
        category = "fuel"
    elif shop == "car_repair":
        category = "service"
    else:
        return None

    addr_parts = [
        p for p in [
            tags.get("addr:housenumber"),
            tags.get("addr:street"),
            tags.get("addr:suburb"),
            tags.get("addr:city"),
        ] if p
    ]
    address = ", ".join(addr_parts) if addr_parts else tags.get("addr:full")

    connectors, power_kw, charging_type = (
        _parse_connectors_and_power(tags) if category == "ev_charging" else ([], None, None)
    )

    amenities = []
    if _truthy_osm(tags.get("toilets")) is True:
        amenities.append("Restroom")
    if _truthy_osm(tags.get("compressed_air")) is True:
        amenities.append("Air Pump")
    if _truthy_osm(tags.get("car_wash")) is True:
        amenities.append("Car Wash")
    if tags.get("shop") and category == "fuel":
        amenities.append("Convenience Store")
    if _truthy_osm(tags.get("atm")) is True:
        amenities.append("ATM")

    oct91 = _truthy_osm(tags.get("fuel:octane_91"))
    oct95 = _truthy_osm(tags.get("fuel:octane_95"))
    petrol_tag = _truthy_osm(tags.get("fuel:petrol"))
    if petrol_tag is None and (oct91 is True or oct95 is True):
        petrol_tag = True

    station_id = f"{osm_type}:{osm_id}"
    return {
        "id": station_id,
        "osm_type": osm_type,
        "osm_id": int(osm_id),
        "name": (tags.get("name") or "").strip(),
        "category": category,
        "latitude": float(lat),
        "longitude": float(lng),
        "distance_km": _haversine_km(origin_lat, origin_lng, float(lat), float(lng)),
        "brand": tags.get("brand"),
        "operator": tags.get("operator"),
        "address": address,
        "opening_hours": tags.get("opening_hours"),
        "phone": tags.get("phone") or tags.get("contact:phone"),
        "website": tags.get("website") or tags.get("contact:website"),
        "capacity": tags.get("capacity"),
        "fee": tags.get("fee"),
        "access": tags.get("access"),
        "connectors": connectors,
        "power_kw": power_kw,
        "charging_type": charging_type,
        "fuel_petrol": petrol_tag,
        "fuel_diesel": _truthy_osm(tags.get("fuel:diesel")),
        "fuel_cng": _truthy_osm(tags.get("fuel:cng")),
        "fuel_octane_91": oct91,
        "fuel_octane_95": oct95,
        "amenities": amenities,
        "source": "OpenStreetMap / Overpass",
        "last_updated": datetime.now(timezone.utc).isoformat(),
    }


def _query_overpass(lat: float, lng: float, radius_m: int):
    global _last_overpass_ts
    cache_key = (round(lat, 3), round(lng, 3), int(round(radius_m / 500.0) * 500))
    now = time.time()
    cached_entry = _spatial_cache.get(cache_key)
    if cached_entry and (now - cached_entry["ts"]) < CACHE_TTL_SECONDS:
        return cached_entry["stations"], True, cached_entry["updated"], None

    ql = (
        f"[out:json][timeout:25];\n"
        f"(\n"
        f'  nwr["amenity"="charging_station"](around:{radius_m},{lat},{lng});\n'
        f'  nwr["amenity"="fuel"](around:{radius_m},{lat},{lng});\n'
        f'  nwr["shop"="car_repair"](around:{radius_m},{lat},{lng});\n'
        f");\n"
        f"out center;\n"
    )
    payload = urllib.parse.urlencode({"data": ql}).encode("utf-8")

    last_err = None
    for attempt in range(2):
        elapsed = time.time() - _last_overpass_ts
        if elapsed < MIN_REQUEST_INTERVAL_S:
            time.sleep(MIN_REQUEST_INTERVAL_S - elapsed)
        _last_overpass_ts = time.time()

        req = urllib.request.Request(
            OVERPASS_API_URL,
            data=payload,
            method="POST",
            headers={
                "User-Agent": MAP_USER_AGENT,
                "Content-Type": "application/x-www-form-urlencoded",
                "Accept": "application/json",
            },
        )
        try:
            with urllib.request.urlopen(req, timeout=25) as resp:
                raw = json.loads(resp.read().decode("utf-8"))
            seen = set()
            stations = []
            for el in raw.get("elements") or []:
                norm = _normalize_osm_element(el, lat, lng)
                if norm and norm["id"] not in seen:
                    seen.add(norm["id"])
                    stations.append(norm)
                    _place_cache[norm["id"]] = norm
            stations.sort(key=lambda s: s["distance_km"])
            updated_iso = datetime.now(timezone.utc).isoformat()
            _spatial_cache[cache_key] = {"ts": time.time(), "stations": stations, "updated": updated_iso}
            return stations, False, updated_iso, None
        except urllib.error.HTTPError as http_err:
            last_err = f"Overpass HTTP {http_err.code}"
            if http_err.code in (429, 502, 503, 504) and attempt == 0:
                time.sleep(1.5)
                continue
            break
        except Exception as err:
            last_err = str(err)
            if attempt == 0:
                time.sleep(1.0)
                continue
            break

    # Graceful stale-cache fallback if provider failed
    if cached_entry:
        return cached_entry["stations"], True, cached_entry["updated"], f"Using cached OpenStreetMap data ({last_err})"
    return [], False, datetime.now(timezone.utc).isoformat(), f"Station provider temporarily unavailable: {last_err}"


def _parse_geo_args():
    try:
        lat = float(request.args.get("lat", request.args.get("latitude", 13.0827)))
        lng = float(request.args.get("lng", request.args.get("longitude", 80.2707)))
        radius = int(float(request.args.get("radius", 5000)))
    except ValueError:
        return None, None, None, "Invalid lat, lng, or radius parameter."
    if not (-90.0 <= lat <= 90.0 and -180.0 <= lng <= 180.0):
        return None, None, None, "Coordinates out of valid geographic bounds."
    radius = max(300, min(MAX_RADIUS_METRES, radius))
    return lat, lng, radius, None


def _filter_stations(stations: list, category: str | None = None, fuel_type: str | None = None, connector_type: str | None = None):
    out = stations
    if category and category.lower() not in ("all", ""):
        c = category.lower()
        if c in ("ev", "ev_charging", "charging_station"):
            out = [s for s in out if s["category"] == "ev_charging"]
        elif c in ("fuel", "petrol", "diesel", "cng"):
            out = [s for s in out if s["category"] == "fuel"]
            if c in ("petrol", "diesel", "cng") and not fuel_type:
                fuel_type = c
        elif c in ("service", "service_centre", "car_repair"):
            out = [s for s in out if s["category"] == "service"]

    if fuel_type and fuel_type.lower() not in ("all", ""):
        ft = fuel_type.lower()
        if ft == "diesel":
            out = [s for s in out if s.get("fuel_diesel") is True]
        elif ft == "cng":
            out = [s for s in out if s.get("fuel_cng") is True]
        elif ft == "petrol":
            # Include confirmed petrol or fuel stations without explicit petrol=no
            out = [s for s in out if s.get("fuel_petrol") is not False]

    if connector_type and connector_type.lower() not in ("all", "any", ""):
        ct = connector_type.lower()
        out = [
            s for s in out
            if any(ct in conn.lower() for conn in (s.get("connectors") or []))
        ]
    return out


@overpass_bp.route("/api/map/nearby", methods=["GET"])
def map_nearby_stations():
    lat, lng, radius, err = _parse_geo_args()
    if err:
        return jsonify({"success": False, "error": err}), 400
    category = request.args.get("category")
    fuel_type = request.args.get("fuel_type")
    connector_type = request.args.get("connector_type")

    stations, cached, updated, notice = _query_overpass(lat, lng, radius)
    filtered = _filter_stations(stations, category=category, fuel_type=fuel_type, connector_type=connector_type)
    return jsonify({
        "success": True,
        "data": {
            "stations": filtered,
            "count": len(filtered),
            "source": "OpenStreetMap / Overpass",
            "cached": cached,
            "last_updated": updated,
            "notice": notice,
        },
    }), 200


@overpass_bp.route("/api/map/ev-charging", methods=["GET"])
def map_ev_charging():
    lat, lng, radius, err = _parse_geo_args()
    if err:
        return jsonify({"success": False, "error": err}), 400
    connector_type = request.args.get("connector_type")
    stations, cached, updated, notice = _query_overpass(lat, lng, radius)
    filtered = _filter_stations(stations, category="ev_charging", connector_type=connector_type)
    return jsonify({
        "success": True,
        "data": {
            "stations": filtered,
            "count": len(filtered),
            "source": "OpenStreetMap / Overpass",
            "cached": cached,
            "last_updated": updated,
            "notice": notice,
        },
    }), 200


@overpass_bp.route("/api/map/fuel-stations", methods=["GET"])
def map_fuel_stations():
    lat, lng, radius, err = _parse_geo_args()
    if err:
        return jsonify({"success": False, "error": err}), 400
    fuel_type = request.args.get("fuel_type")
    stations, cached, updated, notice = _query_overpass(lat, lng, radius)
    filtered = _filter_stations(stations, category="fuel", fuel_type=fuel_type)
    return jsonify({
        "success": True,
        "data": {
            "stations": filtered,
            "count": len(filtered),
            "source": "OpenStreetMap / Overpass",
            "cached": cached,
            "last_updated": updated,
            "notice": notice,
        },
    }), 200


@overpass_bp.route("/api/map/service-centres", methods=["GET"])
def map_service_centres():
    lat, lng, radius, err = _parse_geo_args()
    if err:
        return jsonify({"success": False, "error": err}), 400
    stations, cached, updated, notice = _query_overpass(lat, lng, radius)
    filtered = _filter_stations(stations, category="service")
    return jsonify({
        "success": True,
        "data": {
            "stations": filtered,
            "count": len(filtered),
            "source": "OpenStreetMap / Overpass",
            "cached": cached,
            "last_updated": updated,
            "notice": notice,
        },
    }), 200


@overpass_bp.route("/api/map/place-details", methods=["GET"])
def map_place_details():
    station_id = (request.args.get("id") or "").strip()
    osm_type = (request.args.get("osm_type") or "").strip().lower()
    osm_id = (request.args.get("osm_id") or "").strip()
    if not station_id and osm_type and osm_id:
        station_id = f"{osm_type}:{osm_id}"
    if not station_id:
        return jsonify({"success": False, "error": "id or osm_type & osm_id required."}), 400

    if station_id in _place_cache:
        return jsonify({"success": True, "data": _place_cache[station_id]}), 200
    return jsonify({"success": False, "error": "Place details not found in cache; query /api/map/nearby first."}), 404
