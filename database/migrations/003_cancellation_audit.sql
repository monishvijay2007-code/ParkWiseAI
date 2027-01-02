-- ============================================================================
-- ParkWise AI v3.1 — Non-Destructive Booking Cancellation Audit Migration
-- Adds cancellation_fee and cancelled_at columns to bookings without altering
-- or deleting any existing reservation history.
-- ============================================================================

USE parkwise_ai;

ALTER TABLE bookings
    ADD COLUMN IF NOT EXISTS cancellation_fee DOUBLE NOT NULL DEFAULT 0.0,
    ADD COLUMN IF NOT EXISTS cancelled_at DATETIME NULL;
