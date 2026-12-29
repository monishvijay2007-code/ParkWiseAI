from datetime import datetime
from flask import Blueprint, jsonify, request
from flask_jwt_extended import get_jwt_identity, jwt_required
from ai.chatbot import get_chatbot
from ai.demand_prediction import predict_location_demand
from ai.fraud_detection import evaluate_permit_fraud
from ai.number_plate_detection import recognize_number_plate
from ai.parking_detection import detect_parking_spaces
from ai.recommendation import recommend_best_slots
from extensions import db
from models import (
    Booking, ChatbotHistory, ParkingLocation, ParkingPrediction,
    ParkingSlot, Permit, WaitingQueue
)

ai_bp = Blueprint("ai", __name__)


@ai_bp.route("/api/ai/recognize-plate", methods=["POST"])
def api_recognize_plate():
    data = request.get_json(silent=True) or {}
    result = recognize_number_plate(
        image_base64=data.get("image_base64"),
        manual_plate=data.get("manual_plate"),
    )
    matched = (
        Permit.query.join(Permit.vehicle)
        .filter(Permit.vehicle.has(registration_number=result["plate_number"]), Permit.status == "ACTIVE")
        .order_by(Permit.id.desc())
        .first()
    )
    result["matched_permit"] = matched.permit_code if matched else None
    return jsonify({"success": True, "data": result}), 200


@ai_bp.route("/api/ai/detect-parking", methods=["POST"])
def api_detect_parking():
    data = request.get_json(silent=True) or {}
    location_id = data.get("location_id")
    res = detect_parking_spaces(
        image_base64=data.get("image_base64"),
        slot_regions=data.get("slot_regions"),
    )
    if location_id:
        for slot_info in res["slots"]:
            slot = ParkingSlot.query.filter_by(location_id=location_id, slot_code=slot_info["slot_code"]).first()
            if slot:
                slot.physical_status = slot_info["physical_status"]
        db.session.commit()
    return jsonify({"success": True, "data": res}), 200


@ai_bp.route("/api/ai/predict-demand", methods=["POST"])
def api_predict_demand():
    data = request.get_json(silent=True) or {}
    location_id = int(data.get("location_id") or 1)
    date_str = data.get("date") or datetime.utcnow().strftime("%Y-%m-%d")
    hour = int(data.get("hour") or 10)

    loc = db.session.get(ParkingLocation, location_id)
    loc_name = loc.name if loc else "City Mall"
    capacity = loc.to_dict()["total_capacity"] if loc else 24

    forecast = predict_location_demand(location_id, loc_name, capacity, date_str, hour)

    # Persist prediction snapshot
    if loc:
        target_occ_pct = round(((capacity - forecast["expected_available_spaces"]) / max(1, capacity)) * 100.0, 2)
        db.session.add(
            ParkingPrediction(
                location_id=loc.id,
                target_date=forecast["date"],
                target_hour=hour,
                predicted_occupancy_pct=target_occ_pct,
                expected_available_spaces=forecast["expected_available_spaces"],
            )
        )
        db.session.commit()

    return jsonify({"success": True, "data": forecast}), 200


@ai_bp.route("/api/ai/recommend-parking", methods=["POST"])
def api_recommend_parking():
    data = request.get_json(silent=True) or {}
    vehicle_type = data.get("vehicle_type") or "Car"
    priority = data.get("priority") or "BALANCED"
    location_id = data.get("location_id")

    q = ParkingSlot.query.filter_by(physical_status="AVAILABLE", reservation_status="OPEN")
    if location_id:
        q = q.filter_by(location_id=location_id)
    open_slots = q.all()

    loc_avail_cache = {}
    candidates = []
    for s in open_slots:
        if s.location_id not in loc_avail_cache:
            loc_avail_cache[s.location_id] = s.location.to_dict() if s.location else {"name": "Parking", "available_spaces": 5}
        loc_info = loc_avail_cache[s.location_id]
        candidates.append({
            "slot_id": s.id,
            "slot_code": s.slot_code,
            "location_id": s.location_id,
            "location_name": loc_info["name"],
            "floor_name": s.floor.floor_name if s.floor else "Level 1",
            "slot_type": s.slot_type,
            "walking_distance_m": s.walking_distance_m,
            "hourly_rate": float(s.hourly_rate),
            "available_spaces": loc_info["available_spaces"],
        })

    top3 = recommend_best_slots(candidates, vehicle_type=vehicle_type, priority=priority)
    return jsonify({"success": True, "data": top3}), 200


@ai_bp.route("/api/ai/detect-fraud", methods=["POST"])
def api_detect_fraud():
    data = request.get_json(silent=True) or {}
    valid_until = datetime.utcnow()
    if data.get("valid_until"):
        try:
            valid_until = datetime.fromisoformat(data["valid_until"])
        except Exception:
            pass
    result = evaluate_permit_fraud(
        registered_plate=data.get("registered_plate") or "",
        detected_plate=data.get("detected_plate") or "",
        permit_status=data.get("permit_status") or "ACTIVE",
        valid_until=valid_until,
        ocr_confidence=float(data.get("ocr_confidence") or 0.90),
        recent_failed_attempts=int(data.get("recent_failed_attempts") or 0),
        open_entries_without_exit=int(data.get("open_entries_without_exit") or 0),
        duplicate_permit_use=bool(data.get("duplicate_permit_use", False)),
        duration_hours=float(data.get("duration_hours") or 2.0),
    )
    return jsonify({"success": True, "data": result}), 200


@ai_bp.route("/api/ai/chatbot", methods=["POST"])
@jwt_required()
def api_chatbot():
    uid = int(get_jwt_identity())
    data = request.get_json(silent=True) or {}
    message = (data.get("message") or "").strip()
    if not message:
        return jsonify({"success": False, "error": "Message cannot be empty."}), 400

    # Gather authenticated user-specific data from MySQL
    active_booking = (
        Booking.query.filter(Booking.user_id == uid, Booking.status.in_(["ACTIVE", "UPCOMING"]))
        .order_by(Booking.id.desc())
        .first()
    )
    latest_permit = Permit.query.filter_by(user_id=uid).order_by(Permit.id.desc()).first()
    queue_entry = WaitingQueue.query.filter(
        WaitingQueue.user_id == uid, WaitingQueue.status.in_(["WAITING", "OFFERED"])
    ).first()
    locations = ParkingLocation.query.order_by(ParkingLocation.distance_km.asc()).all()

    db_context = {
        "active_booking": active_booking.to_dict() if active_booking else None,
        "latest_permit": latest_permit.to_dict() if latest_permit else None,
        "queue_status": {
            "in_queue": True,
            "location_name": queue_entry.location.name if queue_entry.location else "",
            "position": queue_entry.queue_position,
            "estimated_wait_minutes": max(5, queue_entry.queue_position * 8),
            "status": queue_entry.status,
        } if queue_entry else {"in_queue": False},
        "availability_summary": [
            {
                "name": loc.name,
                "available": loc.to_dict()["available_spaces"],
                "total": loc.to_dict()["total_capacity"],
                "rate": loc.hourly_rate,
            }
            for loc in locations
        ],
    }

    bot = get_chatbot()
    reply_data = bot.answer(message, db_context)

    db.session.add(
        ChatbotHistory(
            user_id=uid,
            user_message=message,
            bot_reply=reply_data["reply"],
            detected_intent=reply_data["intent"],
            confidence=reply_data["confidence"],
        )
    )
    db.session.commit()
    return jsonify({"success": True, "data": reply_data}), 200
