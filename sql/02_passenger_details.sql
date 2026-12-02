-- ============================================================
-- AeroConnect — Migration 02: Passenger Details Table
-- Adds per-passenger information linked to bookings.
-- Safe to run multiple times (IF NOT EXISTS / ADD COLUMN guards).
-- ============================================================

USE aeroconnect;

-- ============================================================
-- 1. passenger_details table
--    One row per passenger per booking.
--    booking_seat_id links to booking_seats so each passenger
--    is associated with exactly one seat assignment.
-- ============================================================

CREATE TABLE IF NOT EXISTS passenger_details (
    id                  BIGINT      UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    booking_id          BIGINT      UNSIGNED NOT NULL,
    seat_id             BIGINT      UNSIGNED NOT NULL,
    first_name          VARCHAR(100) NOT NULL,
    last_name           VARCHAR(100) NOT NULL,
    date_of_birth       DATE        DEFAULT NULL,
    gender              ENUM('MALE','FEMALE','OTHER','PREFER_NOT_TO_SAY') DEFAULT NULL,
    passport_number     VARCHAR(50) DEFAULT NULL,
    nationality         VARCHAR(100) DEFAULT NULL,
    passenger_order     INT         NOT NULL DEFAULT 1,  -- 1 = primary, 2+ = additional
    created_at          TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_pd_booking FOREIGN KEY (booking_id)
        REFERENCES bookings(id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_pd_seat FOREIGN KEY (seat_id)
        REFERENCES seats(id) ON DELETE RESTRICT ON UPDATE CASCADE,

    INDEX idx_pd_booking (booking_id),
    INDEX idx_pd_seat    (seat_id)
) ENGINE=InnoDB;

-- ============================================================
-- 2. payments table — ensure currency and transaction_ref columns exist
--    (schema.sql already creates it; this is a safety check)
-- ============================================================

-- Add notes column to payments if missing (useful for simulated payment details)
SET @dbname = DATABASE();
SET @col = 'notes';
SET @tbl = 'payments';
SET @sql = IF(
  NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS
              WHERE TABLE_SCHEMA=@dbname AND TABLE_NAME=@tbl AND COLUMN_NAME=@col),
  'ALTER TABLE payments ADD COLUMN notes VARCHAR(255) DEFAULT NULL',
  'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ============================================================
-- 3. booking_seats — add passenger_order if missing
-- ============================================================
SET @col = 'passenger_order';
SET @tbl = 'booking_seats';
SET @sql = IF(
  NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS
              WHERE TABLE_SCHEMA=@dbname AND TABLE_NAME=@tbl AND COLUMN_NAME=@col),
  'ALTER TABLE booking_seats ADD COLUMN passenger_order INT NOT NULL DEFAULT 1',
  'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ============================================================
-- END OF MIGRATION 02
-- ============================================================
