package com.aeroconnect.dao;

import com.aeroconnect.model.Payment;
import com.aeroconnect.util.DatabaseUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * PaymentDAO — CRUD for the `payments` table.
 * Transactional inserts accept a caller-managed {@link Connection}.
 */
public class PaymentDAO {

    private static final Logger log = LoggerFactory.getLogger(PaymentDAO.class);

    private static final String SQL_INSERT =
        "INSERT INTO payments (booking_id, amount, currency, method, status, " +
        "transaction_ref, paid_at, notes) " +
        "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String SQL_FIND_BY_BOOKING =
        "SELECT * FROM payments WHERE booking_id = ? ORDER BY created_at DESC";

    private static final String SQL_UPDATE_STATUS =
        "UPDATE payments SET status = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?";

    private static final String SQL_SUM_REVENUE =
        "SELECT COALESCE(SUM(amount), 0) FROM payments WHERE status = 'COMPLETED'";

    // ---- public methods ----

    /**
     * Inserts a payment record within the caller's transaction.
     */
    public long insert(Connection conn, Payment p) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, p.getBookingId());
            ps.setBigDecimal(2, p.getAmount());
            ps.setString(3, p.getCurrency() != null ? p.getCurrency() : Payment.DEFAULT_CURRENCY);
            ps.setString(4, p.getMethod().name());
            ps.setString(5, p.getStatus().name());
            ps.setString(6, p.getTransactionRef());
            if (p.getPaidAt() != null) {
                ps.setTimestamp(7, Timestamp.valueOf(p.getPaidAt()));
            } else {
                ps.setNull(7, Types.TIMESTAMP);
            }
            // notes column — may be null if not set
            try { ps.setString(8, p.getNotes()); }
            catch (Exception ignored) { ps.setNull(8, Types.VARCHAR); }
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getLong(1);
            }
        }
        return -1L;
    }

    /** Retrieves all payments for a booking. */
    public List<Payment> findByBooking(long bookingId) {
        List<Payment> list = new ArrayList<>();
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

    public boolean updateStatus(long paymentId, Payment.Status status) {
        try (Connection conn = DatabaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_UPDATE_STATUS)) {
            ps.setString(1, status.name());
            ps.setLong(2, paymentId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("updateStatus(paymentId={}) failed", paymentId, e);
        }
        return false;
    }

    /** Returns total revenue from completed payments. Used in admin dashboard. */
    public java.math.BigDecimal getTotalRevenue() {
        try (Connection conn = DatabaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_SUM_REVENUE);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getBigDecimal(1);
        } catch (SQLException e) {
            log.error("getTotalRevenue() failed", e);
        }
        return java.math.BigDecimal.ZERO;
    }

    // ---- mapping ----

    private static Payment mapRow(ResultSet rs) throws SQLException {
        Payment p = new Payment();
        p.setId(rs.getLong("id"));
        p.setBookingId(rs.getLong("booking_id"));
        p.setAmount(rs.getBigDecimal("amount"));
        p.setCurrency(rs.getString("currency"));
        p.setMethod(Payment.Method.valueOf(rs.getString("method")));
        p.setStatus(Payment.Status.valueOf(rs.getString("status")));
        p.setTransactionRef(rs.getString("transaction_ref"));
        Timestamp paidAt = rs.getTimestamp("paid_at");
        if (paidAt != null) p.setPaidAt(paidAt.toLocalDateTime());
        Timestamp created = rs.getTimestamp("created_at");
        if (created != null) p.setCreatedAt(created.toLocalDateTime());
        Timestamp updated = rs.getTimestamp("updated_at");
        if (updated != null) p.setUpdatedAt(updated.toLocalDateTime());
        try { p.setNotes(rs.getString("notes")); } catch (Exception ignored) {}
        return p;
    }
}
