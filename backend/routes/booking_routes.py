import uuid
from datetime import datetime, timedelta
from flask import Blueprint, current_app, jsonify, request
from flask_jwt_extended import get_jwt_identity, jwt_required
from extensions import db
from models import (
    Booking, Notification, ParkingLocation, ParkingOffer,
    ParkingSession, ParkingSlot, Payment, Permit, Vehicle, WaitingQueue
)

booking_bp = Blueprint("bookings", __name__)


def _trigger_queue_offer_for_slot(slot: ParkingSlot):
    """Automatically offer a newly released slot to the next eligible waiting driver."""
    next_waiter = (
        WaitingQueue.query.filter_by(location_id=slot.location_id, status="WAITING")
        .order_by(WaitingQueue.queue_position.asc(), WaitingQueue.joined_at.asc())
        .first()
    )
    if not next_waiter:
        return
    expiry_mins = current_app.config.get("QUEUE_OFFER_EXPIRY_MINUTES", 5)
    offer = ParkingOffer(
        queue_id=next_waiter.id,
        slot_id=slot.id,
        expires_at=datetime.utcnow() + timedelta(minutes=expiry_mins),
        status="PENDING",
    )
    next_waiter.status = "OFFERED"
    slot.reservation_status = "RESERVED"
    db.session.add(offer)
    db.session.add(
        Notification(
            user_id=next_waiter.user_id,
            title="Parking Spot Offered!",
            message=f"Slot {slot.slot_code} is now available! Accept within {expiry_mins} minutes.",
            category="QUEUE",
        )
    )


@booking_bp.route("/api/bookings", methods=["POST"])
@jwt_required()
def create_booking():
    uid = int(get_jwt_identity())
    data = request.get_json(silent=True) or {}
    vehicle_id = data.get("vehicle_id")
    location_id = data.get("location_id")
    slot_id = data.get("slot_id")
    booking_date = data.get("booking_date") or datetime.utcnow().strftime("%Y-%m-%d")
    start_time = data.get("start_time") or "10:00"
    end_time = data.get("end_time") or "12:00"
    duration_hours = int(data.get("duration_hours") or 2)
    payment_method = data.get("payment_method") or "UPI (Simulated)"

    vehicle = Vehicle.query.filter_by(id=vehicle_id, user_id=uid).first()
    if not vehicle:
        return jsonify({"success": False, "error": "Selected vehicle not found for your account."}), 404

    # Row-level locking to prevent double booking inside transaction
    slot = ParkingSlot.query.filter_by(id=slot_id, location_id=location_id).with_for_update().first()
    if not slot:
        return jsonify({"success": False, "error": "Parking slot not found."}), 404
    if slot.physical_status == "OCCUPIED" or slot.reservation_status == "RESERVED":
        return jsonify({"success": False, "error": f"Slot {slot.slot_code} is no longer available."}), 409

    # Check overlapping booking on same slot/date
    overlap = Booking.query.filter(
        Booking.slot_id == slot.id,
        Booking.booking_date == booking_date,
        Booking.status.in_(["UPCOMING", "ACTIVE"]),
    ).first()
    if overlap:
        return jsonify({"success": False, "error": f"Slot {slot.slot_code} already has an active reservation."}), 409

    total_amount = round(float(slot.hourly_rate) * duration_hours + 5.0, 2)
    ref = f"PW-{datetime.utcnow().strftime('%Y%m%d')}-{uuid.uuid4().hex[:4].upper()}"
    grace = current_app.config.get("BOOKING_GRACE_PERIOD_MINUTES", 15)

    booking = Booking(
        booking_reference=ref,
        user_id=uid,
        vehicle_id=vehicle.id,
        location_id=location_id,
        slot_id=slot.id,
        booking_date=booking_date,
        start_time=start_time,
        end_time=end_time,
        duration_hours=duration_hours,
        total_amount=total_amount,
        payment_method=payment_method,
        status="UPCOMING",
        grace_period_minutes=grace,
    )
    slot.reservation_status = "RESERVED"
    db.session.add(booking)
    db.session.flush()

    db.session.add(
        Payment(
            booking_id=booking.id,
            user_id=uid,
            transaction_ref=f"TXN-{uuid.uuid4().hex[:10].upper()}",
            amount=total_amount,
            payment_method=payment_method,
            status="SUCCESS",
            is_simulated=True,
        )
    )
    loc = db.session.get(ParkingLocation, location_id)
    db.session.add(
        Notification(
            user_id=uid,
            title="Booking Confirmed",
            message=f"Reservation {ref} at {loc.name if loc else 'Parking'} (Slot {slot.slot_code}) confirmed.",
            category="BOOKING",
            dedup_key=f"booking_confirm_{booking.id}",
        )
    )
    db.session.commit()
    return jsonify({"success": True, "message": "Booking confirmed", "data": booking.to_dict()}), 201


@booking_bp.route("/api/bookings", methods=["GET"])
@jwt_required()
def get_bookings():
    uid = int(get_jwt_identity())
    status = request.args.get("status")
    q = Booking.query.filter_by(user_id=uid)
    if status:
        q = q.filter_by(status=status.upper())
    bookings = q.order_by(Booking.id.desc()).all()
    return jsonify({"success": True, "data": [b.to_dict() for b in bookings]}), 200


@booking_bp.route("/api/bookings/<int:booking_id>", methods=["GET"])
@jwt_required()
def get_booking(booking_id: int):
    uid = int(get_jwt_identity())
    booking = Booking.query.filter_by(id=booking_id, user_id=uid).first()
    if not booking:
        return jsonify({"success": False, "error": "Booking not found."}), 404
    return jsonify({"success": True, "data": booking.to_dict()}), 200


@booking_bp.route("/api/bookings/<int:booking_id>/cancel", methods=["POST"])
@jwt_required()
def cancel_booking(booking_id: int):
    uid = int(get_jwt_identity())
    data = request.get_json(silent=True) or {}
    if data.get("confirmed") is False:
        return jsonify({"success": False, "error": "Explicit cancellation confirmation is required."}), 400

    # Acquire row lock inside transaction to guarantee idempotency & prevent concurrent double-cancels
    booking = Booking.query.filter_by(id=booking_id, user_id=uid).with_for_update().first()
    if not booking:
        return jsonify({"success": False, "error": "Booking not found."}), 404

    # Idempotent cancellation: already-cancelled bookings return the existing persisted record cleanly
    if booking.status == "CANCELLED":
        payload = booking.to_dict()
        payload["already_cancelled"] = True
        return jsonify({"success": True, "message": "Booking already cancelled", "data": payload}), 200

    if booking.status not in ("UPCOMING", "ACTIVE"):
        return jsonify({
            "success": False,
            "error": f"Cannot cancel a booking with status {booking.status}. Only UPCOMING or ACTIVE bookings are eligible."
        }), 400

    try:
        total = float(booking.total_amount or 0.0)
        if booking.status == "UPCOMING":
            refund = round(total, 2)
            fee = 0.0
        else:
            refund = round(total * 0.5, 2)
            fee = round(max(0.0, total - refund), 2)

        now_utc = datetime.utcnow()
        booking.status = "CANCELLED"
        booking.cancellation_reason = (data.get("reason") or "Cancelled by driver").strip()[:255]
        booking.refund_amount = refund
        booking.cancellation_fee = fee
        booking.cancelled_at = now_utc

        # Transactionally release reserved parking slot and notify waiting queue if applicable
        slot = ParkingSlot.query.filter_by(id=booking.slot_id).with_for_update().first()
        if slot and slot.reservation_status == "RESERVED":
            slot.reservation_status = "OPEN"
            _trigger_queue_offer_for_slot(slot)

        # Invalidate corresponding QR permits tied to this booking so cancelled passes fail gate verification
        linked_permits = Permit.query.filter_by(booking_id=booking.id, user_id=uid).all()
        if not linked_permits and slot:
            linked_permits = Permit.query.filter_by(
                booking_id=None,
                user_id=uid,
                location_id=booking.location_id,
                vehicle_id=booking.vehicle_id,
                slot_code=slot.slot_code,
                status="ACTIVE",
            ).all()
        for permit in linked_permits:
            if permit.status in ("ACTIVE", "PENDING"):
                permit.status = "CANCELLED"

        # Close any active parking session linked to this booking
        active_sessions = ParkingSession.query.filter_by(booking_id=booking.id, status="ACTIVE").all()
        for session in active_sessions:
            session.status = "CANCELLED"
            session.actual_exit_time = now_utc

        # Deduplicated audit notification
        dedup_key = f"booking_cancel_{booking.id}"
        existing_notif = Notification.query.filter_by(user_id=uid, dedup_key=dedup_key).first()
        if not existing_notif:
            db.session.add(
                Notification(
                    user_id=uid,
                    title="Booking Cancelled",
                    message=(
                        f"Reservation {booking.booking_reference} cancelled "
                        f"(refund ₹{int(round(refund))}, fee ₹{int(round(fee))}). "
                        "Slot released and QR permit invalidated."
                    ),
                    category="BOOKING",
                    dedup_key=dedup_key,
                )
            )

        db.session.commit()
    except Exception:
        db.session.rollback()
        raise

    payload = booking.to_dict()
    payload["already_cancelled"] = False
    return jsonify({"success": True, "message": "Booking cancelled", "data": payload}), 200


@booking_bp.route("/api/bookings/<int:booking_id>/extend", methods=["POST"])
@jwt_required()
def extend_booking(booking_id: int):
    uid = int(get_jwt_identity())
    data = request.get_json(silent=True) or {}
    additional_minutes = max(30, int(data.get("additional_minutes") or 60))
    payment_method = (data.get("payment_method") or "UPI (Demo Checkout)").strip()

    booking = Booking.query.filter_by(id=booking_id, user_id=uid).first()
    if not booking:
        return jsonify({"success": False, "error": "Booking not found."}), 404
    if booking.status not in ("UPCOMING", "ACTIVE"):
        return jsonify({"success": False, "error": "Only active or upcoming sessions can be extended."}), 400

    slot = db.session.get(ParkingSlot, booking.slot_id)
    hourly_rate = float(slot.hourly_rate) if slot else 40.0
    extra_amount = round(hourly_rate * (additional_minutes / 60.0), 2)

    try:
        base_end = datetime.strptime(f"{booking.booking_date} {booking.end_time}", "%Y-%m-%d %H:%M")
    except Exception:
        base_end = datetime.utcnow() + timedelta(hours=1)
    new_end = base_end + timedelta(minutes=additional_minutes)

    booking.end_time = new_end.strftime("%H:%M")
    booking.duration_hours = booking.duration_hours + max(1, additional_minutes // 60)
    booking.total_amount = round(float(booking.total_amount) + extra_amount, 2)

    db.session.add(
        Payment(
            booking_id=booking.id,
            user_id=uid,
            transaction_ref=f"EXT-{uuid.uuid4().hex[:8].upper()}",
            amount=extra_amount,
            payment_method=payment_method,
            status="SUCCESS",
            is_simulated=True,
        )
    )
    db.session.add(
        Notification(
            user_id=uid,
            title="Parking Session Extended",
            message=f"Booking {booking.booking_reference} extended by {additional_minutes} mins until {booking.end_time}.",
            category="SESSION",
        )
    )
    db.session.commit()
    return jsonify({"success": True, "message": "Booking extended", "data": booking.to_dict()}), 200


# ---------------- VIRTUAL WAITING QUEUE ---------------- #

@booking_bp.route("/api/queue/join", methods=["POST"])
@jwt_required()
def join_queue():
    uid = int(get_jwt_identity())
    data = request.get_json(silent=True) or {}
    location_id = data.get("location_id")
    vehicle_id = data.get("vehicle_id")

    existing = WaitingQueue.query.filter(
        WaitingQueue.user_id == uid,
        WaitingQueue.status.in_(["WAITING", "OFFERED"]),
    ).first()
    if existing:
        return jsonify({"success": False, "error": "You are already in an active waiting queue."}), 409

    count_ahead = WaitingQueue.query.filter_by(location_id=location_id, status="WAITING").count()
    entry = WaitingQueue(
        user_id=uid,
        vehicle_id=vehicle_id,
        location_id=location_id,
        queue_position=count_ahead + 1,
        status="WAITING",
    )
    db.session.add(entry)
    db.session.commit()
    return jsonify({"success": True, "message": "Joined waiting queue", "data": _serialize_queue(entry)}), 201


@booking_bp.route("/api/queue/status", methods=["GET"])
@jwt_required()
def queue_status():
    uid = int(get_jwt_identity())
    entry = (
        WaitingQueue.query.filter(
            WaitingQueue.user_id == uid,
            WaitingQueue.status.in_(["WAITING", "OFFERED"]),
        )
        .order_by(WaitingQueue.id.desc())
        .first()
    )
    if not entry:
        return jsonify({"success": True, "data": {"in_queue": False}}), 200
    return jsonify({"success": True, "data": _serialize_queue(entry)}), 200


@booking_bp.route("/api/queue/leave", methods=["POST"])
@jwt_required()
def leave_queue():
    uid = int(get_jwt_identity())
    entry = WaitingQueue.query.filter(
        WaitingQueue.user_id == uid,
        WaitingQueue.status.in_(["WAITING", "OFFERED"]),
    ).first()
    if entry:
        entry.status = "LEFT"
        db.session.commit()
    return jsonify({"success": True, "message": "Left queue", "data": {}}), 200


@booking_bp.route("/api/queue/accept", methods=["POST"])
@jwt_required()
def accept_queue_offer():
    uid = int(get_jwt_identity())
    data = request.get_json(silent=True) or {}
    offer_id = data.get("offer_id")
    offer = db.session.get(ParkingOffer, offer_id)
    if not offer or offer.status != "PENDING":
        return jsonify({"success": False, "error": "Parking offer not found or no longer active."}), 404
    queue_entry = db.session.get(WaitingQueue, offer.queue_id)
    if not queue_entry or queue_entry.user_id != uid:
        return jsonify({"success": False, "error": "Unauthorized offer acceptance."}), 403
    if offer.expires_at < datetime.utcnow():
        offer.status = "EXPIRED"
        queue_entry.status = "EXPIRED"
        db.session.commit()
        return jsonify({"success": False, "error": "This 5-minute offer has expired."}), 410

    now = datetime.utcnow()
    slot = db.session.get(ParkingSlot, offer.slot_id)
    ref = f"PWQ-{now.strftime('%Y%m%d')}-{uuid.uuid4().hex[:4].upper()}"
    booking = Booking(
        booking_reference=ref,
        user_id=uid,
        vehicle_id=queue_entry.vehicle_id,
        location_id=queue_entry.location_id,
        slot_id=offer.slot_id,
        booking_date=now.strftime("%Y-%m-%d"),
        start_time=now.strftime("%H:%M"),
        end_time=(now + timedelta(hours=2)).strftime("%H:%M"),
        duration_hours=2,
        total_amount=round(float(slot.hourly_rate) * 2 + 5.0, 2) if slot else 85.0,
        payment_method="UPI (Simulated)",
        status="UPCOMING",
    )
    offer.status = "ACCEPTED"
    queue_entry.status = "ACCEPTED"
    db.session.add(booking)
    db.session.commit()
    return jsonify({"success": True, "message": "Offer accepted", "data": booking.to_dict()}), 200


def _serialize_queue(entry: WaitingQueue) -> dict:
    offer = ParkingOffer.query.filter_by(queue_id=entry.id, status="PENDING").order_by(ParkingOffer.id.desc()).first()
    return {
        "id": entry.id,
        "in_queue": True,
        "location_id": entry.location_id,
        "location_name": entry.location.name if entry.location else "",
        "vehicle_id": entry.vehicle_id,
        "vehicle_registration": entry.vehicle.registration_number if entry.vehicle else "",
        "position": entry.queue_position,
        "estimated_wait_minutes": max(5, entry.queue_position * 8),
        "status": entry.status,
        "offer_id": offer.id if offer else None,
        "offered_slot_code": offer.slot.slot_code if offer and offer.slot else None,
        "offer_expires_at": offer.expires_at.isoformat() if offer else None,
    }
