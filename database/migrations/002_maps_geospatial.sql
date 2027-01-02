-- ============================================================================
-- ParkWise AI v2.1 — Non-Destructive Geospatial & Live Map Migration
-- Adds parking entrance coordinates, opening/closing hours, vehicle types,
-- image URL, status, and last_updated timestamp without altering existing data.
-- ============================================================================

USE parkwise_ai;

ALTER TABLE parking_locations
    ADD COLUMN IF NOT EXISTS entrance_latitude DECIMAL(9,6) NULL,
    ADD COLUMN IF NOT EXISTS entrance_longitude DECIMAL(9,6) NULL,
    ADD COLUMN IF NOT EXISTS opening_time VARCHAR(16) NOT NULL DEFAULT '06:00',
    ADD COLUMN IF NOT EXISTS closing_time VARCHAR(16) NOT NULL DEFAULT '23:30',
    ADD COLUMN IF NOT EXISTS vehicle_type VARCHAR(80) NOT NULL DEFAULT 'Car,Two-Wheeler,EV',
    ADD COLUMN IF NOT EXISTS image_url VARCHAR(255) NULL,
    ADD COLUMN IF NOT EXISTS status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    ADD COLUMN IF NOT EXISTS last_updated TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP;

-- Backfill entrance coordinates safely for existing records where NULL
UPDATE parking_locations
SET
    entrance_latitude = COALESCE(entrance_latitude, latitude),
    entrance_longitude = COALESCE(entrance_longitude, longitude)
WHERE entrance_latitude IS NULL OR entrance_longitude IS NULL;

-- Spatial lookup index on latitude/longitude for nearby radius queries
CREATE INDEX idx_parking_lat_lng ON parking_locations (latitude, longitude);
