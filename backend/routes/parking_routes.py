from flask import Blueprint, jsonify, request
from flask_jwt_extended import get_jwt_identity, jwt_required
from extensions import db
from models import FavoriteLocation, ParkingFloor, ParkingLocation, ParkingReview, ParkingSlot

parking_bp = Blueprint("parking", __name__)


@parking_bp.route("/api/parking-locations", methods=["GET"])
def get_parking_locations():
    query_str = (request.args.get("query") or "").strip().lower()
    vehicle_type = (request.args.get("vehicle_type") or "").strip()
    available_only = request.args.get("available_only", "").lower() == "true"

    locations = ParkingLocation.query.order_by(ParkingLocation.distance_km.asc()).all()
    results = []
    for loc in locations:
        d = loc.to_dict()
        if query_str and query_str not in loc.name.lower() and query_str not in loc.address.lower() and query_str not in loc.city.lower():
            continue
        if vehicle_type == "Two-Wheeler" and not loc.supports_two_wheeler:
            continue
        if vehicle_type == "EV" and not loc.supports_ev:
            continue
        if available_only and d["available_spaces"] <= 0:
            continue
        results.append(d)

    return jsonify({"success": True, "data": results}), 200


@parking_bp.route("/api/parking-locations/<int:location_id>", methods=["GET"])
def get_parking_location(location_id: int):
    loc = db.session.get(ParkingLocation, location_id)
    if not loc:
        return jsonify({"success": False, "error": "Parking location not found."}), 404
    return jsonify({"success": True, "data": loc.to_dict()}), 200


@parking_bp.route("/api/parking-slots/<int:location_id>", methods=["GET"])
def get_parking_slots(location_id: int):
    floor_name = request.args.get("floor")
    q = ParkingSlot.query.filter_by(location_id=location_id)
    if floor_name:
        floor = ParkingFloor.query.filter_by(location_id=location_id, floor_name=floor_name).first()
        if floor:
            q = q.filter_by(floor_id=floor.id)
    slots = q.order_by(ParkingSlot.slot_code.asc()).all()
    return jsonify({"success": True, "data": [s.to_dict() for s in slots]}), 200


@parking_bp.route("/api/parking-availability", methods=["GET"])
def get_parking_availability():
    locations = ParkingLocation.query.all()
    summary = []
    total_spaces = 0
    total_available = 0
    for loc in locations:
        d = loc.to_dict()
        total_spaces += d["total_capacity"]
        total_available += d["available_spaces"]
        summary.append({
            "location_id": loc.id,
            "name": loc.name,
            "total": d["total_capacity"],
            "available": d["available_spaces"],
            "hourly_rate": d["hourly_rate"],
        })
    return jsonify({
        "success": True,
        "data": {
            "total_spaces": total_spaces,
            "total_available": total_available,
            "locations": summary,
        },
    }), 200


@parking_bp.route("/api/favorites", methods=["GET"])
@jwt_required()
def get_favorites():
    uid = int(get_jwt_identity())
    favs = FavoriteLocation.query.filter_by(user_id=uid).all()
    return jsonify({"success": True, "data": [f.location_id for f in favs]}), 200


@parking_bp.route("/api/favorites/<int:location_id>", methods=["POST"])
@jwt_required()
def add_favorite(location_id: int):
    uid = int(get_jwt_identity())
    if not FavoriteLocation.query.filter_by(user_id=uid, location_id=location_id).first():
        db.session.add(FavoriteLocation(user_id=uid, location_id=location_id))
        db.session.commit()
    return jsonify({"success": True, "message": "Added to saved parking", "data": {"location_id": location_id}}), 201


@parking_bp.route("/api/favorites/<int:location_id>", methods=["DELETE"])
@jwt_required()
def remove_favorite(location_id: int):
    uid = int(get_jwt_identity())
    FavoriteLocation.query.filter_by(user_id=uid, location_id=location_id).delete()
    db.session.commit()
    return jsonify({"success": True, "message": "Removed from saved parking", "data": {}}), 200


@parking_bp.route("/api/reviews", methods=["GET"])
def get_reviews():
    location_id = request.args.get("location_id", type=int)
    q = ParkingReview.query
    if location_id:
        q = q.filter_by(location_id=location_id)
    reviews = q.order_by(ParkingReview.id.desc()).limit(50).all()
    return jsonify({"success": True, "data": [r.to_dict() for r in reviews]}), 200


@parking_bp.route("/api/reviews", methods=["POST"])
@jwt_required()
def submit_review():
    uid = int(get_jwt_identity())
    data = request.get_json(silent=True) or {}
    loc_id = int(data.get("location_id") or 1)
    overall = max(1, min(5, int(data.get("overall_rating") or 5)))

    review = ParkingReview(
        location_id=loc_id,
        user_id=uid,
        booking_id=data.get("booking_id"),
        overall_rating=overall,
        cleanliness=max(1, min(5, int(data.get("cleanliness") or overall))),
        safety=max(1, min(5, int(data.get("safety") or overall))),
        accessibility=max(1, min(5, int(data.get("accessibility") or overall))),
        value_for_money=max(1, min(5, int(data.get("value_for_money") or overall))),
        comment=(data.get("comment") or "").strip(),
    )
    db.session.add(review)
    db.session.flush()

    loc = db.session.get(ParkingLocation, loc_id)
    if loc:
        all_ratings = [r.overall_rating for r in ParkingReview.query.filter_by(location_id=loc_id).all()]
        if all_ratings:
            loc.rating = round(sum(all_ratings) / len(all_ratings), 2)
            loc.review_count = len(all_ratings)

    db.session.commit()
    return jsonify({"success": True, "message": "Review published", "data": review.to_dict()}), 201
