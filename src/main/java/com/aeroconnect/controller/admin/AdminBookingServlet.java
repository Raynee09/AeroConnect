package com.aeroconnect.controller.admin;

import com.aeroconnect.dao.BookingDAO;
import com.aeroconnect.dao.PassengerInfoDAO;
import com.aeroconnect.dao.PaymentDAO;
import com.aeroconnect.model.Booking;
import com.aeroconnect.model.PassengerInfo;
import com.aeroconnect.model.Payment;
import com.aeroconnect.model.Seat;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

/**
 * AdminBookingServlet — booking management at /admin/bookings.
 * GET  → list all bookings or show booking detail
 * POST action=updateStatus → change booking status
 */
public class AdminBookingServlet extends HttpServlet {

    private final BookingDAO       bookingDAO   = new BookingDAO();
    private final PassengerInfoDAO passengerDAO = new PassengerInfoDAO();
    private final PaymentDAO       paymentDAO   = new PaymentDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        String idParam = req.getParameter("id");
        if (idParam != null) {
            showDetail(req, resp, idParam);
        } else {
            List<Booking> bookings = bookingDAO.findAll();
            req.setAttribute("bookings", bookings);
            req.getRequestDispatcher("/WEB-INF/views/admin/manageBookings.jsp").forward(req, resp);
        }
    }

    private void showDetail(HttpServletRequest req, HttpServletResponse resp, String idParam)
            throws ServletException, IOException {
        try {
            long bookingId = Long.parseLong(idParam);
            Optional<Booking> bookingOpt = bookingDAO.findById(bookingId);
            if (bookingOpt.isEmpty()) { resp.sendError(HttpServletResponse.SC_NOT_FOUND); return; }

            List<Seat>          seats      = bookingDAO.getBookingSeats(bookingId);
            List<PassengerInfo> passengers = passengerDAO.findByBooking(bookingId);
            List<Payment>       payments   = paymentDAO.findByBooking(bookingId);

            req.setAttribute("booking",    bookingOpt.get());
            req.setAttribute("seats",      seats);
            req.setAttribute("passengers", passengers);
            req.setAttribute("payments",   payments);
            req.getRequestDispatcher("/WEB-INF/views/admin/bookingDetail.jsp").forward(req, resp);
        } catch (NumberFormatException e) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {
        if ("updateStatus".equals(req.getParameter("action"))) {
            try {
                long bookingId = Long.parseLong(req.getParameter("bookingId"));
                Booking.Status status = Booking.Status.valueOf(req.getParameter("status").toUpperCase());
                bookingDAO.updateStatus(bookingId, status);
            } catch (Exception ignored) {}
        }
        resp.sendRedirect(req.getContextPath() + "/admin/bookings");
    }
}
