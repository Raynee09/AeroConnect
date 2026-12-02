package com.aeroconnect.dao;

import com.aeroconnect.model.Seat;
import com.aeroconnect.util.DatabaseUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * SeatDAO — database operations for the `seats` table.
 */
public class SeatDAO {

    private static final Logger log = LoggerFactory.getLogger(SeatDAO.class);

    private static final String SQL_FIND_BY_ID =
        "SELECT * FROM seats WHERE id = ?";

    private static final String SQL_FIND_BY_AIRCRAFT =
        "SELECT * FROM seats WHERE aircraft_id = ? ORDER BY seat_number ASC";

    private static final String SQL_FIND_BY_AIRCRAFT_AND_CLASS =
        "SELECT * FROM seats WHERE aircraft_id = ? AND seat_class = ? ORDER BY seat_number ASC";

    private static final String SQL_COUNT_BY_AIRCRAFT_AND_CLASS =
        "SELECT COUNT(*) FROM seats WHERE aircraft_id = ? AND seat_class = ?";

    private static final String SQL_UPDATE =
        "UPDATE seats SET has_extra_legroom = ?, recline_type = ?, is_exit_row = ?, " +
        "is_bulk_head = ?, seat_price_adjustment = ?, distance_from_washroom = ?, " +
        "distance_from_galley = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?";

    // ---- public methods ----

    /**
     * Finds a seat by ID.
     */
    public Optional<Seat> findById(long seatId) {
        try (Connection conn = DatabaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_ID)) {
            ps.setLong(1, seatId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
            }
        } catch (SQLException e) {
            log.error("findById({}) failed", seatId, e);
        }
        return Optional.empty();
    }

    /**
     * Finds all seats for a given aircraft, ordered by seat number.
     */
    public List<Seat> findByAircraft(long aircraftId) {
        List<Seat> list = new ArrayList<>();
        try (Connection conn = DatabaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_AIRCRAFT)) {
            ps.setLong(1, aircraftId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            log.error("findByAircraft({}) failed", aircraftId, e);
        }
        return list;
    }

    /**
     * Finds all seats for a given aircraft and seat class.
     */
    public List<Seat> findByAircraftAndClass(long aircraftId, String seatClass) {
        List<Seat> list = new ArrayList<>();
        try (Connection conn = DatabaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_AIRCRAFT_AND_CLASS)) {
            ps.setLong(1, aircraftId);
            ps.setString(2, seatClass.toUpperCase());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            log.error("findByAircraftAndClass({}, {}) failed", aircraftId, seatClass, e);
        }
        return list;
    }

    /**
     * Counts seats for a given aircraft and seat class.
     */
    public int countByAircraftAndClass(long aircraftId, String seatClass) {
        try (Connection conn = DatabaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_COUNT_BY_AIRCRAFT_AND_CLASS)) {
            ps.setLong(1, aircraftId);
            ps.setString(2, seatClass.toUpperCase());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            log.error("countByAircraftAndClass({}, {}) failed", aircraftId, seatClass, e);
        }
        return 0;
    }

    /**
     * Updates seat metadata (legroom, recline type, exit row, etc.).
     */
    public boolean updateMetadata(Seat seat) {
        try (Connection conn = DatabaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_UPDATE)) {
            ps.setBoolean(1, seat.hasExtraLegroom());
            ps.setString(2, seat.getReclineType().name());
            ps.setBoolean(3, seat.isExitRow());
            ps.setBoolean(4, seat.isBulkhead());
            ps.setBigDecimal(5, seat.getSeatPriceAdjustment());
            if (seat.getDistanceFromWashroom() != null) {
                ps.setInt(6, seat.getDistanceFromWashroom());
            } else {
                ps.setNull(6, Types.INTEGER);
            }
            if (seat.getDistanceFromGalley() != null) {
                ps.setInt(7, seat.getDistanceFromGalley());
            } else {
                ps.setNull(7, Types.INTEGER);
            }
            ps.setLong(8, seat.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("updateMetadata(seatId={}) failed", seat.getId(), e);
        }
        return false;
    }

    // ---- private helper ----

    private static Seat mapRow(ResultSet rs) throws SQLException {
        Seat seat = new Seat();
        seat.setId(rs.getLong("id"));
        seat.setAircraftId(rs.getLong("aircraft_id"));
        seat.setSeatNumber(rs.getString("seat_number"));
        seat.setSeatClass(Seat.SeatClass.valueOf(rs.getString("seat_class")));
        seat.setWindow(rs.getBoolean("is_window"));
        seat.setAisle(rs.getBoolean("is_aisle"));
        seat.setHasExtraLegroom(rs.getBoolean("has_extra_legroom"));
        seat.setReclineType(Seat.ReclineType.valueOf(rs.getString("recline_type")));
        seat.setExitRow(rs.getBoolean("is_exit_row"));
        seat.setBulkhead(rs.getBoolean("is_bulk_head"));
        seat.setSeatPriceAdjustment(rs.getBigDecimal("seat_price_adjustment"));
        seat.setDistanceFromWashroom(rs.getObject("distance_from_washroom") != null ? rs.getInt("distance_from_washroom") : null);
        seat.setDistanceFromGalley(rs.getObject("distance_from_galley") != null ? rs.getInt("distance_from_galley") : null);
        seat.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        seat.setUpdatedAt(rs.getTimestamp("updated_at") != null ? rs.getTimestamp("updated_at").toLocalDateTime() : null);
        return seat;
    }
}
