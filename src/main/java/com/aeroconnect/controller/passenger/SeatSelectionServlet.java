package com.aeroconnect.controller.passenger;

import com.aeroconnect.dao.BookingDAO;
import com.aeroconnect.dao.FlightDAO;
import com.aeroconnect.dao.FlightSeatInventoryDAO;
import com.aeroconnect.dao.SeatDAO;
import com.aeroconnect.model.Booking;
import com.aeroconnect.model.Flight;
import com.aeroconnect.model.User;
import com.aeroconnect.model.dto.SeatInfo;
import com.aeroconnect.model.dto.SeatRecommendation;
import com.aeroconnect.service.SeatSelectionService;
import com.aeroconnect.util.BookingReferenceUtil;
import com.aeroconnect.util.DatabaseUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.*;

/**
 * SeatSelectionServlet — mapped to /passenger/seats/*.
 *
 * PAGE endpoints (return HTML):
 *   GET  /passenger/seats/select?flightId=X&seatClass=Y&passengers=N&baseFare=P
 *        → renders seatSelection.jsp (interactive seat map)
 *
 * API endpoints (return JSON — called by seatSelection.js):
 *   GET  /passenger/seats/api?flightId=X               → seat map + availability
 *   GET  /passenger/seats/api/recommend?...            → smart recommendations
 *   POST /passenger/seats/api/hold                     → hold seats (10 min)
 *   POST /passenger/seats/api/release                  → release hold
 *   POST /passenger/seats/confirm                      → create booking + mark seats OCCUPIED
 */
public class SeatSelectionServlet extends HttpServlet {

    private static final Logger log = LoggerFactory.getLogger(SeatSelectionServlet.class);

    private final SeatDAO                seatDAO      = new SeatDAO();
    private final FlightSeatInventoryDAO inventoryDAO = new FlightSeatInventoryDAO();
    private final FlightDAO              flightDAO    = new FlightDAO();
    private final BookingDAO             bookingDAO   = new BookingDAO();
    private final SeatSelectionService   seatService  =
            new SeatSelectionService(seatDAO, inventoryDAO, flightDAO);

    // ================================================================== GET ==

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        User user = (User) req.getSession().getAttribute("loggedInUser");
        if (user == null) {
            resp.sendRedirect(req.getContextPath() + "/auth/login");
            return;
        }

        String path = req.getPathInfo(); // e.g. "/select", "/api", "/api/recommend"

        if (path == null || path.equals("/")) {
            // bare /passenger/seats — redirect to search
            resp.sendRedirect(req.getContextPath() + "/flights/search");
            return;
        }

        if (path.equals("/select")) {
            handleSeatPage(req, resp, user);
        } else if (path.equals("/api")) {
            handleApiSeatMap(req, resp);
        } else if (path.equals("/api/recommend")) {
            handleApiRecommend(req, resp);
        } else {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    // ================================================================= POST ==

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        User user = (User) req.getSession().getAttribute("loggedInUser");
        if (user == null) {
            sendJsonError(resp, HttpServletResponse.SC_UNAUTHORIZED, "Not authenticated");
            return;
        }

        String path = req.getPathInfo();

        try {
            if ("/api/hold".equals(path)) {
                handleApiHold(req, resp, user.getId());
            } else if ("/api/release".equals(path)) {
                handleApiRelease(req, resp, user.getId());
            } else if ("/confirm".equals(path)) {
                handleConfirmBooking(req, resp, user);
            } else {
                sendJsonError(resp, HttpServletResponse.SC_NOT_FOUND, "Unknown endpoint");
            }
        } catch (SQLException e) {
            log.error("DB error in SeatSelectionServlet", e);
            sendJsonError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Database error");
        }
    }

    // ===================================================== PAGE: /select =====

    /**
     * GET /passenger/seats/select?flightId=X&seatClass=Y&passengers=N&baseFare=P
     * Validates the pending booking from session, then renders seatSelection.jsp.
     */
    private void handleSeatPage(HttpServletRequest req, HttpServletResponse resp, User user)
            throws ServletException, IOException {

        HttpSession session = req.getSession();

        // Read from query params (set by BookingServlet redirect)
        String flightIdParam  = req.getParameter("flightId");
        String seatClassParam = req.getParameter("seatClass");
        String passengersParam = req.getParameter("passengers");
        String baseFareParam  = req.getParameter("baseFare");

        // Cross-check against session to prevent URL manipulation
        Object sessionFlightId = session.getAttribute("pendingFlightId");

        if (flightIdParam == null || sessionFlightId == null) {
            resp.sendRedirect(req.getContextPath() + "/flights/search");
            return;
        }

        try {
            long flightId     = Long.parseLong(flightIdParam);
            String seatClass  = (seatClassParam  != null) ? seatClassParam.toUpperCase() : "ECONOMY";
            int    passengers = (passengersParam  != null) ? Integer.parseInt(passengersParam) : 1;
            String baseFare   = (baseFareParam    != null) ? baseFareParam : "0";

            // Verify session matches URL (prevent CSRF / param tampering)
            if (!sessionFlightId.equals(flightId)) {
                log.warn("Session flightId {} != URL flightId {} for user {}", sessionFlightId, flightId, user.getEmail());
                resp.sendRedirect(req.getContextPath() + "/flights/search");
                return;
            }

            Optional<Flight> flightOpt = flightDAO.findById(flightId);
            if (flightOpt.isEmpty()) {
                resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Flight not found.");
                return;
            }

            req.setAttribute("flight",     flightOpt.get());
            req.setAttribute("seatClass",  seatClass);
            req.setAttribute("passengers", passengers);
            req.setAttribute("baseFare",   baseFare);
            req.setAttribute("flightId",   flightId);

            req.getRequestDispatcher("/WEB-INF/views/passenger/seatSelection.jsp")
               .forward(req, resp);

        } catch (NumberFormatException e) {
            resp.sendRedirect(req.getContextPath() + "/flights/search");
        }
    }

    // ===================================================== API: /api =========

    /**
     * GET /passenger/seats/api?flightId=X
     * Returns full seat map + availability as JSON (consumed by seatSelection.js).
     */
    private void handleApiSeatMap(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        String flightIdParam = req.getParameter("flightId");
        if (flightIdParam == null) {
            sendJsonError(resp, HttpServletResponse.SC_BAD_REQUEST, "Missing flightId");
            return;
        }

        try {
            long flightId = Long.parseLong(flightIdParam);
            Map<Long, SeatInfo> seatMap = seatService.getFlightSeatMap(flightId);

            if (seatMap.isEmpty()) {
                sendJsonError(resp, HttpServletResponse.SC_NOT_FOUND, "No seats found for this flight");
                return;
            }

            StringBuilder json = new StringBuilder("{\"success\":true,\"seats\":[");
            boolean first = true;
            for (SeatInfo s : seatMap.values()) {
                if (!first) json.append(",");
                first = false;
                json.append(toJson(s));
            }
            json.append("]}");

            writeJson(resp, json.toString());

        } catch (NumberFormatException e) {
            sendJsonError(resp, HttpServletResponse.SC_BAD_REQUEST, "Invalid flightId");
        }
    }

    /**
     * GET /passenger/seats/api/recommend?flightId=X&seatClass=Y&preferences=window,legroom&numSeats=N
     */
    private void handleApiRecommend(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        String flightIdParam    = req.getParameter("flightId");
        String seatClassParam   = req.getParameter("seatClass");
        String prefsParam       = req.getParameter("preferences");
        String numSeatsParam    = req.getParameter("numSeats");

        if (flightIdParam == null || seatClassParam == null || numSeatsParam == null) {
            sendJsonError(resp, HttpServletResponse.SC_BAD_REQUEST, "Missing parameters");
            return;
        }

        try {
            long flightId = Long.parseLong(flightIdParam);
            int  numSeats = Integer.parseInt(numSeatsParam);
            if (numSeats < 1 || numSeats > 9) {
                sendJsonError(resp, HttpServletResponse.SC_BAD_REQUEST, "numSeats must be 1-9");
                return;
            }

            Map<String, Boolean> prefs = parsePreferences(prefsParam);

            // Resolve aircraftId from flight
            Optional<Flight> flightOpt = flightDAO.findById(flightId);
            if (flightOpt.isEmpty()) {
                sendJsonError(resp, HttpServletResponse.SC_NOT_FOUND, "Flight not found");
                return;
            }
            long aircraftId = flightOpt.get().getAircraftId();

            List<SeatRecommendation> recs = seatService.recommendSeats(
                    flightId, aircraftId, seatClassParam.toUpperCase(), prefs, numSeats);

            StringBuilder json = new StringBuilder("{\"success\":true,\"recommendations\":[");
            boolean first = true;
            for (SeatRecommendation r : recs) {
                if (!first) json.append(",");
                first = false;
                json.append(String.format(
                        "{\"seatId\":%d,\"seatNumber\":\"%s\",\"score\":%d,\"reasons\":%s}",
                        r.getSeatId(), r.getSeatNumber(), r.getScore(),
                        toJsonStringArray(r.getReasons())));
            }
            json.append("]}");

            writeJson(resp, json.toString());

        } catch (NumberFormatException e) {
            sendJsonError(resp, HttpServletResponse.SC_BAD_REQUEST, "Invalid parameters");
        }
    }

    // ================================================== API: /api/hold =======

    /**
     * POST /passenger/seats/api/hold
     * Body: flightId, seatIds (comma-separated), numPassengers, seatClass
     */
    private void handleApiHold(HttpServletRequest req, HttpServletResponse resp, long userId)
            throws IOException, SQLException {

        String flightIdParam    = req.getParameter("flightId");
        String seatIdsParam     = req.getParameter("seatIds");
        String numPaxParam      = req.getParameter("numPassengers");
        String seatClassParam   = req.getParameter("seatClass");

        if (flightIdParam == null || seatIdsParam == null || numPaxParam == null || seatClassParam == null) {
            sendJsonError(resp, HttpServletResponse.SC_BAD_REQUEST, "Missing required parameters");
            return;
        }

        try {
            long         flightId     = Long.parseLong(flightIdParam);
            int          numPax       = Integer.parseInt(numPaxParam);
            List<Long>   seatIds      = parseSeatIds(seatIdsParam);
            String       seatClass    = seatClassParam.toUpperCase();

            if (seatIds.size() != numPax) {
                sendJsonError(resp, HttpServletResponse.SC_BAD_REQUEST,
                        "Select exactly " + numPax + " seat(s)");
                return;
            }

            if (!seatService.validateSeatSelection(flightId, seatIds, numPax, seatClass)) {
                sendJsonError(resp, HttpServletResponse.SC_CONFLICT,
                        "One or more selected seats are no longer available");
                return;
            }

            if (!seatService.holdSeats(flightId, seatIds, userId)) {
                sendJsonError(resp, HttpServletResponse.SC_CONFLICT,
                        "Could not hold seats — please try again");
                return;
            }

            BigDecimal upgradeCost = seatService.calculateSeatUpgradeCost(seatIds);
            writeJson(resp, String.format(
                    "{\"success\":true,\"holdId\":\"HOLD-%d-%d\",\"upgradeCost\":%.2f}",
                    flightId, userId, upgradeCost));

        } catch (NumberFormatException e) {
            sendJsonError(resp, HttpServletResponse.SC_BAD_REQUEST, "Invalid parameters");
        }
    }

    // ================================================ API: /api/release ======

    /**
     * POST /passenger/seats/api/release
     */
    private void handleApiRelease(HttpServletRequest req, HttpServletResponse resp, long userId)
            throws IOException, SQLException {

        String flightIdParam = req.getParameter("flightId");
        String seatIdsParam  = req.getParameter("seatIds");

        if (flightIdParam == null || seatIdsParam == null) {
            sendJsonError(resp, HttpServletResponse.SC_BAD_REQUEST, "Missing parameters");
            return;
        }

        try {
            long       flightId = Long.parseLong(flightIdParam);
            List<Long> seatIds  = parseSeatIds(seatIdsParam);
            seatService.releaseSeats(flightId, seatIds);
            writeJson(resp, "{\"success\":true}");
        } catch (NumberFormatException e) {
            sendJsonError(resp, HttpServletResponse.SC_BAD_REQUEST, "Invalid parameters");
        }
    }

    // ============================================= POST: /confirm =============

    /**
     * POST /passenger/seats/confirm
     * Called by seatSelection.js after user has held seats and clicks "Confirm & Book".
     * Validates seat selection server-side, stores confirmed seat IDs in session,
     * then returns JSON {success, redirectUrl} so JS can navigate to passenger details.
     *
     * NOTE: Does NOT create a booking here. Booking creation happens after payment.
     */
    private void handleConfirmBooking(HttpServletRequest req, HttpServletResponse resp, User user)
            throws IOException, SQLException {

        HttpSession session = req.getSession();

        // Read seat IDs from browser (held by user)
        String seatIdsParam = req.getParameter("seatIds");
        if (seatIdsParam == null || seatIdsParam.isBlank()) {
            sendJsonError(resp, HttpServletResponse.SC_BAD_REQUEST, "No seats selected");
            return;
        }

        // Pull validated booking intent from server-side session — never trust browser for these
        Long       flightId     = (Long)       session.getAttribute("pendingFlightId");
        String     seatClass    = (String)     session.getAttribute("pendingSeatClass");
        Integer    numPax       = (Integer)    session.getAttribute("pendingPassengers");
        BigDecimal basePrice    = (BigDecimal) session.getAttribute("pendingBasePrice");

        if (flightId == null || seatClass == null || numPax == null || basePrice == null) {
            sendJsonError(resp, HttpServletResponse.SC_BAD_REQUEST,
                    "Booking session expired. Please start over.");
            return;
        }

        List<Long> seatIds = parseSeatIds(seatIdsParam);

        if (seatIds.size() != numPax) {
            sendJsonError(resp, HttpServletResponse.SC_BAD_REQUEST,
                    "Please select exactly " + numPax + " seat(s)");
            return;
        }

        // Server-side validation: verify each seat exists and belongs to the right class
        for (Long seatId : seatIds) {
            Optional<com.aeroconnect.model.Seat> seat = seatDAO.findById(seatId);
            if (seat.isEmpty() || !seat.get().getSeatClass().name().equals(seatClass)) {
                sendJsonError(resp, HttpServletResponse.SC_BAD_REQUEST,
                        "Invalid seat selected for class " + seatClass);
                return;
            }
        }

        // Calculate upgrade cost server-side
        BigDecimal seatUpgrades = seatService.calculateSeatUpgradeCost(seatIds);

        // Calculate total price preview (final calculation happens at PaymentServlet)
        BigDecimal multiplier = switch (seatClass) {
            case "BUSINESS" -> new BigDecimal("1.8");
            case "FIRST"    -> new BigDecimal("2.5");
            default         -> BigDecimal.ONE;
        };
        BigDecimal baseFareTotal = basePrice.multiply(multiplier).multiply(BigDecimal.valueOf(numPax));
        BigDecimal totalPrice    = baseFareTotal.add(seatUpgrades);

        // Store confirmed seat IDs and pricing in session — passenger details form reads these
        session.setAttribute("confirmedSeatIds",    seatIds);
        session.setAttribute("confirmedSeatClass",  seatClass);
        session.setAttribute("seatUpgradeCost",     seatUpgrades);
        session.setAttribute("estimatedTotal",      totalPrice);

        log.info("User {} confirmed {} seats for flight {} — redirecting to passenger details",
                user.getEmail(), seatIds.size(), flightId);

        // Return JSON redirect instruction to JavaScript
        writeJson(resp, String.format(
                "{\"success\":true,\"redirectUrl\":\"%s/passenger/booking/passengers\"}",
                req.getContextPath()));
    }

    // ================================================================ UTILS ==

    private Map<String, Boolean> parsePreferences(String param) {
        Map<String, Boolean> map = new HashMap<>();
        if (param != null && !param.isBlank()) {
            for (String p : param.split(",")) {
                map.put(p.trim().toLowerCase(), true);
            }
        }
        return map;
    }

    private List<Long> parseSeatIds(String param) {
        List<Long> ids = new ArrayList<>();
        if (param != null && !param.isBlank()) {
            for (String s : param.split(",")) {
                try { ids.add(Long.parseLong(s.trim())); }
                catch (NumberFormatException ignored) {}
            }
        }
        return ids;
    }

    private String toJson(SeatInfo s) {
        return String.format(
                "{\"seatId\":%d,\"seatNumber\":\"%s\",\"class\":\"%s\",\"position\":\"%s\"," +
                "\"window\":%b,\"aisle\":%b,\"legroom\":%b,\"exitRow\":%b," +
                "\"status\":\"%s\",\"price\":%.2f," +
                "\"washroom\":%s,\"galley\":%s,\"recline\":\"%s\"}",
                s.getSeatId(), s.getSeatNumber(), s.getSeatClass(), s.getSeatPosition(),
                s.isWindow(), s.isAisle(), s.isHasExtraLegroom(), s.isExitRow(),
                s.getAvailabilityStatus(),
                s.getSeatPriceAdjustment() != null ? s.getSeatPriceAdjustment().doubleValue() : 0.0,
                s.getDistanceFromWashroom() != null ? s.getDistanceFromWashroom() : "null",
                s.getDistanceFromGalley()   != null ? s.getDistanceFromGalley()   : "null",
                s.getReclineType() != null ? s.getReclineType() : "STANDARD");
    }

    private String toJsonStringArray(List<String> list) {
        StringBuilder sb = new StringBuilder("[");
        boolean first = true;
        for (String s : list) {
            if (!first) sb.append(",");
            first = false;
            sb.append("\"").append(s.replace("\"", "\\\"")).append("\"");
        }
        return sb.append("]").toString();
    }

    private void writeJson(HttpServletResponse resp, String json) throws IOException {
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        try (PrintWriter out = resp.getWriter()) { out.print(json); }
    }

    private void sendJsonError(HttpServletResponse resp, int status, String msg) throws IOException {
        resp.setStatus(status);
        writeJson(resp, "{\"success\":false,\"error\":\"" + msg.replace("\"", "\\\"") + "\"}");
    }
}
