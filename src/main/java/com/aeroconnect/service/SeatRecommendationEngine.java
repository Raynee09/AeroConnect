package com.aeroconnect.service;

import com.aeroconnect.dao.SeatDAO;
import com.aeroconnect.dao.FlightSeatInventoryDAO;
import com.aeroconnect.model.Seat;
import com.aeroconnect.model.FlightSeatInventory;
import com.aeroconnect.model.dto.SeatInfo;
import com.aeroconnect.model.dto.SeatRecommendation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.stream.Collectors;

/**
 * SeatRecommendationEngine — scores and ranks seats based on passenger preferences.
 *
 * Scoring Algorithm:
 * Each available seat is scored on a 0-100 scale based on:
 * - Seat position (window, aisle, middle)
 * - Legroom (standard vs. extra)
 * - Recline type
 * - Location (front vs. rear, quiet zones)
 * - Price compatibility
 * - Special features (exit row, bulkhead)
 *
 * Weights are configurable. Only AVAILABLE seats are scored.
 */
public class SeatRecommendationEngine {

    private static final Logger log = LoggerFactory.getLogger(SeatRecommendationEngine.class);

    // ---- Configurable Scoring Weights ----
    // Adjust these to tune recommendation behavior

    private static final int WINDOW_BONUS        = 30;   // Prefer window seats
    private static final int AISLE_BONUS         = 15;   // Prefer aisle for easy access
    private static final int EXTRA_LEGROOM_BONUS = 25;   // Prioritize comfort
    private static final int QUIET_LOCATION      = 20;   // Away from galley/washroom
    private static final int FRONT_OF_PLANE      = 15;   // Prefer early deplaning
    private static final int REAR_OF_PLANE       = 5;    // Slightly prefer rear
    private static final int EXIT_ROW_BONUS      = 10;   // Exit rows have more legroom
    private static final int BUDGET_COMPATIBLE   = 10;   // No expensive upgrades

    private final SeatDAO seatDAO;
    private final FlightSeatInventoryDAO inventoryDAO;

    public SeatRecommendationEngine(SeatDAO seatDAO, FlightSeatInventoryDAO inventoryDAO) {
        this.seatDAO = seatDAO;
        this.inventoryDAO = inventoryDAO;
    }

    /**
     * Scores and recommends seats for a passenger.
     *
     * @param flightId      Flight ID
     * @param aircraftId    Aircraft ID
     * @param seatClass     Requested seat class (ECONOMY, BUSINESS, FIRST)
     * @param preferences   Preference map (e.g., {"window": true, "legroom": true, "quiet": true})
     * @param numSeats      Number of seats needed
     * @param totalRows     Total rows in aircraft (for front/rear calculation)
     * @return              Top 3-5 recommendations with scoring details
     */
    public List<SeatRecommendation> recommendSeats(
            long flightId,
            long aircraftId,
            String seatClass,
            Map<String, Boolean> preferences,
            int numSeats,
            int totalRows) {

        // Get all available seats for this flight
        List<FlightSeatInventory> availableInventory = inventoryDAO.getAvailableSeatsForFlight(flightId);

        // Get seat metadata
        List<Seat> allSeats = seatDAO.findByAircraftAndClass(aircraftId, seatClass);

        // Filter to only available seats and convert to SeatInfo
        Set<Long> availableSeatIds = availableInventory.stream()
                .map(FlightSeatInventory::getSeatId)
                .collect(Collectors.toSet());

        List<Seat> availableSeats = allSeats.stream()
                .filter(s -> availableSeatIds.contains(s.getId()))
                .collect(Collectors.toList());

        // Score each available seat
        List<SeatRecommendation> scored = new ArrayList<>();
        for (Seat seat : availableSeats) {
            int score = scoreSeat(seat, preferences, totalRows);
            SeatRecommendation rec = new SeatRecommendation(seat.getId(), seat.getSeatNumber(), score, null);

            // Add reasons
            addReasons(rec, seat, preferences);

            scored.add(rec);
        }

        // Sort by score (descending) and return top numSeats * 2 (to give options)
        int recommendCount = Math.min(Math.max(numSeats + 2, 3), 5); // Return 3-5 seats
        return scored.stream()
                .sorted((a, b) -> Integer.compare(b.getScore(), a.getScore()))
                .limit(recommendCount)
                .collect(Collectors.toList());
    }

    /**
     * Scores a single seat based on preferences.
     *
     * @param seat          Seat object
     * @param preferences   User preferences
     * @param totalRows     Total rows in aircraft
     * @return              Score 0-100
     */
    private int scoreSeat(Seat seat, Map<String, Boolean> preferences, int totalRows) {
        int score = 50; // Base score

        // Apply window/aisle preferences
        if (preferences.getOrDefault("window", false) && seat.isWindow()) {
            score += WINDOW_BONUS;
        }
        if (preferences.getOrDefault("aisle", false) && seat.isAisle()) {
            score += AISLE_BONUS;
        }

        // Penalize middle seats if not preferred
        if (!preferences.getOrDefault("middle", false) && !seat.isWindow() && !seat.isAisle()) {
            score -= 15;
        }

        // Extra legroom preference
        if (preferences.getOrDefault("legroom", false) && seat.hasExtraLegroom()) {
            score += EXTRA_LEGROOM_BONUS;
        }

        // Quiet location (away from galley and washroom)
        if (preferences.getOrDefault("quiet", false)) {
            Integer distGalley = seat.getDistanceFromGalley();
            Integer distWash = seat.getDistanceFromWashroom();

            if (distGalley != null && distGalley > 5) score += QUIET_LOCATION / 2;
            if (distWash != null && distWash > 5) score += QUIET_LOCATION / 2;

            // Penalize seats too close to facilities
            if (distGalley != null && distGalley < 3) score -= 10;
            if (distWash != null && distWash < 3) score -= 10;
        }

        // Front vs. Rear preference
        int rowNum = seat.getRowNumber();
        if (preferences.getOrDefault("front", false) && rowNum <= totalRows / 3) {
            score += FRONT_OF_PLANE;
        }
        if (preferences.getOrDefault("rear", false) && rowNum >= (2 * totalRows / 3)) {
            score += REAR_OF_PLANE;
        }

        // Exit row (extra legroom)
        if (seat.isExitRow()) {
            score += EXIT_ROW_BONUS;
        }

        // Price consideration
        if (preferences.getOrDefault("lowPrice", false)) {
            if (seat.getSeatPriceAdjustment() == null || seat.getSeatPriceAdjustment().signum() <= 0) {
                score += BUDGET_COMPATIBLE;
            } else {
                score -= 10; // Penalize premium seats
            }
        }

        // Recline restrictions
        if (seat.getReclineType() == Seat.ReclineType.NONE) {
            score -= 5; // Slightly less desirable
        }

        return Math.max(0, Math.min(100, score)); // Clamp 0-100
    }

    /**
     * Adds human-readable reasons why a seat was recommended.
     */
    private void addReasons(SeatRecommendation rec, Seat seat, Map<String, Boolean> preferences) {
        if (seat.isWindow() && preferences.getOrDefault("window", false)) {
            rec.addReason("Window seat");
        }
        if (seat.isAisle() && preferences.getOrDefault("aisle", false)) {
            rec.addReason("Aisle access");
        }
        if (seat.hasExtraLegroom() && preferences.getOrDefault("legroom", false)) {
            rec.addReason("Extra legroom");
        }
        if (seat.isExitRow()) {
            rec.addReason("Exit row");
        }
        if (preferences.getOrDefault("quiet", false)) {
            if ((seat.getDistanceFromGalley() != null && seat.getDistanceFromGalley() > 5) ||
                    (seat.getDistanceFromWashroom() != null && seat.getDistanceFromWashroom() > 5)) {
                rec.addReason("Away from galley/washroom");
            }
        }
        if ((seat.getSeatPriceAdjustment() == null || seat.getSeatPriceAdjustment().signum() <= 0) &&
                preferences.getOrDefault("lowPrice", false)) {
            rec.addReason("No extra fees");
        }
        if (rec.getReasons().isEmpty()) {
            rec.addReason("Good availability");
        }
    }
}
