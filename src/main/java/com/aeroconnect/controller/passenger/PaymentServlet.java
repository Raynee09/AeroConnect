package com.aeroconnect.controller.passenger;

import com.aeroconnect.dao.*;
import com.aeroconnect.model.*;
import com.aeroconnect.service.SeatSelectionService;
import com.aeroconnect.util.BookingReferenceUtil;
import com.aeroconnect.util.DatabaseUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * PaymentServlet — /passenger/booking/pay
 *
 * GET  → renders payment.jsp (simulated card form)
 * POST → processes simulated payment, then atomically:
 *           1. confirms seats in flight_seat_inventory (HOLD/AVAILABLE → OCCUPIED)
 *           2. decrements flight available-seat counters
 *           3. inserts booking record (CONFIRMED)
 *           4. inserts booking_seats rows with passenger names
 *           5. inserts passenger_details rows
 *           6. inserts payments row (COMPLETED)
 *        On success: clears booking session attrs, redirects to booking detail.
 *        On failure: rolls back everything, re-shows payment form with error.
 *
 * Session attributes read:
 *   loggedInUser             User
 *   pendingFlightId          Long
 *   pendingSeatClass         String
 *   pendingPassengers        Integer
 *   pendingBasePrice         BigDecimal
 *   confirmedSeatIds         List<Long>
 *   seatUpgradeCost          BigDecimal
 *   estimatedTotal           BigDecimal
 *   pendingPassengerDetails  List<PassengerInfo>
 */
public class PaymentServlet extends HttpServlet {

    private static final Logger log = LoggerFactory.getLogger(PaymentServlet.class);

    private final FlightDAO              flightDAO    = new FlightDAO();
    private final BookingDAO             bookingDAO   = new BookingDAO();
    private final PassengerInfoDAO       passengerDAO = new PassengerInfoDAO();
    private final PaymentDAO             paymentDAO   = new PaymentDAO();
    private final FlightSeatInventoryDAO inventoryDAO = new FlightSeatInventoryDAO();
    private final SeatDAO                seatDAO      = new SeatDAO();
    private final SeatSelectionService   seatService  =
            new SeatSelectionService(seatDAO, inventoryDAO, flightDAO);

    // ------------------------------------------------------------------ GET --

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("loggedInUser") == null) {
            resp.sendRedirect(req.getContextPath() + "/auth/login");
            return;
        }

        // Guard: need passengers + seats in session
        if (session.getAttribute("pendingPassengerDetails") == null
                || session.getAttribute("confirmedSeatIds") == null) {
            resp.sendRedirect(req.getContextPath() + "/flights/search");
            return;
        }

        BigDecimal total = (BigDecimal) session.getAttribute("estimatedTotal");
        req.setAttribute("totalPrice", total != null ? total : BigDecimal.ZERO);
        req.getRequestDispatcher("/WEB-INF/views/passenger/payment.jsp").forward(req, resp);
    }

    // ----------------------------------------------------------------- POST --

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("loggedInUser") == null) {
            resp.sendRedirect(req.getContextPath() + "/auth/login");
            return;
        }

        User user = (User) session.getAttribute("loggedInUser");

        // ---- 1. Collect + validate payment form inputs ----
        String cardName    = req.getParameter("cardName");
        String cardNumber  = req.getParameter("cardNumber");
        String expiry      = req.getParameter("expiry");
        String cvv         = req.getParameter("cvv");
        String methodStr   = req.getParameter("paymentMethod");

        String cardError = validateCard(cardName, cardNumber, expiry, cvv);
        if (cardError != null) {
            BigDecimal total = (BigDecimal) session.getAttribute("estimatedTotal");
            req.setAttribute("totalPrice", total != null ? total : BigDecimal.ZERO);
            req.setAttribute("error", cardError);
            req.getRequestDispatcher("/WEB-INF/views/passenger/payment.jsp").forward(req, resp);
            return;
        }

        // Simulate payment failure for specific test card
        if (cardNumber != null && cardNumber.replace(" ", "").equals("4000000000000002")) {
            BigDecimal total = (BigDecimal) session.getAttribute("estimatedTotal");
            req.setAttribute("totalPrice", total != null ? total : BigDecimal.ZERO);
            req.setAttribute("error",
                "Payment declined. Your card was declined (test card 4000...0002). " +
                "Use test card 4111 1111 1111 1111 to succeed.");
            req.getRequestDispatcher("/WEB-INF/views/passenger/payment.jsp").forward(req, resp);
            return;
        }

        // ---- 2. Pull booking data from session ----
        Long       flightId     = (Long)       session.getAttribute("pendingFlightId");
        String     seatClass    = (String)     session.getAttribute("pendingSeatClass");
        Integer    numPax       = (Integer)    session.getAttribute("pendingPassengers");
        BigDecimal basePrice    = (BigDecimal) session.getAttribute("pendingBasePrice");
        BigDecimal seatUpgrades = (BigDecimal) session.getAttribute("seatUpgradeCost");
        BigDecimal totalPrice   = (BigDecimal) session.getAttribute("estimatedTotal");

        @SuppressWarnings("unchecked")
        List<Long> seatIds = (List<Long>) session.getAttribute("confirmedSeatIds");

        @SuppressWarnings("unchecked")
        List<PassengerInfo> passengers =
                (List<PassengerInfo>) session.getAttribute("pendingPassengerDetails");

        if (flightId == null || seatIds == null || passengers == null
                || seatClass == null || numPax == null || basePrice == null) {
            req.setAttribute("error", "Booking session expired. Please start over.");
            BigDecimal total = totalPrice != null ? totalPrice : BigDecimal.ZERO;
            req.setAttribute("totalPrice", total);
            req.getRequestDispatcher("/WEB-INF/views/passenger/payment.jsp").forward(req, resp);
            return;
        }

        // Recalculate total server-side — never trust session price blindly
        BigDecimal mult = switch (seatClass) {
            case "BUSINESS" -> new BigDecimal("1.8");
            case "FIRST"    -> new BigDecimal("2.5");
            default         -> BigDecimal.ONE;
        };
        BigDecimal serverTotal = basePrice.multiply(mult)
                                          .multiply(BigDecimal.valueOf(numPax))
                                          .add(seatUpgrades != null ? seatUpgrades : BigDecimal.ZERO);

        // ---- 3. Determine payment method ----
        Payment.Method payMethod;
        try {
            payMethod = Payment.Method.valueOf(
                    methodStr != null ? methodStr.toUpperCase() : "CREDIT_CARD");
        } catch (IllegalArgumentException e) {
            payMethod = Payment.Method.CREDIT_CARD;
        }

        // ---- 4. Atomic database transaction ----
        Connection conn = null;
        try {
            conn = DatabaseUtil.getConnection();
            conn.setAutoCommit(false);
            conn.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);

            // 4a. Confirm seats: HOLD/AVAILABLE → OCCUPIED (uses SELECT … FOR UPDATE internally)
            for (Long seatId : seatIds) {
                boolean ok = inventoryDAO.confirmSeatBooking(conn, flightId, seatId, user.getId());
                if (!ok) {
                    conn.rollback();
                    req.setAttribute("error",
                        "One or more of your held seats is no longer available. " +
                        "Please go back and re-select your seats.");
                    req.setAttribute("totalPrice", serverTotal);
                    req.getRequestDispatcher("/WEB-INF/views/passenger/payment.jsp")
                       .forward(req, resp);
                    return;
                }
            }

            // 4b. Decrement flight available-seat counters
            FlightDAO fdao = new FlightDAO();
            if (!fdao.decrementSeats(conn, flightId, seatClass, numPax)) {
                conn.rollback();
                req.setAttribute("error",
                    "Not enough seats available on this flight. Please start over.");
                req.setAttribute("totalPrice", serverTotal);
                req.getRequestDispatcher("/WEB-INF/views/passenger/payment.jsp")
                   .forward(req, resp);
                return;
            }

            // 4c. Insert booking record
            String reference = BookingReferenceUtil.generate();
            Booking booking  = new Booking();
            booking.setBookingReference(reference);
            booking.setUserId(user.getId());
            booking.setFlightId(flightId);
            booking.setSeatClass(Booking.SeatClass.valueOf(seatClass));
            booking.setNumPassengers(numPax);
            booking.setTotalPrice(serverTotal);
            booking.setStatus(Booking.Status.CONFIRMED);

            long bookingId = bookingDAO.insert(conn, booking);
            if (bookingId < 0) {
                conn.rollback();
                req.setAttribute("error", "Failed to create booking. Please try again.");
                req.setAttribute("totalPrice", serverTotal);
                req.getRequestDispatcher("/WEB-INF/views/passenger/payment.jsp")
                   .forward(req, resp);
                return;
            }

            // 4d. Insert booking_seats rows (one per seat, with passenger name)
            for (int i = 0; i < seatIds.size(); i++) {
                String paxName = i < passengers.size()
                        ? passengers.get(i).getFullName()
                        : user.getFullName() + " (" + (i + 1) + ")";
                bookingDAO.addSeatToBooking(conn, bookingId, seatIds.get(i), paxName);
            }

            // 4e. Mark seat upgrades on booking
            BigDecimal upgrades = seatUpgrades != null ? seatUpgrades : BigDecimal.ZERO;
            bookingDAO.updateSeatsConfirmed(conn, bookingId, upgrades);

            // 4f. Insert passenger_details rows
            for (PassengerInfo p : passengers) {
                p.setBookingId(bookingId);
                passengerDAO.insert(conn, p);
            }

            // 4g. Insert payment record
            String transactionRef = "TXN-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase();
            Payment payment = new Payment();
            payment.setBookingId(bookingId);
            payment.setAmount(serverTotal);
            payment.setCurrency(Payment.DEFAULT_CURRENCY);
            payment.setMethod(payMethod);
            payment.setStatus(Payment.Status.COMPLETED);
            payment.setTransactionRef(transactionRef);
            payment.setPaidAt(LocalDateTime.now());
            payment.setNotes("Simulated payment — test mode");

            long paymentId = paymentDAO.insert(conn, payment);
            if (paymentId < 0) {
                conn.rollback();
                req.setAttribute("error", "Payment record could not be saved. Please try again.");
                req.setAttribute("totalPrice", serverTotal);
                req.getRequestDispatcher("/WEB-INF/views/passenger/payment.jsp")
                   .forward(req, resp);
                return;
            }

            conn.commit();

            log.info("Booking {} created by {} — flight {}, {} pax, total ${}, txn {}",
                    reference, user.getEmail(), flightId, numPax, serverTotal, transactionRef);

            // ---- 5. Clear all booking session state ----
            session.removeAttribute("pendingFlightId");
            session.removeAttribute("pendingSeatClass");
            session.removeAttribute("pendingPassengers");
            session.removeAttribute("pendingBasePrice");
            session.removeAttribute("confirmedSeatIds");
            session.removeAttribute("confirmedSeatClass");
            session.removeAttribute("seatUpgradeCost");
            session.removeAttribute("estimatedTotal");
            session.removeAttribute("pendingPassengerDetails");

            // ---- 6. Redirect to booking confirmation ----
            resp.sendRedirect(req.getContextPath()
                    + "/passenger/bookings?id=" + bookingId + "&created=true");

        } catch (Exception e) {
            DatabaseUtil.rollbackQuietly(conn);
            log.error("Payment/booking transaction failed for user {}", user.getEmail(), e);
            BigDecimal total = totalPrice != null ? totalPrice : BigDecimal.ZERO;
            req.setAttribute("totalPrice", total);
            req.setAttribute("error",
                "A database error occurred while processing your payment. Please try again.");
            req.getRequestDispatcher("/WEB-INF/views/passenger/payment.jsp").forward(req, resp);
        } finally {
            DatabaseUtil.closeQuietly(conn);
        }
    }

    // ---- private helpers ----

    /**
     * Basic client-side-style card validation.
     * Returns an error message, or null if valid.
     */
    private String validateCard(String name, String number, String expiry, String cvv) {
        if (name == null || name.isBlank())    return "Cardholder name is required.";
        if (number == null || number.isBlank()) return "Card number is required.";
        // Strip spaces/dashes
        String digits = number.replaceAll("[\\s-]", "");
        if (!digits.matches("\\d{13,19}"))     return "Card number must be 13–19 digits.";
        if (expiry == null || !expiry.matches("(0[1-9]|1[0-2])/\\d{2}"))
            return "Expiry must be in MM/YY format.";
        if (cvv == null || !cvv.matches("\\d{3,4}")) return "CVV must be 3 or 4 digits.";
        return null;
    }
}
