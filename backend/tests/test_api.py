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
