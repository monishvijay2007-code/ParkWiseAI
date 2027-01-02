-- Non-destructive Digital Garage schema upgrade for ParkWise AI vehicles table.
-- Preserves all existing registered vehicles and normalized Indian registration numbers.

ALTER TABLE vehicles
    ADD COLUMN IF NOT EXISTS body_type VARCHAR(40) DEFAULT '',
    ADD COLUMN IF NOT EXISTS variant VARCHAR(60) DEFAULT '',
    ADD COLUMN IF NOT EXISTS custom_color_hex VARCHAR(16) NULL,
    ADD COLUMN IF NOT EXISTS fuel_type VARCHAR(24) DEFAULT 'PETROL',
    ADD COLUMN IF NOT EXISTS connector_type VARCHAR(40) DEFAULT 'ANY',
    ADD COLUMN IF NOT EXISTS battery_capacity_kwh DOUBLE NULL,
    ADD COLUMN IF NOT EXISTS preferred_charging_speed VARCHAR(40) DEFAULT '',
    ADD COLUMN IF NOT EXISTS preferred_charging_network VARCHAR(60) DEFAULT '';
