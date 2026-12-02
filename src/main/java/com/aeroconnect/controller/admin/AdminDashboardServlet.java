package com.aeroconnect.controller.admin;

import com.aeroconnect.dao.BookingDAO;
import com.aeroconnect.dao.FlightDAO;
import com.aeroconnect.dao.PaymentDAO;
import com.aeroconnect.dao.UserDAO;
import com.aeroconnect.model.Booking;
import com.aeroconnect.model.Flight;
import com.aeroconnect.model.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;

/**
 * AdminDashboardServlet — /admin/dashboard
 * Provides overview metrics: passenger count, flight count, booking count,
 * total revenue, confirmed/cancelled booking breakdown, and recent activity.
 */
public class AdminDashboardServlet extends HttpServlet {

    private final UserDAO    userDAO    = new UserDAO();
    private final FlightDAO  flightDAO  = new FlightDAO();
    private final BookingDAO bookingDAO = new BookingDAO();
    private final PaymentDAO paymentDAO = new PaymentDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        List<User> passengers = userDAO.findByRole(User.Role.PASSENGER);
        List<Booking> allBookings = bookingDAO.findAll();

        long confirmedCount  = allBookings.stream()
                .filter(b -> b.getStatus() == Booking.Status.CONFIRMED).count();
        long pendingCount    = allBookings.stream()
                .filter(b -> b.getStatus() == Booking.Status.PENDING).count();
        long cancelledCount  = allBookings.stream()
                .filter(b -> b.getStatus() == Booking.Status.CANCELLED).count();

        // Revenue from completed payments
        BigDecimal totalRevenue = paymentDAO.getTotalRevenue();

        // Occupancy: seats occupied vs. total seats across all flights (approximation)
        List<Flight> allFlights = flightDAO.findAll();
        int totalCapacity = allFlights.stream()
                .mapToInt(f -> f.getAvailableEconomy() + f.getAvailableBusiness() + f.getAvailableFirst())
                .sum();
        // confirmed bookings * average pax as a proxy (actual occupancy tracked in flight_seat_inventory)
        int confirmedSeats = (int) allBookings.stream()
                .filter(b -> b.getStatus() == Booking.Status.CONFIRMED)
                .mapToInt(Booking::getNumPassengers)
                .sum();

        req.setAttribute("totalPassengers",  passengers.size());
        req.setAttribute("totalFlights",     allFlights.size());
        req.setAttribute("totalBookings",    allBookings.size());
        req.setAttribute("confirmedCount",   confirmedCount);
        req.setAttribute("pendingCount",     pendingCount);
        req.setAttribute("cancelledCount",   cancelledCount);
        req.setAttribute("totalRevenue",     totalRevenue);
        req.setAttribute("confirmedSeats",   confirmedSeats);
        req.setAttribute("recentBookings",   allBookings.stream().limit(10).toList());

        req.getRequestDispatcher("/WEB-INF/views/admin/dashboard.jsp").forward(req, resp);
    }
}
