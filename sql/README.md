# AeroConnect Database Schema

## Overview

The AeroConnect database consists of 11 tables organized around core entities: users, aircraft, flights, seats, bookings, payments, and boarding passes. The schema is designed to support a complete airline reservation system with real-time seat management and secure payment processing.

All monetary values are denominated in INR.

## Execution Order

**IMPORTANT:** Run these SQL scripts in the exact order shown below. Each script builds upon the previous one.

### 1. schema.sql (REQUIRED - Base Schema)

**Purpose:** Creates the core database structure and inserts seed data

**What it creates:**
- Database: `aeroconnect`
- 8 core tables:
  - `users` - User accounts (passengers and admins)
  - `aircraft` - Aircraft configurations (737-800, A320, etc.)
  - `flights` - Flight schedules and availability
  - `seats` - Physical seat configurations per aircraft
  - `bookings` - Booking records
  - `booking_seats` - Many-to-many relationship between bookings and seats
  - `payments` - Payment transaction records
  - `boarding_passes` - E-boarding pass data

**Seed Data Included:**
- 2 admin accounts (admin@aeroconnect.com, admin2@aeroconnect.com)
- 1 passenger account (passenger@aeroconnect.com)
- 3 aircraft models (Boeing 737-800, Airbus A320, Boeing 777-300ER)
- 8 sample flights across various routes
- 324+ seat configurations for the sample aircraft

**Run Command:**
```bash
mysql -u root -p < sql/schema.sql
```

**Verification:**
```sql
USE aeroconnect;
SHOW TABLES;
-- Expected: 8 tables

SELECT COUNT(*) FROM flights;
-- Expected: 8 flights

SELECT COUNT(*) FROM users;
-- Expected: 3 users

SELECT COUNT(*) FROM aircraft;
-- Expected: 3 aircraft
```

---

### 2. 01_seat_selection_enhancement.sql (REQUIRED - Seat Selection Feature)

**Purpose:** Adds interactive seat selection and temporary hold functionality

**What it creates:**
- Table: `flight_seat_inventory` - Real-time seat availability tracking with hold expiry
- Table: `seat_preferences` - User seat preferences (window/aisle, legroom, etc.)
- Alters `seats` table - Adds metadata columns:
  - `is_exit_row` - Exit row designation
  - `has_extra_legroom` - Extra legroom indicator
  - `near_washroom` - Proximity to facilities
  - `near_galley` - Proximity to galley

**Features Enabled:**
- 5-minute temporary seat holds (prevents double-booking during checkout)
- Smart seat recommendations based on user preferences
- Color-coded seat status (available/booked/hold/selected)
- Stale hold expiration

**Dependencies:**
- Requires `schema.sql` to be executed first
- Uses aircraft and flights data from base schema

**Run Command:**
```bash
mysql -u root -p aeroconnect < sql/01_seat_selection_enhancement.sql
```

**Verification:**
```sql
USE aeroconnect;
SHOW TABLES LIKE '%seat%';
-- Expected: seats, booking_seats, flight_seat_inventory, seat_preferences

DESCRIBE flight_seat_inventory;
-- Should show columns: id, flight_id, seat_id, status, held_until, booking_id, etc.

DESCRIBE seats;
-- Should show new columns: is_exit_row, has_extra_legroom, near_washroom, near_galley
```

---

### 3. 02_passenger_details.sql (REQUIRED - Passenger Information)

**Purpose:** Adds passenger personal information storage

**What it creates:**
- Table: `passenger_info` - Stores passenger details:
  - Personal information (first name, last name, date of birth)
  - Contact details (email, phone)
  - Travel documents (passport number, nationality)
  - Special requirements (meal preferences, assistance needs)

**Features Enabled:**
- Multi-passenger bookings (store multiple passengers per booking)
- Passenger profile management
- Special service requests
- Meal preference tracking

**Dependencies:**
- Requires `schema.sql` and `01_seat_selection_enhancement.sql`
- Foreign key to `bookings` table

**Run Command:**
```bash
mysql -u root -p aeroconnect < sql/02_passenger_details.sql
```

**Verification:**
```sql
USE aeroconnect;
DESCRIBE passenger_info;
-- Should show columns: id, booking_id, first_name, last_name, dob, passport_number, etc.

SELECT COUNT(*) FROM passenger_info;
-- Expected: 0 (no data until bookings are created)
```

---

## Complete Installation Script

Run all migrations in a single batch:

```bash
#!/bin/bash
# install_database.sh

echo "Installing AeroConnect Database Schema..."

echo "Step 1/3: Creating base schema..."
mysql -u root -p < sql/schema.sql
if [ $? -eq 0 ]; then
    echo "✅ Base schema installed"
else
    echo "❌ Base schema failed"
    exit 1
fi

echo "Step 2/3: Installing seat selection enhancement..."
mysql -u root -p aeroconnect < sql/01_seat_selection_enhancement.sql
if [ $? -eq 0 ]; then
    echo "✅ Seat selection feature installed"
else
    echo "❌ Seat selection migration failed"
    exit 1
fi

echo "Step 3/3: Installing passenger details..."
mysql -u root -p aeroconnect < sql/02_passenger_details.sql
if [ $? -eq 0 ]; then
    echo "✅ Passenger details feature installed"
else
    echo "❌ Passenger details migration failed"
    exit 1
fi

echo ""
echo "🎉 Database installation complete!"
echo ""
echo "Verification:"
mysql -u root -p aeroconnect -e "SHOW TABLES;"
```

**Windows Batch Version:**
```batch
@echo off
REM install_database.bat

echo Installing AeroConnect Database Schema...

echo Step 1/3: Creating base schema...
mysql -u root -p < sql\schema.sql
if %ERRORLEVEL% NEQ 0 (
    echo Base schema failed
    exit /b 1
)

echo Step 2/3: Installing seat selection enhancement...
mysql -u root -p aeroconnect < sql\01_seat_selection_enhancement.sql
if %ERRORLEVEL% NEQ 0 (
    echo Seat selection migration failed
    exit /b 1
)

echo Step 3/3: Installing passenger details...
mysql -u root -p aeroconnect < sql\02_passenger_details.sql
if %ERRORLEVEL% NEQ 0 (
    echo Passenger details migration failed
    exit /b 1
)

echo.
echo Database installation complete!
echo.
echo Verification:
mysql -u root -p aeroconnect -e "SHOW TABLES;"
```

---

## Database Schema Overview

### Entity Relationship Summary

```
users (1) ──────────< bookings (*)
                        │
                        ├──────< booking_seats (*) ──────> seats (*)
                        ├──────< passenger_info (*)
                        ├──────< payments (1)
                        └──────< boarding_passes (*)

aircraft (1) ────────< seats (*)
             └───────< flights (*)

flights (1) ─────────< flight_seat_inventory (*) ──────> seats (1)
            └────────< bookings (*)
```

### Table Descriptions

| Table | Rows (Initial) | Purpose |
|-------|----------------|---------|
| `users` | 3 | User accounts and authentication |
| `aircraft` | 3 | Aircraft models and configurations |
| `flights` | 8 | Flight schedules and availability |
| `seats` | 324+ | Physical seat configurations |
| `flight_seat_inventory` | 0 | Real-time seat availability (populated on demand) |
| `seat_preferences` | 0 | User seat preferences |
| `bookings` | 0 | Booking records |
| `booking_seats` | 0 | Seat assignments per booking |
| `passenger_info` | 0 | Passenger personal details |
| `payments` | 0 | Payment transactions |
| `boarding_passes` | 0 | E-boarding pass data |

**Total Tables:** 11  
**Total Initial Records:** ~350 (users, aircraft, flights, seats)

---

## Troubleshooting

### Error: Database 'aeroconnect' doesn't exist

**Cause:** `schema.sql` not executed or failed partway through

**Solution:**
```sql
-- Check if database exists
SHOW DATABASES LIKE 'aeroconnect';

-- If not, manually create and retry
CREATE DATABASE aeroconnect CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- Then re-run schema.sql
mysql -u root -p aeroconnect < sql/schema.sql
```

---

### Error: Table 'seats' doesn't have column 'is_exit_row'

**Cause:** Migration `01_seat_selection_enhancement.sql` not executed

**Solution:**
```bash
mysql -u root -p aeroconnect < sql/01_seat_selection_enhancement.sql
```

---

### Error: Unknown table 'passenger_info'

**Cause:** Migration `02_passenger_details.sql` not executed

**Solution:**
```bash
mysql -u root -p aeroconnect < sql/02_passenger_details.sql
```

---

### Error: Foreign key constraint fails

**Cause:** Migrations run out of order

**Solution:**
```sql
-- Drop the database and start fresh
DROP DATABASE aeroconnect;

-- Re-run all migrations in order
mysql -u root -p < sql/schema.sql
mysql -u root -p aeroconnect < sql/01_seat_selection_enhancement.sql
mysql -u root -p aeroconnect < sql/02_passenger_details.sql
```

---

## Resetting the Database

**WARNING:** This will delete all data!

```sql
-- Drop existing database
DROP DATABASE IF EXISTS aeroconnect;

-- Re-run all migrations
SOURCE sql/schema.sql;
USE aeroconnect;
SOURCE sql/01_seat_selection_enhancement.sql;
SOURCE sql/02_passenger_details.sql;
```

---

## Production Considerations

### Before Production Deployment

1. **Backup Strategy**
   ```bash
   # Create backup before migration
   mysqldump -u root -p aeroconnect > backup_$(date +%Y%m%d_%H%M%S).sql
   ```

2. **Review Migration Scripts**
   - Check for data loss potential
   - Verify foreign key constraints
   - Test on staging environment first

3. **Database User Privileges**
   ```sql
   -- Create dedicated application user (don't use root in production)
   CREATE USER 'aeroconnect_app'@'localhost' IDENTIFIED BY 'secure_password';
   GRANT SELECT, INSERT, UPDATE, DELETE ON aeroconnect.* TO 'aeroconnect_app'@'localhost';
   FLUSH PRIVILEGES;
   ```

4. **Performance Optimization**
   ```sql
   -- Verify indexes after migrations
   SHOW INDEX FROM flights;
   SHOW INDEX FROM bookings;
   SHOW INDEX FROM flight_seat_inventory;
   ```

---

## Migration History

| Version | File | Date | Description |
|---------|------|------|-------------|
| 1.0 | `schema.sql` | - | Initial database schema with core tables |
| 1.1 | `01_seat_selection_enhancement.sql` | - | Added interactive seat selection feature |
| 1.2 | `02_passenger_details.sql` | - | Added passenger information management |

---

## Support

For application setup, see [../README.md](../README.md)  
For deployment guide, see [../DEPLOYMENT.md](../DEPLOYMENT.md)

**Database Version:** 1.2  
**MySQL Version Required:** 8.0+  
**Character Set:** utf8mb4  
**Collation:** utf8mb4_unicode_ci
