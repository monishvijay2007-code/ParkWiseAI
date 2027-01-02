import json
import math
import os
import time
import urllib.parse
import urllib.request
from datetime import datetime
from flask import Blueprint, jsonify, request
from flask_jwt_extended import get_jwt_identity, jwt_required
from ai.demand_prediction import predict_location_demand
from extensions import db
from models import Booking, FavoriteLocation, ParkingFloor, ParkingLocation, ParkingSlot

maps_bp = Blueprint("maps", __name__)

NOMINATIM_BASE = os.getenv("NOMINATIM_BASE_URL", "https://nominatim.openstreetmap.org").rstrip("/")
OSRM_BASE = os.getenv("OSRM_BASE_URL", "https://router.project-osrm.org").rstrip("/")
USER_AGENT = os.getenv("MAP_USER_AGENT", "ParkWiseAI-SmartParking/2.1 (contact@parkwise.local)")

# Compliant Nominatim rate limit (max 1 req/sec) + 30-min response cache
_last_nominatim_ts = 0.0
_geocode_cache = {}
_CACHE_TTL_SECONDS = 1800


def haversine_km(lat1: float, lng1: float, lat2: float, lng2: float) -> float:
    r = 6371.0
    phi1, phi2 = math.radians(lat1), math.radians(lat2)
    dphi = math.radians(lat2 - lat1)
    dlambda = math.radians(lng2 - lng1)
    a = math.sin(dphi / 2.0) ** 2 + math.cos(phi1) * math.cos(phi2) * math.sin(dlambda / 2.0) ** 2
    return round(2.0 * r * math.atan2(math.sqrt(a), math.sqrt(max(0.0, 1.0 - a))), 2)


def _fetch_json(url: str, timeout: int = 8):
    req = urllib.request.Request(url, headers={"User-Agent": USER_AGENT, "Accept": "application/json"})
    with urllib.request.urlopen(req, timeout=timeout) as resp:
        return json.loads(resp.read().decode("utf-8"))


def _respect_nominatim_policy():
    global _last_nominatim_ts
    elapsed = time.time() - _last_nominatim_ts
    if elapsed < 1.05:
        time.sleep(1.05 - elapsed)
    _last_nominatim_ts = time.time()


def _score_map_recommendations(items: list, vehicle_type: str = "Car", preference: str = "BALANCED"):
    """
    Normalised weighted parking recommendation engine:
      Distance: 30%
      Price: 25%
      Availability: 25%
      Predicted demand: 10%
      User preferences: 10%
    Excludes closed, unavailable, and incompatible locations before ranking.
    """
    is_two_wheeler = "two" in (vehicle_type or "").lower()
    is_ev = "ev" in (vehicle_type or "").lower()

    eligible = []
    for loc in items:
        if (loc.get("status") or "OPEN").upper() == "CLOSED":
            continue
        if (loc.get("available_slots") or 0) <= 0:
            continue
        if is_two_wheeler and not loc.get("supports_two_wheeler", True):
            continue
        if is_ev and not loc.get("supports_ev", False):
            continue
        eligible.append(loc)

    if not eligible:
        return []

    dists = [c["distance_km"] for c in eligible]
    prices = [c["price_per_hour"] for c in eligible]
    avails = [c["available_slots"] for c in eligible]
    min_d, max_d = min(dists), max(dists)
    min_p, max_p = min(prices), max(prices)
    min_a, max_a = min(avails), max(avails)

    ranked = []
    for c in eligible:
        norm_dist = 1.0 if max_d == min_d else 1.0 - (c["distance_km"] - min_d) / (max_d - min_d)
        norm_price = 1.0 if max_p == min_p else 1.0 - (c["price_per_hour"] - min_p) / (max_p - min_p)
        norm_avail = 1.0 if max_a == min_a else (c["available_slots"] - min_a) / (max_a - min_a)
        total_slots = max(1, c.get("total_slots", 24))
        occ_ratio = 1.0 - (c["available_slots"] / total_slots)
        norm_demand = max(0.0, min(1.0, 1.0 - occ_ratio))
        pref_score = 1.0 if (
            (is_ev and c.get("ev_charging"))
            or (preference == "LOWER_PRICE" and norm_price >= 0.7)
            or (preference == "SHORTER_WALK" and norm_dist >= 0.7)
            or c.get("covered_parking")
        ) else 0.6

        score = (0.30 * norm_dist) + (0.25 * norm_price) + (0.25 * norm_avail) + (0.10 * norm_demand) + (0.10 * pref_score)

        reasons = []
        if norm_dist >= 0.75:
            reasons.append("Closest available parking")
        if norm_price >= 0.75:
            reasons.append("Lowest parking price")
        if norm_avail >= 0.70:
            reasons.append("Best availability")
        if is_ev and c.get("ev_charging"):
            reasons.append("Suitable for your EV")
        if not reasons:
            reasons.append("Balanced distance, price and live availability")

        enriched = dict(c)
        enriched["recommendation_score"] = round(score, 4)
        enriched["ai_reason"] = " • ".join(reasons)
        ranked.append(enriched)

    ranked.sort(key=lambda x: x["recommendation_score"], reverse=True)
    if ranked:
        ranked[0]["is_ai_recommended"] = True
    return ranked


@maps_bp.route("/api/parking/nearby", methods=["GET"])
def nearby_parking():
    try:
        lat = float(request.args.get("lat", 13.0827))
        lng = float(request.args.get("lng", 80.2707))
        radius_km = float(request.args.get("radius", 10.0))
    except ValueError:
        return jsonify({"success": False, "error": "Invalid lat, lng, or radius parameter."}), 400

    if not (-90.0 <= lat <= 90.0 and -180.0 <= lng <= 180.0):
        return jsonify({"success": False, "error": "Coordinates out of valid geographic bounds."}), 400
    radius_km = max(0.2, min(50.0, radius_km))

    sort_by = (request.args.get("sort") or "NEAREST").upper()
    vehicle_type = (request.args.get("vehicle_type") or "All").strip()
    ev_only = request.args.get("ev_only", "").lower() == "true"

    locations = ParkingLocation.query.all()
    results = []
    for loc in locations:
        d = loc.to_dict()
        dist = haversine_km(lat, lng, d["latitude"], d["longitude"])
        if dist > radius_km:
            continue
        if vehicle_type == "Two-Wheeler" and not d["supports_two_wheeler"]:
            continue
        if (vehicle_type == "EV" or ev_only) and not d["supports_ev"]:
            continue
        d["distance_km"] = dist
        d["straight_line_distance_km"] = dist
        d["is_ai_recommended"] = False
        d["ai_reason"] = ""
        results.append(d)

    # Mark top AI pick transparently using weighted normalized score
    ranked = _score_map_recommendations(results, vehicle_type=vehicle_type)
    if ranked:
        best_id = ranked[0]["id"]
        best_reason = ranked[0]["ai_reason"]
        for r in results:
            if r["id"] == best_id:
                r["is_ai_recommended"] = True
                r["ai_reason"] = best_reason

    if sort_by == "LOWEST_PRICE":
        results.sort(key=lambda x: x["price_per_hour"])
    elif sort_by == "HIGHEST_AVAILABILITY":
        results.sort(key=lambda x: x["available_slots"], reverse=True)
    elif sort_by == "HIGHEST_RATING":
        results.sort(key=lambda x: x["rating"], reverse=True)
    elif sort_by == "EV_CHARGING":
        results.sort(key=lambda x: (not x["ev_charging"], x["distance_km"]))
    elif sort_by == "AI_RECOMMENDED":
        rank_map = {item["id"]: idx for idx, item in enumerate(ranked)}
        results.sort(key=lambda x: rank_map.get(x["id"], 999))
    else:
        results.sort(key=lambda x: x["distance_km"])

    return jsonify({"success": True, "data": results}), 200


@maps_bp.route("/api/parking/<int:location_id>", methods=["GET"])
def get_parking_detail_alias(location_id: int):
    loc = db.session.get(ParkingLocation, location_id)
    if not loc:
        return jsonify({"success": False, "error": "Parking location not found."}), 404
    return jsonify({"success": True, "data": loc.to_dict()}), 200


@maps_bp.route("/api/parking/<int:location_id>/availability", methods=["GET"])
def get_parking_live_availability(location_id: int):
    loc = db.session.get(ParkingLocation, location_id)
    if not loc:
        return jsonify({"success": False, "error": "Parking location not found."}), 404
    d = loc.to_dict()
    total = max(1, d["total_slots"])
    occ_pct = round(((total - d["available_slots"]) / total) * 100.0, 1)
    return jsonify({
        "success": True,
        "data": {
            "parking_id": d["id"],
            "parking_name": d["name"],
            "total_slots": d["total_slots"],
            "available_slots": d["available_slots"],
            "occupied_slots": d["occupied_slots"],
            "reserved_slots": d["reserved_slots"],
            "occupancy_pct": occ_pct,
            "status": d["status"],
            "last_updated": datetime.utcnow().isoformat(),
        },
    }), 200


@maps_bp.route("/api/parking/search", methods=["GET"])
def search_parking_alias():
    q = (request.args.get("q") or request.args.get("query") or "").strip().lower()
    locations = ParkingLocation.query.all()
    matched = [
        loc.to_dict()
        for loc in locations
        if not q or q in loc.name.lower() or q in loc.address.lower() or q in loc.city.lower()
    ]
    return jsonify({"success": True, "data": matched}), 200


@maps_bp.route("/api/parking/recommendations", methods=["GET"])
def map_recommendations():
    lat = float(request.args.get("lat", 13.0827))
    lng = float(request.args.get("lng", 80.2707))
    vehicle_type = request.args.get("vehicle_type", "Car")
    preference = request.args.get("preference", "BALANCED")

    items = []
    for loc in ParkingLocation.query.all():
        d = loc.to_dict()
        d["distance_km"] = haversine_km(lat, lng, d["latitude"], d["longitude"])
        items.append(d)
    ranked = _score_map_recommendations(items, vehicle_type=vehicle_type, preference=preference)
    return jsonify({"success": True, "data": ranked[:5]}), 200


@maps_bp.route("/api/parking/<int:location_id>/slots", methods=["GET"])
def parking_slots_alias(location_id: int):
    floor_name = request.args.get("floor")
    q = ParkingSlot.query.filter_by(location_id=location_id)
    if floor_name:
        floor = ParkingFloor.query.filter_by(location_id=location_id, floor_name=floor_name).first()
        if floor:
            q = q.filter_by(floor_id=floor.id)
    return jsonify({"success": True, "data": [s.to_dict() for s in q.order_by(ParkingSlot.slot_code.asc()).all()]}), 200


@maps_bp.route("/api/parking/favourites", methods=["GET"])
@jwt_required()
def list_favourites_alias():
    uid = int(get_jwt_identity())
    ids = [f.location_id for f in FavoriteLocation.query.filter_by(user_id=uid).all()]
    return jsonify({"success": True, "data": ids}), 200


@maps_bp.route("/api/parking/favourites", methods=["POST"])
@jwt_required()
def toggle_favourite_alias():
    uid = int(get_jwt_identity())
    data = request.get_json(silent=True) or {}
    loc_id = int(data.get("location_id") or data.get("parking_id") or 0)
    if loc_id <= 0:
        return jsonify({"success": False, "error": "location_id is required."}), 400
    existing = FavoriteLocation.query.filter_by(user_id=uid, location_id=loc_id).first()
    if existing:
        db.session.delete(existing)
        db.session.commit()
        return jsonify({"success": True, "message": "Removed from favourites", "data": {"location_id": loc_id, "is_favourite": False}}), 200
    db.session.add(FavoriteLocation(user_id=uid, location_id=loc_id))
    db.session.commit()
    return jsonify({"success": True, "message": "Saved to favourites", "data": {"location_id": loc_id, "is_favourite": True}}), 201


@maps_bp.route("/api/bookings/active", methods=["GET"])
@jwt_required()
def active_bookings_alias():
    uid = int(get_jwt_identity())
    active = (
        Booking.query.filter(Booking.user_id == uid, Booking.status.in_(["ACTIVE", "UPCOMING"]))
        .order_by(Booking.id.desc())
        .all()
    )
    return jsonify({"success": True, "data": [b.to_dict() for b in active]}), 200


@maps_bp.route("/api/maps/geocode", methods=["GET"])
def geocode_search():
    query = (request.args.get("q") or "").strip()
    if len(query) < 2:
        return jsonify({"success": False, "error": "Please enter at least 2 characters to search."}), 400

    cache_key = f"geo:{query.lower()}"
    cached = _geocode_cache.get(cache_key)
    if cached and (time.time() - cached[0]) < _CACHE_TTL_SECONDS:
        return jsonify({"success": True, "data": cached[1]}), 200

    params = urllib.parse.urlencode({"q": query, "format": "json", "limit": 6, "addressdetails": 1})
    url = f"{NOMINATIM_BASE}/search?{params}"
    try:
        _respect_nominatim_policy()
        raw = _fetch_json(url, timeout=8)
        results = [
            {
                "display_name": item.get("display_name", ""),
                "short_name": item.get("name") or item.get("display_name", "").split(",")[0],
                "latitude": float(item["lat"]),
                "longitude": float(item["lon"]),
                "category": item.get("type") or item.get("class") or "place",
                "source": "Nominatim / OpenStreetMap",
            }
            for item in raw
        ]
        _geocode_cache[cache_key] = (time.time(), results)
        return jsonify({"success": True, "data": results}), 200
    except Exception as err:
        return jsonify({"success": False, "error": f"Geocoding provider unreachable: {err}"}), 503


@maps_bp.route("/api/maps/reverse-geocode", methods=["GET"])
def reverse_geocode():
    try:
        lat = float(request.args.get("lat", 13.0827))
        lng = float(request.args.get("lng", 80.2707))
    except ValueError:
        return jsonify({"success": False, "error": "Invalid lat/lng coordinates."}), 400

    cache_key = f"rev:{round(lat, 4)}:{round(lng, 4)}"
    cached = _geocode_cache.get(cache_key)
    if cached and (time.time() - cached[0]) < _CACHE_TTL_SECONDS:
        return jsonify({"success": True, "data": cached[1]}), 200

    params = urllib.parse.urlencode({"lat": lat, "lon": lng, "format": "json", "zoom": 16})
    url = f"{NOMINATIM_BASE}/reverse?{params}"
    try:
        _respect_nominatim_policy()
        raw = _fetch_json(url, timeout=8)
        addr = raw.get("address") or {}
        short_parts = [p for p in [addr.get("suburb") or addr.get("neighbourhood") or addr.get("road"), addr.get("city") or addr.get("state_district")] if p]
        result = {
            "display_name": raw.get("display_name", f"{lat:.4f}, {lng:.4f}"),
            "short_name": ", ".join(short_parts) or raw.get("display_name", "Chennai, Tamil Nadu")[:48],
            "latitude": lat,
            "longitude": lng,
            "category": "address",
            "source": "Nominatim / OpenStreetMap",
        }
        _geocode_cache[cache_key] = (time.time(), result)
        return jsonify({"success": True, "data": result}), 200
    except Exception as err:
        return jsonify({"success": False, "error": f"Reverse geocoding unavailable: {err}"}), 503


@maps_bp.route("/api/maps/route", methods=["GET"])
def compute_route():
    try:
        from_lat = float(request.args.get("from_lat", 13.0827))
        from_lng = float(request.args.get("from_lng", 80.2707))
        to_lat = float(request.args.get("to_lat"))
        to_lng = float(request.args.get("to_lng"))
    except (TypeError, ValueError):
        return jsonify({"success": False, "error": "from_lat, from_lng, to_lat, and to_lng are required."}), 400

    profile = request.args.get("profile", "driving")
    if profile not in ("driving", "foot", "walking"):
        profile = "driving"
    osrm_profile = "foot" if profile in ("foot", "walking") else "driving"

    url = f"{OSRM_BASE}/route/v1/{osrm_profile}/{from_lng},{from_lat};{to_lng},{to_lat}?overview=full&geometries=geojson"
    try:
        raw = _fetch_json(url, timeout=8)
        routes = raw.get("routes") or []
        if not routes:
            return jsonify({"success": False, "error": "No route found between coordinates."}), 404
        best = routes[0]
        coords = [
            {"latitude": pt[1], "longitude": pt[0]}
            for pt in best["geometry"]["coordinates"]
        ]
        dist_km = round(float(best.get("distance", 0.0)) / 1000.0, 2)
        dur_mins = max(1, int(round(float(best.get("duration", 60.0)) / 60.0)))
        return jsonify({
            "success": True,
            "data": {
                "coordinates": coords,
                "distance_km": dist_km,
                "duration_minutes": dur_mins,
                "profile": osrm_profile,
                "is_available": True,
                "provider_label": "OSRM / OpenStreetMap Routing",
            },
        }), 200
    except Exception as err:
        return jsonify({
            "success": True,
            "data": {
                "coordinates": [],
                "distance_km": haversine_km(from_lat, from_lng, to_lat, to_lng),
                "duration_minutes": 0,
                "profile": osrm_profile,
                "is_available": False,
                "unavailable_reason": f"Routing service unavailable ({err}). Use external turn-by-turn navigation.",
                "provider_label": "Straight-line fallback only",
            },
        }), 200
