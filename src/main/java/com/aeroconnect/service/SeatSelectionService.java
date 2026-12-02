package com.aeroconnect.service;

import com.aeroconnect.dao.SeatDAO;
import com.aeroconnect.dao.FlightSeatInventoryDAO;
import com.aeroconnect.dao.FlightDAO;
import com.aeroconnect.model.Seat;
import com.aeroconnect.model.Flight;
import com.aeroconnect.model.FlightSeatInventory;
import com.aeroconnect.model.dto.AircraftLayout;
import com.aeroconnect.model.dto.SeatInfo;
import com.aeroconnect.model.dto.SeatRecommendation;
import com.aeroconnect.model.dto.PriceBreakdown;
import com.aeroconnect.util.DatabaseUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.*;
import java.util.stream.Collectors;

/**
 * SeatSelectionService — orchestrates seat selection, recommendations, and booking.
 * Handles business logic including:
 * - Generating aircraft seat layouts
 * - Getting seat availability for a flight
 * - Recommending seats based on preferences
 * - Holding seats temporarily
 * - Confirming seat bookings
 * - Calculating seat upgrade pricing
 */
public class SeatSelectionService {

    private static final Logger log = LoggerFactory.getLogger(SeatSelectionService.class);

    private final SeatDAO seatDAO;
    private final FlightSeatInventoryDAO inventoryDAO;
    private final FlightDAO flightDAO;
    private final SeatRecommendationEngine recommendationEngine;

    // Hold duration in minutes
    private static final int HOLD_DURATION_MINUTES = 10;

    public SeatSelectionService(SeatDAO seatDAO, FlightSeatInventoryDAO inventoryDAO, FlightDAO flightDAO) {
        this.seatDAO = seatDAO;
        this.inventoryDAO = inventoryDAO;
        this.flightDAO = flightDAO;
        this.recommendationEngine = new SeatRecommendationEngine(seatDAO, inventoryDAO);
    }

    /**
     * Gets the aircraft layout (structure: rows, columns, seat arrangement).
     * Determines layout type (3-3, 2-3-2, etc.) from aircraft type.
     * NOTE: parameter is aircraftId (NOT flightId).
     */
    public AircraftLayout getAircraftLayout(long aircraftId) {
        // Find any flight that uses this aircraft so we can read aircraft metadata
        // We search flights for one that has this aircraft_id
        Optional<Flight> flight = flightDAO.findByAircraftId(aircraftId);
        if (flight.isEmpty()) {
            log.warn("No flight found for aircraftId: {}", aircraftId);
            return null;
        }

        Flight f = flight.get();
        if (f.getAircraft() == null) {
            log.warn("Aircraft object null for flight ID: {}", aircraftId);
            return null;
        }

        int totalSeats = f.getAircraft().getTotalSeats();
        String model = f.getAircraft().getModel();

        // Determine layout type from aircraft model
        AircraftLayout layout = new AircraftLayout(f.getAircraftId(), model, f.getAircraft().getManufacturer(), 1);

        // Example layout patterns (can be extended)
        if (model.contains("737") || model.contains("A320")) {
            // 3-3 layout (6 seats per row)
            layout.setLayoutType("3-3");
            layout.setSeatsPerRow(6);
            int totalRows = (totalSeats + 5) / 6; // Round up
            layout.setTotalRows(totalRows);
        } else if (model.contains("777")) {
            // 3-3-3 layout (9 seats per row for 777, but often 2-5-2)
            layout.setLayoutType("2-5-2");
            layout.setSeatsPerRow(9);
            int totalRows = (totalSeats + 8) / 9; // Round up
            layout.setTotalRows(totalRows);
        } else {
            // Default: estimate
            layout.setLayoutType("3-3");
            layout.setSeatsPerRow(6);
            int totalRows = (totalSeats + 5) / 6;
            layout.setTotalRows(totalRows);
        }

        // Build 2D seat map
        buildSeatMap(layout, f.getAircraftId());

        return layout;
    }

    /**
     * Builds the 2D seat map for an aircraft layout.
     */
    private void buildSeatMap(AircraftLayout layout, long aircraftId) {
        List<Seat> allSeats = seatDAO.findByAircraft(aircraftId);

        // Map seat numbers to seat objects for quick lookup
        Map<String, Seat> seatMap = new HashMap<>();
        for (Seat s : allSeats) {
            seatMap.put(s.getSeatNumber(), s);
        }

        // Create 2D array
        int rows = layout.getTotalRows();
        int cols = layout.getSeatsPerRow();
        Long[][] map = new Long[rows][cols];

        // Populate from seat numbers
        char[] seatLetters = {'A', 'B', 'C', 'D', 'E', 'F', 'G', 'H', 'J'}; // Skip 'I'

        for (Seat seat : allSeats) {
            int rowNum = seat.getRowNumber();
            if (rowNum > 0 && rowNum <= rows) {
                String letter = seat.getSeatLetter();
                int colNum = -1;
                for (int i = 0; i < seatLetters.length; i++) {
                    if (seatLetters[i] == letter.charAt(0)) {
                        colNum = i;
                        break;
                    }
                }
                if (colNum >= 0 && colNum < cols) {
                    map[rowNum - 1][colNum] = seat.getId();
                }
            }
        }

        layout.setSeatMap(map);
    }

    /**
     * Gets flight seat map with current availability and passenger preferences.
     * Returns SeatInfo for each seat.
     * AUTO-SEEDS flight_seat_inventory if no rows exist for this flight yet.
     */
    public Map<Long, SeatInfo> getFlightSeatMap(long flightId) {
        Map<Long, SeatInfo> map = new LinkedHashMap<>();

        // Get all seats and inventory for this flight
        Optional<Flight> flightOpt = flightDAO.findById(flightId);
        if (flightOpt.isEmpty()) {
            log.warn("Flight not found: {}", flightId);
            return map;
        }

        Flight flight = flightOpt.get();

        // Auto-seed inventory if it has never been populated for this flight
        List<FlightSeatInventory> inventory = inventoryDAO.getSeatsForFlight(flightId);
        if (inventory.isEmpty()) {
            log.info("No inventory rows for flight {} — auto-seeding from aircraft seats", flightId);
            ensureInventorySeeded(flightId, flight.getAircraftId());
            inventory = inventoryDAO.getSeatsForFlight(flightId);
        }

        List<Seat> allSeats = seatDAO.findByAircraft(flight.getAircraftId());

        Map<Long, FlightSeatInventory> inventoryMap = inventory.stream()
                .collect(Collectors.toMap(FlightSeatInventory::getSeatId, inv -> inv));

        for (Seat seat : allSeats) {
            SeatInfo info = new SeatInfo();
            info.setSeatId(seat.getId());
            info.setSeatNumber(seat.getSeatNumber());
            info.setSeatClass(seat.getSeatClass().name());
            info.setSeatPosition(seat.getSeatPosition());
            info.setWindow(seat.isWindow());
            info.setAisle(seat.isAisle());
            info.setHasExtraLegroom(seat.hasExtraLegroom());
            info.setReclineType(seat.getReclineType().name());
            info.setExitRow(seat.isExitRow());
            info.setBulkhead(seat.isBulkhead());
            info.setSeatPriceAdjustment(seat.getSeatPriceAdjustment());
            info.setDistanceFromWashroom(seat.getDistanceFromWashroom());
            info.setDistanceFromGalley(seat.getDistanceFromGalley());

            // Set availability status
            FlightSeatInventory inv = inventoryMap.get(seat.getId());
            if (inv != null) {
                info.setAvailabilityStatus(inv.getAvailabilityStatus().name());
                if (inv.getHoldExpiresAt() != null) {
                    info.setHoldExpiresAt(inv.getHoldExpiresAt().toString());
                }
            } else {
                info.setAvailabilityStatus("AVAILABLE");
            }

            // TODO: Set nearby infant/pet indicators if seat_preferences data available

            map.put(seat.getId(), info);
        }

        return map;
    }

    /**
     * Gets available seats of a specific class for a flight.
     */
    public List<SeatInfo> getAvailableSeatsForClass(long flightId, long aircraftId, String seatClass) {
        List<Seat> seatsOfClass = seatDAO.findByAircraftAndClass(aircraftId, seatClass);
        List<FlightSeatInventory> available = inventoryDAO.getAvailableSeatsForFlight(flightId);

        Set<Long> availableSeatIds = available.stream()
                .map(FlightSeatInventory::getSeatId)
                .collect(Collectors.toSet());

        return seatsOfClass.stream()
                .filter(s -> availableSeatIds.contains(s.getId()))
                .map(this::seatToSeatInfo)
                .collect(Collectors.toList());
    }

    /**
     * Recommends seats based on passenger preferences.
     */
    public List<SeatRecommendation> recommendSeats(
            long flightId,
            long aircraftId,
            String seatClass,
            Map<String, Boolean> preferences,
            int numSeats) {

        // Get aircraft layout to determine row count
        AircraftLayout layout = getAircraftLayout(flightId);
        int totalRows = layout != null ? layout.getTotalRows() : 20; // Default fallback

        return recommendationEngine.recommendSeats(
                flightId,
                aircraftId,
                seatClass,
                preferences,
                numSeats,
                totalRows);
    }

    /**
     * Validates seat selection for a booking.
     * Accepts AVAILABLE seats (for initial hold) or HOLD seats (for confirm step).
     */
    public boolean validateSeatSelection(long flightId, List<Long> seatIds, int numPassengers, String seatClass) {
        // Check count matches
        if (seatIds.size() != numPassengers) {
            log.warn("Seat count ({}) != passenger count ({})", seatIds.size(), numPassengers);
            return false;
        }

        // Check all seats exist and are of correct class
        for (Long seatId : seatIds) {
            Optional<Seat> seat = seatDAO.findById(seatId);
            if (seat.isEmpty()) {
                log.warn("Seat not found: {}", seatId);
                return false;
            }
            if (!seat.get().getSeatClass().name().equals(seatClass.toUpperCase())) {
                log.warn("Seat {} is not in class {}", seatId, seatClass);
                return false;
            }
        }

        // Accept AVAILABLE or valid HOLD (not yet expired) — HOLD means the user held it themselves
        for (Long seatId : seatIds) {
            Optional<FlightSeatInventory> inv = inventoryDAO.findByFlightAndSeat(flightId, seatId);
            if (inv.isEmpty()) {
                log.warn("No inventory record for seat {} on flight {}", seatId, flightId);
                return false;
            }
            FlightSeatInventory i = inv.get();
            boolean ok = i.isAvailable()
                    || (i.getAvailabilityStatus() == FlightSeatInventory.AvailabilityStatus.HOLD
                        && i.isHoldValid());
            if (!ok) {
                log.warn("Seat {} on flight {} not available (status={})", seatId, flightId,
                        i.getAvailabilityStatus());
                return false;
            }
        }

        return true;
    }

    /**
     * Calculates total seat upgrade pricing.
     */
    public BigDecimal calculateSeatUpgradeCost(List<Long> seatIds) {
        BigDecimal total = BigDecimal.ZERO;

        for (Long seatId : seatIds) {
            Optional<Seat> seat = seatDAO.findById(seatId);
            if (seat.isPresent() && seat.get().getSeatPriceAdjustment() != null) {
                total = total.add(seat.get().getSeatPriceAdjustment());
            }
        }

        return total;
    }

    /**
     * CRITICAL: Holds a set of seats atomically.
     * Must succeed for ALL seats or NONE (all-or-nothing semantics).
     */
    public boolean holdSeats(long flightId, List<Long> seatIds, long userId) throws SQLException {
        Connection conn = DatabaseUtil.getConnection();
        try {
            conn.setAutoCommit(false);
            conn.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);

            for (Long seatId : seatIds) {
                boolean held = inventoryDAO.holdSeat(conn, flightId, seatId, userId, HOLD_DURATION_MINUTES);
                if (!held) {
                    conn.rollback();
                    log.warn("Failed to hold seat {} on flight {}", seatId, flightId);
                    return false;
                }
            }

            conn.commit();
            log.info("Successfully held {} seats on flight {}", seatIds.size(), flightId);
            return true;

        } catch (SQLException e) {
            conn.rollback();
            log.error("Error holding seats on flight {}: {}", flightId, e.getMessage());
            throw e;
        } finally {
            DatabaseUtil.closeQuietly(conn);
        }
    }

    /**
     * Releases held seats.
     */
    public boolean releaseSeats(long flightId, List<Long> seatIds) throws SQLException {
        Connection conn = DatabaseUtil.getConnection();
        try {
            conn.setAutoCommit(false);

            for (Long seatId : seatIds) {
                inventoryDAO.releaseSeat(conn, flightId, seatId);
            }

            conn.commit();
            log.info("Released {} seats on flight {}", seatIds.size(), flightId);
            return true;

        } catch (SQLException e) {
            conn.rollback();
            log.error("Error releasing seats on flight {}: {}", flightId, e.getMessage());
            throw e;
        } finally {
            DatabaseUtil.closeQuietly(conn);
        }
    }

    /**
     * CRITICAL: Confirms seat booking atomically.
     * Converts HOLD/AVAILABLE seats to OCCUPIED.
     */
    public boolean confirmSeatBooking(long flightId, long bookingId, List<Long> seatIds, long userId) throws SQLException {
        Connection conn = DatabaseUtil.getConnection();
        try {
            conn.setAutoCommit(false);
            conn.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);

            for (Long seatId : seatIds) {
                boolean confirmed = inventoryDAO.confirmSeatBooking(conn, flightId, seatId, userId);
                if (!confirmed) {
                    conn.rollback();
                    log.warn("Failed to confirm seat {} on flight {}", seatId, flightId);
                    return false;
                }
            }

            conn.commit();
            log.info("Confirmed {} seats for booking {}", seatIds.size(), bookingId);
            return true;

        } catch (SQLException e) {
            conn.rollback();
            log.error("Error confirming seats for booking {}: {}", bookingId, e.getMessage());
            throw e;
        } finally {
            DatabaseUtil.closeQuietly(conn);
        }
    }

    /**
     * Cleans up expired holds (should be called periodically).
     */
    public int expireStaleHolds() {
        return inventoryDAO.expireStaleHolds();
    }

    // ---- private helpers ----

    /**
     * Auto-seeds flight_seat_inventory for a flight if no rows exist.
     * This handles flights created before the migration was applied, or new flights
     * added without a corresponding inventory population step.
     * Uses INSERT IGNORE so it is safe to call multiple times concurrently.
     */
    private void ensureInventorySeeded(long flightId, long aircraftId) {
        final String sql =
            "INSERT IGNORE INTO flight_seat_inventory (flight_id, seat_id, availability_status) " +
            "SELECT ?, s.id, 'AVAILABLE' FROM seats s WHERE s.aircraft_id = ?";
        try (Connection conn = DatabaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, flightId);
            ps.setLong(2, aircraftId);
            int inserted = ps.executeUpdate();
            log.info("Auto-seeded {} inventory rows for flight {}", inserted, flightId);
        } catch (SQLException e) {
            log.error("ensureInventorySeeded(flightId={}, aircraftId={}) failed", flightId, aircraftId, e);
        }
    }

    private SeatInfo seatToSeatInfo(Seat seat) {
        SeatInfo info = new SeatInfo();
        info.setSeatId(seat.getId());
        info.setSeatNumber(seat.getSeatNumber());
        info.setSeatClass(seat.getSeatClass().name());
        info.setSeatPosition(seat.getSeatPosition());
        info.setWindow(seat.isWindow());
        info.setAisle(seat.isAisle());
        info.setHasExtraLegroom(seat.hasExtraLegroom());
        info.setReclineType(seat.getReclineType().name());
        info.setExitRow(seat.isExitRow());
        info.setBulkhead(seat.isBulkhead());
        info.setSeatPriceAdjustment(seat.getSeatPriceAdjustment());
        return info;
    }
}
