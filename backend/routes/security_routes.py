import uuid
from datetime import datetime, timedelta
from flask import Blueprint, jsonify, request
from flask_jwt_extended import (
    create_access_token,
    create_refresh_token,
    get_jwt,
    get_jwt_identity,
    jwt_required,
)
from werkzeug.security import check_password_hash
from ai.fraud_detection import evaluate_permit_fraud
from extensions import db
from models import (
    AuditLog, Booking, EntryExitLog, FraudAlert, Organization,
    ParkingLocation, ParkingSession, ParkingSlot, Permit, SecurityOfficer
)
from routes.booking_routes import _trigger_queue_offer_for_slot

security_bp = Blueprint("security", __name__)


def _require_officer():
    claims = get_jwt()
    if claims.get("role") != "OFFICER":
        return None
    return db.session.get(SecurityOfficer, int(get_jwt_identity()))


@security_bp.route("/api/security/login", methods=["POST"])
def officer_login():
    data = request.get_json(silent=True) or {}
    org_name = (data.get("organization_name") or "").strip()
    officer_code = (data.get("officer_code") or "").strip().upper()
    password = data.get("password") or ""

    officer = SecurityOfficer.query.filter_by(officer_code=officer_code).first()
    if not officer or not check_password_hash(officer.password_hash, password):
        return jsonify({"success": False, "error": "Invalid officer credentials."}), 401

    if org_name and officer.organization and org_name.lower() not in officer.organization.name.lower():
        return jsonify({"success": False, "error": "Officer does not belong to the specified organization."}), 403

    claims = {"role": "OFFICER", "organization_id": officer.organization_id}
    access = create_access_token(identity=str(officer.id), additional_claims=claims)
    refresh = create_refresh_token(identity=str(officer.id), additional_claims=claims)

    db.session.add(AuditLog(actor_type="OFFICER", actor_id=officer.id, action="OFFICER_LOGIN", entity_type="security_officers", entity_id=officer.id))
    db.session.commit()

    return jsonify({
        "success": True,
        "message": "Officer authenticated",
        "data": {"access_token": access, "refresh_token": refresh, "officer": officer.to_dict()},
    }), 200


@security_bp.route("/api/security/dashboard", methods=["GET"])
@jwt_required()
def gate_dashboard():
    officer = _require_officer()
    if not officer:
        return jsonify({"success": False, "error": "Security officer authorization required."}), 403

    loc = db.session.get(ParkingLocation, officer.location_id)
    loc_dict = loc.to_dict() if loc else {"name": "City Mall", "total_capacity": 24, "available_spaces": 18}
    total = loc_dict["total_capacity"]
    avail = loc_dict["available_spaces"]
    occupied = max(0, total - avail)

    latest_log = (
        EntryExitLog.query.filter_by(location_id=officer.location_id, action_type="ENTRY")
        .order_by(EntryExitLog.id.desc())
        .first()
    )
    latest_str = f"{latest_log.vehicle_registration} • {latest_log.logged_at.strftime('%H:%M')}" if latest_log else "No entries logged yet"
    pending_alerts = FraudAlert.query.filter_by(organization_id=officer.organization_id, review_status="PENDING").count()

    today_start = datetime.utcnow().replace(hour=0, minute=0, second=0, microsecond=0)
    entries_today = EntryExitLog.query.filter(
        EntryExitLog.location_id == officer.location_id,
        EntryExitLog.action_type == "ENTRY",
        EntryExitLog.logged_at >= today_start,
    ).count()
    exits_today = EntryExitLog.query.filter(
        EntryExitLog.location_id == officer.location_id,
        EntryExitLog.action_type == "EXIT",
        EntryExitLog.logged_at >= today_start,
    ).count()
    recent_logs = (
        EntryExitLog.query.filter_by(location_id=officer.location_id)
        .order_by(EntryExitLog.id.desc())
        .limit(10)
        .all()
    )

    return jsonify({
        "success": True,
        "data": {
            "gate_number": officer.assigned_gate,
            "location_name": loc_dict["name"],
            "total_spaces": total,
            "occupied_spaces": occupied,
            "available_spaces": avail,
            "latest_vehicle_entry": latest_str,
            "pending_alerts": pending_alerts,
            "shift_status": officer.shift_status,
            "entries_today": entries_today,
            "exits_today": exits_today,
            "recent_activity": [
                {
                    "id": lg.id,
                    "vehicle_registration": lg.vehicle_registration,
                    "action_type": lg.action_type,
                    "gate_number": lg.gate_number,
                    "slot_code": "",
                    "logged_at": lg.logged_at.strftime("%H:%M") if lg.logged_at else "",
                    "notes": lg.notes or "",
                }
                for lg in recent_logs
            ],
        },
    }), 200


def perform_verification(officer=None):
    data = request.get_json(silent=True) or {}
    qr_payload = (data.get("qr_payload") or "").strip()
    permit_code = (data.get("permit_code") or "").strip().upper()
    detected_plate = (data.get("detected_plate") or "").strip().upper().replace(" ", "")
    ocr_confidence = float(data.get("ocr_confidence") or 0.92)

    if qr_payload and "|" in qr_payload:
        parts = qr_payload.split("|")
        if len(parts) >= 2:
            permit_code = parts[1].strip().upper()

    permit = None
    if permit_code:
        permit = Permit.query.filter_by(permit_code=permit_code).first()
    elif detected_plate:
        permit = (
            Permit.query.join(Permit.vehicle)
            .filter(Permit.vehicle.has(registration_number=detected_plate))
            .order_by(Permit.id.desc())
            .first()
        )

    if not permit:
        alert = FraudAlert(
            alert_code=f"ALT-{uuid.uuid4().hex[:6].upper()}",
            organization_id=officer.organization_id if officer else 1,
            permit_id=None,
            registered_plate="UNKNOWN",
            detected_plate=detected_plate or "UNKNOWN",
            risk_category="HIGH",
            reason="No matching permit found in database for scanned QR or vehicle plate",
            ocr_confidence=ocr_confidence,
            review_status="PENDING",
        )
        db.session.add(alert)
        db.session.commit()
        return jsonify({
            "success": True,
            "data": {
                "verified": False,
                "permit_id": 0,
                "permit_code": permit_code or "NOT_FOUND",
                "registered_plate": "UNREGISTERED",
                "detected_plate": detected_plate,
                "plate_match": False,
                "ocr_confidence": ocr_confidence,
                "assigned_slot": "--",
                "location_name": "--",
                "permit_status": "INVALID",
                "mismatch_reason": alert.reason,
                "fraud_alert_id": alert.id,
                "risk_category": "HIGH",
                "requires_manual_review": True,
                "stale_data_warning": False,
            },
        }), 200

    # Organization-level isolation check
    if officer and permit.organization_id != officer.organization_id:
        return jsonify({"success": False, "error": "Permit belongs to another organization."}), 403

    open_entries = EntryExitLog.query.filter_by(permit_id=permit.id, action_type="ENTRY").count()
    exits = EntryExitLog.query.filter_by(permit_id=permit.id, action_type="EXIT").count()
    failed_recent = FraudAlert.query.filter_by(permit_id=permit.id, review_status="PENDING").count()

    eval_res = evaluate_permit_fraud(
        registered_plate=permit.vehicle.registration_number if permit.vehicle else "",
        detected_plate=detected_plate or (permit.vehicle.registration_number if permit.vehicle else ""),
        permit_status=permit.status,
        valid_until=permit.valid_until,
        ocr_confidence=ocr_confidence,
        recent_failed_attempts=failed_recent,
        open_entries_without_exit=max(0, open_entries - exits),
    )

    alert_id = None
    if eval_res["requires_manual_review"]:
        alert = FraudAlert(
            alert_code=f"ALT-{uuid.uuid4().hex[:6].upper()}",
            organization_id=permit.organization_id,
            permit_id=permit.id,
            registered_plate=permit.vehicle.registration_number if permit.vehicle else "",
            detected_plate=detected_plate,
            risk_category=eval_res["risk_category"],
            reason=eval_res["reason"] or "Manual review required",
            ocr_confidence=ocr_confidence,
            review_status="PENDING",
        )
        db.session.add(alert)
        db.session.commit()
        alert_id = alert.id

    return jsonify({
        "success": True,
        "data": {
            "verified": eval_res["verified"],
            "permit_id": permit.id,
            "permit_code": permit.permit_code,
            "registered_plate": permit.vehicle.registration_number if permit.vehicle else "",
            "detected_plate": detected_plate,
            "plate_match": eval_res["plate_match"],
            "ocr_confidence": ocr_confidence,
            "assigned_slot": permit.slot_code,
            "location_name": permit.location.name if permit.location else "",
            "permit_status": permit.status,
            "mismatch_reason": eval_res["reason"],
            "fraud_alert_id": alert_id,
            "risk_category": eval_res["risk_category"],
            "requires_manual_review": eval_res["requires_manual_review"],
            "stale_data_warning": False,
        },
    }), 200


@security_bp.route("/api/security/verify", methods=["POST"])
@jwt_required()
def security_verify():
    officer = _require_officer()
    if not officer:
        return jsonify({"success": False, "error": "Officer authorization required."}), 403
    return perform_verification(officer=officer)


@security_bp.route("/api/security/entry", methods=["POST"])
@jwt_required()
def record_entry():
    officer = _require_officer()
    if not officer:
        return jsonify({"success": False, "error": "Officer authorization required."}), 403

    data = request.get_json(silent=True) or {}
    permit = db.session.get(Permit, data.get("permit_id"))
    if not permit:
        return jsonify({"success": False, "error": "Permit not found."}), 404

    slot = ParkingSlot.query.filter_by(location_id=permit.location_id, slot_code=permit.slot_code).first()
    if slot:
        slot.physical_status = "OCCUPIED"
        slot.reservation_status = "RESERVED"

    if permit.booking:
        permit.booking.status = "ACTIVE"

    db.session.add(
        ParkingSession(
            booking_id=permit.booking_id,
            permit_id=permit.id,
            user_id=permit.user_id,
            vehicle_id=permit.vehicle_id,
            location_id=permit.location_id,
            slot_id=slot.id if slot else 1,
            entry_time=datetime.utcnow(),
            expected_exit_time=permit.valid_until,
            status="ACTIVE",
        )
    )
    db.session.add(
        EntryExitLog(
            permit_id=permit.id,
            officer_id=officer.id,
            location_id=permit.location_id,
            vehicle_registration=(data.get("vehicle_registration") or permit.vehicle.registration_number).upper(),
            action_type="ENTRY",
            gate_number=data.get("gate_number") or officer.assigned_gate,
            notes=data.get("notes"),
        )
    )
    db.session.commit()
    return jsonify({"success": True, "message": f"Entry recorded for {permit.vehicle.registration_number} at Slot {permit.slot_code}.", "data": {}}), 200


@security_bp.route("/api/security/exit", methods=["POST"])
@jwt_required()
def record_exit():
    officer = _require_officer()
    if not officer:
        return jsonify({"success": False, "error": "Officer authorization required."}), 403

    data = request.get_json(silent=True) or {}
    permit = db.session.get(Permit, data.get("permit_id"))
    if not permit:
        return jsonify({"success": False, "error": "Permit not found."}), 404

    slot = ParkingSlot.query.filter_by(location_id=permit.location_id, slot_code=permit.slot_code).first()
    if slot:
        slot.physical_status = "AVAILABLE"
        slot.reservation_status = "OPEN"
        _trigger_queue_offer_for_slot(slot)

    if permit.booking:
        permit.booking.status = "COMPLETED"

    session = ParkingSession.query.filter_by(permit_id=permit.id, status="ACTIVE").order_by(ParkingSession.id.desc()).first()
    if session:
        session.actual_exit_time = datetime.utcnow()
        session.status = "COMPLETED"

    db.session.add(
        EntryExitLog(
            permit_id=permit.id,
            officer_id=officer.id,
            location_id=permit.location_id,
            vehicle_registration=(data.get("vehicle_registration") or permit.vehicle.registration_number).upper(),
            action_type="EXIT",
            gate_number=data.get("gate_number") or officer.assigned_gate,
            notes=data.get("notes"),
        )
    )
    db.session.commit()
    return jsonify({"success": True, "message": f"Exit recorded and Slot {permit.slot_code} released.", "data": {}}), 200


@security_bp.route("/api/security/alerts", methods=["GET"])
@jwt_required()
def list_alerts():
    officer = _require_officer()
    if not officer:
        return jsonify({"success": False, "error": "Officer authorization required."}), 403

    alerts = (
        FraudAlert.query.filter_by(organization_id=officer.organization_id)
        .order_by(FraudAlert.id.desc())
        .limit(50)
        .all()
    )
    return jsonify({"success": True, "data": [a.to_dict() for a in alerts]}), 200


@security_bp.route("/api/security/manual-review", methods=["POST"])
@jwt_required()
def manual_review():
    officer = _require_officer()
    if not officer:
        return jsonify({"success": False, "error": "Officer authorization required."}), 403

    data = request.get_json(silent=True) or {}
    alert = FraudAlert.query.filter_by(id=data.get("alert_id"), organization_id=officer.organization_id).first()
    if not alert:
        return jsonify({"success": False, "error": "Alert not found."}), 404

    decision = (data.get("decision") or "APPROVED").upper()
    if decision not in ("APPROVED", "REJECTED", "RESCAN"):
        return jsonify({"success": False, "error": "Invalid review decision."}), 400

    alert.review_status = decision
    alert.reviewed_by = officer.id
    alert.officer_notes = (data.get("officer_notes") or "").strip()
    db.session.commit()
    return jsonify({"success": True, "message": f"Alert marked {decision}", "data": alert.to_dict()}), 200


@security_bp.route("/api/security/incident", methods=["POST"])
@jwt_required()
def record_incident():
    officer = _require_officer()
    if not officer:
        return jsonify({"success": False, "error": "Officer authorization required."}), 403

    data = request.get_json(silent=True) or {}
    alert = FraudAlert(
        alert_code=f"INC-{uuid.uuid4().hex[:6].upper()}",
        organization_id=officer.organization_id,
        permit_id=None,
        registered_plate=(data.get("registered_plate") or "").upper(),
        detected_plate=(data.get("detected_plate") or "UNKNOWN").upper(),
        risk_category="HIGH",
        reason=(data.get("reason") or "Officer incident report").strip(),
        ocr_confidence=0.0,
        review_status="PENDING",
        reviewed_by=officer.id,
        officer_notes=(data.get("notes") or "").strip(),
    )
    db.session.add(alert)
    db.session.add(
        AuditLog(
            actor_type="OFFICER",
            actor_id=officer.id,
            action="RECORD_INCIDENT",
            entity_type="fraud_alerts",
            details=alert.reason,
        )
    )
    db.session.commit()
    return jsonify({"success": True, "message": "Security incident logged", "data": alert.to_dict()}), 201
