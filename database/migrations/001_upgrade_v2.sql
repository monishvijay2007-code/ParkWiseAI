-- ============================================================================
-- ParkWise AI v2.0 — Non-Destructive MySQL 8 Upgrade Migration
-- Preserves all existing tables and user records while adding columns & tables
-- needed for the 50-screen mobile app (OTP reset, favorites, reviews, metadata).
-- ============================================================================

USE parkwise_ai;

-- 1. Extend vehicles table (additive, non-destructive)
ALTER TABLE vehicles
    ADD COLUMN IF NOT EXISTS brand VARCHAR(60) DEFAULT '',
    ADD COLUMN IF NOT EXISTS model VARCHAR(60) DEFAULT '',
    ADD COLUMN IF NOT EXISTS color VARCHAR(40) DEFAULT 'Midnight Silver',
    ADD COLUMN IF NOT EXISTS nickname VARCHAR(60) DEFAULT '';

-- 2. Extend parking_locations table with coordinates, ratings, and amenity flags
ALTER TABLE parking_locations
    ADD COLUMN IF NOT EXISTS latitude DECIMAL(9,6) NOT NULL DEFAULT 13.060400,
    ADD COLUMN IF NOT EXISTS longitude DECIMAL(9,6) NOT NULL DEFAULT 80.249600,
    ADD COLUMN IF NOT EXISTS rating DECIMAL(3,2) NOT NULL DEFAULT 4.60,
    ADD COLUMN IF NOT EXISTS review_count INT NOT NULL DEFAULT 24,
    ADD COLUMN IF NOT EXISTS is_covered BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN IF NOT EXISTS is_24_hours BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS has_accessible BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN IF NOT EXISTS has_security BOOLEAN NOT NULL DEFAULT TRUE;

-- 3. Extend bookings table with cancellation metadata
ALTER TABLE bookings
    ADD COLUMN IF NOT EXISTS cancellation_reason VARCHAR(255) NULL,
    ADD COLUMN IF NOT EXISTS refund_amount DECIMAL(10,2) NOT NULL DEFAULT 0.00;

-- 4. New table: password_reset_otps (Server-side OTP recovery)
CREATE TABLE IF NOT EXISTS password_reset_otps (
    id INT AUTO_INCREMENT PRIMARY KEY,
    identifier VARCHAR(150) NOT NULL,
    otp_code VARCHAR(10) NOT NULL,
    reset_token VARCHAR(80) NULL,
    expires_at DATETIME NOT NULL,
    verified BOOLEAN NOT NULL DEFAULT FALSE,
    used BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_otp_identifier (identifier)
) ENGINE=InnoDB;

-- 5. New table: favorite_locations (Saved Parking)
CREATE TABLE IF NOT EXISTS favorite_locations (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    location_id INT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_user_fav_location (user_id, location_id),
    CONSTRAINT fk_fav_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_fav_location FOREIGN KEY (location_id) REFERENCES parking_locations(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 6. New table: parking_reviews (5-star multi-criteria ratings & feedback)
CREATE TABLE IF NOT EXISTS parking_reviews (
    id INT AUTO_INCREMENT PRIMARY KEY,
    location_id INT NOT NULL,
    user_id INT NOT NULL,
    booking_id INT NULL,
    overall_rating TINYINT NOT NULL DEFAULT 5,
    cleanliness TINYINT NOT NULL DEFAULT 5,
    safety TINYINT NOT NULL DEFAULT 5,
    accessibility TINYINT NOT NULL DEFAULT 5,
    value_for_money TINYINT NOT NULL DEFAULT 5,
    comment TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_reviews_location (location_id),
    CONSTRAINT fk_reviews_location FOREIGN KEY (location_id) REFERENCES parking_locations(id) ON DELETE CASCADE,
    CONSTRAINT fk_reviews_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;
