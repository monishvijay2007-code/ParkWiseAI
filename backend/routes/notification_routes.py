import uuid
from flask import Blueprint, jsonify, request
from flask_jwt_extended import get_jwt_identity, jwt_required
from extensions import db
from models import Booking, IssueReport, Notification

notification_bp = Blueprint("notifications", __name__)


@notification_bp.route("/api/notifications", methods=["GET"])
@jwt_required()
def get_notifications():
    uid = int(get_jwt_identity())
    items = Notification.query.filter_by(user_id=uid).order_by(Notification.id.desc()).limit(50).all()
    return jsonify({"success": True, "data": [n.to_dict() for n in items]}), 200


@notification_bp.route("/api/notifications/<int:notif_id>/read", methods=["PUT"])
@jwt_required()
def mark_read(notif_id: int):
    uid = int(get_jwt_identity())
    item = Notification.query.filter_by(id=notif_id, user_id=uid).first()
    if not item:
        return jsonify({"success": False, "error": "Notification not found."}), 404
    item.is_read = True
    db.session.commit()
    return jsonify({"success": True, "data": item.to_dict()}), 200


@notification_bp.route("/api/notifications/read-all", methods=["PUT"])
@jwt_required()
def mark_all_read():
    uid = int(get_jwt_identity())
    Notification.query.filter_by(user_id=uid, is_read=False).update({"is_read": True})
    db.session.commit()
    return jsonify({"success": True, "message": "All notifications marked as read", "data": {}}), 200


@notification_bp.route("/api/report-issue", methods=["POST"])
@jwt_required()
def report_issue():
    uid = int(get_jwt_identity())
    data = request.get_json(silent=True) or {}
    description = (data.get("description") or "").strip()
    if not description:
        return jsonify({"success": False, "error": "Issue description is required."}), 400

    ticket_code = f"ISS-{uuid.uuid4().hex[:6].upper()}"
    report = IssueReport(
        ticket_code=ticket_code,
        user_id=uid,
        location_id=int(data.get("location_id") or 1),
        issue_type=(data.get("issue_type") or "Other").strip(),
        slot_code=(data.get("slot_code") or "").strip().upper(),
        description=description,
        status="OPEN",
    )
    db.session.add(report)
    db.session.add(
        Notification(
            user_id=uid,
            title="Issue Report Received",
            message=f"Your report {ticket_code} has been logged with site operations.",
            category="SESSION",
        )
    )
    db.session.commit()
    return jsonify({
        "success": True,
        "message": "Issue reported",
        "data": {"id": report.id, "ticket_code": ticket_code, "status": report.status},
    }), 201


@notification_bp.route("/api/parking-history", methods=["GET"])
@jwt_required()
def parking_history():
    uid = int(get_jwt_identity())
    items = (
        Booking.query.filter(Booking.user_id == uid, Booking.status.in_(["COMPLETED", "CANCELLED", "EXPIRED"]))
        .order_by(Booking.id.desc())
        .all()
    )
    return jsonify({"success": True, "data": [b.to_dict() for b in items]}), 200
