import uuid
from datetime import datetime, timedelta
from flask import Blueprint, current_app, jsonify, request
from flask_jwt_extended import get_jwt_identity, jwt_required
from extensions import db
from models import Booking, Notification, ParkingLocation, ParkingRule, Permit, QRPermit, Vehicle
from seed_db import sign_qr_payload

permit_bp = Blueprint("permits", __name__)


@permit_bp.route("/api/permits/apply", methods=["POST"])
@jwt_required()
def apply_permit():
    uid = int(get_jwt_identity())
    data = request.get_json(silent=True) or {}
    location_id = data.get("location_id")
    vehicle_id = data.get("vehicle_id")
    permit_type = data.get("permit_type") or "Single Visit"
    validity_days = int(data.get("validity_days") or (30 if permit_type == "Monthly" else 1))
    booking_ref = (data.get("booking_reference") or "").strip()

    vehicle = Vehicle.query.filter_by(id=vehicle_id, user_id=uid).first()
    loc = db.session.get(ParkingLocation, location_id)
    if not vehicle or not loc:
        return jsonify({"success": False, "error": "Valid vehicle and parking location are required."}), 400

    booking = Booking.query.filter_by(booking_reference=booking_ref, user_id=uid).first() if booking_ref else None
    rules = ParkingRule.query.filter_by(organization_id=loc.organization_id).first()

    # Configurable approval rules
    if permit_type == "Monthly" and rules and not rules.auto_approve_monthly:
        status = "PENDING"
    else:
        status = "ACTIVE"

    now = datetime.utcnow()
    valid_until = now + timedelta(days=validity_days)
    code = f"PERM-{now.strftime('%Y')}-{uuid.uuid4().hex[:6].upper()}"
    slot_code = booking.slot.slot_code if booking and booking.slot else loc.to_dict()["best_slot_code"]

    permit = Permit(
        permit_code=code,
        user_id=uid,
        organization_id=loc.organization_id,
        booking_id=booking.id if booking else None,
        vehicle_id=vehicle.id,
        location_id=loc.id,
        slot_code=slot_code,
        floor_name="Level 1",
        gate_number=loc.nearest_entrance,
        permit_type=permit_type,
        valid_from=now,
        valid_until=valid_until,
        status=status,
    )
    db.session.add(permit)
    db.session.flush()

    raw_payload = f"PARKWISE|{permit.permit_code}|{vehicle.registration_number}|{slot_code}|{valid_until.isoformat()}"
    sig = sign_qr_payload(raw_payload, current_app.config["QR_SIGNING_SECRET"])
    db.session.add(QRPermit(permit_id=permit.id, qr_payload=f"{raw_payload}|{sig}", signature=sig))

    db.session.add(
        Notification(
            user_id=uid,
            title=f"Permit {status.title()}",
            message=f"{permit_type} permit {code} for {vehicle.registration_number} at {loc.name} is {status}.",
            category="PERMIT",
        )
    )
    db.session.commit()
    return jsonify({"success": True, "message": "Permit issued", "data": permit.to_dict()}), 201


@permit_bp.route("/api/permits", methods=["GET"])
@jwt_required()
def list_permits():
    uid = int(get_jwt_identity())
    permits = Permit.query.filter_by(user_id=uid).order_by(Permit.id.desc()).all()
    now = datetime.utcnow()
    changed = False
    for p in permits:
        if p.status == "ACTIVE" and p.valid_until < now:
            p.status = "EXPIRED"
            changed = True
    if changed:
        db.session.commit()
    return jsonify({"success": True, "data": [p.to_dict() for p in permits]}), 200


@permit_bp.route("/api/permits/<int:permit_id>", methods=["GET"])
@jwt_required()
def get_permit(permit_id: int):
    uid = int(get_jwt_identity())
    permit = Permit.query.filter_by(id=permit_id, user_id=uid).first()
    if not permit:
        return jsonify({"success": False, "error": "Permit not found."}), 404
    return jsonify({"success": True, "data": permit.to_dict()}), 200


@permit_bp.route("/api/permits/<int:permit_id>/qr", methods=["GET"])
@jwt_required()
def get_permit_qr(permit_id: int):
    uid = int(get_jwt_identity())
    permit = Permit.query.filter_by(id=permit_id, user_id=uid).first()
    if not permit:
        return jsonify({"success": False, "error": "Permit not found."}), 404
    return jsonify({"success": True, "data": permit.to_dict()}), 200


@permit_bp.route("/api/permits/<int:permit_id>/renew", methods=["POST"])
@jwt_required()
def renew_permit(permit_id: int):
    uid = int(get_jwt_identity())
    permit = Permit.query.filter_by(id=permit_id, user_id=uid).first()
    if not permit:
        return jsonify({"success": False, "error": "Permit not found."}), 404

    days = 30 if permit.permit_type == "Monthly" else 1
    base = max(datetime.utcnow(), permit.valid_until)
    permit.valid_until = base + timedelta(days=days)
    permit.status = "ACTIVE"

    raw_payload = f"PARKWISE|{permit.permit_code}|{permit.vehicle.registration_number}|{permit.slot_code}|{permit.valid_until.isoformat()}"
    sig = sign_qr_payload(raw_payload, current_app.config["QR_SIGNING_SECRET"])
    if permit.qr_permit:
        permit.qr_permit.qr_payload = f"{raw_payload}|{sig}"
        permit.qr_permit.signature = sig

    db.session.commit()
    return jsonify({"success": True, "message": "Permit renewed", "data": permit.to_dict()}), 200


@permit_bp.route("/api/permits/verify", methods=["POST"])
def verify_permit_public():
    from routes.security_routes import perform_verification
    return perform_verification(officer=None)
