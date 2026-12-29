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

    # 3. Parking Locations (4 primary demo + 6 additional)
    locations_data = [
        (1, 1, "City Mall", "45 Anna Salai, Teynampet, Chennai", "Chennai", 40.0, 15.0, 0.8, "Gate A - North Lobby"),
        (2, 2, "Metro Plaza", "128 Poonamallee High Rd, Chennai", "Chennai", 30.0, 12.0, 1.4, "Gate B - Metro Concourse"),
        (3, 3, "Marina Centre", "19 Kamarajar Salai, Marina, Chennai", "Chennai", 50.0, 20.0, 2.1, "Beachfront Gate 1"),
        (4, 4, "Central Station", "1 EVR Periyar Salai, Park Town, Chennai", "Chennai", 35.0, 10.0, 2.9, "Platform 1 West Gate"),
        (5, 5, "OMR Tech Park", "200 Old Mahabalipuram Rd, Sholinganallur", "Chennai", 45.0, 15.0, 4.5, "Tower B Basement Gate"),
    ]
    for lid, oid, name, addr, city, rate, tw_rate, dist, gate in locations_data:
        db.session.add(
            ParkingLocation(
                id=lid,
                organization_id=oid,
                name=name,
                address=addr,
                city=city,
                hourly_rate=rate,
                two_wheeler_rate=tw_rate,
                total_capacity=24,
                distance_km=dist,
                nearest_entrance=gate,
            )
        )
    db.session.flush()

    # Floors & Slots (12 slots on Level 1: A01-A12, 12 slots on Level 2: B01-B12 per location)
    for lid, _, _, _, _, rate, tw_rate, _, _ in locations_data:
        f1 = ParkingFloor(location_id=lid, floor_name="Level 1", floor_order=1)
        f2 = ParkingFloor(location_id=lid, floor_name="Level 2", floor_order=2)
        db.session.add_all([f1, f2])
        db.session.flush()
        for idx in range(1, 13):
            for floor_obj, prefix in [(f1, "A"), (f2, "B")]:
                code = f"{prefix}{idx:02d}"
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
    slot_a05 = ParkingSlot.query.filter_by(location_id=1, slot_code="A05").first()
    now = datetime.utcnow()
    booking = Booking(
        booking_reference="PW-2026-0001",
        user_id=demo_user.id,
        vehicle_id=v1.id,
        location_id=1,
        slot_id=slot_a05.id,
        booking_date=now.strftime("%Y-%m-%d"),
        start_time=now.strftime("%H:%M"),
        end_time=(now + timedelta(hours=3)).strftime("%H:%M"),
        duration_hours=3,
        total_amount=125.0,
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
        slot_code="A05",
        floor_name="Level 1",
        gate_number="Gate A - North Lobby",
        permit_type="Daily",
        valid_from=now,
        valid_until=valid_until,
        status="ACTIVE",
    )
    db.session.add(permit)
    db.session.flush()

    raw_payload = f"PARKWISE|{permit.permit_code}|{v1.registration_number}|A05|{valid_until.isoformat()}"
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
