-- ============================================================================
-- ParkWise AI - MySQL 8 Database Schema (All 28 Core Tables)
-- ============================================================================

CREATE DATABASE IF NOT EXISTS parkwise_ai
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE parkwise_ai;

-- 1. roles
CREATE TABLE IF NOT EXISTS roles (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(40) NOT NULL UNIQUE,
    description VARCHAR(255),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- 2. organizations
CREATE TABLE IF NOT EXISTS organizations (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(120) NOT NULL UNIQUE,
    code VARCHAR(32) NOT NULL UNIQUE,
    city VARCHAR(80) NOT NULL DEFAULT 'Chennai',
    contact_email VARCHAR(120),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- 3. users
CREATE TABLE IF NOT EXISTS users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    role_id INT NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    phone VARCHAR(24),
    city VARCHAR(80) NOT NULL DEFAULT 'Chennai',
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_users_email (email),
    CONSTRAINT fk_users_role FOREIGN KEY (role_id) REFERENCES roles(id)
) ENGINE=InnoDB;

-- 4. organization_members
CREATE TABLE IF NOT EXISTS organization_members (
    id INT AUTO_INCREMENT PRIMARY KEY,
    organization_id INT NOT NULL,
    user_id INT NOT NULL,
    member_role VARCHAR(40) NOT NULL DEFAULT 'MEMBER',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uq_org_user (organization_id, user_id),
    CONSTRAINT fk_org_members_org FOREIGN KEY (organization_id) REFERENCES organizations(id) ON DELETE CASCADE,
    CONSTRAINT fk_org_members_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 5. vehicles
CREATE TABLE IF NOT EXISTS vehicles (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    vehicle_type VARCHAR(30) NOT NULL DEFAULT 'Car',
    registration_number VARCHAR(20) NOT NULL UNIQUE,
    vehicle_name VARCHAR(100) NOT NULL,
    is_default BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_vehicles_user (user_id),
    INDEX idx_vehicles_reg (registration_number),
    CONSTRAINT fk_vehicles_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 6. parking_locations
CREATE TABLE IF NOT EXISTS parking_locations (
    id INT AUTO_INCREMENT PRIMARY KEY,
    organization_id INT NOT NULL,
    name VARCHAR(120) NOT NULL,
    address VARCHAR(255) NOT NULL,
    city VARCHAR(80) NOT NULL DEFAULT 'Chennai',
    operating_hours VARCHAR(60) NOT NULL DEFAULT '06:00 AM - 11:30 PM',
    hourly_rate DECIMAL(8,2) NOT NULL DEFAULT 40.00,
    two_wheeler_rate DECIMAL(8,2) NOT NULL DEFAULT 15.00,
    total_capacity INT NOT NULL DEFAULT 20,
    distance_km DECIMAL(5,2) NOT NULL DEFAULT 1.50,
    nearest_entrance VARCHAR(120) NOT NULL DEFAULT 'Gate A - Main Entrance',
    supports_two_wheeler BOOLEAN NOT NULL DEFAULT TRUE,
    supports_ev BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_locations_org (organization_id),
    INDEX idx_locations_city (city),
    CONSTRAINT fk_locations_org FOREIGN KEY (organization_id) REFERENCES organizations(id)
) ENGINE=InnoDB;

-- 7. parking_floors
CREATE TABLE IF NOT EXISTS parking_floors (
    id INT AUTO_INCREMENT PRIMARY KEY,
    location_id INT NOT NULL,
    floor_name VARCHAR(40) NOT NULL,
    floor_order INT NOT NULL DEFAULT 1,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uq_location_floor (location_id, floor_name),
    CONSTRAINT fk_floors_location FOREIGN KEY (location_id) REFERENCES parking_locations(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 8. parking_slots (Separates physical_status from reservation_status)
CREATE TABLE IF NOT EXISTS parking_slots (
    id INT AUTO_INCREMENT PRIMARY KEY,
    location_id INT NOT NULL,
    floor_id INT NOT NULL,
    slot_code VARCHAR(16) NOT NULL,
    slot_type ENUM('CAR','TWO_WHEELER','EV','PRIORITY') NOT NULL DEFAULT 'CAR',
    physical_status ENUM('AVAILABLE','OCCUPIED') NOT NULL DEFAULT 'AVAILABLE',
    reservation_status ENUM('OPEN','RESERVED') NOT NULL DEFAULT 'OPEN',
    hourly_rate DECIMAL(8,2) NOT NULL DEFAULT 40.00,
    walking_distance_m INT NOT NULL DEFAULT 35,
    is_priority BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uq_location_slot (location_id, slot_code),
    INDEX idx_slots_status (location_id, physical_status, reservation_status),
    CONSTRAINT fk_slots_location FOREIGN KEY (location_id) REFERENCES parking_locations(id) ON DELETE CASCADE,
    CONSTRAINT fk_slots_floor FOREIGN KEY (floor_id) REFERENCES parking_floors(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 9. bookings
CREATE TABLE IF NOT EXISTS bookings (
    id INT AUTO_INCREMENT PRIMARY KEY,
    booking_reference VARCHAR(40) NOT NULL UNIQUE,
    user_id INT NOT NULL,
    vehicle_id INT NOT NULL,
    location_id INT NOT NULL,
    slot_id INT NOT NULL,
    booking_date DATE NOT NULL,
    start_time VARCHAR(10) NOT NULL,
    end_time VARCHAR(10) NOT NULL,
    duration_hours INT NOT NULL DEFAULT 2,
    total_amount DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    payment_method VARCHAR(60) NOT NULL DEFAULT 'UPI (Simulated)',
    status ENUM('UPCOMING','ACTIVE','COMPLETED','CANCELLED','EXPIRED') NOT NULL DEFAULT 'UPCOMING',
    grace_period_minutes INT NOT NULL DEFAULT 15,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_bookings_user (user_id, status),
    INDEX idx_bookings_slot_date (slot_id, booking_date, status),
    CONSTRAINT fk_bookings_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_bookings_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles(id),
    CONSTRAINT fk_bookings_location FOREIGN KEY (location_id) REFERENCES parking_locations(id),
    CONSTRAINT fk_bookings_slot FOREIGN KEY (slot_id) REFERENCES parking_slots(id)
) ENGINE=InnoDB;

-- 10. permits
CREATE TABLE IF NOT EXISTS permits (
    id INT AUTO_INCREMENT PRIMARY KEY,
    permit_code VARCHAR(40) NOT NULL UNIQUE,
    user_id INT NOT NULL,
    organization_id INT NOT NULL,
    booking_id INT NULL,
    vehicle_id INT NOT NULL,
    location_id INT NOT NULL,
    slot_code VARCHAR(16) NOT NULL DEFAULT 'A01',
    floor_name VARCHAR(40) NOT NULL DEFAULT 'Level 1',
    gate_number VARCHAR(40) NOT NULL DEFAULT 'Gate A',
    permit_type ENUM('Single Visit','Daily','Monthly') NOT NULL DEFAULT 'Single Visit',
    valid_from DATETIME NOT NULL,
    valid_until DATETIME NOT NULL,
    status ENUM('ACTIVE','PENDING','EXPIRED','CANCELLED') NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_permits_user (user_id, status),
    INDEX idx_permits_code (permit_code),
    CONSTRAINT fk_permits_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_permits_org FOREIGN KEY (organization_id) REFERENCES organizations(id),
    CONSTRAINT fk_permits_booking FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE SET NULL,
    CONSTRAINT fk_permits_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles(id),
    CONSTRAINT fk_permits_location FOREIGN KEY (location_id) REFERENCES parking_locations(id)
) ENGINE=InnoDB;

-- 11. qr_permits
CREATE TABLE IF NOT EXISTS qr_permits (
    id INT AUTO_INCREMENT PRIMARY KEY,
    permit_id INT NOT NULL UNIQUE,
    qr_payload TEXT NOT NULL,
    signature VARCHAR(128) NOT NULL,
    issued_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_qr_permits_permit FOREIGN KEY (permit_id) REFERENCES permits(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 12. parking_sessions
CREATE TABLE IF NOT EXISTS parking_sessions (
    id INT AUTO_INCREMENT PRIMARY KEY,
    booking_id INT NULL,
    permit_id INT NULL,
    user_id INT NOT NULL,
    vehicle_id INT NOT NULL,
    location_id INT NOT NULL,
    slot_id INT NOT NULL,
    entry_time DATETIME NOT NULL,
    expected_exit_time DATETIME NOT NULL,
    actual_exit_time DATETIME NULL,
    status ENUM('ACTIVE','COMPLETED','OVERSTAY') NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_sessions_booking FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE SET NULL,
    CONSTRAINT fk_sessions_permit FOREIGN KEY (permit_id) REFERENCES permits(id) ON DELETE SET NULL,
    CONSTRAINT fk_sessions_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_sessions_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles(id),
    CONSTRAINT fk_sessions_location FOREIGN KEY (location_id) REFERENCES parking_locations(id),
    CONSTRAINT fk_sessions_slot FOREIGN KEY (slot_id) REFERENCES parking_slots(id)
) ENGINE=InnoDB;

-- 13. security_officers
CREATE TABLE IF NOT EXISTS security_officers (
    id INT AUTO_INCREMENT PRIMARY KEY,
    organization_id INT NOT NULL,
    location_id INT NOT NULL,
    officer_code VARCHAR(40) NOT NULL UNIQUE,
    full_name VARCHAR(120) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    assigned_gate VARCHAR(80) NOT NULL DEFAULT 'Gate A - North Entrance',
    shift_status ENUM('ON_DUTY','OFF_DUTY','BREAK') NOT NULL DEFAULT 'ON_DUTY',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_officers_org FOREIGN KEY (organization_id) REFERENCES organizations(id),
    CONSTRAINT fk_officers_location FOREIGN KEY (location_id) REFERENCES parking_locations(id)
) ENGINE=InnoDB;

-- 14. entry_exit_logs
CREATE TABLE IF NOT EXISTS entry_exit_logs (
    id INT AUTO_INCREMENT PRIMARY KEY,
    permit_id INT NULL,
    officer_id INT NULL,
    location_id INT NOT NULL,
    vehicle_registration VARCHAR(20) NOT NULL,
    action_type ENUM('ENTRY','EXIT','DENIED') NOT NULL,
    gate_number VARCHAR(60) NOT NULL DEFAULT 'Gate A',
    ocr_confidence DECIMAL(5,4) DEFAULT 0.9500,
    notes VARCHAR(255),
    logged_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_entry_exit_plate (vehicle_registration, logged_at),
    CONSTRAINT fk_logs_permit FOREIGN KEY (permit_id) REFERENCES permits(id) ON DELETE SET NULL,
    CONSTRAINT fk_logs_officer FOREIGN KEY (officer_id) REFERENCES security_officers(id) ON DELETE SET NULL,
    CONSTRAINT fk_logs_location FOREIGN KEY (location_id) REFERENCES parking_locations(id)
) ENGINE=InnoDB;

-- 15. waiting_queue
CREATE TABLE IF NOT EXISTS waiting_queue (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    vehicle_id INT NOT NULL,
    location_id INT NOT NULL,
    queue_position INT NOT NULL DEFAULT 1,
    status ENUM('WAITING','OFFERED','ACCEPTED','LEFT','EXPIRED') NOT NULL DEFAULT 'WAITING',
    joined_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_queue_location_status (location_id, status),
    CONSTRAINT fk_queue_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_queue_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles(id),
    CONSTRAINT fk_queue_location FOREIGN KEY (location_id) REFERENCES parking_locations(id)
) ENGINE=InnoDB;

-- 16. parking_offers
CREATE TABLE IF NOT EXISTS parking_offers (
    id INT AUTO_INCREMENT PRIMARY KEY,
    queue_id INT NOT NULL,
    slot_id INT NOT NULL,
    expires_at DATETIME NOT NULL,
    status ENUM('PENDING','ACCEPTED','EXPIRED','DECLINED') NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_offers_queue FOREIGN KEY (queue_id) REFERENCES waiting_queue(id) ON DELETE CASCADE,
    CONSTRAINT fk_offers_slot FOREIGN KEY (slot_id) REFERENCES parking_slots(id)
) ENGINE=InnoDB;

-- 17. notifications
CREATE TABLE IF NOT EXISTS notifications (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    title VARCHAR(150) NOT NULL,
    message TEXT NOT NULL,
    category ENUM('BOOKING','PERMIT','QUEUE','SESSION','SECURITY') NOT NULL DEFAULT 'BOOKING',
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    dedup_key VARCHAR(120) NULL UNIQUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_notifications_user (user_id, is_read),
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 18. fraud_alerts
CREATE TABLE IF NOT EXISTS fraud_alerts (
    id INT AUTO_INCREMENT PRIMARY KEY,
    alert_code VARCHAR(40) NOT NULL UNIQUE,
    organization_id INT NOT NULL,
    permit_id INT NULL,
    registered_plate VARCHAR(20),
    detected_plate VARCHAR(20) NOT NULL,
    risk_category ENUM('LOW','MEDIUM','HIGH') NOT NULL DEFAULT 'MEDIUM',
    reason VARCHAR(255) NOT NULL,
    ocr_confidence DECIMAL(5,4) NOT NULL DEFAULT 0.0000,
    review_status ENUM('PENDING','APPROVED','REJECTED','RESCAN') NOT NULL DEFAULT 'PENDING',
    reviewed_by INT NULL,
    officer_notes VARCHAR(255),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_fraud_org FOREIGN KEY (organization_id) REFERENCES organizations(id),
    CONSTRAINT fk_fraud_permit FOREIGN KEY (permit_id) REFERENCES permits(id) ON DELETE SET NULL,
    CONSTRAINT fk_fraud_officer FOREIGN KEY (reviewed_by) REFERENCES security_officers(id) ON DELETE SET NULL
) ENGINE=InnoDB;

-- 19. parking_violations
CREATE TABLE IF NOT EXISTS parking_violations (
    id INT AUTO_INCREMENT PRIMARY KEY,
    location_id INT NOT NULL,
    vehicle_registration VARCHAR(20) NOT NULL,
    violation_type VARCHAR(80) NOT NULL,
    description TEXT,
    fine_amount DECIMAL(8,2) NOT NULL DEFAULT 0.00,
    status ENUM('OPEN','RESOLVED','WAIVED') NOT NULL DEFAULT 'OPEN',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_violations_location FOREIGN KEY (location_id) REFERENCES parking_locations(id)
) ENGINE=InnoDB;

-- 20. parking_history
CREATE TABLE IF NOT EXISTS parking_history (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    booking_id INT NULL,
    location_id INT NOT NULL,
    slot_code VARCHAR(16) NOT NULL,
    duration_minutes INT NOT NULL DEFAULT 60,
    amount_paid DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    completed_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_history_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_history_booking FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE SET NULL,
    CONSTRAINT fk_history_location FOREIGN KEY (location_id) REFERENCES parking_locations(id)
) ENGINE=InnoDB;

-- 21. occupancy_history
CREATE TABLE IF NOT EXISTS occupancy_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    location_id INT NOT NULL,
    recorded_date DATE NOT NULL,
    hour_of_day TINYINT NOT NULL,
    day_of_week TINYINT NOT NULL,
    month_num TINYINT NOT NULL,
    is_weekend BOOLEAN NOT NULL DEFAULT FALSE,
    is_holiday BOOLEAN NOT NULL DEFAULT FALSE,
    is_special_event BOOLEAN NOT NULL DEFAULT FALSE,
    parking_capacity INT NOT NULL,
    occupied_spaces INT NOT NULL,
    available_spaces INT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_occ_loc_date (location_id, recorded_date, hour_of_day),
    CONSTRAINT fk_occupancy_location FOREIGN KEY (location_id) REFERENCES parking_locations(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 22. parking_predictions
CREATE TABLE IF NOT EXISTS parking_predictions (
    id INT AUTO_INCREMENT PRIMARY KEY,
    location_id INT NOT NULL,
    target_date DATE NOT NULL,
    target_hour TINYINT NOT NULL,
    predicted_occupancy_pct DECIMAL(5,2) NOT NULL,
    expected_available_spaces INT NOT NULL,
    model_version VARCHAR(40) NOT NULL DEFAULT 'rf_v1',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_predictions_location FOREIGN KEY (location_id) REFERENCES parking_locations(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 23. issue_reports
CREATE TABLE IF NOT EXISTS issue_reports (
    id INT AUTO_INCREMENT PRIMARY KEY,
    ticket_code VARCHAR(40) NOT NULL UNIQUE,
    user_id INT NOT NULL,
    location_id INT NOT NULL,
    issue_type VARCHAR(100) NOT NULL,
    slot_code VARCHAR(16),
    description TEXT NOT NULL,
    image_path VARCHAR(255),
    status ENUM('OPEN','IN_PROGRESS','RESOLVED') NOT NULL DEFAULT 'OPEN',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_reports_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_reports_location FOREIGN KEY (location_id) REFERENCES parking_locations(id)
) ENGINE=InnoDB;

-- 24. payments
CREATE TABLE IF NOT EXISTS payments (
    id INT AUTO_INCREMENT PRIMARY KEY,
    booking_id INT NOT NULL,
    user_id INT NOT NULL,
    transaction_ref VARCHAR(60) NOT NULL UNIQUE,
    amount DECIMAL(10,2) NOT NULL,
    payment_method VARCHAR(60) NOT NULL,
    status ENUM('SUCCESS','FAILED','REFUNDED') NOT NULL DEFAULT 'SUCCESS',
    is_simulated BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_payments_booking FOREIGN KEY (booking_id) REFERENCES bookings(id),
    CONSTRAINT fk_payments_user FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB;

-- 25. audit_logs
CREATE TABLE IF NOT EXISTS audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    actor_type ENUM('DRIVER','OFFICER','SYSTEM') NOT NULL,
    actor_id INT NULL,
    action VARCHAR(100) NOT NULL,
    entity_type VARCHAR(60),
    entity_id INT NULL,
    details TEXT,
    ip_address VARCHAR(45),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- 26. parking_rules
CREATE TABLE IF NOT EXISTS parking_rules (
    id INT AUTO_INCREMENT PRIMARY KEY,
    organization_id INT NOT NULL,
    grace_period_minutes INT NOT NULL DEFAULT 15,
    queue_offer_expiry_minutes INT NOT NULL DEFAULT 5,
    auto_approve_single_visit BOOLEAN NOT NULL DEFAULT TRUE,
    auto_approve_daily BOOLEAN NOT NULL DEFAULT TRUE,
    auto_approve_monthly BOOLEAN NOT NULL DEFAULT FALSE,
    max_active_bookings_per_user INT NOT NULL DEFAULT 3,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uq_rules_org (organization_id),
    CONSTRAINT fk_rules_org FOREIGN KEY (organization_id) REFERENCES organizations(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 27. chatbot_history
CREATE TABLE IF NOT EXISTS chatbot_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    user_message TEXT NOT NULL,
    bot_reply TEXT NOT NULL,
    detected_intent VARCHAR(60),
    confidence DECIMAL(5,4) DEFAULT 0.0000,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_chatbot_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 28. user_preferences
CREATE TABLE IF NOT EXISTS user_preferences (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL UNIQUE,
    priority_preference ENUM('BALANCED','LOWER_PRICE','SHORTER_WALK') NOT NULL DEFAULT 'BALANCED',
    weight_distance DECIMAL(4,2) NOT NULL DEFAULT 0.40,
    weight_price DECIMAL(4,2) NOT NULL DEFAULT 0.25,
    weight_availability DECIMAL(4,2) NOT NULL DEFAULT 0.20,
    weight_preference DECIMAL(4,2) NOT NULL DEFAULT 0.15,
    notifications_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_prefs_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;
