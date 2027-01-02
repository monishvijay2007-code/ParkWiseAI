import random
import re
import time
import uuid
from collections import defaultdict
from datetime import datetime, timedelta
from flask import Blueprint, jsonify, request
from flask_jwt_extended import (
    create_access_token,
    create_refresh_token,
    get_jwt_identity,
    jwt_required,
)
from werkzeug.security import check_password_hash, generate_password_hash
from extensions import db
from models import AuditLog, PasswordResetOtp, Role, User, UserPreference

auth_bp = Blueprint("auth", __name__)

# Simple in-memory login rate limiter (max 10 attempts per 60s per IP)
_login_attempts = defaultdict(list)


def _is_rate_limited(ip: str) -> bool:
    now = time.time()
    _login_attempts[ip] = [t for t in _login_attempts[ip] if now - t < 60]
    if len(_login_attempts[ip]) >= 10:
        return True
    _login_attempts[ip].append(now)
    return False


@auth_bp.route("/api/register", methods=["POST"])
def register():
    data = request.get_json(silent=True) or {}
    full_name = (data.get("full_name") or "").strip()
    email = (data.get("email") or "").strip().lower()
    password = data.get("password") or ""
    phone = (data.get("phone") or "").strip()
    city = (data.get("city") or "Chennai").strip()

    if len(full_name) < 2:
        return jsonify({"success": False, "error": "Full name must be at least 2 characters."}), 400
    if not re.match(r"^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$", email):
        return jsonify({"success": False, "error": "Valid email address is required."}), 400
    if len(password) < 6:
        return jsonify({"success": False, "error": "Password must be at least 6 characters."}), 400
    if User.query.filter_by(email=email).first():
        return jsonify({"success": False, "error": "An account with this email already exists."}), 409

    driver_role = Role.query.filter_by(name="DRIVER").first()
    user = User(
        role_id=driver_role.id if driver_role else 1,
        full_name=full_name,
        email=email,
        password_hash=generate_password_hash(password),
        phone=phone,
        city=city,
    )
    db.session.add(user)
    db.session.flush()
    db.session.add(UserPreference(user_id=user.id, priority_preference="BALANCED"))
    db.session.add(AuditLog(actor_type="DRIVER", actor_id=user.id, action="REGISTER", entity_type="users", entity_id=user.id, ip_address=request.remote_addr))
    db.session.commit()

    claims = {"role": "DRIVER"}
    access = create_access_token(identity=str(user.id), additional_claims=claims)
    refresh = create_refresh_token(identity=str(user.id), additional_claims=claims)
    return jsonify({
        "success": True,
        "message": "Registration successful",
        "data": {"access_token": access, "refresh_token": refresh, "user": user.to_dict()},
    }), 201


@auth_bp.route("/api/login", methods=["POST"])
def login():
    if _is_rate_limited(request.remote_addr or "unknown"):
        return jsonify({"success": False, "error": "Too many login attempts. Please wait a minute."}), 429

    data = request.get_json(silent=True) or {}
    identifier = (data.get("email") or data.get("identifier") or "").strip().lower()
    password = data.get("password") or ""

    user = User.query.filter_by(email=identifier, is_active=True).first()
    if not user and identifier:
        digits = re.sub(r"\D", "", identifier)
        if len(digits) >= 10:
            user = User.query.filter(User.phone.contains(digits[-10:]), User.is_active.is_(True)).first()
    if not user or not check_password_hash(user.password_hash, password):
        return jsonify({"success": False, "error": "Invalid email/mobile or password."}), 401

    role_name = user.role.name if user.role else "DRIVER"
    claims = {"role": role_name}
    access = create_access_token(identity=str(user.id), additional_claims=claims)
    refresh = create_refresh_token(identity=str(user.id), additional_claims=claims)

    db.session.add(AuditLog(actor_type="DRIVER", actor_id=user.id, action="LOGIN", entity_type="users", entity_id=user.id, ip_address=request.remote_addr))
    db.session.commit()

    return jsonify({
        "success": True,
        "message": "Login successful",
        "data": {"access_token": access, "refresh_token": refresh, "user": user.to_dict()},
    }), 200


@auth_bp.route("/api/logout", methods=["POST"])
@jwt_required(optional=True)
def logout():
    return jsonify({"success": True, "message": "Logged out successfully", "data": {}}), 200


@auth_bp.route("/api/refresh", methods=["POST"])
@jwt_required(refresh=True)
def refresh():
    identity = get_jwt_identity()
    new_access = create_access_token(identity=identity)
    return jsonify({"success": True, "data": {"access_token": new_access}}), 200


@auth_bp.route("/api/profile", methods=["GET"])
@jwt_required()
def get_profile():
    user = db.session.get(User, int(get_jwt_identity()))
    if not user:
        return jsonify({"success": False, "error": "User not found"}), 404
    return jsonify({"success": True, "data": user.to_dict()}), 200


@auth_bp.route("/api/profile", methods=["PUT"])
@jwt_required()
def update_profile():
    user = db.session.get(User, int(get_jwt_identity()))
    if not user:
        return jsonify({"success": False, "error": "User not found"}), 404

    data = request.get_json(silent=True) or {}
    if data.get("full_name"):
        user.full_name = data["full_name"].strip()
    if data.get("phone") is not None:
        user.phone = data["phone"].strip()
    if data.get("city"):
        user.city = data["city"].strip()
    if data.get("priority_preference") in ("BALANCED", "LOWER_PRICE", "SHORTER_WALK"):
        if not user.preferences:
            user.preferences = UserPreference(user_id=user.id)
        user.preferences.priority_preference = data["priority_preference"]

    db.session.commit()
    return jsonify({"success": True, "message": "Profile updated", "data": user.to_dict()}), 200


@auth_bp.route("/api/change-password", methods=["POST"])
@jwt_required()
def change_password():
    user = db.session.get(User, int(get_jwt_identity()))
    if not user:
        return jsonify({"success": False, "error": "User not found"}), 404

    data = request.get_json(silent=True) or {}
    current_pwd = data.get("current_password") or ""
    new_pwd = data.get("new_password") or ""

    if not check_password_hash(user.password_hash, current_pwd):
        return jsonify({"success": False, "error": "Current password is incorrect."}), 400
    if len(new_pwd) < 6:
        return jsonify({"success": False, "error": "New password must be at least 6 characters."}), 400

    user.password_hash = generate_password_hash(new_pwd)
    db.session.commit()
    return jsonify({"success": True, "message": "Password changed successfully", "data": {}}), 200


@auth_bp.route("/api/forgot-password", methods=["POST"])
def forgot_password():
    data = request.get_json(silent=True) or {}
    identifier = (data.get("identifier") or data.get("email") or "").strip().lower()
    if not identifier:
        return jsonify({"success": False, "error": "Email or mobile number is required."}), 400

    user = User.query.filter_by(email=identifier, is_active=True).first()
    if not user:
        digits = re.sub(r"\D", "", identifier)
        if len(digits) >= 10:
            user = User.query.filter(User.phone.contains(digits[-10:]), User.is_active.is_(True)).first()
    if not user:
        return jsonify({"success": False, "error": "No active account found for that email or mobile."}), 404

    otp_code = f"{random.randint(100000, 999999)}"
    record = PasswordResetOtp(
        identifier=identifier,
        otp_code=otp_code,
        expires_at=datetime.utcnow() + timedelta(minutes=5),
    )
    db.session.add(record)
    db.session.commit()
    channel = "email" if "@" in identifier else "SMS"
    return jsonify({
        "success": True,
        "message": f"Verification code sent via {channel}.",
        "data": {
            "identifier": identifier,
            "delivery_channel": channel,
            "expires_in_seconds": 300,
            "demo_otp_hint": otp_code,
        },
    }), 200


@auth_bp.route("/api/verify-otp", methods=["POST"])
def verify_otp():
    data = request.get_json(silent=True) or {}
    identifier = (data.get("identifier") or "").strip().lower()
    otp = (data.get("otp") or "").strip()

    record = (
        PasswordResetOtp.query.filter_by(identifier=identifier, otp_code=otp, used=False)
        .order_by(PasswordResetOtp.id.desc())
        .first()
    )
    if not record or record.expires_at < datetime.utcnow():
        return jsonify({"success": False, "error": "Invalid or expired verification code."}), 400

    token = uuid.uuid4().hex
    record.verified = True
    record.reset_token = token
    db.session.commit()
    return jsonify({
        "success": True,
        "message": "OTP verified",
        "data": {"verified": True, "reset_token": token},
    }), 200


@auth_bp.route("/api/reset-password", methods=["POST"])
def reset_password():
    data = request.get_json(silent=True) or {}
    identifier = (data.get("identifier") or "").strip().lower()
    reset_token = (data.get("reset_token") or "").strip()
    new_pwd = data.get("new_password") or ""

    if len(new_pwd) < 8:
        return jsonify({"success": False, "error": "Password must be at least 8 characters."}), 400

    record = (
        PasswordResetOtp.query.filter_by(identifier=identifier, reset_token=reset_token, verified=True, used=False)
        .order_by(PasswordResetOtp.id.desc())
        .first()
    )
    if not record or record.expires_at < datetime.utcnow():
        return jsonify({"success": False, "error": "Reset session expired. Please request a new OTP."}), 400

    user = User.query.filter_by(email=identifier).first()
    if not user:
        digits = re.sub(r"\D", "", identifier)
        if len(digits) >= 10:
            user = User.query.filter(User.phone.contains(digits[-10:])).first()
    if not user:
        return jsonify({"success": False, "error": "User not found."}), 404

    user.password_hash = generate_password_hash(new_pwd)
    record.used = True
    db.session.add(AuditLog(actor_type="DRIVER", actor_id=user.id, action="PASSWORD_RESET", entity_type="users", entity_id=user.id))
    db.session.commit()
    return jsonify({"success": True, "message": "Password reset successfully", "data": {}}), 200


@auth_bp.route("/api/account", methods=["DELETE"])
@jwt_required()
def delete_account():
    user = db.session.get(User, int(get_jwt_identity()))
    if not user:
        return jsonify({"success": False, "error": "User not found."}), 404
    user.is_active = False
    db.session.add(AuditLog(actor_type="DRIVER", actor_id=user.id, action="ACCOUNT_DEACTIVATED", entity_type="users", entity_id=user.id))
    db.session.commit()
    return jsonify({"success": True, "message": "Account deactivated", "data": {}}), 200
