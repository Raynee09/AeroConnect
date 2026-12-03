-- ============================================================
-- AeroConnect — Seat Selection Feature Enhancement
-- SQL Migration: Adds seat metadata, flight-specific inventory,
-- and passenger preferences tracking.
--
-- Safe to run multiple times: uses ALTER TABLE IF needed,
-- CREATE TABLE IF NOT EXISTS, and UNIQUE constraints prevent duplicates.
-- ============================================================

USE aeroconnect;

-- ============================================================
-- 1. Extend seats table with metadata
-- ============================================================

-- Add seat metadata columns (safe: only add if column doesn't exist)
SET @dbname = DATABASE();

-- has_extra_legroom
SET @col = 'has_extra_legroom';
SET @tbl = 'seats';
SET @sql = IF(
  NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=@dbname AND TABLE_NAME=@tbl AND COLUMN_NAME=@col),
  'ALTER TABLE seats ADD COLUMN has_extra_legroom BOOLEAN NOT NULL DEFAULT FALSE AFTER is_aisle',
  'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- recline_type
SET @col = 'recline_type';
SET @sql = IF(
  NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=@dbname AND TABLE_NAME=@tbl AND COLUMN_NAME=@col),
  "ALTER TABLE seats ADD COLUMN recline_type ENUM('STANDARD','LIMITED','NONE') NOT NULL DEFAULT 'STANDARD'",
  'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- is_exit_row
SET @col = 'is_exit_row';
SET @sql = IF(
  NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=@dbname AND TABLE_NAME=@tbl AND COLUMN_NAME=@col),
  'ALTER TABLE seats ADD COLUMN is_exit_row BOOLEAN NOT NULL DEFAULT FALSE',
  'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- is_bulk_head
SET @col = 'is_bulk_head';
SET @sql = IF(
  NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=@dbname AND TABLE_NAME=@tbl AND COLUMN_NAME=@col),
  'ALTER TABLE seats ADD COLUMN is_bulk_head BOOLEAN NOT NULL DEFAULT FALSE',
  'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- seat_price_adjustment
SET @col = 'seat_price_adjustment';
SET @sql = IF(
  NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=@dbname AND TABLE_NAME=@tbl AND COLUMN_NAME=@col),
  'ALTER TABLE seats ADD COLUMN seat_price_adjustment DECIMAL(6,2) DEFAULT 0.00',
  'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- distance_from_washroom
SET @col = 'distance_from_washroom';
SET @sql = IF(
  NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=@dbname AND TABLE_NAME=@tbl AND COLUMN_NAME=@col),
  'ALTER TABLE seats ADD COLUMN distance_from_washroom INT DEFAULT NULL',
  'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- distance_from_galley
SET @col = 'distance_from_galley';
SET @sql = IF(
  NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=@dbname AND TABLE_NAME=@tbl AND COLUMN_NAME=@col),
  'ALTER TABLE seats ADD COLUMN distance_from_galley INT DEFAULT NULL',
  'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- updated_at
SET @col = 'updated_at';
SET @sql = IF(
  NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=@dbname AND TABLE_NAME=@tbl AND COLUMN_NAME=@col),
  'ALTER TABLE seats ADD COLUMN updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP',
  'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- Add indexes for metadata queries (safe: ignore if already exists)
DROP PROCEDURE IF EXISTS sp_add_index_if_not_exists;
DELIMITER //
CREATE PROCEDURE sp_add_index_if_not_exists(tname VARCHAR(64), iname VARCHAR(64), idef TEXT)
BEGIN
  IF NOT EXISTS (SELECT 1 FROM information_schema.STATISTICS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME=tname AND INDEX_NAME=iname) THEN
    SET @sql = CONCAT('ALTER TABLE ', tname, ' ADD INDEX ', iname, ' ', idef);
    PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
  END IF;
END//
DELIMITER ;
CALL sp_add_index_if_not_exists('seats','idx_seats_extra_legroom','(has_extra_legroom)');
CALL sp_add_index_if_not_exists('seats','idx_seats_exit_row','(is_exit_row)');
CALL sp_add_index_if_not_exists('seats','idx_seats_bulk_head','(is_bulk_head)');

-- ============================================================
-- 2. Create flight_seat_inventory table
-- Tracks per-flight seat availability, holds, and bookings
-- ============================================================

CREATE TABLE IF NOT EXISTS flight_seat_inventory (
    id                      BIGINT      UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    flight_id               BIGINT      UNSIGNED NOT NULL,
    seat_id                 BIGINT      UNSIGNED NOT NULL,
    availability_status     ENUM('AVAILABLE','OCCUPIED','HOLD') NOT NULL DEFAULT 'AVAILABLE',
    hold_expires_at         TIMESTAMP   DEFAULT NULL,
    booked_by_user_id       BIGINT      UNSIGNED DEFAULT NULL,
    special_status          VARCHAR(50) DEFAULT NULL,  -- e.g. 'BLOCKED', 'MAINTENANCE'
    created_at              TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at              TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    CONSTRAINT fk_fsi_flight FOREIGN KEY (flight_id)
        REFERENCES flights(id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_fsi_seat FOREIGN KEY (seat_id)
        REFERENCES seats(id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_fsi_user FOREIGN KEY (booked_by_user_id)
        REFERENCES users(id) ON DELETE SET NULL ON UPDATE CASCADE,
    
    UNIQUE KEY uq_flight_seat (flight_id, seat_id),
    INDEX idx_fsi_flight (flight_id),
    INDEX idx_fsi_seat (seat_id),
    INDEX idx_fsi_status (availability_status),
    INDEX idx_fsi_hold_expiry (hold_expires_at)
) ENGINE=InnoDB;

-- ============================================================
-- 3. Create seat_preferences table
-- Privacy-conscious tracking of infant/pet proximity indicators
-- ============================================================

CREATE TABLE IF NOT EXISTS seat_preferences (
    id          BIGINT  UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    booking_id  BIGINT  UNSIGNED NOT NULL,
    has_infant  BOOLEAN NOT NULL DEFAULT FALSE,
    has_pet     BOOLEAN NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    CONSTRAINT fk_sprefs_booking FOREIGN KEY (booking_id)
        REFERENCES bookings(id) ON DELETE CASCADE ON UPDATE CASCADE,
    UNIQUE KEY uq_booking_prefs (booking_id),
    INDEX idx_sprefs_infant (has_infant),
    INDEX idx_sprefs_pet (has_pet)
) ENGINE=InnoDB;

-- ============================================================
-- 4. Extend bookings table with seat selection tracking
-- ============================================================

-- Extend bookings table with seat selection tracking
SET @col = 'seats_confirmed_at';
SET @tbl = 'bookings';
SET @sql = IF(
  NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME=@tbl AND COLUMN_NAME=@col),
  'ALTER TABLE bookings ADD COLUMN seats_confirmed_at TIMESTAMP DEFAULT NULL',
  'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col = 'total_seat_upgrades';
SET @sql = IF(
  NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME=@tbl AND COLUMN_NAME=@col),
  'ALTER TABLE bookings ADD COLUMN total_seat_upgrades DECIMAL(10,2) DEFAULT 0.00',
  'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

CALL sp_add_index_if_not_exists('bookings','idx_bookings_seats_confirmed','(seats_confirmed_at)');

-- ============================================================
-- 5. Seed data: Enhance existing aircraft seat layouts
-- ============================================================

-- Mark Boeing 737-800 (aircraft_id=1) business seats as extra legroom and priority positioning
UPDATE seats 
SET has_extra_legroom = TRUE, 
    seat_price_adjustment = 4000.00,
    recline_type = 'STANDARD'
WHERE aircraft_id = 1 AND seat_class = 'BUSINESS';

-- Mark exit rows (typically rows 7-8 for 737-800, rows 4-5 for A320, etc.)
-- 737-800: Rows 7-8 (seats 7A-F, 8A-F)
UPDATE seats 
SET is_exit_row = TRUE,
    distance_from_washroom = 12,
    distance_from_galley = 8
WHERE aircraft_id = 1 AND seat_number IN ('7A','7B','7C','7D','7E','7F','8A','8B','8C','8D','8E','8F');

-- Mark bulk head seats (typically row 1 or row 4 for economy)
-- 737-800: Row 4 (first economy row after business)
UPDATE seats 
SET is_bulk_head = TRUE,
    distance_from_galley = 2,
    distance_from_washroom = 15
WHERE aircraft_id = 1 AND seat_number IN ('4A','4B','4C','4D','4E','4F');

-- A320 (aircraft_id=2): Similar treatment
UPDATE seats 
SET has_extra_legroom = TRUE, 
    seat_price_adjustment = 3600.00
WHERE aircraft_id = 2 AND seat_class = 'BUSINESS';

UPDATE seats 
SET is_exit_row = TRUE,
    distance_from_washroom = 10,
    distance_from_galley = 6
WHERE aircraft_id = 2 AND seat_number IN ('7A','7B','7C','7D','7E','7F','8A','8B','8C','8D','8E','8F');

-- 777-300 (aircraft_id=3): Larger aircraft with more amenities
UPDATE seats 
SET has_extra_legroom = TRUE,
    seat_price_adjustment = 6000.00
WHERE aircraft_id = 3 AND seat_class IN ('BUSINESS','FIRST');

-- Populate flight_seat_inventory for all flights
-- For each flight, copy seat layout and mark as AVAILABLE by default
INSERT INTO flight_seat_inventory (flight_id, seat_id, availability_status)
SELECT f.id, s.id, 'AVAILABLE'
FROM flights f
CROSS JOIN seats s
WHERE s.aircraft_id = f.aircraft_id
ON DUPLICATE KEY UPDATE availability_status = availability_status;

-- ============================================================
-- 6. Stored Procedure: Clean up expired holds
-- Run periodically (e.g., every 5 minutes via cron or scheduled task)
-- ============================================================

DELIMITER $$

CREATE PROCEDURE IF NOT EXISTS sp_expire_seat_holds()
BEGIN
    DECLARE expired_count INT DEFAULT 0;
    
    SELECT COUNT(*) INTO expired_count
    FROM flight_seat_inventory
    WHERE availability_status = 'HOLD'
    AND hold_expires_at IS NOT NULL
    AND hold_expires_at < NOW();
    
    UPDATE flight_seat_inventory
    SET availability_status = 'AVAILABLE',
        hold_expires_at = NULL,
        booked_by_user_id = NULL
    WHERE availability_status = 'HOLD'
    AND hold_expires_at IS NOT NULL
    AND hold_expires_at < NOW();
    
    -- Log the cleanup (optional: if you have an audit table)
    -- INSERT INTO audit_log (action, affected_rows, created_at) 
    -- VALUES ('EXPIRE_SEAT_HOLDS', expired_count, NOW());
END$$

DELIMITER ;

-- ============================================================
-- 7. Verification queries (for testing)
-- ============================================================

-- Verify seat metadata was added
-- SELECT COUNT(*) as total_seats, 
--        SUM(has_extra_legroom) as extra_legroom_seats,
--        SUM(is_exit_row) as exit_row_seats
-- FROM seats;

-- Verify flight_seat_inventory is populated
-- SELECT flight_id, COUNT(*) as seats_per_flight, 
--        SUM(CASE WHEN availability_status = 'AVAILABLE' THEN 1 ELSE 0 END) as available_seats
-- FROM flight_seat_inventory
-- GROUP BY flight_id;

-- ============================================================
-- END OF MIGRATION
-- ============================================================
