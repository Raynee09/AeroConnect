package com.aeroconnect.controller.passenger;

import com.aeroconnect.dao.BookingDAO;
import com.aeroconnect.dao.PassengerInfoDAO;
import com.aeroconnect.model.Booking;
import com.aeroconnect.model.PassengerInfo;
import com.aeroconnect.model.Seat;
import com.aeroconnect.model.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

/**
 * ETicketServlet — GET /passenger/bookings/ticket?id=X
 *
 * Renders an HTML e-ticket page (browser-printable).
 * Validates booking ownership. Only CONFIRMED bookings are accessible.
 * Loads passengers and seat assignments for display.
 */
public class ETicketServlet extends HttpServlet {

    private static final Logger log = LoggerFactory.getLogger(ETicketServlet.class);
    private final BookingDAO       bookingDAO   = new BookingDAO();
    private final PassengerInfoDAO passengerDAO = new PassengerInfoDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("loggedInUser") == null) {
            resp.sendRedirect(req.getContextPath() + "/auth/login");
            return;
        }
        User user = (User) session.getAttribute("loggedInUser");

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
        if (booking.getStatus() != Booking.Status.CONFIRMED) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN,
                    "E-ticket is only available for confirmed bookings.");
            return;
        }

        List<Seat>          seats      = bookingDAO.getBookingSeats(bookingId);
        List<PassengerInfo> passengers = passengerDAO.findByBooking(bookingId);

        log.info("E-ticket downloaded for booking {} by {}", booking.getBookingReference(), user.getEmail());

        req.setAttribute("booking",    booking);
        req.setAttribute("seats",      seats);
        req.setAttribute("passengers", passengers);
        req.setAttribute("user",       user);
        req.getRequestDispatcher("/WEB-INF/views/passenger/eTicket.jsp").forward(req, resp);
    }
}
