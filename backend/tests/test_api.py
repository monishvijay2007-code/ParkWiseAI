import os
import sys

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), "..")))

import pytest
from app import create_app
from config import TestConfig


@pytest.fixture
def client():
    app = create_app(TestConfig)
    with app.test_client() as c:
        yield c


def test_full_parkwise_end_to_end_workflow(client):
    # 1. Health check
    res = client.get("/api/health")
    assert res.status_code == 200

    # 2. Register a new driver
    reg = client.post("/api/register", json={
        "full_name": "Priya Sundaram",
        "email": "priya@parkwise.demo",
        "password": "Password@123",
        "city": "Chennai",
    })
    assert reg.status_code == 201
    token = reg.get_json()["data"]["access_token"]
    headers = {"Authorization": f"Bearer {token}"}

    # Duplicate email must fail
    dup = client.post("/api/register", json={
        "full_name": "Priya Dup",
        "email": "priya@parkwise.demo",
        "password": "Password@123",
    })
    assert dup.status_code == 409

    # 3. Add a vehicle with Indian registration format
    veh = client.post("/api/vehicles", headers=headers, json={
        "vehicle_type": "Car",
        "registration_number": "KA03EF7890",
        "vehicle_name": "Tata Nexon EV",
        "is_default": True,
    })
    assert veh.status_code == 201
    vehicle_id = veh.get_json()["data"]["id"]

    # 4. Find parking locations & slots
    locs = client.get("/api/parking-locations")
    assert locs.status_code == 200
    location_id = locs.get_json()["data"][0]["id"]

    slots = client.get(f"/api/parking-slots/{location_id}")
    open_slot = next(s for s in slots.get_json()["data"] if s["physical_status"] == "AVAILABLE" and s["reservation_status"] == "OPEN")

    # 5. Create booking & verify double-booking prevention
    booking_payload = {
        "vehicle_id": vehicle_id,
        "location_id": location_id,
        "slot_id": open_slot["id"],
        "booking_date": "2026-12-30",
        "start_time": "10:00",
        "end_time": "12:00",
        "duration_hours": 2,
        "payment_method": "UPI (Simulated)",
    }
    bk = client.post("/api/bookings", headers=headers, json=booking_payload)
    assert bk.status_code == 201
    booking_ref = bk.get_json()["data"]["booking_reference"]

    bk_dup = client.post("/api/bookings", headers=headers, json=booking_payload)
    assert bk_dup.status_code == 409

    # 6. Apply for digital permit & retrieve signed QR payload
    perm = client.post("/api/permits/apply", headers=headers, json={
        "location_id": location_id,
        "vehicle_id": vehicle_id,
        "permit_type": "Single Visit",
        "validity_days": 1,
        "booking_reference": booking_ref,
    })
    assert perm.status_code == 201
    permit_data = perm.get_json()["data"]
    assert permit_data["qr_payload"].startswith("PARKWISE|")

    # 7. AI endpoints: Demand prediction, Recommendations, Chatbot
    forecast = client.post("/api/ai/predict-demand", json={"location_id": location_id, "date": "2026-12-30", "hour": 14})
    assert forecast.status_code == 200
    assert len(forecast.get_json()["data"]["hourly_forecast"]) > 0

    recs = client.post("/api/ai/recommend-parking", json={"vehicle_type": "Car", "priority": "SHORTER_WALK"})
    assert recs.status_code == 200
    assert len(recs.get_json()["data"]) <= 3

    chat = client.post("/api/ai/chatbot", headers=headers, json={"message": "Where is my parking space?"})
    assert chat.status_code == 200
    assert booking_ref in chat.get_json()["data"]["reply"]

    # 8. Security Officer Login, Dual QR+Plate Verification, Entry & Exit
    off_login = client.post("/api/security/login", json={
        "organization_name": "City Mall Management",
        "officer_code": "OFF-CM-001",
        "password": "Officer@123",
    })
    assert off_login.status_code == 200
    off_headers = {"Authorization": f"Bearer {off_login.get_json()['data']['access_token']}"}

    verify = client.post("/api/security/verify", headers=off_headers, json={
        "qr_payload": permit_data["qr_payload"],
        "detected_plate": "KA03EF7890",
        "ocr_confidence": 0.96,
    })
    assert verify.status_code == 200
    assert verify.get_json()["data"]["verified"] is True

    entry = client.post("/api/security/entry", headers=off_headers, json={
        "permit_id": permit_data["id"],
        "vehicle_registration": "KA03EF7890",
    })
    assert entry.status_code == 200

    exit_res = client.post("/api/security/exit", headers=off_headers, json={
        "permit_id": permit_data["id"],
        "vehicle_registration": "KA03EF7890",
    })
    assert exit_res.status_code == 200


def test_v2_upgrade_endpoints_otp_favorites_reviews_extend_and_officer_rbac(client):
    # Register driver
    reg = client.post("/api/register", json={
        "full_name": "Karthik Subramanian",
        "email": "karthik@parkwise.demo",
        "phone": "9840099887",
        "password": "Password@123",
        "city": "Chennai",
    })
    assert reg.status_code == 201
    driver_token = reg.get_json()["data"]["access_token"]
    driver_headers = {"Authorization": f"Bearer {driver_token}"}

    # Driver must NOT access officer dashboard (RBAC check)
    forbidden = client.get("/api/security/dashboard", headers=driver_headers)
    assert forbidden.status_code == 403

    # Add vehicle with v2 brand/model/color/nickname
    veh = client.post("/api/vehicles", headers=driver_headers, json={
        "vehicle_type": "EV",
        "registration_number": "TN09EF7890",
        "vehicle_name": "Hyundai Ioniq 5",
        "brand": "Hyundai",
        "model": "Ioniq 5",
        "color": "Electric Blue",
        "nickname": "City Cruiser",
        "is_default": True,
    })
    assert veh.status_code == 201
    assert veh.get_json()["data"]["brand"] == "Hyundai"
    veh_id = veh.get_json()["data"]["id"]

    # Favorites add / list / remove
    loc_id = client.get("/api/parking-locations").get_json()["data"][0]["id"]
    assert client.post(f"/api/favorites/{loc_id}", headers=driver_headers).status_code == 201
    assert loc_id in client.get("/api/favorites", headers=driver_headers).get_json()["data"]
    assert client.delete(f"/api/favorites/{loc_id}", headers=driver_headers).status_code == 200

    # Reviews submit & fetch
    rev = client.post("/api/reviews", headers=driver_headers, json={
        "location_id": loc_id,
        "overall_rating": 5,
        "cleanliness": 5,
        "safety": 5,
        "accessibility": 4,
        "value_for_money": 5,
        "comment": "Clean bays and instant QR gate opening.",
    })
    assert rev.status_code == 201
    reviews = client.get(f"/api/reviews?location_id={loc_id}").get_json()["data"]
    assert len(reviews) >= 1

    # Booking + extend + cancel with reason
    slots = client.get(f"/api/parking-slots/{loc_id}").get_json()["data"]
    slot = next(s for s in slots if s["physical_status"] == "AVAILABLE" and s["reservation_status"] == "OPEN")
    bk = client.post("/api/bookings", headers=driver_headers, json={
        "vehicle_id": veh_id,
        "location_id": loc_id,
        "slot_id": slot["id"],
        "booking_date": "2026-12-31",
        "start_time": "10:00",
        "end_time": "12:00",
        "duration_hours": 2,
        "payment_method": "UPI (Demo Checkout)",
    })
    assert bk.status_code == 201
    booking_id = bk.get_json()["data"]["id"]

    ext = client.post(f"/api/bookings/{booking_id}/extend", headers=driver_headers, json={
        "additional_minutes": 60,
        "payment_method": "UPI (Demo Checkout)",
    })
    assert ext.status_code == 200
    assert ext.get_json()["data"]["duration_hours"] >= 3

    cancel = client.post(f"/api/bookings/{booking_id}/cancel", headers=driver_headers, json={
        "reason": "Change of travel plans",
    })
    assert cancel.status_code == 200
    assert cancel.get_json()["data"]["status"] == "CANCELLED"
    assert cancel.get_json()["data"]["refund_amount"] > 0

    # Mark all notifications read
    assert client.put("/api/notifications/read-all", headers=driver_headers).status_code == 200

    # Forgot password -> Verify OTP -> Reset password
    fp = client.post("/api/forgot-password", json={"identifier": "karthik@parkwise.demo"})
    assert fp.status_code == 200
    otp = fp.get_json()["data"]["demo_otp_hint"]
    vo = client.post("/api/verify-otp", json={"identifier": "karthik@parkwise.demo", "otp": otp})
    assert vo.status_code == 200
    reset_token = vo.get_json()["data"]["reset_token"]
    rp = client.post("/api/reset-password", json={
        "identifier": "karthik@parkwise.demo",
        "reset_token": reset_token,
        "new_password": "NewPassword@2026",
    })
    assert rp.status_code == 200

    # Officer daily metrics & incident logging
    off_login = client.post("/api/security/login", json={
        "organization_name": "City Mall Management",
        "officer_code": "OFF-CM-001",
        "password": "Officer@123",
    })
    off_headers = {"Authorization": f"Bearer {off_login.get_json()['data']['access_token']}"}
    dash = client.get("/api/security/dashboard", headers=off_headers)
    assert dash.status_code == 200
    assert "entries_today" in dash.get_json()["data"]
    assert "recent_activity" in dash.get_json()["data"]

    inc = client.post("/api/security/incident", headers=off_headers, json={
        "registered_plate": "TN09EF7890",
        "detected_plate": "TN09EF7899",
        "reason": "Plate digit mismatch at barrier",
        "notes": "Driver requested secondary verification",
    })
    assert inc.status_code == 201

    # Soft delete account
    assert client.delete("/api/account", headers=driver_headers).status_code == 200


def test_map_geospatial_endpoints_nearby_availability_recommendations_and_favourites(client):
    # Register a driver for authenticated map endpoints
    reg = client.post("/api/register", json={
        "full_name": "Meena Krishnan",
        "email": "meena.maps@parkwise.demo",
        "password": "Password@123",
        "city": "Chennai",
    })
    assert reg.status_code == 201
    headers = {"Authorization": f"Bearer {reg.get_json()['data']['access_token']}"}

    # 1. Nearby parking around Chennai Central within 25 km
    nearby = client.get("/api/parking/nearby?lat=13.0827&lng=80.2707&radius=25&sort=ai_recommended")
    assert nearby.status_code == 200
    body = nearby.get_json()["data"]
    assert body["count"] >= 1
    first_hub = body["locations"][0]
    assert "parking_id" in first_hub
    assert "entrance_latitude" in first_hub
    assert "straight_line_distance_km" in first_hub

    # Invalid coordinates must be rejected with 400
    bad_coords = client.get("/api/parking/nearby?lat=999&lng=80.27&radius=5")
    assert bad_coords.status_code == 400

    # 2. Single parking details, live availability, and floor slots
    pid = first_hub["parking_id"]
    detail = client.get(f"/api/parking/{pid}")
    assert detail.status_code == 200
    assert detail.get_json()["data"]["parking_id"] == pid

    avail = client.get(f"/api/parking/{pid}/availability")
    assert avail.status_code == 200
    assert "available_slots" in avail.get_json()["data"]
    assert "occupancy_pct" in avail.get_json()["data"]

    slots = client.get(f"/api/parking/{pid}/slots")
    assert slots.status_code == 200
    assert len(slots.get_json()["data"]) >= 1

    # 3. Search & AI recommendations (30/25/25/10/10 weights)
    search = client.get("/api/parking/search?q=Chennai&lat=13.0827&lng=80.2707")
    assert search.status_code == 200

    recs = client.get("/api/parking/recommendations?lat=13.0827&lng=80.2707&vehicle_type=EV")
    assert recs.status_code == 200
    assert "weights" in recs.get_json()["data"]

    # 4. Favourites (British-spelled alias) & Active bookings
    fav_add = client.post("/api/parking/favourites", headers=headers, json={"parking_id": pid})
    assert fav_add.status_code == 201
    favs = client.get("/api/parking/favourites", headers=headers)
    assert favs.status_code == 200
    assert pid in favs.get_json()["data"]["location_ids"]

    active_bks = client.get("/api/bookings/active", headers=headers)
    assert active_bks.status_code == 200
    assert isinstance(active_bks.get_json()["data"], list)


def test_overpass_v3_validation_and_normalization(client):
    # Invalid coordinates must be rejected cleanly with 400
    bad = client.get("/api/map/nearby?lat=200&lng=80.27&radius=5000")
    assert bad.status_code == 400

    bad_ev = client.get("/api/map/ev-charging?lat=abc&lng=80.27")
    assert bad_ev.status_code == 400

    missing_place = client.get("/api/map/place-details")
    assert missing_place.status_code == 400

    # Direct unit test of OSM normalization & connector/fuel tag parser without live network dependency
    from routes.overpass_routes import _normalize_osm_element, _filter_stations

    ev_el = {
        "type": "node",
        "id": 9901,
        "lat": 13.0827,
        "lon": 80.2707,
        "tags": {
            "amenity": "charging_station",
            "name": "Tata Power EZ Charge",
            "socket:type2_combo": "2",
            "socket:type2_combo:output": "50 kW",
        },
    }
    fuel_el = {
        "type": "way",
        "id": 9902,
        "center": {"lat": 13.0840, "lon": 80.2720},
        "tags": {
            "amenity": "fuel",
            "brand": "Bharat Petroleum",
            "fuel:diesel": "yes",
            "fuel:cng": "yes",
        },
    }
    norm_ev = _normalize_osm_element(ev_el, 13.0827, 80.2707)
    norm_fuel = _normalize_osm_element(fuel_el, 13.0827, 80.2707)
    assert norm_ev["category"] == "ev_charging"
    assert "CCS2" in norm_ev["connectors"]
    assert norm_ev["power_kw"] == "50 kW"
    assert norm_ev["phone"] is None

    assert norm_fuel["category"] == "fuel"
    assert norm_fuel["brand"] == "Bharat Petroleum"
    assert norm_fuel["fuel_diesel"] is True
    assert norm_fuel["fuel_cng"] is True

    assert len(_filter_stations([norm_ev, norm_fuel], category="ev_charging", connector_type="ccs2")) == 1
    assert len(_filter_stations([norm_ev, norm_fuel], category="fuel", fuel_type="cng")) == 1


def test_idempotent_booking_cancellation_and_permit_invalidation(client):
    reg = client.post("/api/register", json={
        "full_name": "Arun Prakash",
        "email": "arun.cancel@parkwise.demo",
        "password": "Password@123",
        "city": "Chennai",
    })
    assert reg.status_code == 201
    headers = {"Authorization": f"Bearer {reg.get_json()['data']['access_token']}"}

    veh = client.post("/api/vehicles", headers=headers, json={
        "vehicle_type": "Car",
        "registration_number": "TN10XY4321",
        "vehicle_name": "Honda City",
        "is_default": True,
    })
    assert veh.status_code == 201
    veh_id = veh.get_json()["data"]["id"]

    loc_id = client.get("/api/parking-locations").get_json()["data"][0]["id"]
    slots = client.get(f"/api/parking-slots/{loc_id}").get_json()["data"]
    open_slot = next(s for s in slots if s["physical_status"] == "AVAILABLE" and s["reservation_status"] == "OPEN")

    bk = client.post("/api/bookings", headers=headers, json={
        "vehicle_id": veh_id,
        "location_id": loc_id,
        "slot_id": open_slot["id"],
        "booking_date": "2026-12-31",
        "start_time": "14:00",
        "end_time": "16:00",
        "duration_hours": 2,
        "payment_method": "UPI (Demo Checkout)",
    })
    assert bk.status_code == 201
    booking = bk.get_json()["data"]
    booking_id = booking["id"]

    # Issue a QR permit tied to this booking
    perm = client.post("/api/permits/apply", headers=headers, json={
        "location_id": loc_id,
        "vehicle_id": veh_id,
        "permit_type": "Single Visit",
        "validity_days": 1,
        "booking_reference": booking["booking_reference"],
    })
    assert perm.status_code == 201
    permit_id = perm.get_json()["data"]["id"]

    # Explicit confirmed=False must be rejected
    unconfirmed = client.post(f"/api/bookings/{booking_id}/cancel", headers=headers, json={
        "reason": "Change of plans",
        "confirmed": False,
    })
    assert unconfirmed.status_code == 400

    # Confirmed cancellation releases slot, computes real refund/fee, and invalidates permit
    first_cancel = client.post(f"/api/bookings/{booking_id}/cancel", headers=headers, json={
        "reason": "Change of plans",
        "confirmed": True,
    })
    assert first_cancel.status_code == 200
    c_data = first_cancel.get_json()["data"]
    assert c_data["status"] == "CANCELLED"
    assert c_data["already_cancelled"] is False
    assert c_data["cancellation_fee"] == 0.0
    assert c_data["refund_amount"] == booking["total_amount"]
    assert c_data["cancelled_at"] is not None

    # Linked QR permit must now be CANCELLED
    permit_after = client.get(f"/api/permits/{permit_id}", headers=headers)
    assert permit_after.status_code == 200
    assert permit_after.get_json()["data"]["status"] == "CANCELLED"

    # Re-calling cancel on the same booking must be idempotent
    second_cancel = client.post(f"/api/bookings/{booking_id}/cancel", headers=headers, json={
        "reason": "Duplicate retry",
        "confirmed": True,
    })
    assert second_cancel.status_code == 200
    assert second_cancel.get_json()["data"]["already_cancelled"] is True
    assert second_cancel.get_json()["data"]["status"] == "CANCELLED"
