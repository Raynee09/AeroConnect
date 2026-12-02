package com.aeroconnect.controller.admin;

import com.aeroconnect.dao.AircraftDAO;
import com.aeroconnect.model.Aircraft;
import com.aeroconnect.model.Flight;
import com.aeroconnect.service.FlightService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * AdminFlightServlet — full CRUD for flights at /admin/flights.
 *
 * GET  /admin/flights              → list all flights
 * GET  /admin/flights?action=new   → show create form
 * GET  /admin/flights?action=edit&id=X → show edit form
 * POST /admin/flights (action=create)      → create flight
 * POST /admin/flights (action=update)      → update flight
 * POST /admin/flights (action=updateStatus) → change status only
 * POST /admin/flights (action=delete)      → soft-delete (set CANCELLED)
 */
public class AdminFlightServlet extends HttpServlet {

    private static final Logger log = LoggerFactory.getLogger(AdminFlightServlet.class);
    private final FlightService  flightService = new FlightService();
    private final AircraftDAO    aircraftDAO   = new AircraftDAO();

    // ------------------------------------------------------------------ GET --

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        String action = req.getParameter("action");

        if ("new".equals(action)) {
            req.setAttribute("editMode",  false);
            req.setAttribute("aircraftList", aircraftDAO.findAll());
            req.getRequestDispatcher("/WEB-INF/views/admin/flightForm.jsp").forward(req, resp);

        } else if ("edit".equals(action)) {
            String idStr = req.getParameter("id");
            try {
                long id = Long.parseLong(idStr);
                Optional<Flight> flight = flightService.findById(id);
                if (flight.isEmpty()) { resp.sendError(HttpServletResponse.SC_NOT_FOUND); return; }
                req.setAttribute("flight",      flight.get());
                req.setAttribute("editMode",    true);
                req.setAttribute("aircraftList", aircraftDAO.findAll());
                req.getRequestDispatcher("/WEB-INF/views/admin/flightForm.jsp").forward(req, resp);
            } catch (NumberFormatException e) {
                resp.sendError(HttpServletResponse.SC_BAD_REQUEST);
            }

        } else {
            List<Flight> flights = flightService.getAllFlights();
            req.setAttribute("flights", flights);
            req.getRequestDispatcher("/WEB-INF/views/admin/manageFlights.jsp").forward(req, resp);
        }
    }

    // ----------------------------------------------------------------- POST --

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        String action = req.getParameter("action");

        switch (action != null ? action : "") {
            case "create"       -> handleCreate(req, resp);
            case "update"       -> handleUpdate(req, resp);
            case "updateStatus" -> handleStatusUpdate(req, resp);
            default             -> resp.sendRedirect(req.getContextPath() + "/admin/flights");
        }
    }

    // ------------------------------------------------------------ create -----

    private void handleCreate(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        List<String> errors = new ArrayList<>();
        Flight flight = buildFlightFromForm(req, errors);

        if (!errors.isEmpty()) {
            req.setAttribute("editMode",    false);
            req.setAttribute("flight",      flight);
            req.setAttribute("errors",      errors);
            req.setAttribute("aircraftList", aircraftDAO.findAll());
            req.getRequestDispatcher("/WEB-INF/views/admin/flightForm.jsp").forward(req, resp);
            return;
        }

        // Set initial available seats from the aircraft configuration
        long aircraftId = flight.getAircraftId();
        aircraftDAO.findById(aircraftId).ifPresent(a -> {
            flight.setAvailableEconomy(a.getEconomySeats());
            flight.setAvailableBusiness(a.getBusinessSeats());
            flight.setAvailableFirst(a.getFirstClassSeats());
        });

        flight.setStatus(Flight.Status.SCHEDULED);
        long newId = flightService.createFlight(flight);
        if (newId < 0) {
            errors.add("Failed to create flight. The flight number may already exist.");
            req.setAttribute("editMode",    false);
            req.setAttribute("flight",      flight);
            req.setAttribute("errors",      errors);
            req.setAttribute("aircraftList", aircraftDAO.findAll());
            req.getRequestDispatcher("/WEB-INF/views/admin/flightForm.jsp").forward(req, resp);
            return;
        }

        log.info("Admin created flight {} (id={})", flight.getFlightNumber(), newId);
        resp.sendRedirect(req.getContextPath() + "/admin/flights?created=true");
    }

    // ------------------------------------------------------------ update -----

    private void handleUpdate(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        String idStr = req.getParameter("flightId");
        long flightId;
        try { flightId = Long.parseLong(idStr); }
        catch (NumberFormatException e) { resp.sendError(HttpServletResponse.SC_BAD_REQUEST); return; }

        List<String> errors = new ArrayList<>();
        Flight flight = buildFlightFromForm(req, errors);
        flight.setId(flightId);

        // Preserve current status (don't reset to SCHEDULED on edit)
        flightService.findById(flightId).ifPresent(existing -> {
            flight.setStatus(existing.getStatus());
            flight.setAvailableEconomy(existing.getAvailableEconomy());
            flight.setAvailableBusiness(existing.getAvailableBusiness());
            flight.setAvailableFirst(existing.getAvailableFirst());
        });

        if (!errors.isEmpty()) {
            req.setAttribute("editMode",    true);
            req.setAttribute("flight",      flight);
            req.setAttribute("errors",      errors);
            req.setAttribute("aircraftList", aircraftDAO.findAll());
            req.getRequestDispatcher("/WEB-INF/views/admin/flightForm.jsp").forward(req, resp);
            return;
        }

        flightService.updateFlight(flight);
        log.info("Admin updated flight id={}", flightId);
        resp.sendRedirect(req.getContextPath() + "/admin/flights?updated=true");
    }

    // -------------------------------------------------------- status update --

    private void handleStatusUpdate(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {
        try {
            long flightId = Long.parseLong(req.getParameter("flightId"));
            Flight.Status status = Flight.Status.valueOf(req.getParameter("status").toUpperCase());
            flightService.updateStatus(flightId, status);
        } catch (Exception e) {
            log.warn("Status update failed: {}", e.getMessage());
        }
        resp.sendRedirect(req.getContextPath() + "/admin/flights");
    }

    // -------------------------------------------------------- form builder ---

    /**
     * Parses and validates flight form parameters.
     * Adds error messages to the supplied list.
     */
    private Flight buildFlightFromForm(HttpServletRequest req, List<String> errors) {
        Flight f = new Flight();

        String flightNumber = req.getParameter("flightNumber");
        if (flightNumber == null || flightNumber.isBlank())
            errors.add("Flight number is required.");
        else f.setFlightNumber(flightNumber.trim().toUpperCase());

        String aircraftIdStr = req.getParameter("aircraftId");
        try {
            f.setAircraftId(Long.parseLong(aircraftIdStr));
        } catch (NumberFormatException e) {
            errors.add("Please select an aircraft.");
        }

        String origin = req.getParameter("originCode");
        String originCity = req.getParameter("originCity");
        String dest = req.getParameter("destinationCode");
        String destCity = req.getParameter("destinationCity");

        if (origin == null || origin.isBlank() || origin.length() != 3)
            errors.add("Origin must be a 3-letter IATA code.");
        else f.setOriginCode(origin.trim().toUpperCase());
        f.setOriginCity(originCity != null ? originCity.trim() : "");

        if (dest == null || dest.isBlank() || dest.length() != 3)
            errors.add("Destination must be a 3-letter IATA code.");
        else f.setDestinationCode(dest.trim().toUpperCase());
        f.setDestinationCity(destCity != null ? destCity.trim() : "");

        String depStr = req.getParameter("departureTime");
        String arrStr = req.getParameter("arrivalTime");
        try {
            LocalDateTime dep = LocalDateTime.parse(depStr);
            LocalDateTime arr = LocalDateTime.parse(arrStr);
            if (!arr.isAfter(dep)) errors.add("Arrival time must be after departure time.");
            f.setDepartureTime(dep);
            f.setArrivalTime(arr);
        } catch (DateTimeParseException | NullPointerException e) {
            errors.add("Valid departure and arrival times are required (format: YYYY-MM-DDTHH:MM).");
        }

        String priceStr = req.getParameter("basePrice");
        try {
            BigDecimal price = new BigDecimal(priceStr);
            if (price.signum() <= 0) errors.add("Base price must be greater than zero.");
            f.setBasePrice(price);
        } catch (NumberFormatException | NullPointerException e) {
            errors.add("A valid base price is required.");
        }

        return f;
    }
}
