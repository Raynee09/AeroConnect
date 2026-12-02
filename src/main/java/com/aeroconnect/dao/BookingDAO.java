package com.aeroconnect.dao;

import com.aeroconnect.model.Booking;
import com.aeroconnect.model.Flight;
import com.aeroconnect.model.User;
import com.aeroconnect.util.DatabaseUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * BookingDAO — database operations for the `bookings` table.
 * Methods that need atomicity accept a {@link Connection} parameter
 * so the caller can control the transaction.
 */
public class BookingDAO {

    private static final Logger log = LoggerFactory.getLogger(BookingDAO.class);

    private static final String BASE_SELECT =
        "SELECT b.*, " +
        "  u.first_name, u.last_name, u.email, " +
        "  f.flight_number, f.origin_code, f.origin_city, " +
        "  f.destination_code, f.destination_city, f.departure_time, f.arrival_time " +
        "FROM bookings b " +
        "JOIN users u ON b.user_id = u.id " +
        "JOIN flights f ON b.flight_id = f.id ";

    private static final String SQL_FIND_BY_ID =
        BASE_SELECT + "WHERE b.id = ?";

    private static final String SQL_FIND_BY_REFERENCE =
        BASE_SELECT + "WHERE b.booking_reference = ?";

    private static final String SQL_FIND_BY_USER =
        BASE_SELECT + "WHERE b.user_id = ? ORDER BY b.created_at DESC";

    private static final String SQL_FIND_ALL =
        BASE_SELECT + "ORDER BY b.created_at DESC";

    private static final String SQL_INSERT =
        "INSERT INTO bookings (booking_reference, user_id, flight_id, seat_class, " +
        "num_passengers, total_price, status) VALUES (?, ?, ?, ?, ?, ?, ?)";

    private static final String SQL_UPDATE_STATUS =
        "UPDATE bookings SET status=?, updated_at=CURRENT_TIMESTAMP WHERE id=?";

    private static final String SQL_COUNT = "SELECT COUNT(*) FROM bookings";
    // Seat-related queries
    private static final String SQL_ADD_SEAT_TO_BOOKING =
        "INSERT INTO booking_seats (booking_id, seat_id, passenger_name) VALUES (?, ?, ?)";

    private static final String SQL_GET_BOOKING_SEATS =
        "SELECT s.* FROM seats s " +
        "JOIN booking_seats bs ON s.id = bs.seat_id " +
        "WHERE bs.booking_id = ? ORDER BY s.seat_number ASC";

    private static final String SQL_REMOVE_SEAT_FROM_BOOKING =
        "DELETE FROM booking_seats WHERE booking_id = ? AND seat_id = ?";

    private static final String SQL_UPDATE_BOOKING_SEATS_CONFIRMED =
        "UPDATE bookings SET seats_confirmed_at = CURRENT_TIMESTAMP, " +
        "total_seat_upgrades = ? WHERE id = ?";

    // ---- public methods ----

    public Optional<Booking> findById(long id) {
        try (Connection conn = DatabaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_ID)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
            }
        } catch (SQLException e) {
            log.error("findById({}) failed", id, e);
        }
        return Optional.empty();
    }

    public Optional<Booking> findByReference(String reference) {
        try (Connection conn = DatabaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_REFERENCE)) {
            ps.setString(1, reference.toUpperCase());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
            }
        } catch (SQLException e) {
            log.error("findByReference({}) failed", reference, e);
        }
        return Optional.empty();
    }

    public List<Booking> findByUser(long userId) {
        List<Booking> list = new ArrayList<>();
        try (Connection conn = DatabaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_USER)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            log.error("findByUser({}) failed", userId, e);
        }
        return list;
    }

    public List<Booking> findAll() {
        List<Booking> list = new ArrayList<>();
        try (Connection conn = DatabaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_ALL);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) {
            log.error("findAll() failed", e);
        }
        return list;
    }

    /**
     * Inserts a booking within the given (caller-managed) connection/transaction.
     */
    public long insert(Connection conn, Booking booking) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, booking.getBookingReference());
            ps.setLong(2, booking.getUserId());
            ps.setLong(3, booking.getFlightId());
            ps.setString(4, booking.getSeatClass().name());
            ps.setInt(5, booking.getNumPassengers());
            ps.setBigDecimal(6, booking.getTotalPrice());
            ps.setString(7, booking.getStatus().name());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getLong(1);
            }
        }
        return -1L;
    }

    public boolean updateStatus(long bookingId, Booking.Status status) {
        try (Connection conn = DatabaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_UPDATE_STATUS)) {
            ps.setString(1, status.name());
            ps.setLong(2, bookingId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("updateStatus(bookingId={}) failed", bookingId, e);
        }
        return false;
    }

    /** Transactional overload — uses caller-managed connection. */
    public boolean updateStatus(Connection conn, long bookingId, Booking.Status status)
            throws java.sql.SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SQL_UPDATE_STATUS)) {
            ps.setString(1, status.name());
            ps.setLong(2, bookingId);
            return ps.executeUpdate() > 0;
        }
    }
    public int count() {
        try (Connection conn = DatabaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_COUNT);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            log.error("count() failed", e);
        }
        return 0;
    }

    /**
     * Adds a seat to a booking within a transaction.
     * Call this within a transaction context managed by the caller.
     */
    public boolean addSeatToBooking(Connection conn, long bookingId, long seatId, String passengerName) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SQL_ADD_SEAT_TO_BOOKING)) {
            ps.setLong(1, bookingId);
            ps.setLong(2, seatId);
            ps.setString(3, passengerName);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Retrieves all seats assigned to a booking.
     */
    public List<com.aeroconnect.model.Seat> getBookingSeats(long bookingId) {
        List<com.aeroconnect.model.Seat> seats = new ArrayList<>();
        try (Connection conn = DatabaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_GET_BOOKING_SEATS)) {
            ps.setLong(1, bookingId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    com.aeroconnect.model.Seat seat = new com.aeroconnect.model.Seat();
                    seat.setId(rs.getLong("id"));
                    seat.setAircraftId(rs.getLong("aircraft_id"));
                    seat.setSeatNumber(rs.getString("seat_number"));
                    seat.setSeatClass(com.aeroconnect.model.Seat.SeatClass.valueOf(rs.getString("seat_class")));
                    seat.setWindow(rs.getBoolean("is_window"));
                    seat.setAisle(rs.getBoolean("is_aisle"));
                    seats.add(seat);
                }
            }
        } catch (SQLException e) {
            log.error("getBookingSeats({}) failed", bookingId, e);
        }
        return seats;
    }

    /**
     * Removes a seat from a booking.
     */
    public boolean removeSeatFromBooking(long bookingId, long seatId) {
        try (Connection conn = DatabaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_REMOVE_SEAT_FROM_BOOKING)) {
            ps.setLong(1, bookingId);
            ps.setLong(2, seatId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("removeSeatFromBooking(bookingId={}, seatId={}) failed", bookingId, seatId, e);
        }
        return false;
    }

    /**
     * Marks seats as confirmed and records total upgrade fees.
     */
    public boolean updateSeatsConfirmed(long bookingId, java.math.BigDecimal totalSeatUpgrades) {
        try (Connection conn = DatabaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_UPDATE_BOOKING_SEATS_CONFIRMED)) {
            ps.setBigDecimal(1, totalSeatUpgrades);
            ps.setLong(2, bookingId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("updateSeatsConfirmed(bookingId={}) failed", bookingId, e);
        }
        return false;
    }

    // ---- mapping ----

    private Booking mapRow(ResultSet rs) throws SQLException {
        Booking b = new Booking();
        b.setId(rs.getLong("id"));
        b.setBookingReference(rs.getString("booking_reference"));
        b.setUserId(rs.getLong("user_id"));
        b.setFlightId(rs.getLong("flight_id"));
        b.setSeatClass(Booking.SeatClass.valueOf(rs.getString("seat_class")));
        b.setNumPassengers(rs.getInt("num_passengers"));
        b.setTotalPrice(rs.getBigDecimal("total_price"));
        b.setStatus(Booking.Status.valueOf(rs.getString("status")));
        Timestamp created = rs.getTimestamp("created_at");
        if (created != null) b.setCreatedAt(created.toLocalDateTime());
        Timestamp updated = rs.getTimestamp("updated_at");
        if (updated != null) b.setUpdatedAt(updated.toLocalDateTime());

        // Embed a lightweight User
        User user = new User();
        user.setId(rs.getLong("user_id"));
        user.setFirstName(rs.getString("first_name"));
        user.setLastName(rs.getString("last_name"));
        user.setEmail(rs.getString("email"));
        b.setUser(user);

        // Embed a lightweight Flight
        Flight flight = new Flight();
        flight.setId(rs.getLong("flight_id"));
        flight.setFlightNumber(rs.getString("flight_number"));
        flight.setOriginCode(rs.getString("origin_code"));
        flight.setOriginCity(rs.getString("origin_city"));
        flight.setDestinationCode(rs.getString("destination_code"));
        flight.setDestinationCity(rs.getString("destination_city"));
        flight.setDepartureTime(rs.getTimestamp("departure_time").toLocalDateTime());
        flight.setArrivalTime(rs.getTimestamp("arrival_time").toLocalDateTime());
        b.setFlight(flight);

        return b;
    }
}
