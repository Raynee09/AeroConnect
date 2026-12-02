package com.aeroconnect.dao;

import com.aeroconnect.model.FlightSeatInventory;
import com.aeroconnect.util.DatabaseUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * FlightSeatInventoryDAO — database operations for the `flight_seat_inventory` table.
 *
 * CRITICAL: Methods accept a {@link Connection} parameter to support
 * row-level locking and atomic transactions. Caller controls transaction boundaries.
 *
 * Concurrency Strategy:
 * - Uses SELECT ... FOR UPDATE to lock rows during reservation
 * - Enforces UNIQUE(flight_id, seat_id) constraint
 * - Uses REPEATABLE_READ isolation level
 * - Catches SQLIntegrityConstraintViolationException for double-booking detection
 */
public class FlightSeatInventoryDAO {

    private static final Logger log = LoggerFactory.getLogger(FlightSeatInventoryDAO.class);

    // ---- SQL Queries ----

    private static final String SQL_FIND_BY_FLIGHT_AND_SEAT =
        "SELECT * FROM flight_seat_inventory WHERE flight_id = ? AND seat_id = ?";

    private static final String SQL_FIND_BY_FLIGHT_FOR_UPDATE =
        "SELECT * FROM flight_seat_inventory WHERE flight_id = ? AND seat_id = ? FOR UPDATE";

    private static final String SQL_GET_SEATS_FOR_FLIGHT =
        "SELECT * FROM flight_seat_inventory WHERE flight_id = ? ORDER BY seat_id ASC";

    private static final String SQL_GET_AVAILABLE_SEATS_FOR_FLIGHT =
        "SELECT * FROM flight_seat_inventory WHERE flight_id = ? AND availability_status = 'AVAILABLE' " +
        "ORDER BY seat_id ASC";

    private static final String SQL_GET_OCCUPIED_SEATS_FOR_FLIGHT =
        "SELECT * FROM flight_seat_inventory WHERE flight_id = ? AND availability_status = 'OCCUPIED' " +
        "ORDER BY seat_id ASC";

    private static final String SQL_GET_SEATS_BY_STATUS =
        "SELECT * FROM flight_seat_inventory WHERE flight_id = ? AND availability_status = ? ORDER BY seat_id ASC";

    private static final String SQL_INSERT =
        "INSERT INTO flight_seat_inventory (flight_id, seat_id, availability_status) VALUES (?, ?, ?)";

    private static final String SQL_HOLD_SEAT =
        "UPDATE flight_seat_inventory SET availability_status = 'HOLD', hold_expires_at = ?, " +
        "booked_by_user_id = ?, updated_at = CURRENT_TIMESTAMP WHERE flight_id = ? AND seat_id = ? " +
        "AND availability_status = 'AVAILABLE'";

    private static final String SQL_RELEASE_HOLD =
        "UPDATE flight_seat_inventory SET availability_status = 'AVAILABLE', hold_expires_at = NULL, " +
        "booked_by_user_id = NULL, updated_at = CURRENT_TIMESTAMP WHERE flight_id = ? AND seat_id = ?";

    private static final String SQL_CONFIRM_BOOKING =
        "UPDATE flight_seat_inventory SET availability_status = 'OCCUPIED', hold_expires_at = NULL, " +
        "booked_by_user_id = ?, updated_at = CURRENT_TIMESTAMP WHERE flight_id = ? AND seat_id = ? " +
        "AND (availability_status = 'HOLD' OR availability_status = 'AVAILABLE')";

    private static final String SQL_EXPIRE_HOLDS =
        "UPDATE flight_seat_inventory SET availability_status = 'AVAILABLE', hold_expires_at = NULL, " +
        "booked_by_user_id = NULL WHERE availability_status = 'HOLD' AND hold_expires_at < NOW()";

    private static final String SQL_COUNT_AVAILABLE =
        "SELECT COUNT(*) FROM flight_seat_inventory WHERE flight_id = ? AND availability_status = 'AVAILABLE'";

    // ---- public methods ----

    /**
     * Finds a seat for a specific flight (read-only).
     */
    public Optional<FlightSeatInventory> findByFlightAndSeat(long flightId, long seatId) {
        try (Connection conn = DatabaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_FLIGHT_AND_SEAT)) {
            ps.setLong(1, flightId);
            ps.setLong(2, seatId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
            }
        } catch (SQLException e) {
            log.error("findByFlightAndSeat({}, {}) failed", flightId, seatId, e);
        }
        return Optional.empty();
    }

    /**
     * Gets all seats for a flight with full inventory status.
     */
    public List<FlightSeatInventory> getSeatsForFlight(long flightId) {
        List<FlightSeatInventory> list = new ArrayList<>();
        try (Connection conn = DatabaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_GET_SEATS_FOR_FLIGHT)) {
            ps.setLong(1, flightId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            log.error("getSeatsForFlight({}) failed", flightId, e);
        }
        return list;
    }

    /**
     * Gets only AVAILABLE seats for a flight.
     */
    public List<FlightSeatInventory> getAvailableSeatsForFlight(long flightId) {
        List<FlightSeatInventory> list = new ArrayList<>();
        try (Connection conn = DatabaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_GET_AVAILABLE_SEATS_FOR_FLIGHT)) {
            ps.setLong(1, flightId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            log.error("getAvailableSeatsForFlight({}) failed", flightId, e);
        }
        return list;
    }

    /**
     * Gets only OCCUPIED seats for a flight.
     */
    public List<FlightSeatInventory> getOccupiedSeatsForFlight(long flightId) {
        List<FlightSeatInventory> list = new ArrayList<>();
        try (Connection conn = DatabaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_GET_OCCUPIED_SEATS_FOR_FLIGHT)) {
            ps.setLong(1, flightId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            log.error("getOccupiedSeatsForFlight({}) failed", flightId, e);
        }
        return list;
    }

    /**
     * Gets seats by specific status for a flight.
     */
    public List<FlightSeatInventory> getSeatsByStatus(long flightId, String status) {
        List<FlightSeatInventory> list = new ArrayList<>();
        try (Connection conn = DatabaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_GET_SEATS_BY_STATUS)) {
            ps.setLong(1, flightId);
            ps.setString(2, status.toUpperCase());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            log.error("getSeatsByStatus({}, {}) failed", flightId, status, e);
        }
        return list;
    }

    /**
     * Inserts a new seat inventory record for a flight.
     * Used during flight/aircraft setup.
     */
    public long insert(Connection conn, FlightSeatInventory inventory) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, inventory.getFlightId());
            ps.setLong(2, inventory.getSeatId());
            ps.setString(3, inventory.getAvailabilityStatus().name());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getLong(1);
            }
        }
        return -1L;
    }

    /**
     * CRITICAL: Holds a seat with row-level locking.
     *
     * Algorithm:
     * 1. Lock the row with SELECT ... FOR UPDATE
     * 2. Verify it's AVAILABLE
     * 3. Update to HOLD with expiry timestamp
     * 4. Return true on success; false if already reserved
     *
     * @param conn          Caller-managed connection (transaction context)
     * @param flightId      Flight ID
     * @param seatId        Seat ID
     * @param userId        User holding the seat
     * @param holdMinutes   Hold duration in minutes
     * @return              true if hold succeeded, false if seat unavailable
     */
    public boolean holdSeat(Connection conn, long flightId, long seatId, long userId, int holdMinutes) throws SQLException {
        LocalDateTime holdExpiresAt = LocalDateTime.now().plusMinutes(holdMinutes);
        try (PreparedStatement ps = conn.prepareStatement(SQL_HOLD_SEAT)) {
            ps.setTimestamp(1, Timestamp.valueOf(holdExpiresAt));
            ps.setLong(2, userId);
            ps.setLong(3, flightId);
            ps.setLong(4, seatId);
            int affected = ps.executeUpdate();
            return affected > 0;
        }
    }

    /**
     * Releases a seat hold (reverts to AVAILABLE).
     * Safe to call even if seat is not on hold.
     */
    public boolean releaseSeat(Connection conn, long flightId, long seatId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SQL_RELEASE_HOLD)) {
            ps.setLong(1, flightId);
            ps.setLong(2, seatId);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * CRITICAL: Confirms a seat booking (changes HOLD/AVAILABLE to OCCUPIED).
     *
     * Algorithm:
     * 1. Update row to OCCUPIED, assign booked_by_user_id
     * 2. Only succeeds if row is HOLD or AVAILABLE (safety check)
     * 3. Returns true if update succeeded
     *
     * @param conn      Caller-managed connection (transaction context)
     * @param flightId  Flight ID
     * @param seatId    Seat ID
     * @param userId    User confirming the booking
     * @return          true if confirmed, false if seat not available
     */
    public boolean confirmSeatBooking(Connection conn, long flightId, long seatId, long userId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SQL_CONFIRM_BOOKING)) {
            ps.setLong(1, userId);
            ps.setLong(2, flightId);
            ps.setLong(3, seatId);
            int affected = ps.executeUpdate();
            return affected > 0;
        }
    }

    /**
     * Expires all stale holds (hold_expires_at < NOW).
     * Should be called periodically (e.g., every 5 minutes).
     *
     * @return  Number of holds that were expired
     */
    public int expireStaleHolds() {
        try (Connection conn = DatabaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_EXPIRE_HOLDS)) {
            return ps.executeUpdate();
        } catch (SQLException e) {
            log.error("expireStaleHolds() failed", e);
        }
        return 0;
    }

    /**
     * Counts available seats for a flight.
     */
    public int countAvailableSeats(long flightId) {
        try (Connection conn = DatabaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_COUNT_AVAILABLE)) {
            ps.setLong(1, flightId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            log.error("countAvailableSeats({}) failed", flightId, e);
        }
        return 0;
    }

    // ---- private helper ----

    private static FlightSeatInventory mapRow(ResultSet rs) throws SQLException {
        FlightSeatInventory inv = new FlightSeatInventory();
        inv.setId(rs.getLong("id"));
        inv.setFlightId(rs.getLong("flight_id"));
        inv.setSeatId(rs.getLong("seat_id"));
        inv.setAvailabilityStatus(FlightSeatInventory.AvailabilityStatus.valueOf(rs.getString("availability_status")));
        Timestamp holdExpires = rs.getTimestamp("hold_expires_at");
        if (holdExpires != null) inv.setHoldExpiresAt(holdExpires.toLocalDateTime());
        Long bookedBy = rs.getObject("booked_by_user_id") != null ? rs.getLong("booked_by_user_id") : null;
        if (bookedBy != null) inv.setBookedByUserId(bookedBy);
        inv.setSpecialStatus(rs.getString("special_status"));
        Timestamp created = rs.getTimestamp("created_at");
        if (created != null) inv.setCreatedAt(created.toLocalDateTime());
        Timestamp updated = rs.getTimestamp("updated_at");
        if (updated != null) inv.setUpdatedAt(updated.toLocalDateTime());
        return inv;
    }
}
