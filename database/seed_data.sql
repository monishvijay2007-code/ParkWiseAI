-- ============================================================================
-- ParkWise AI - Demonstration Seed Data Script
-- Clearly separated academic demonstration records:
--   * 5 Organizations
--   * 10 Parking Locations (City Mall, Metro Plaza, Marina Centre, Central Station, etc.)
--   * 200 Parking Spaces (20 per location across 2 floors)
--   * 50 Fictional Users + 60 Vehicles + 100 Bookings + 10,000 Occupancy Observations
-- ============================================================================

USE parkwise_ai;

-- Roles
INSERT IGNORE INTO roles (id, name, description) VALUES
(1, 'DRIVER', 'Registered vehicle driver'),
(2, 'OFFICER', 'Gate security officer'),
(3, 'ADMIN', 'Organization parking administrator');

-- 5 Organizations
INSERT IGNORE INTO organizations (id, name, code, city, contact_email) VALUES
(1, 'City Mall Management', 'ORG-CM', 'Chennai', 'ops@citymall.demo'),
(2, 'Metro Plaza Transit Corp', 'ORG-MP', 'Chennai', 'parking@metroplaza.demo'),
(3, 'Marina Commercial Trust', 'ORG-MC', 'Chennai', 'admin@marinacentre.demo'),
(4, 'Southern Rail Parking Authority', 'ORG-CS', 'Chennai', 'gate@centralstation.demo'),
(5, 'TechPark Innovation Hub', 'ORG-TP', 'Bengaluru', 'facilities@techpark.demo');

-- Configurable Organization Rules
INSERT IGNORE INTO parking_rules (organization_id, grace_period_minutes, queue_offer_expiry_minutes, auto_approve_single_visit, auto_approve_daily, auto_approve_monthly) VALUES
(1, 15, 5, TRUE, TRUE, FALSE),
(2, 15, 5, TRUE, TRUE, TRUE),
(3, 15, 5, TRUE, TRUE, FALSE),
(4, 15, 5, TRUE, TRUE, FALSE),
(5, 15, 5, TRUE, TRUE, TRUE);

-- 10 Parking Locations
INSERT IGNORE INTO parking_locations (id, organization_id, name, address, city, operating_hours, hourly_rate, two_wheeler_rate, total_capacity, distance_km, nearest_entrance, supports_two_wheeler, supports_ev) VALUES
(1, 1, 'City Mall', '45 Anna Salai, Teynampet, Chennai', 'Chennai', '06:00 AM - 11:30 PM', 40.00, 15.00, 20, 0.80, 'Gate A - North Lobby', TRUE, TRUE),
(2, 2, 'Metro Plaza', '128 Poonamallee High Rd, Chennai', 'Chennai', '05:30 AM - 11:59 PM', 30.00, 12.00, 20, 1.40, 'Gate B - Metro Concourse', TRUE, TRUE),
(3, 3, 'Marina Centre', '19 Kamarajar Salai, Marina, Chennai', 'Chennai', '06:00 AM - 10:30 PM', 50.00, 20.00, 20, 2.10, 'Beachfront Gate 1', TRUE, TRUE),
(4, 4, 'Central Station', '1 EVR Periyar Salai, Park Town, Chennai', 'Chennai', '24 Hours', 35.00, 10.00, 20, 2.90, 'Platform 1 West Gate', TRUE, FALSE),
(5, 5, 'OMR Tech Park', '200 Old Mahabalipuram Rd, Sholinganallur', 'Chennai', '24 Hours', 45.00, 15.00, 20, 4.50, 'Tower B Basement Gate', TRUE, TRUE),
(6, 1, 'Express Avenue Annex', '14 Whites Rd, Royapettah, Chennai', 'Chennai', '07:00 AM - 11:00 PM', 45.00, 15.00, 20, 1.60, 'East Arcade Gate', TRUE, TRUE),
(7, 2, 'Guindy Metro Hub', '88 GST Road, Guindy, Chennai', 'Chennai', '05:30 AM - 11:30 PM', 25.00, 10.00, 20, 3.80, 'Gate C - Transit Plaza', TRUE, TRUE),
(8, 3, 'Phoenix Market Plaza', '142 Velachery Main Rd, Chennai', 'Chennai', '08:00 AM - 11:30 PM', 50.00, 20.00, 20, 5.20, 'South Atrium Gate', TRUE, TRUE),
(9, 4, 'Egmore Rail Park', '10 Gandhi Irwin Rd, Egmore, Chennai', 'Chennai', '24 Hours', 30.00, 10.00, 20, 2.40, 'North Parcel Gate', TRUE, FALSE),
(10, 5, 'Whitefield Cyber Hub', '72 ITPL Main Rd, Bengaluru', 'Bengaluru', '24 Hours', 60.00, 20.00, 20, 6.10, 'Gate 2 - Innovation Block', TRUE, TRUE);

-- Stored Procedure to populate 200 parking spaces, 50 users, 60 vehicles, 100 bookings, and 10,000 occupancy records
DROP PROCEDURE IF EXISTS seed_parkwise_demo_data;
DELIMITER $$
CREATE PROCEDURE seed_parkwise_demo_data()
BEGIN
    DECLARE loc INT DEFAULT 1;
    DECLARE s INT DEFAULT 1;
    DECLARE u INT DEFAULT 1;
    DECLARE b INT DEFAULT 1;
    DECLARE occ INT DEFAULT 1;
    DECLARE f1_id INT;
    DECLARE f2_id INT;
    DECLARE slot_code_str VARCHAR(16);
    DECLARE stype VARCHAR(20);
    DECLARE pstat VARCHAR(20);
    DECLARE rstat VARCHAR(20);
    DECLARE is_prio BOOLEAN;
    DECLARE d_offset INT;
    DECLARE hr INT;
    DECLARE occ_val INT;

    -- 10 locations x 2 floors x 10 slots = 200 slots
    WHILE loc <= 10 DO
        INSERT IGNORE INTO parking_floors (location_id, floor_name, floor_order) VALUES (loc, 'Level 1', 1);
        SELECT id INTO f1_id FROM parking_floors WHERE location_id = loc AND floor_name = 'Level 1' LIMIT 1;
        INSERT IGNORE INTO parking_floors (location_id, floor_name, floor_order) VALUES (loc, 'Level 2', 2);
        SELECT id INTO f2_id FROM parking_floors WHERE location_id = loc AND floor_name = 'Level 2' LIMIT 1;

        SET s = 1;
        WHILE s <= 20 DO
            SET slot_code_str = IF(s <= 10, CONCAT('A', LPAD(s, 2, '0')), CONCAT('B', LPAD(s - 10, 2, '0')));
            SET stype = CASE
                WHEN s IN (1, 11) THEN 'PRIORITY'
                WHEN s IN (2, 12) THEN 'EV'
                WHEN s IN (9, 10, 19, 20) THEN 'TWO_WHEELER'
                ELSE 'CAR'
            END;
            SET is_prio = (s IN (1, 11));
            SET pstat = IF(s IN (3, 7, 14), 'OCCUPIED', 'AVAILABLE');
            SET rstat = IF(s IN (4, 15), 'RESERVED', 'OPEN');

            INSERT IGNORE INTO parking_slots (
                location_id, floor_id, slot_code, slot_type, physical_status, reservation_status,
                hourly_rate, walking_distance_m, is_priority
            ) VALUES (
                loc, IF(s <= 10, f1_id, f2_id), slot_code_str, stype, pstat, rstat,
                IF(stype = 'TWO_WHEELER', 15.00, 40.00 + (loc % 3) * 5),
                18 + (s * 4), is_prio
            );
            SET s = s + 1;
        END WHILE;
        SET loc = loc + 1;
    END WHILE;

    -- 50 Fictional Demo Users (Password@123 stored as pbkdf2 hash via Python initializer; placeholder hash for direct SQL import)
    INSERT IGNORE INTO users (id, role_id, full_name, email, password_hash, phone, city) VALUES
    (1, 1, 'Arjun Kumar', 'arjun.kumar@parkwise.demo', 'pbkdf2:sha256:260000$demo$placeholder', '9840010001', 'Chennai');

    SET u = 2;
    WHILE u <= 50 DO
        INSERT IGNORE INTO users (id, role_id, full_name, email, password_hash, phone, city)
        VALUES (
            u, 1,
            CONCAT('Demo Driver ', LPAD(u, 2, '0')),
            CONCAT('driver', LPAD(u, 2, '0'), '@parkwise.demo'),
            'pbkdf2:sha256:260000$demo$placeholder',
            CONCAT('984001', LPAD(u, 4, '0')),
            IF(u % 5 = 0, 'Bengaluru', 'Chennai')
        );
        SET u = u + 1;
    END WHILE;

    -- 60 Fictional Vehicles
    SET u = 1;
    WHILE u <= 60 DO
        INSERT IGNORE INTO vehicles (user_id, vehicle_type, registration_number, vehicle_name, is_default)
        VALUES (
            IF(u <= 50, u, u - 50),
            IF(u % 3 = 0, 'Two-Wheeler', 'Car'),
            CONCAT('TN', LPAD(1 + (u % 22), 2, '0'), CHAR(65 + (u % 20)), CHAR(66 + (u % 18)), LPAD(1000 + u * 17, 4, '0')),
            IF(u % 3 = 0, CONCAT('Honda Activa #', u), CONCAT('Hyundai i20 #', u)),
            (u <= 50)
        );
        SET u = u + 1;
    END WHILE;

    -- 100 Fictional Bookings
    SET b = 1;
    WHILE b <= 100 DO
        INSERT IGNORE INTO bookings (
            booking_reference, user_id, vehicle_id, location_id, slot_id,
            booking_date, start_time, end_time, duration_hours, total_amount, payment_method, status
        ) VALUES (
            CONCAT('PW-2026-', LPAD(b, 4, '0')),
            1 + (b % 50),
            1 + (b % 50),
            1 + (b % 10),
            1 + (b % 200),
            DATE_SUB(CURDATE(), INTERVAL (b % 30) DAY),
            '10:00', '12:00', 2, 85.00, 'UPI (Simulated)',
            IF(b <= 5, 'UPCOMING', 'COMPLETED')
        );
        SET b = b + 1;
    END WHILE;

    -- 10,000 Synthetic Occupancy Observations (10 locations x 1,000 hourly rows)
    SET occ = 1;
    WHILE occ <= 10000 DO
        SET loc = 1 + ((occ - 1) % 10);
        SET hr = 6 + ((occ - 1) % 17);
        SET d_offset = FLOOR((occ - 1) / 170);
        SET occ_val = LEAST(20, GREATEST(2,
            CASE
                WHEN hr BETWEEN 17 AND 20 THEN 16 + (occ % 4)
                WHEN hr BETWEEN 11 AND 14 THEN 12 + (occ % 5)
                ELSE 5 + (occ % 6)
            END
        ));
        INSERT INTO occupancy_history (
            location_id, recorded_date, hour_of_day, day_of_week, month_num,
            is_weekend, is_holiday, is_special_event,
            parking_capacity, occupied_spaces, available_spaces
        ) VALUES (
            loc,
            DATE_SUB(CURDATE(), INTERVAL d_offset DAY),
            hr,
            WEEKDAY(DATE_SUB(CURDATE(), INTERVAL d_offset DAY)),
            MONTH(DATE_SUB(CURDATE(), INTERVAL d_offset DAY)),
            WEEKDAY(DATE_SUB(CURDATE(), INTERVAL d_offset DAY)) >= 5,
            (d_offset % 29 = 0),
            (d_offset % 19 = 0),
            20, occ_val, 20 - occ_val
        );
        SET occ = occ + 1;
    END WHILE;
END$$
DELIMITER ;

CALL seed_parkwise_demo_data();
DROP PROCEDURE IF EXISTS seed_parkwise_demo_data;
