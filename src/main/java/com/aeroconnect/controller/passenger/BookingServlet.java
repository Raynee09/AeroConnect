package com.aeroconnect.controller.passenger;

import com.aeroconnect.dao.*;
import com.aeroconnect.model.*;
import com.aeroconnect.service.SeatSelectionService;
import com.aeroconnect.util.DatabaseUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.sql.Connection;
import java.util.List;
import java.util.Optional;

/**
 * BookingServlet — /passenger/bookings
 *
 * GET  /passenger/bookings              → list all user bookings
 * GET  /passenger/bookings?id=X         → booking detail (loads seats, passengers, payment)
 * GET  /passenger/bookings?flightId=X   → new booking form (pick class + passengers)
 * POST /passenger/bookings              → validate class/passengers → redirect to seat selection
 * POST /passenger/bookings?action=cancel&id=X → cancel a booking (releases seats)
 */
public class BookingServlet extends HttpServlet {

    private static final Logger log = LoggerFactory.getLogger(BookingServlet.class);

    private final BookingDAO             bookingDAO   = new BookingDAO();
    private final FlightDAO              flightDAO    = new FlightDAO();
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

        User user = (User) req.getSession().getAttribute("loggedInUser");

        String idParam       = req.getParameter("id");
        String flightIdParam = req.getParameter("flightId");

        if (idParam != null) {
            showBookingDetail(req, resp, user, idParam);
        } else if (flightIdParam != null) {
            showNewBookingForm(req, resp, flightIdParam);
        } else {
            showBookingList(req, resp, user);
        }
    }

    // ----------------------------------------------------------------- POST --

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        User user = (User) req.getSession().getAttribute("loggedInUser");
        String action = req.getParameter("action");

        if ("cancel".equals(action)) {
            handleCancelBooking(req, resp, user);
            return;
        }

        // Default POST: initiate new booking → seat selection
        handleNewBookingPost(req, resp, user);
    }

    // --------------------------------------------------- show booking list ---

    private void showBookingList(HttpServletRequest req, HttpServletResponse resp, User user)
            throws ServletException, IOException {
        List<Booking> bookings = bookingDAO.findByUser(user.getId());
        req.setAttribute("bookings", bookings);
        req.getRequestDispatcher("/WEB-INF/views/passenger/myBookings.jsp").forward(req, resp);
    }

    // ------------------------------------------------- show booking detail ---

    private void showBookingDetail(HttpServletRequest req, HttpServletResponse resp,
                                   User user, String idParam)
            throws ServletException, IOException {
        try {
            long bookingId = Long.parseLong(idParam);
            Optional<Booking> bookingOpt = bookingDAO.findById(bookingId);

            if (bookingOpt.isEmpty() || !bookingOpt.get().getUserId().equals(user.getId())) {
                resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Booking not found.");
                return;
            }
            Booking booking = bookingOpt.get();

            // Load enriched data for the detail view
            List<Seat>          seats      = bookingDAO.getBookingSeats(bookingId);
            List<PassengerInfo> passengers = passengerDAO.findByBooking(bookingId);
            List<Payment>       payments   = paymentDAO.findByBooking(bookingId);

            if ("true".equals(req.getParameter("created"))) {
                req.setAttribute("successMsg",
                        "🎉 Booking confirmed! Your reference is " + booking.getBookingReference());
            }

            req.setAttribute("booking",    booking);
            req.setAttribute("seats",      seats);
            req.setAttribute("passengers", passengers);
            req.setAttribute("payments",   payments);
            req.getRequestDispatcher("/WEB-INF/views/passenger/bookingDetail.jsp").forward(req, resp);

        } catch (NumberFormatException e) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST);
        }
    }

    // ------------------------------------------------ show new booking form --

    private void showNewBookingForm(HttpServletRequest req, HttpServletResponse resp,
                                    String flightIdParam)
            throws ServletException, IOException {
        try {
            long flightId = Long.parseLong(flightIdParam.trim());
            Optional<Flight> flight = flightDAO.findById(flightId);
            if (flight.isEmpty()) {
                resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Flight not found.");
                return;
            }
            req.setAttribute("flight", flight.get());
            req.getRequestDispatcher("/WEB-INF/views/passenger/newBooking.jsp").forward(req, resp);
        } catch (NumberFormatException e) {
            resp.sendRedirect(req.getContextPath() + "/flights/search");
        }
    }

    // --------------------------------------------- initiate new booking POST -

    private void handleNewBookingPost(HttpServletRequest req, HttpServletResponse resp, User user)
            throws ServletException, IOException {

        String flightIdParam    = req.getParameter("flightId");
        String seatClassParam   = req.getParameter("seatClass");
        String numPassengersStr = req.getParameter("numPassengers");

        if (flightIdParam == null || seatClassParam == null || numPassengersStr == null) {
            resp.sendRedirect(req.getContextPath() + "/flights/search");
            return;
        }

        long   flightId;
        int    numPassengers;
        try {
            flightId      = Long.parseLong(flightIdParam.trim());
            numPassengers = Integer.parseInt(numPassengersStr.trim());
        } catch (NumberFormatException e) {
            resp.sendRedirect(req.getContextPath() + "/flights/search");
            return;
        }

        if (numPassengers < 1 || numPassengers > 9) {
            req.setAttribute("error", "Number of passengers must be between 1 and 9.");
            showNewBookingForm(req, resp, flightIdParam);
            return;
        }

        String seatClass = seatClassParam.trim().toUpperCase();
        if (!seatClass.equals("ECONOMY") && !seatClass.equals("BUSINESS") && !seatClass.equals("FIRST")) {
            req.setAttribute("error", "Invalid seat class selected.");
            showNewBookingForm(req, resp, flightIdParam);
            return;
        }

        Optional<Flight> flightOpt = flightDAO.findById(flightId);
        if (flightOpt.isEmpty()) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Flight not found.");
            return;
        }
        Flight flight = flightOpt.get();

        if (flight.getStatus() == Flight.Status.CANCELLED
                || flight.getStatus() == Flight.Status.ARRIVED
                || flight.getStatus() == Flight.Status.DEPARTED) {
            req.setAttribute("error", "This flight is no longer available for booking.");
            req.setAttribute("flight", flight);
            req.getRequestDispatcher("/WEB-INF/views/passenger/newBooking.jsp").forward(req, resp);
            return;
        }

        int available = switch (seatClass) {
            case "ECONOMY"  -> flight.getAvailableEconomy();
            case "BUSINESS" -> flight.getAvailableBusiness();
            case "FIRST"    -> flight.getAvailableFirst();
            default -> 0;
        };
        if (available < numPassengers) {
            req.setAttribute("error",
                "Not enough " + seatClass.toLowerCase() + " seats available. Only " + available + " left.");
            req.setAttribute("flight", flight);
            req.getRequestDispatcher("/WEB-INF/views/passenger/newBooking.jsp").forward(req, resp);
            return;
        }

        // Store validated booking intent in session
        HttpSession session = req.getSession();
        session.setAttribute("pendingFlightId",   flightId);
        session.setAttribute("pendingSeatClass",  seatClass);
        session.setAttribute("pendingPassengers", numPassengers);
        session.setAttribute("pendingBasePrice",  flight.getBasePrice());

        log.info("User {} moving to seat selection: flightId={}, class={}, pax={}",
                user.getEmail(), flightId, seatClass, numPassengers);

        resp.sendRedirect(req.getContextPath()
                + "/passenger/seats/select?flightId=" + flightId
                + "&seatClass=" + seatClass
                + "&passengers=" + numPassengers
                + "&baseFare=" + flight.getBasePrice());
    }

    // --------------------------------------------------- cancel booking POST -

    /**
     * POST /passenger/bookings?action=cancel&id=X
     *
     * Validation:
     *   - Booking must belong to this user.
     *   - Only PENDING or CONFIRMED bookings can be cancelled.
     *   - Idempotent: already-CANCELLED bookings return an informational message.
     *
     * On success:
     *   - Updates booking status → CANCELLED.
     *   - Releases seats in flight_seat_inventory → AVAILABLE.
     *   - Increments flight available-seat counters.
     *   - Inserts a REFUNDED payment record.
     */
    private void handleCancelBooking(HttpServletRequest req, HttpServletResponse resp, User user)
            throws ServletException, IOException {

        String idParam = req.getParameter("id");
        if (idParam == null) {
            resp.sendRedirect(req.getContextPath() + "/passenger/bookings");
            return;
        }

        long bookingId;
        try { bookingId = Long.parseLong(idParam); }
        catch (NumberFormatException e) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        Optional<Booking> bookingOpt = bookingDAO.findById(bookingId);
        if (bookingOpt.isEmpty() || !bookingOpt.get().getUserId().equals(user.getId())) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Booking not found.");
            return;
        }

        Booking booking = bookingOpt.get();

        if (booking.getStatus() == Booking.Status.CANCELLED) {
            // Already cancelled — just show detail with info message
            resp.sendRedirect(req.getContextPath()
                    + "/passenger/bookings?id=" + bookingId + "&info=already_cancelled");
            return;
        }

        if (booking.getStatus() != Booking.Status.CONFIRMED
                && booking.getStatus() != Booking.Status.PENDING) {
            req.setAttribute("error",
                "This booking cannot be cancelled (status: " + booking.getStatus() + ").");
            List<Seat>          seats      = bookingDAO.getBookingSeats(bookingId);
            List<PassengerInfo> passengers = passengerDAO.findByBooking(bookingId);
            List<Payment>       payments   = paymentDAO.findByBooking(bookingId);
            req.setAttribute("booking",    booking);
            req.setAttribute("seats",      seats);
            req.setAttribute("passengers", passengers);
            req.setAttribute("payments",   payments);
            req.getRequestDispatcher("/WEB-INF/views/passenger/bookingDetail.jsp").forward(req, resp);
            return;
        }

        // Load seat IDs for this booking
        List<Seat> seats = bookingDAO.getBookingSeats(bookingId);

        Connection conn = null;
        try {
            conn = DatabaseUtil.getConnection();
            conn.setAutoCommit(false);

            // 1. Update booking status → CANCELLED
            bookingDAO.updateStatus(conn, bookingId, Booking.Status.CANCELLED);

            // 2. Release each seat back to AVAILABLE
            for (Seat seat : seats) {
                inventoryDAO.releaseSeat(conn, booking.getFlightId(), seat.getId());
            }

            // 3. Increment flight available seats
            if (!seats.isEmpty()) {
                FlightDAO fdao = new FlightDAO();
                fdao.incrementSeats(conn, booking.getFlightId(),
                        booking.getSeatClass().name(), seats.size());
            }

            // 4. Insert REFUNDED payment record
            List<Payment> existing = paymentDAO.findByBooking(bookingId);
            if (!existing.isEmpty()) {
                Payment refund = new Payment();
                refund.setBookingId(bookingId);
                refund.setAmount(booking.getTotalPrice().negate());
                refund.setCurrency(Payment.DEFAULT_CURRENCY);
                refund.setMethod(existing.get(0).getMethod());
                refund.setStatus(Payment.Status.REFUNDED);
                refund.setTransactionRef("REFUND-" + booking.getBookingReference());
                refund.setPaidAt(java.time.LocalDateTime.now());
                refund.setNotes("Cancelled by passenger");
                paymentDAO.insert(conn, refund);
            }

            conn.commit();
            log.info("Booking {} cancelled by {}", booking.getBookingReference(), user.getEmail());

            resp.sendRedirect(req.getContextPath()
                    + "/passenger/bookings?id=" + bookingId + "&cancelled=true");

        } catch (Exception e) {
            DatabaseUtil.rollbackQuietly(conn);
            log.error("Cancel booking {} failed", bookingId, e);
            resp.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "Could not cancel booking. Please try again.");
        } finally {
            DatabaseUtil.closeQuietly(conn);
        }
    }
}
