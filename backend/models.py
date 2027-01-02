from datetime import datetime
from extensions import db


class TimestampMixin:
    created_at = db.Column(db.DateTime, default=datetime.utcnow)
    updated_at = db.Column(db.DateTime, default=datetime.utcnow, onupdate=datetime.utcnow)


class Role(TimestampMixin, db.Model):
    __tablename__ = "roles"
    id = db.Column(db.Integer, primary_key=True)
    name = db.Column(db.String(40), unique=True, nullable=False)
    description = db.Column(db.String(255))


class Organization(TimestampMixin, db.Model):
    __tablename__ = "organizations"
    id = db.Column(db.Integer, primary_key=True)
    name = db.Column(db.String(120), unique=True, nullable=False)
    code = db.Column(db.String(32), unique=True, nullable=False)
    city = db.Column(db.String(80), default="Chennai")
    contact_email = db.Column(db.String(120))
    is_active = db.Column(db.Boolean, default=True)


class User(TimestampMixin, db.Model):
    __tablename__ = "users"
    id = db.Column(db.Integer, primary_key=True)
    role_id = db.Column(db.Integer, db.ForeignKey("roles.id"), nullable=False, default=1)
    full_name = db.Column(db.String(120), nullable=False)
    email = db.Column(db.String(150), unique=True, nullable=False, index=True)
    password_hash = db.Column(db.String(255), nullable=False)
    phone = db.Column(db.String(24), default="")
    city = db.Column(db.String(80), default="Chennai")
    is_active = db.Column(db.Boolean, default=True)

    role = db.relationship("Role")
    preferences = db.relationship("UserPreference", uselist=False, backref="user")

    def to_dict(self):
        return {
            "id": self.id,
            "full_name": self.full_name,
            "email": self.email,
            "phone": self.phone or "",
            "city": self.city or "Chennai",
            "role": self.role.name if self.role else "DRIVER",
            "priority_preference": self.preferences.priority_preference if self.preferences else "BALANCED",
        }


class OrganizationMember(TimestampMixin, db.Model):
    __tablename__ = "organization_members"
    id = db.Column(db.Integer, primary_key=True)
    organization_id = db.Column(db.Integer, db.ForeignKey("organizations.id"), nullable=False)
    user_id = db.Column(db.Integer, db.ForeignKey("users.id"), nullable=False)
    member_role = db.Column(db.String(40), default="MEMBER")


class Vehicle(TimestampMixin, db.Model):
    __tablename__ = "vehicles"
    id = db.Column(db.Integer, primary_key=True)
    user_id = db.Column(db.Integer, db.ForeignKey("users.id"), nullable=False, index=True)
    vehicle_type = db.Column(db.String(30), default="Car")
    body_type = db.Column(db.String(40), default="")
    registration_number = db.Column(db.String(20), unique=True, nullable=False, index=True)
    vehicle_name = db.Column(db.String(100), nullable=False)
    is_default = db.Column(db.Boolean, default=False)
    brand = db.Column(db.String(60), default="")
    model = db.Column(db.String(60), default="")
    variant = db.Column(db.String(60), default="")
    color = db.Column(db.String(40), default="Metallic Silver")
    custom_color_hex = db.Column(db.String(16), nullable=True)
    nickname = db.Column(db.String(60), default="")
    fuel_type = db.Column(db.String(24), default="PETROL")
    connector_type = db.Column(db.String(40), default="ANY")
    battery_capacity_kwh = db.Column(db.Float, nullable=True)
    preferred_charging_speed = db.Column(db.String(40), default="")
    preferred_charging_network = db.Column(db.String(60), default="")

    def to_dict(self):
        return {
            "id": self.id,
            "user_id": self.user_id,
            "vehicle_type": self.vehicle_type,
            "body_type": self.body_type or "",
            "registration_number": self.registration_number,
            "vehicle_name": self.vehicle_name,
            "is_default": self.is_default,
            "brand": self.brand or "",
            "model": self.model or "",
            "variant": self.variant or "",
            "color": self.color or "Metallic Silver",
            "custom_color_hex": self.custom_color_hex,
            "nickname": self.nickname or "",
            "fuel_type": self.fuel_type or "PETROL",
            "connector_type": self.connector_type or "ANY",
            "battery_capacity_kwh": self.battery_capacity_kwh,
            "preferred_charging_speed": self.preferred_charging_speed or "",
            "preferred_charging_network": self.preferred_charging_network or "",
        }


class ParkingLocation(TimestampMixin, db.Model):
    __tablename__ = "parking_locations"
    id = db.Column(db.Integer, primary_key=True)
    organization_id = db.Column(db.Integer, db.ForeignKey("organizations.id"), nullable=False)
    name = db.Column(db.String(120), nullable=False)
    address = db.Column(db.String(255), nullable=False)
    city = db.Column(db.String(80), default="Chennai")
    operating_hours = db.Column(db.String(60), default="06:00 AM - 11:30 PM")
    hourly_rate = db.Column(db.Float, default=40.0)
    two_wheeler_rate = db.Column(db.Float, default=15.0)
    total_capacity = db.Column(db.Integer, default=20)
    distance_km = db.Column(db.Float, default=1.2)
    nearest_entrance = db.Column(db.String(120), default="Gate A - Main Entrance")
    supports_two_wheeler = db.Column(db.Boolean, default=True)
    supports_ev = db.Column(db.Boolean, default=True)
    latitude = db.Column(db.Float, default=13.0604)
    longitude = db.Column(db.Float, default=80.2496)
    entrance_latitude = db.Column(db.Float, nullable=True)
    entrance_longitude = db.Column(db.Float, nullable=True)
    opening_time = db.Column(db.String(16), default="06:00")
    closing_time = db.Column(db.String(16), default="23:30")
    vehicle_type = db.Column(db.String(80), default="Car,Two-Wheeler,EV")
    image_url = db.Column(db.String(255), nullable=True)
    status = db.Column(db.String(20), default="OPEN")
    rating = db.Column(db.Float, default=4.6)
    review_count = db.Column(db.Integer, default=24)
    is_covered = db.Column(db.Boolean, default=True)
    is_24_hours = db.Column(db.Boolean, default=False)
    has_accessible = db.Column(db.Boolean, default=True)
    has_security = db.Column(db.Boolean, default=True)

    organization = db.relationship("Organization")
    floors = db.relationship("ParkingFloor", backref="location", lazy="dynamic")
    slots = db.relationship("ParkingSlot", backref="location", lazy="dynamic")

    def to_dict(self):
        all_slots = self.slots.all()
        available = [s for s in all_slots if s.physical_status == "AVAILABLE" and s.reservation_status == "OPEN"]
        occupied = [s for s in all_slots if s.physical_status == "OCCUPIED"]
        reserved = [s for s in all_slots if s.physical_status == "AVAILABLE" and s.reservation_status == "RESERVED"]
        total_count = len(all_slots) or self.total_capacity
        best_slot = sorted(available, key=lambda x: x.walking_distance_m)[0].slot_code if available else "N/A"
        floor_names = [f.floor_name for f in self.floors.order_by(ParkingFloor.floor_order).all()]
        facilities = []
        if self.is_covered:
            facilities.append("Covered Parking")
        if self.supports_ev:
            facilities.append("EV Charging")
        if self.has_security:
            facilities.append("24/7 CCTV Security")
        if self.has_accessible:
            facilities.append("Wheelchair Accessible")
        if self.is_24_hours:
            facilities.append("Open 24 Hours")
        ent_lat = float(self.entrance_latitude) if self.entrance_latitude is not None else float(self.latitude or 13.0604)
        ent_lng = float(self.entrance_longitude) if self.entrance_longitude is not None else float(self.longitude or 80.2496)
        last_upd = (self.updated_at or datetime.utcnow()).isoformat()
        return {
            "id": self.id,
            "parking_id": self.id,
            "organization_id": self.organization_id,
            "organization_name": self.organization.name if self.organization else "",
            "name": self.name,
            "parking_name": self.name,
            "address": self.address,
            "city": self.city,
            "operating_hours": self.operating_hours,
            "opening_time": self.opening_time or "06:00",
            "closing_time": self.closing_time or "23:30",
            "hourly_rate": float(self.hourly_rate),
            "price_per_hour": float(self.hourly_rate),
            "two_wheeler_rate": float(self.two_wheeler_rate),
            "total_capacity": total_count,
            "total_slots": total_count,
            "available_spaces": len(available),
            "available_slots": len(available),
            "occupied_slots": len(occupied),
            "reserved_slots": len(reserved),
            "distance_km": float(self.distance_km),
            "nearest_entrance": self.nearest_entrance,
            "best_slot_code": best_slot,
            "vehicle_type": self.vehicle_type or "Car,Two-Wheeler,EV",
            "supports_two_wheeler": self.supports_two_wheeler,
            "supports_ev": self.supports_ev,
            "ev_charging": self.supports_ev,
            "floors": floor_names or ["B2", "B1", "G", "L1", "L2"],
            "latitude": float(self.latitude or 13.0604),
            "longitude": float(self.longitude or 80.2496),
            "entrance_latitude": ent_lat,
            "entrance_longitude": ent_lng,
            "rating": round(float(self.rating or 4.6), 1),
            "review_count": int(self.review_count or 0),
            "is_covered": bool(self.is_covered),
            "covered_parking": bool(self.is_covered),
            "is_24_hours": bool(self.is_24_hours),
            "has_accessible": bool(self.has_accessible),
            "accessible_parking": bool(self.has_accessible),
            "has_security": bool(self.has_security),
            "security_available": bool(self.has_security),
            "image_url": self.image_url or "",
            "status": self.status or "OPEN",
            "last_updated": last_upd,
            "facilities": facilities or ["ANPR Gate", "CCTV"],
            "is_simulated": False,
        }


class ParkingFloor(TimestampMixin, db.Model):
    __tablename__ = "parking_floors"
    id = db.Column(db.Integer, primary_key=True)
    location_id = db.Column(db.Integer, db.ForeignKey("parking_locations.id"), nullable=False)
    floor_name = db.Column(db.String(40), nullable=False)
    floor_order = db.Column(db.Integer, default=1)


class ParkingSlot(TimestampMixin, db.Model):
    __tablename__ = "parking_slots"
    id = db.Column(db.Integer, primary_key=True)
    location_id = db.Column(db.Integer, db.ForeignKey("parking_locations.id"), nullable=False)
    floor_id = db.Column(db.Integer, db.ForeignKey("parking_floors.id"), nullable=False)
    slot_code = db.Column(db.String(16), nullable=False)
    slot_type = db.Column(db.String(20), default="CAR")
    physical_status = db.Column(db.String(20), default="AVAILABLE")
    reservation_status = db.Column(db.String(20), default="OPEN")
    hourly_rate = db.Column(db.Float, default=40.0)
    walking_distance_m = db.Column(db.Integer, default=35)
    is_priority = db.Column(db.Boolean, default=False)

    floor = db.relationship("ParkingFloor")

    def to_dict(self):
        return {
            "id": self.id,
            "location_id": self.location_id,
            "floor_name": self.floor.floor_name if self.floor else "Level 1",
            "slot_code": self.slot_code,
            "slot_type": self.slot_type,
            "physical_status": self.physical_status,
            "reservation_status": self.reservation_status,
            "hourly_rate": float(self.hourly_rate),
            "walking_distance_m": self.walking_distance_m,
            "is_priority": self.is_priority,
        }


class Booking(TimestampMixin, db.Model):
    __tablename__ = "bookings"
    id = db.Column(db.Integer, primary_key=True)
    booking_reference = db.Column(db.String(40), unique=True, nullable=False)
    user_id = db.Column(db.Integer, db.ForeignKey("users.id"), nullable=False)
    vehicle_id = db.Column(db.Integer, db.ForeignKey("vehicles.id"), nullable=False)
    location_id = db.Column(db.Integer, db.ForeignKey("parking_locations.id"), nullable=False)
    slot_id = db.Column(db.Integer, db.ForeignKey("parking_slots.id"), nullable=False)
    booking_date = db.Column(db.String(16), nullable=False)
    start_time = db.Column(db.String(10), nullable=False)
    end_time = db.Column(db.String(10), nullable=False)
    duration_hours = db.Column(db.Integer, default=2)
    total_amount = db.Column(db.Float, default=0.0)
    payment_method = db.Column(db.String(60), default="UPI (Simulated)")
    status = db.Column(db.String(20), default="UPCOMING")
    grace_period_minutes = db.Column(db.Integer, default=15)
    cancellation_reason = db.Column(db.String(255), nullable=True)
    refund_amount = db.Column(db.Float, default=0.0)
    cancellation_fee = db.Column(db.Float, default=0.0)
    cancelled_at = db.Column(db.DateTime, nullable=True)

    vehicle = db.relationship("Vehicle")
    location = db.relationship("ParkingLocation")
    slot = db.relationship("ParkingSlot")

    def to_dict(self):
        return {
            "id": self.id,
            "booking_reference": self.booking_reference,
            "user_id": self.user_id,
            "vehicle_id": self.vehicle_id,
            "vehicle_registration": self.vehicle.registration_number if self.vehicle else "",
            "vehicle_name": self.vehicle.vehicle_name if self.vehicle else "",
            "location_id": self.location_id,
            "location_name": self.location.name if self.location else "",
            "slot_id": self.slot_id,
            "slot_code": self.slot.slot_code if self.slot else "",
            "floor_name": self.slot.floor.floor_name if self.slot and self.slot.floor else "Level 1",
            "booking_date": self.booking_date,
            "start_time": self.start_time,
            "end_time": self.end_time,
            "duration_hours": self.duration_hours,
            "total_amount": float(self.total_amount),
            "payment_method": self.payment_method,
            "status": self.status,
            "grace_period_minutes": self.grace_period_minutes,
            "session_entry_time": f"{self.booking_date}T{self.start_time}:00",
            "session_end_time": f"{self.booking_date}T{self.end_time}:00",
            "gate_number": self.location.nearest_entrance if self.location else "Gate A",
            "cancellation_reason": self.cancellation_reason,
            "refund_amount": float(self.refund_amount or 0.0),
            "cancellation_fee": float(self.cancellation_fee or 0.0),
            "cancelled_at": self.cancelled_at.isoformat() if self.cancelled_at else None,
            "cancellation_policy_summary": (
                "• UPCOMING reservations cancelled before arrival receive a 100% refund (₹0 fee).\n"
                "• ACTIVE parking sessions cancelled early incur a 50% fee with a 50% pro-rata refund.\n"
                "• COMPLETED or EXPIRED bookings cannot be cancelled.\n"
                "• Cancelling immediately releases your bay and invalidates the linked QR permit."
            ),
        }


class Permit(TimestampMixin, db.Model):
    __tablename__ = "permits"
    id = db.Column(db.Integer, primary_key=True)
    permit_code = db.Column(db.String(40), unique=True, nullable=False, index=True)
    user_id = db.Column(db.Integer, db.ForeignKey("users.id"), nullable=False)
    organization_id = db.Column(db.Integer, db.ForeignKey("organizations.id"), nullable=False)
    booking_id = db.Column(db.Integer, db.ForeignKey("bookings.id"), nullable=True)
    vehicle_id = db.Column(db.Integer, db.ForeignKey("vehicles.id"), nullable=False)
    location_id = db.Column(db.Integer, db.ForeignKey("parking_locations.id"), nullable=False)
    slot_code = db.Column(db.String(16), default="A01")
    floor_name = db.Column(db.String(40), default="Level 1")
    gate_number = db.Column(db.String(40), default="Gate A")
    permit_type = db.Column(db.String(30), default="Single Visit")
    valid_from = db.Column(db.DateTime, default=datetime.utcnow)
    valid_until = db.Column(db.DateTime, nullable=False)
    status = db.Column(db.String(20), default="ACTIVE")

    vehicle = db.relationship("Vehicle")
    location = db.relationship("ParkingLocation")
    booking = db.relationship("Booking")
    qr_permit = db.relationship("QRPermit", uselist=False, backref="permit")

    def to_dict(self):
        return {
            "id": self.id,
            "permit_code": self.permit_code,
            "user_id": self.user_id,
            "booking_id": self.booking_id,
            "booking_reference": self.booking.booking_reference if self.booking else None,
            "vehicle_id": self.vehicle_id,
            "vehicle_registration": self.vehicle.registration_number if self.vehicle else "",
            "vehicle_name": self.vehicle.vehicle_name if self.vehicle else "",
            "location_id": self.location_id,
            "location_name": self.location.name if self.location else "",
            "slot_code": self.slot_code,
            "floor_name": self.floor_name,
            "gate_number": self.gate_number,
            "permit_type": self.permit_type,
            "valid_from": self.valid_from.isoformat(),
            "valid_until": self.valid_until.isoformat(),
            "status": self.status,
            "qr_payload": self.qr_permit.qr_payload if self.qr_permit else "",
            "signature": self.qr_permit.signature if self.qr_permit else "",
            "synced_at": datetime.utcnow().isoformat(),
        }


class QRPermit(TimestampMixin, db.Model):
    __tablename__ = "qr_permits"
    id = db.Column(db.Integer, primary_key=True)
    permit_id = db.Column(db.Integer, db.ForeignKey("permits.id"), unique=True, nullable=False)
    qr_payload = db.Column(db.Text, nullable=False)
    signature = db.Column(db.String(128), nullable=False)
    issued_at = db.Column(db.DateTime, default=datetime.utcnow)


class ParkingSession(TimestampMixin, db.Model):
    __tablename__ = "parking_sessions"
    id = db.Column(db.Integer, primary_key=True)
    booking_id = db.Column(db.Integer, db.ForeignKey("bookings.id"), nullable=True)
    permit_id = db.Column(db.Integer, db.ForeignKey("permits.id"), nullable=True)
    user_id = db.Column(db.Integer, db.ForeignKey("users.id"), nullable=False)
    vehicle_id = db.Column(db.Integer, db.ForeignKey("vehicles.id"), nullable=False)
    location_id = db.Column(db.Integer, db.ForeignKey("parking_locations.id"), nullable=False)
    slot_id = db.Column(db.Integer, db.ForeignKey("parking_slots.id"), nullable=False)
    entry_time = db.Column(db.DateTime, default=datetime.utcnow)
    expected_exit_time = db.Column(db.DateTime, nullable=False)
    actual_exit_time = db.Column(db.DateTime, nullable=True)
    status = db.Column(db.String(20), default="ACTIVE")


class SecurityOfficer(TimestampMixin, db.Model):
    __tablename__ = "security_officers"
    id = db.Column(db.Integer, primary_key=True)
    organization_id = db.Column(db.Integer, db.ForeignKey("organizations.id"), nullable=False)
    location_id = db.Column(db.Integer, db.ForeignKey("parking_locations.id"), nullable=False)
    officer_code = db.Column(db.String(40), unique=True, nullable=False)
    full_name = db.Column(db.String(120), nullable=False)
    password_hash = db.Column(db.String(255), nullable=False)
    assigned_gate = db.Column(db.String(80), default="Gate A - North Entrance")
    shift_status = db.Column(db.String(20), default="ON_DUTY")

    organization = db.relationship("Organization")
    location = db.relationship("ParkingLocation")

    def to_dict(self):
        return {
            "id": self.id,
            "officer_code": self.officer_code,
            "full_name": self.full_name,
            "organization_id": self.organization_id,
            "organization_name": self.organization.name if self.organization else "",
            "assigned_gate": self.assigned_gate,
            "shift_status": self.shift_status,
            "location_id": self.location_id,
            "location_name": self.location.name if self.location else "",
        }


class EntryExitLog(TimestampMixin, db.Model):
    __tablename__ = "entry_exit_logs"
    id = db.Column(db.Integer, primary_key=True)
    permit_id = db.Column(db.Integer, db.ForeignKey("permits.id"), nullable=True)
    officer_id = db.Column(db.Integer, db.ForeignKey("security_officers.id"), nullable=True)
    location_id = db.Column(db.Integer, db.ForeignKey("parking_locations.id"), nullable=False)
    vehicle_registration = db.Column(db.String(20), nullable=False)
    action_type = db.Column(db.String(20), nullable=False)
    gate_number = db.Column(db.String(60), default="Gate A")
    ocr_confidence = db.Column(db.Float, default=0.95)
    notes = db.Column(db.String(255))
    logged_at = db.Column(db.DateTime, default=datetime.utcnow)


class WaitingQueue(TimestampMixin, db.Model):
    __tablename__ = "waiting_queue"
    id = db.Column(db.Integer, primary_key=True)
    user_id = db.Column(db.Integer, db.ForeignKey("users.id"), nullable=False)
    vehicle_id = db.Column(db.Integer, db.ForeignKey("vehicles.id"), nullable=False)
    location_id = db.Column(db.Integer, db.ForeignKey("parking_locations.id"), nullable=False)
    queue_position = db.Column(db.Integer, default=1)
    status = db.Column(db.String(20), default="WAITING")
    joined_at = db.Column(db.DateTime, default=datetime.utcnow)

    vehicle = db.relationship("Vehicle")
    location = db.relationship("ParkingLocation")


class ParkingOffer(TimestampMixin, db.Model):
    __tablename__ = "parking_offers"
    id = db.Column(db.Integer, primary_key=True)
    queue_id = db.Column(db.Integer, db.ForeignKey("waiting_queue.id"), nullable=False)
    slot_id = db.Column(db.Integer, db.ForeignKey("parking_slots.id"), nullable=False)
    expires_at = db.Column(db.DateTime, nullable=False)
    status = db.Column(db.String(20), default="PENDING")

    slot = db.relationship("ParkingSlot")


class Notification(TimestampMixin, db.Model):
    __tablename__ = "notifications"
    id = db.Column(db.Integer, primary_key=True)
    user_id = db.Column(db.Integer, db.ForeignKey("users.id"), nullable=False)
    title = db.Column(db.String(150), nullable=False)
    message = db.Column(db.Text, nullable=False)
    category = db.Column(db.String(20), default="BOOKING")
    is_read = db.Column(db.Boolean, default=False)
    dedup_key = db.Column(db.String(120), unique=True, nullable=True)

    def to_dict(self):
        return {
            "id": self.id,
            "title": self.title,
            "message": self.message,
            "category": self.category,
            "is_read": self.is_read,
            "created_at": self.created_at.isoformat() if self.created_at else "",
        }


class FraudAlert(TimestampMixin, db.Model):
    __tablename__ = "fraud_alerts"
    id = db.Column(db.Integer, primary_key=True)
    alert_code = db.Column(db.String(40), unique=True, nullable=False)
    organization_id = db.Column(db.Integer, db.ForeignKey("organizations.id"), nullable=False)
    permit_id = db.Column(db.Integer, db.ForeignKey("permits.id"), nullable=True)
    registered_plate = db.Column(db.String(20), default="")
    detected_plate = db.Column(db.String(20), nullable=False)
    risk_category = db.Column(db.String(20), default="MEDIUM")
    reason = db.Column(db.String(255), nullable=False)
    ocr_confidence = db.Column(db.Float, default=0.0)
    review_status = db.Column(db.String(20), default="PENDING")
    reviewed_by = db.Column(db.Integer, db.ForeignKey("security_officers.id"), nullable=True)
    officer_notes = db.Column(db.String(255))

    permit = db.relationship("Permit")

    def to_dict(self):
        return {
            "id": self.id,
            "alert_code": self.alert_code,
            "permit_id": self.permit_id,
            "permit_code": self.permit.permit_code if self.permit else "",
            "registered_plate": self.registered_plate or "",
            "detected_plate": self.detected_plate,
            "risk_category": self.risk_category,
            "reason": self.reason,
            "ocr_confidence": float(self.ocr_confidence),
            "created_at": self.created_at.isoformat() if self.created_at else "",
            "review_status": self.review_status,
        }


class ParkingViolation(TimestampMixin, db.Model):
    __tablename__ = "parking_violations"
    id = db.Column(db.Integer, primary_key=True)
    location_id = db.Column(db.Integer, db.ForeignKey("parking_locations.id"), nullable=False)
    vehicle_registration = db.Column(db.String(20), nullable=False)
    violation_type = db.Column(db.String(80), nullable=False)
    description = db.Column(db.Text)
    fine_amount = db.Column(db.Float, default=0.0)
    status = db.Column(db.String(20), default="OPEN")


class ParkingHistory(TimestampMixin, db.Model):
    __tablename__ = "parking_history"
    id = db.Column(db.Integer, primary_key=True)
    user_id = db.Column(db.Integer, db.ForeignKey("users.id"), nullable=False)
    booking_id = db.Column(db.Integer, db.ForeignKey("bookings.id"), nullable=True)
    location_id = db.Column(db.Integer, db.ForeignKey("parking_locations.id"), nullable=False)
    slot_code = db.Column(db.String(16), nullable=False)
    duration_minutes = db.Column(db.Integer, default=60)
    amount_paid = db.Column(db.Float, default=0.0)
    completed_at = db.Column(db.DateTime, default=datetime.utcnow)


class OccupancyHistory(db.Model):
    __tablename__ = "occupancy_history"
    id = db.Column(db.Integer, primary_key=True)
    location_id = db.Column(db.Integer, db.ForeignKey("parking_locations.id"), nullable=False)
    recorded_date = db.Column(db.String(16), nullable=False)
    hour_of_day = db.Column(db.Integer, nullable=False)
    day_of_week = db.Column(db.Integer, nullable=False)
    month_num = db.Column(db.Integer, nullable=False)
    is_weekend = db.Column(db.Boolean, default=False)
    is_holiday = db.Column(db.Boolean, default=False)
    is_special_event = db.Column(db.Boolean, default=False)
    parking_capacity = db.Column(db.Integer, nullable=False)
    occupied_spaces = db.Column(db.Integer, nullable=False)
    available_spaces = db.Column(db.Integer, nullable=False)


class ParkingPrediction(db.Model):
    __tablename__ = "parking_predictions"
    id = db.Column(db.Integer, primary_key=True)
    location_id = db.Column(db.Integer, db.ForeignKey("parking_locations.id"), nullable=False)
    target_date = db.Column(db.String(16), nullable=False)
    target_hour = db.Column(db.Integer, nullable=False)
    predicted_occupancy_pct = db.Column(db.Float, nullable=False)
    expected_available_spaces = db.Column(db.Integer, nullable=False)
    model_version = db.Column(db.String(40), default="rf_v1")
    created_at = db.Column(db.DateTime, default=datetime.utcnow)


class IssueReport(TimestampMixin, db.Model):
    __tablename__ = "issue_reports"
    id = db.Column(db.Integer, primary_key=True)
    ticket_code = db.Column(db.String(40), unique=True, nullable=False)
    user_id = db.Column(db.Integer, db.ForeignKey("users.id"), nullable=False)
    location_id = db.Column(db.Integer, db.ForeignKey("parking_locations.id"), nullable=False)
    issue_type = db.Column(db.String(100), nullable=False)
    slot_code = db.Column(db.String(16))
    description = db.Column(db.Text, nullable=False)
    image_path = db.Column(db.String(255))
    status = db.Column(db.String(20), default="OPEN")


class Payment(TimestampMixin, db.Model):
    __tablename__ = "payments"
    id = db.Column(db.Integer, primary_key=True)
    booking_id = db.Column(db.Integer, db.ForeignKey("bookings.id"), nullable=False)
    user_id = db.Column(db.Integer, db.ForeignKey("users.id"), nullable=False)
    transaction_ref = db.Column(db.String(60), unique=True, nullable=False)
    amount = db.Column(db.Float, nullable=False)
    payment_method = db.Column(db.String(60), nullable=False)
    status = db.Column(db.String(20), default="SUCCESS")
    is_simulated = db.Column(db.Boolean, default=True)


class AuditLog(db.Model):
    __tablename__ = "audit_logs"
    id = db.Column(db.Integer, primary_key=True)
    actor_type = db.Column(db.String(20), nullable=False)
    actor_id = db.Column(db.Integer, nullable=True)
    action = db.Column(db.String(100), nullable=False)
    entity_type = db.Column(db.String(60))
    entity_id = db.Column(db.Integer, nullable=True)
    details = db.Column(db.Text)
    ip_address = db.Column(db.String(45))
    created_at = db.Column(db.DateTime, default=datetime.utcnow)


class ParkingRule(TimestampMixin, db.Model):
    __tablename__ = "parking_rules"
    id = db.Column(db.Integer, primary_key=True)
    organization_id = db.Column(db.Integer, db.ForeignKey("organizations.id"), unique=True, nullable=False)
    grace_period_minutes = db.Column(db.Integer, default=15)
    queue_offer_expiry_minutes = db.Column(db.Integer, default=5)
    auto_approve_single_visit = db.Column(db.Boolean, default=True)
    auto_approve_daily = db.Column(db.Boolean, default=True)
    auto_approve_monthly = db.Column(db.Boolean, default=False)
    max_active_bookings_per_user = db.Column(db.Integer, default=3)


class ChatbotHistory(db.Model):
    __tablename__ = "chatbot_history"
    id = db.Column(db.Integer, primary_key=True)
    user_id = db.Column(db.Integer, db.ForeignKey("users.id"), nullable=False)
    user_message = db.Column(db.Text, nullable=False)
    bot_reply = db.Column(db.Text, nullable=False)
    detected_intent = db.Column(db.String(60))
    confidence = db.Column(db.Float, default=0.0)
    created_at = db.Column(db.DateTime, default=datetime.utcnow)


class UserPreference(TimestampMixin, db.Model):
    __tablename__ = "user_preferences"
    id = db.Column(db.Integer, primary_key=True)
    user_id = db.Column(db.Integer, db.ForeignKey("users.id"), unique=True, nullable=False)
    priority_preference = db.Column(db.String(20), default="BALANCED")
    weight_distance = db.Column(db.Float, default=0.40)
    weight_price = db.Column(db.Float, default=0.25)
    weight_availability = db.Column(db.Float, default=0.20)
    weight_preference = db.Column(db.Float, default=0.15)
    notifications_enabled = db.Column(db.Boolean, default=True)


class PasswordResetOtp(db.Model):
    __tablename__ = "password_reset_otps"
    id = db.Column(db.Integer, primary_key=True)
    identifier = db.Column(db.String(150), nullable=False, index=True)
    otp_code = db.Column(db.String(10), nullable=False)
    reset_token = db.Column(db.String(80), nullable=True)
    expires_at = db.Column(db.DateTime, nullable=False)
    verified = db.Column(db.Boolean, default=False)
    used = db.Column(db.Boolean, default=False)
    created_at = db.Column(db.DateTime, default=datetime.utcnow)


class FavoriteLocation(db.Model):
    __tablename__ = "favorite_locations"
    id = db.Column(db.Integer, primary_key=True)
    user_id = db.Column(db.Integer, db.ForeignKey("users.id"), nullable=False, index=True)
    location_id = db.Column(db.Integer, db.ForeignKey("parking_locations.id"), nullable=False)
    created_at = db.Column(db.DateTime, default=datetime.utcnow)
    __table_args__ = (db.UniqueConstraint("user_id", "location_id", name="uq_user_fav_location"),)


class ParkingReview(TimestampMixin, db.Model):
    __tablename__ = "parking_reviews"
    id = db.Column(db.Integer, primary_key=True)
    location_id = db.Column(db.Integer, db.ForeignKey("parking_locations.id"), nullable=False, index=True)
    user_id = db.Column(db.Integer, db.ForeignKey("users.id"), nullable=False)
    booking_id = db.Column(db.Integer, db.ForeignKey("bookings.id"), nullable=True)
    overall_rating = db.Column(db.Integer, nullable=False, default=5)
    cleanliness = db.Column(db.Integer, nullable=False, default=5)
    safety = db.Column(db.Integer, nullable=False, default=5)
    accessibility = db.Column(db.Integer, nullable=False, default=5)
    value_for_money = db.Column(db.Integer, nullable=False, default=5)
    comment = db.Column(db.Text, default="")

    user = db.relationship("User")
    location = db.relationship("ParkingLocation")

    def to_dict(self):
        return {
            "id": self.id,
            "location_id": self.location_id,
            "location_name": self.location.name if self.location else "",
            "user_name": self.user.full_name if self.user else "ParkWise Driver",
            "overall_rating": self.overall_rating,
            "cleanliness": self.cleanliness,
            "safety": self.safety,
            "accessibility": self.accessibility,
            "value_for_money": self.value_for_money,
            "comment": self.comment or "",
            "created_at": self.created_at.strftime("%Y-%m-%d %H:%M") if self.created_at else "",
        }
