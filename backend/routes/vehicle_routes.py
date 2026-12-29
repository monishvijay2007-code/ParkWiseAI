import re
from flask import Blueprint, jsonify, request
from flask_jwt_extended import get_jwt_identity, jwt_required
from extensions import db
from models import Vehicle

vehicle_bp = Blueprint("vehicles", __name__)
INDIAN_PLATE_RE = re.compile(r"^([A-Z]{2}[0-9]{1,2}[A-Z]{1,3}[0-9]{4}|[0-9]{2}BH[0-9]{4}[A-Z]{1,2})$")


def _normalize_plate(plate: str) -> str:
    return re.sub(r"[^A-Za-z0-9]", "", plate or "").upper()


@vehicle_bp.route("/api/vehicles", methods=["GET"])
@jwt_required()
def list_vehicles():
    uid = int(get_jwt_identity())
    vehicles = Vehicle.query.filter_by(user_id=uid).order_by(Vehicle.is_default.desc(), Vehicle.id.asc()).all()
    return jsonify({"success": True, "data": [v.to_dict() for v in vehicles]}), 200


@vehicle_bp.route("/api/vehicles", methods=["POST"])
@jwt_required()
def add_vehicle():
    uid = int(get_jwt_identity())
    data = request.get_json(silent=True) or {}
    reg = _normalize_plate(data.get("registration_number") or "")
    vname = (data.get("vehicle_name") or "").strip()
    vtype = (data.get("vehicle_type") or "Car").strip()
    is_default = bool(data.get("is_default", False))

    if not INDIAN_PLATE_RE.match(reg):
        return jsonify({"success": False, "error": "Invalid Indian vehicle registration format (e.g. TN01AB1234)."}), 400
    if not vname:
        return jsonify({"success": False, "error": "Vehicle name is required."}), 400
    if Vehicle.query.filter_by(registration_number=reg).first():
        return jsonify({"success": False, "error": f"Vehicle {reg} is already registered."}), 409

    existing_count = Vehicle.query.filter_by(user_id=uid).count()
    if is_default or existing_count == 0:
        Vehicle.query.filter_by(user_id=uid).update({"is_default": False})
        is_default = True

    vehicle = Vehicle(
        user_id=uid,
        vehicle_type=vtype,
        registration_number=reg,
        vehicle_name=vname,
        is_default=is_default,
    )
    db.session.add(vehicle)
    db.session.commit()
    return jsonify({"success": True, "message": "Vehicle added", "data": vehicle.to_dict()}), 201


@vehicle_bp.route("/api/vehicles/<int:vehicle_id>", methods=["PUT"])
@jwt_required()
def update_vehicle(vehicle_id: int):
    uid = int(get_jwt_identity())
    vehicle = Vehicle.query.filter_by(id=vehicle_id, user_id=uid).first()
    if not vehicle:
        return jsonify({"success": False, "error": "Vehicle not found."}), 404

    data = request.get_json(silent=True) or {}
    if data.get("registration_number"):
        reg = _normalize_plate(data["registration_number"])
        if not INDIAN_PLATE_RE.match(reg):
            return jsonify({"success": False, "error": "Invalid Indian registration format."}), 400
        dup = Vehicle.query.filter(Vehicle.registration_number == reg, Vehicle.id != vehicle_id).first()
        if dup:
            return jsonify({"success": False, "error": f"Registration {reg} already exists."}), 409
        vehicle.registration_number = reg

    if data.get("vehicle_name"):
        vehicle.vehicle_name = data["vehicle_name"].strip()
    if data.get("vehicle_type"):
        vehicle.vehicle_type = data["vehicle_type"].strip()
    if data.get("is_default") is True:
        Vehicle.query.filter_by(user_id=uid).update({"is_default": False})
        vehicle.is_default = True

    db.session.commit()
    return jsonify({"success": True, "message": "Vehicle updated", "data": vehicle.to_dict()}), 200


@vehicle_bp.route("/api/vehicles/<int:vehicle_id>", methods=["DELETE"])
@jwt_required()
def delete_vehicle(vehicle_id: int):
    uid = int(get_jwt_identity())
    vehicle = Vehicle.query.filter_by(id=vehicle_id, user_id=uid).first()
    if not vehicle:
        return jsonify({"success": False, "error": "Vehicle not found."}), 404

    db.session.delete(vehicle)
    db.session.commit()
    return jsonify({"success": True, "message": "Vehicle deleted", "data": {}}), 200
