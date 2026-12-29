from flask import Blueprint, jsonify, request
from extensions import db
from models import ParkingFloor, ParkingLocation, ParkingSlot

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
