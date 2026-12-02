package com.aeroconnect.dao;

import com.aeroconnect.model.Aircraft;
import com.aeroconnect.util.DatabaseUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * AircraftDAO — read operations for the `aircraft` table.
 */
public class AircraftDAO {

    private static final Logger log = LoggerFactory.getLogger(AircraftDAO.class);

    private static final String SQL_FIND_ALL =
        "SELECT * FROM aircraft WHERE is_active = TRUE ORDER BY model ASC";

    private static final String SQL_FIND_BY_ID =
        "SELECT * FROM aircraft WHERE id = ?";

    public List<Aircraft> findAll() {
        List<Aircraft> list = new ArrayList<>();
        try (Connection conn = DatabaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_ALL);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) {
            log.error("findAll() failed", e);
        }
        return list;
    }

    public Optional<Aircraft> findById(long id) {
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

    private static Aircraft mapRow(ResultSet rs) throws SQLException {
        Aircraft a = new Aircraft();
        a.setId(rs.getLong("id"));
        a.setRegistration(rs.getString("registration"));
        a.setModel(rs.getString("model"));
        a.setManufacturer(rs.getString("manufacturer"));
        a.setTotalSeats(rs.getInt("total_seats"));
        a.setEconomySeats(rs.getInt("economy_seats"));
        a.setBusinessSeats(rs.getInt("business_seats"));
        a.setFirstClassSeats(rs.getInt("first_class_seats"));
        a.setActive(rs.getBoolean("is_active"));
        return a;
    }
}
