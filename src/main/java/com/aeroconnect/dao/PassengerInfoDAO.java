package com.aeroconnect.dao;

import com.aeroconnect.model.PassengerInfo;
import com.aeroconnect.util.DatabaseUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * PassengerInfoDAO — CRUD for the `passenger_details` table.
 * Transactional inserts accept a caller-managed {@link Connection}.
 */
public class PassengerInfoDAO {

    private static final Logger log = LoggerFactory.getLogger(PassengerInfoDAO.class);

    private static final String SQL_INSERT =
        "INSERT INTO passenger_details " +
        "(booking_id, seat_id, first_name, last_name, date_of_birth, gender, " +
        "passport_number, nationality, passenger_order) " +
        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String SQL_FIND_BY_BOOKING =
        "SELECT pd.*, s.seat_number " +
        "FROM passenger_details pd " +
        "LEFT JOIN seats s ON pd.seat_id = s.id " +
        "WHERE pd.booking_id = ? " +
        "ORDER BY pd.passenger_order ASC";

    private static final String SQL_DELETE_BY_BOOKING =
        "DELETE FROM passenger_details WHERE booking_id = ?";

    // ---- public methods ----

    /**
     * Inserts one passenger detail record within the caller's transaction.
     */
    public long insert(Connection conn, PassengerInfo p) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, p.getBookingId());
            ps.setLong(2, p.getSeatId());
            ps.setString(3, p.getFirstName());
            ps.setString(4, p.getLastName());
            if (p.getDateOfBirth() != null) {
                ps.setDate(5, Date.valueOf(p.getDateOfBirth()));
            } else {
                ps.setNull(5, Types.DATE);
            }
            if (p.getGender() != null) {
                ps.setString(6, p.getGender().name());
            } else {
                ps.setNull(6, Types.VARCHAR);
            }
            ps.setString(7, p.getPassportNumber());
            ps.setString(8, p.getNationality());
            ps.setInt(9, p.getPassengerOrder());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getLong(1);
            }
        }
        return -1L;
    }

    /**
     * Retrieves all passenger detail records for a booking, ordered by passenger_order.
     * Joins seats to include seat_number for display.
     */
    public List<PassengerInfo> findByBooking(long bookingId) {
        List<PassengerInfo> list = new ArrayList<>();
        try (Connection conn = DatabaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_BOOKING)) {
            ps.setLong(1, bookingId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            log.error("findByBooking({}) failed", bookingId, e);
        }
        return list;
    }

    /**
     * Deletes all passenger detail records for a booking (used during cancellation).
     */
    public boolean deleteByBooking(Connection conn, long bookingId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SQL_DELETE_BY_BOOKING)) {
            ps.setLong(1, bookingId);
            return ps.executeUpdate() >= 0;
        }
    }

    // ---- mapping ----

    private static PassengerInfo mapRow(ResultSet rs) throws SQLException {
        PassengerInfo p = new PassengerInfo();
        p.setId(rs.getLong("id"));
        p.setBookingId(rs.getLong("booking_id"));
        p.setSeatId(rs.getLong("seat_id"));
        p.setFirstName(rs.getString("first_name"));
        p.setLastName(rs.getString("last_name"));
        Date dob = rs.getDate("date_of_birth");
        if (dob != null) p.setDateOfBirth(dob.toLocalDate());
        String gStr = rs.getString("gender");
        if (gStr != null) p.setGender(PassengerInfo.Gender.valueOf(gStr));
        p.setPassportNumber(rs.getString("passport_number"));
        p.setNationality(rs.getString("nationality"));
        p.setPassengerOrder(rs.getInt("passenger_order"));
        Timestamp created = rs.getTimestamp("created_at");
        if (created != null) p.setCreatedAt(created.toLocalDateTime());
        Timestamp updated = rs.getTimestamp("updated_at");
        if (updated != null) p.setUpdatedAt(updated.toLocalDateTime());
        // From JOIN
        String seatNum = rs.getString("seat_number");
        if (seatNum != null) p.setSeatNumber(seatNum);
        return p;
    }
}
