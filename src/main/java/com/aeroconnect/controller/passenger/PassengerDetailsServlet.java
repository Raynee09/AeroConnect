package com.aeroconnect.controller.passenger;

import com.aeroconnect.dao.SeatDAO;
import com.aeroconnect.model.PassengerInfo;
import com.aeroconnect.model.Seat;
import com.aeroconnect.model.User;
import com.aeroconnect.util.ValidationUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * PassengerDetailsServlet — /passenger/booking/passengers
 *
 * GET  → show the passenger details form (one section per passenger)
 * POST → validate, store List<PassengerInfo> in session, redirect to review page
 *
 * Session attributes read:
 *   confirmedSeatIds  List<Long>    — set by SeatSelectionServlet /confirm
 *   pendingFlightId   Long
 *   pendingSeatClass  String
 *   pendingPassengers Integer
 *   pendingBasePrice  BigDecimal
 *
 * Session attributes written:
 *   pendingPassengerDetails  List<PassengerInfo>  — consumed by PaymentServlet
 */
public class PassengerDetailsServlet extends HttpServlet {

    private static final Logger log = LoggerFactory.getLogger(PassengerDetailsServlet.class);
    private final SeatDAO seatDAO = new SeatDAO();

    // ------------------------------------------------------------------ GET --

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("loggedInUser") == null) {
            resp.sendRedirect(req.getContextPath() + "/auth/login");
            return;
        }

        // Guard: must have confirmed seats from previous step
        @SuppressWarnings("unchecked")
        List<Long> seatIds = (List<Long>) session.getAttribute("confirmedSeatIds");
        if (seatIds == null || seatIds.isEmpty()) {
            resp.sendRedirect(req.getContextPath() + "/flights/search");
            return;
        }

        // Resolve seat details so JSP can show seat numbers in the form headings
        List<Seat> seats = new ArrayList<>();
        for (Long id : seatIds) {
            seatDAO.findById(id).ifPresent(seats::add);
        }

        req.setAttribute("seats",        seats);
        req.setAttribute("numPassengers", seatIds.size());
        req.getRequestDispatcher("/WEB-INF/views/passenger/passengerDetails.jsp")
           .forward(req, resp);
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

        @SuppressWarnings("unchecked")
        List<Long> seatIds = (List<Long>) session.getAttribute("confirmedSeatIds");
        if (seatIds == null || seatIds.isEmpty()) {
            resp.sendRedirect(req.getContextPath() + "/flights/search");
            return;
        }

        User user = (User) session.getAttribute("loggedInUser");
        int numPax = seatIds.size();

        List<PassengerInfo> passengers = new ArrayList<>();
        List<String> errors = new ArrayList<>();

        for (int i = 1; i <= numPax; i++) {
            String prefix    = "pax" + i + "_";
            String firstName = ValidationUtil.sanitise(req.getParameter(prefix + "firstName"));
            String lastName  = ValidationUtil.sanitise(req.getParameter(prefix + "lastName"));
            String dobStr    = req.getParameter(prefix + "dob");
            String genderStr = req.getParameter(prefix + "gender");
            String passport  = ValidationUtil.sanitise(req.getParameter(prefix + "passport"));
            String nation    = ValidationUtil.sanitise(req.getParameter(prefix + "nationality"));

            // Required fields
            if (ValidationUtil.isBlank(firstName)) {
                errors.add("Passenger " + i + ": first name is required.");
            }
            if (ValidationUtil.isBlank(lastName)) {
                errors.add("Passenger " + i + ": last name is required.");
            }

            // DOB — optional but must parse if supplied
            LocalDate dob = null;
            if (dobStr != null && !dobStr.isBlank()) {
                try {
                    dob = LocalDate.parse(dobStr);
                } catch (DateTimeParseException e) {
                    errors.add("Passenger " + i + ": invalid date of birth format.");
                }
            }

            // Passport — optional but must match pattern if supplied
            if (passport != null && !ValidationUtil.isValidPassport(passport)) {
                errors.add("Passenger " + i + ": passport number format is invalid.");
            }

            if (errors.isEmpty()) {
                PassengerInfo p = new PassengerInfo();
                p.setSeatId(seatIds.get(i - 1));
                p.setFirstName(firstName != null ? firstName : "");
                p.setLastName(lastName  != null ? lastName  : "");
                p.setDateOfBirth(dob);
                if (genderStr != null && !genderStr.isBlank()) {
                    try { p.setGender(PassengerInfo.Gender.valueOf(genderStr.toUpperCase())); }
                    catch (IllegalArgumentException ignored) {}
                }
                p.setPassportNumber(passport);
                p.setNationality(nation);
                p.setPassengerOrder(i);
                passengers.add(p);
            }
        }

        if (!errors.isEmpty()) {
            // Re-show form with errors
            List<Seat> seats = new ArrayList<>();
            for (Long id : seatIds) seatDAO.findById(id).ifPresent(seats::add);
            req.setAttribute("seats",        seats);
            req.setAttribute("numPassengers", numPax);
            req.setAttribute("errors",        errors);
            req.getRequestDispatcher("/WEB-INF/views/passenger/passengerDetails.jsp")
               .forward(req, resp);
            return;
        }

        // Store validated passenger info in session for the review/payment step
        session.setAttribute("pendingPassengerDetails", passengers);
        log.info("User {} submitted details for {} passengers — redirecting to review",
                user.getEmail(), numPax);

        resp.sendRedirect(req.getContextPath() + "/passenger/booking/review");
    }
}
