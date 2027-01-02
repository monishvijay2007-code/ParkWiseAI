import hashlib
import hmac
from datetime import datetime, timedelta
from werkzeug.security import generate_password_hash
from extensions import db
from models import (
    Role, Organization, User, UserPreference, Vehicle,
    ParkingLocation, ParkingFloor, ParkingSlot, ParkingRule,
    SecurityOfficer, Booking, Permit, QRPermit, Notification, FraudAlert
)


def sign_qr_payload(payload: str, secret: str) -> str:
    return hmac.new(secret.encode("utf-8"), payload.encode("utf-8"), hashlib.sha256).hexdigest()[:24]


def seed_database(qr_secret: str = "dev-parkwise-qr-hmac-key"):
    if Role.query.count() > 0:
        return

    # 1. Roles
    for rid, name, desc in [
        (1, "DRIVER", "Registered driver"),
        (2, "OFFICER", "Gate security officer"),
        (3, "ADMIN", "Organization administrator"),
    ]:
        db.session.add(Role(id=rid, name=name, description=desc))

    # 2. Organizations
    orgs = [
        (1, "City Mall Management", "ORG-CM", "Chennai", "ops@citymall.demo"),
        (2, "Metro Plaza Transit Corp", "ORG-MP", "Chennai", "parking@metroplaza.demo"),
        (3, "Marina Commercial Trust", "ORG-MC", "Chennai", "admin@marinacentre.demo"),
        (4, "Southern Rail Parking Authority", "ORG-CS", "Chennai", "gate@centralstation.demo"),
        (5, "TechPark Innovation Hub", "ORG-TP", "Bengaluru", "facilities@techpark.demo"),
    ]
    for oid, name, code, city, email in orgs:
        db.session.add(Organization(id=oid, name=name, code=code, city=city, contact_email=email))
        db.session.add(ParkingRule(organization_id=oid, auto_approve_monthly=(oid in (2, 5))))

    # 3. Parking Locations (10 verified Chennai hubs with entrance coordinates)
    locations_data = [
        (1, 1, "Phoenix Marketcity, Chennai", "142 Velachery Main Rd, Velachery, Chennai", "Chennai", 50.0, 20.0, 1.1, "Gate 2 - Courtyard Atrium", 12.9915, 80.2167, 12.9908, 80.2161, True, False),
        (2, 2, "VR Chennai", "100 Feet Rd, Anna Nagar West, Chennai", "Chennai", 45.0, 15.0, 2.3, "Gate A - West Boulevard", 13.0802, 80.1972, 13.0796, 80.1966, True, False),
        (3, 3, "Marina Beach", "Kamarajar Salai, Marina Beachfront, Chennai", "Chennai", 30.0, 10.0, 3.4, "Lighthouse North Gate", 13.0500, 80.2824, 13.0496, 80.2816, False, True),
        (4, 4, "Chennai Central", "EVR Periyar Salai, Park Town, Chennai", "Chennai", 35.0, 12.0, 4.0, "Platform 1 West Concourse", 13.0827, 80.2750, 13.0820, 80.2742, True, True),
        (5, 5, "Anna Nagar", "2nd Avenue Tower Park Plaza, Anna Nagar, Chennai", "Chennai", 30.0, 10.0, 2.8, "Tower Park Gate 1", 13.0850, 80.2101, 13.0844, 80.2105, True, False),
        (6, 1, "T Nagar", "Sir Thyagaraya Rd, Pondy Bazaar MLCP, T. Nagar, Chennai", "Chennai", 40.0, 15.0, 1.9, "Panagal Park Gate B", 13.0418, 80.2341, 13.0413, 80.2337, True, False),
        (7, 2, "Velachery", "100 Feet Bypass Rd, Vijayanagar Hub, Velachery, Chennai", "Chennai", 25.0, 10.0, 1.6, "Bypass East Gate", 12.9815, 80.2180, 12.9810, 80.2185, True, True),
        (8, 5, "Saveetha University", "Saveetha Nagar, Thandalam, NH48, Chennai", "Chennai", 20.0, 10.0, 6.2, "Academic Block Main Gate", 13.0273, 80.0165, 13.0265, 80.0172, True, False),
        (9, 4, "Chennai Airport", "GST Road, Meenambakkam Multi-Level AeroHub, Chennai", "Chennai", 60.0, 25.0, 11.4, "Terminal T1 AeroHub Gate", 12.9941, 80.1709, 12.9906, 80.1687, True, True),
        (10, 2, "Koyambedu", "CMBT Transit Parking Complex, Koyambedu, Chennai", "Chennai", 30.0, 10.0, 5.8, "CMBT Metro West Gate", 13.0694, 80.1948, 13.0683, 80.1959, True, True),
    ]
    for lid, oid, name, addr, city, rate, tw_rate, dist, gate, lat, lng, elat, elng, covered, open24 in locations_data:
        db.session.add(
            ParkingLocation(
                id=lid,
                organization_id=oid,
                name=name,
                address=addr,
                city=city,
                operating_hours="Open 24 Hours" if open24 else "06:00 AM - 11:30 PM",
                opening_time="00:00" if open24 else "06:00",
                closing_time="23:59" if open24 else "23:30",
                hourly_rate=rate,
                two_wheeler_rate=tw_rate,
                total_capacity=60,
                distance_km=dist,
                nearest_entrance=gate,
                latitude=lat,
                longitude=lng,
                entrance_latitude=elat,
                entrance_longitude=elng,
                is_covered=covered,
                is_24_hours=open24,
            )
        )
    db.session.flush()

    # Floors & Slots (B2, B1, G, L1, L2 — 12 slots per floor)
    for lid, _, _, _, _, rate, tw_rate, _, _, _, _, _, _, _, _ in locations_data:
        floor_defs = [
            (ParkingFloor(location_id=lid, floor_name="B2", floor_order=1), "B2"),
            (ParkingFloor(location_id=lid, floor_name="B1", floor_order=2), "B1"),
            (ParkingFloor(location_id=lid, floor_name="G", floor_order=3), "G"),
            (ParkingFloor(location_id=lid, floor_name="L1", floor_order=4), "L1"),
            (ParkingFloor(location_id=lid, floor_name="L2", floor_order=5), "L2"),
        ]
        db.session.add_all([f for f, _ in floor_defs])
        db.session.flush()
        for floor_obj, prefix in floor_defs:
            for idx in range(1, 13):
                code = f"{prefix}-{idx:02d}"
                stype = "PRIORITY" if idx == 1 else ("EV" if idx == 2 else ("TWO_WHEELER" if idx >= 10 else "CAR"))
                pstat = "OCCUPIED" if idx in (3, 7) else "AVAILABLE"
                rstat = "RESERVED" if idx == 4 else "OPEN"
                db.session.add(
                    ParkingSlot(
                        location_id=lid,
                        floor_id=floor_obj.id,
                        slot_code=code,
                        slot_type=stype,
                        physical_status=pstat,
                        reservation_status=rstat,
                        hourly_rate=tw_rate if stype == "TWO_WHEELER" else rate,
                        walking_distance_m=18 + idx * 5,
                        is_priority=(stype == "PRIORITY"),
                    )
                )

    # 4. Demo Driver User & Vehicles
    demo_user = User(
        role_id=1,
        full_name="Arjun Kumar",
        email="arjun.kumar@parkwise.demo",
        password_hash=generate_password_hash("Password@123"),
        phone="9840010001",
        city="Chennai",
    )
    db.session.add(demo_user)
    db.session.flush()
    db.session.add(UserPreference(user_id=demo_user.id, priority_preference="BALANCED"))

    v1 = Vehicle(user_id=demo_user.id, vehicle_type="Car", registration_number="TN01AB1234", vehicle_name="Hyundai i20 White", is_default=True)
    v2 = Vehicle(user_id=demo_user.id, vehicle_type="Two-Wheeler", registration_number="TN22CD4567", vehicle_name="Honda Activa 6G", is_default=False)
    db.session.add_all([v1, v2])
    db.session.flush()

    # 5. Demo Security Officer
    officer = SecurityOfficer(
        organization_id=1,
        location_id=1,
        officer_code="OFF-CM-001",
        full_name="Rajesh Kannan",
        password_hash=generate_password_hash("Officer@123"),
        assigned_gate="Gate A - North Lobby",
        shift_status="ON_DUTY",
    )
    db.session.add(officer)
    db.session.flush()

    # 6. Demo Booking & Active Signed QR Permit
    slot_b1_05 = ParkingSlot.query.filter_by(location_id=1, slot_code="B1-05").first() or ParkingSlot.query.filter_by(location_id=1).first()
    now = datetime.utcnow()
    booking = Booking(
        booking_reference="PW-2026-0001",
        user_id=demo_user.id,
        vehicle_id=v1.id,
        location_id=1,
        slot_id=slot_b1_05.id,
        booking_date=now.strftime("%Y-%m-%d"),
        start_time=now.strftime("%H:%M"),
        end_time=(now + timedelta(hours=3)).strftime("%H:%M"),
        duration_hours=3,
        total_amount=155.0,
        payment_method="UPI (Simulated)",
        status="ACTIVE",
    )
    db.session.add(booking)
    db.session.flush()

    valid_until = now + timedelta(hours=8)
    permit = Permit(
        permit_code="PERM-2026-0001",
        user_id=demo_user.id,
        organization_id=1,
        booking_id=booking.id,
        vehicle_id=v1.id,
        location_id=1,
        slot_code=slot_b1_05.slot_code,
        floor_name="B1",
        gate_number="Gate 2 - Courtyard Atrium",
        permit_type="Daily",
        valid_from=now,
        valid_until=valid_until,
        status="ACTIVE",
    )
    db.session.add(permit)
    db.session.flush()

    raw_payload = f"PARKWISE|{permit.permit_code}|{v1.registration_number}|{slot_b1_05.slot_code}|{valid_until.isoformat()}"
    sig = sign_qr_payload(raw_payload, qr_secret)
    db.session.add(QRPermit(permit_id=permit.id, qr_payload=f"{raw_payload}|{sig}", signature=sig))

    db.session.add(
        Notification(
            user_id=demo_user.id,
            title="Digital Permit Active",
            message="Your Daily permit PERM-2026-0001 at City Mall (Slot A05) is ready for gate scan.",
            category="PERMIT",
        )
    )
    db.session.add(
        FraudAlert(
            alert_code="ALT-2026-0001",
            organization_id=1,
            permit_id=permit.id,
            registered_plate="TN01AB1234",
            detected_plate="TN01AB1284",
            risk_category="MEDIUM",
            reason="Low OCR confidence (0.64) — single-digit mismatch requires officer visual verification",
            ocr_confidence=0.64,
            review_status="PENDING",
        )
    )
    db.session.commit()
