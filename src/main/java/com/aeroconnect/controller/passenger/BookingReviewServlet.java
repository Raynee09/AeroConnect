package com.aeroconnect.controller.passenger;

import com.aeroconnect.dao.FlightDAO;
import com.aeroconnect.dao.SeatDAO;
import com.aeroconnect.model.Flight;
import com.aeroconnect.model.PassengerInfo;
import com.aeroconnect.model.Seat;
import com.aeroconnect.model.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * BookingReviewServlet — GET /passenger/booking/review
 *
 * Displays a full booking summary (flight, seats, passengers, price breakdown)
 * before the user proceeds to payment.
 *
 * Session attributes read:
 *   pendingFlightId          Long
 *   pendingSeatClass         String
 *   pendingPassengers        Integer
 *   pendingBasePrice         BigDecimal
 *   confirmedSeatIds         List<Long>
 *   seatUpgradeCost          BigDecimal
 *   estimatedTotal           BigDecimal
 *   pendingPassengerDetails  List<PassengerInfo>
 */
public class BookingReviewServlet extends HttpServlet {

    private static final Logger log = LoggerFactory.getLogger(BookingReviewServlet.class);
    private final FlightDAO flightDAO = new FlightDAO();
    private final SeatDAO   seatDAO   = new SeatDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("loggedInUser") == null) {
            resp.sendRedirect(req.getContextPath() + "/auth/login");
            return;
        }

        // Pull all pending booking data from session
        Long       flightId     = (Long)       session.getAttribute("pendingFlightId");
        String     seatClass    = (String)     session.getAttribute("pendingSeatClass");
        Integer    numPax       = (Integer)    session.getAttribute("pendingPassengers");
        BigDecimal basePrice    = (BigDecimal) session.getAttribute("pendingBasePrice");
        BigDecimal upgradesCost = (BigDecimal) session.getAttribute("seatUpgradeCost");
        BigDecimal totalPrice   = (BigDecimal) session.getAttribute("estimatedTotal");

        @SuppressWarnings("unchecked")
        List<Long> seatIds = (List<Long>) session.getAttribute("confirmedSeatIds");

        @SuppressWarnings("unchecked")
        List<PassengerInfo> passengers = (List<PassengerInfo>) session.getAttribute("pendingPassengerDetails");

        // Guard: all required session data must be present
        if (flightId == null || seatIds == null || passengers == null) {
            log.warn("Review page accessed with incomplete session — redirecting to search");
            resp.sendRedirect(req.getContextPath() + "/flights/search");
            return;
        }

        // Load flight
        Optional<Flight> flightOpt = flightDAO.findById(flightId);
        if (flightOpt.isEmpty()) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Flight not found.");
            return;
        }

        // Load seat details and attach to passengers for display
        List<Seat> seats = new ArrayList<>();
        for (Long seatId : seatIds) {
            seatDAO.findById(seatId).ifPresent(seats::add);
        }

        // Build class multiplier display label
        String multiplierLabel = switch (seatClass != null ? seatClass : "ECONOMY") {
            case "BUSINESS" -> "× 1.8 (Business)";
            case "FIRST"    -> "× 2.5 (First Class)";
            default         -> "× 1.0 (Economy)";
        };

        // Calculate base fare component
        BigDecimal mult = switch (seatClass != null ? seatClass : "ECONOMY") {
            case "BUSINESS" -> new BigDecimal("1.8");
            case "FIRST"    -> new BigDecimal("2.5");
            default         -> BigDecimal.ONE;
        };
        BigDecimal baseFareTotal = (basePrice != null && numPax != null)
                ? basePrice.multiply(mult).multiply(BigDecimal.valueOf(numPax))
                : BigDecimal.ZERO;

        req.setAttribute("flight",          flightOpt.get());
        req.setAttribute("seatClass",       seatClass);
        req.setAttribute("numPassengers",   numPax);
        req.setAttribute("seats",           seats);
        req.setAttribute("passengers",      passengers);
        req.setAttribute("baseFarePerSeat", basePrice);
        req.setAttribute("baseFareTotal",   baseFareTotal);
        req.setAttribute("upgradesCost",    upgradesCost != null ? upgradesCost : BigDecimal.ZERO);
        req.setAttribute("totalPrice",      totalPrice   != null ? totalPrice   : baseFareTotal);
        req.setAttribute("multiplierLabel", multiplierLabel);

        req.getRequestDispatcher("/WEB-INF/views/passenger/bookingReview.jsp").forward(req, resp);
    }
}
