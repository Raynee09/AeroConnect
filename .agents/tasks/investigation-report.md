# AeroConnect Seat Selection — Full Codebase Investigation Report

> **Read-only analysis. No code was modified.**
> Every finding below is derived from files read directly from the repository.

---

## Summary Answer

The AeroConnect seat selection feature is **fully implemented end-to-end**. It covers the complete booking workflow: flight search → class/passenger selection → interactive seat map → seat hold (10-minute timer) → passenger details form → booking review → simulated payment → confirmed booking with e-ticket. All five layers (JSP, JavaScript, Servlet, Service, DAO/SQL) are present and connected. The concurrency model uses `SELECT … FOR UPDATE` indirectly through conditional `UPDATE … WHERE availability_status = 'AVAILABLE'` guards and MySQL REPEATABLE_READ transactions. Several security gaps are identified below.

**One important discrepancy from the brief:** `eticket.jsp` is listed in the brief, but the actual file is `eTicket.jsp` (capital T). The servlet `ETicketServlet.java` forwards to `/WEB-INF/views/passenger/eTicket.jsp` — the capitalisation in the brief is wrong; the file exists.

---

## Part 1 — Project Architecture

### 1.1 Technology Stack

| Concern | Technology |
|---|---|
| Runtime | Apache Tomcat 10.1 (Jakarta EE 10 / Servlet 6.0) |
| Language | Java 17 |
| View layer | JSP + JSTL 3.0 |
| Frontend | Vanilla JavaScript (ES2020 module-like IIFE), no frameworks |
| Styling | Custom CSS (no Bootstrap) |
| Database | MySQL 8.x via raw JDBC |
| Security | BCrypt (at.favre.lib 0.10.2), CSRF tokens, session-based auth |
| Logging | SLF4J + Logback |
| Build | Maven (war packaging) |

### 1.2 File Inventory

#### JSP Files

| File | Purpose |
|---|---|
| `src/main/webapp/WEB-INF/views/passenger/seatSelection.jsp` | Interactive seat map page |
| `src/main/webapp/WEB-INF/views/passenger/passengerDetails.jsp` | Per-passenger data entry form |
| `src/main/webapp/WEB-INF/views/passenger/bookingReview.jsp` | Pre-payment summary page |
| `src/main/webapp/WEB-INF/views/passenger/payment.jsp` | Simulated card payment form |
| `src/main/webapp/WEB-INF/views/passenger/eTicket.jsp` | HTML e-ticket (printable) |
| `src/main/webapp/WEB-INF/views/passenger/dashboard.jsp` | Passenger home |
| `src/main/webapp/WEB-INF/views/passenger/myBookings.jsp` | Booking list |
| `src/main/webapp/WEB-INF/views/passenger/bookingDetail.jsp` | Per-booking detail + cancel |
| `src/main/webapp/WEB-INF/views/passenger/newBooking.jsp` | Class + passenger count selector |
| `src/main/webapp/WEB-INF/views/public/login.jsp` | Login form |
| `src/main/webapp/WEB-INF/views/public/flightSearch.jsp` | Flight search form + results |
| `src/main/webapp/WEB-INF/views/public/home.jsp` | Public landing page |
| `src/main/webapp/WEB-INF/views/common/head.jsp` | Shared `<head>` include |
| `src/main/webapp/WEB-INF/views/common/navbar.jsp` | Shared navigation bar |
| `src/main/webapp/WEB-INF/views/common/footer.jsp` | Shared footer |

**Files from brief that DO NOT EXIST:**
- `src/main/webapp/WEB-INF/views/passenger/eticket.jsp` (exists as `eTicket.jsp`)
- `src/main/webapp/WEB-INF/views/auth/login.jsp` (lives at `views/public/login.jsp`)
- `src/main/webapp/WEB-INF/views/flightSearch.jsp` (lives at `views/public/flightSearch.jsp`)
- `src/main/webapp/WEB-INF/views/home.jsp` (lives at `views/public/home.jsp`)

#### Servlets

| Servlet class | URL mapping | Methods |
|---|---|---|
| `SeatSelectionServlet` | `/passenger/seats/*` | GET `/select`, `/api`, `/api/recommend`; POST `/api/hold`, `/api/release`, `/confirm` |
| `BookingServlet` | `/passenger/bookings` | GET (list, detail, new form); POST (initiate, cancel) |
| `PassengerDetailsServlet` | `/passenger/booking/passengers` | GET (render form); POST (validate + store in session) |
| `BookingReviewServlet` | `/passenger/booking/review` | GET only |
| `PaymentServlet` | `/passenger/booking/pay` | GET (render form); POST (atomic transaction) |
| `ETicketServlet` | `/passenger/bookings/ticket` | GET only |
| `PassengerDashboardServlet` | `/passenger/dashboard` | GET |
| `ProfileServlet` | `/passenger/profile` | GET, POST |
| `AuthServlet` | `/auth/*` | GET/POST `/auth/login`, `/auth/logout`, `/auth/register` |
| `FlightSearchServlet` | `/flights/search` | GET (search + display); POST (redirect to GET) |
| `HomeServlet` | `/home` | GET |
| `AdminDashboardServlet` | `/admin/dashboard` | GET |
| `AdminFlightServlet` | `/admin/flights` | GET, POST |
| `AdminPassengerServlet` | `/admin/passengers` | GET |
| `AdminBookingServlet` | `/admin/bookings` | GET |

#### Service Classes

| Class | Responsibility |
|---|---|
| `SeatSelectionService` | Seat map generation, holds, releases, confirmations, upgrade pricing, auto-seed of inventory |
| `SeatRecommendationEngine` | Scores available seats 0–100 based on passenger preference map |
| `AuthService` | Login (BCrypt verify) and registration |
| `FlightService` | Flight search and admin CRUD with validation |

#### DAO Classes

| Class | Table(s) | Key Operations |
|---|---|---|
| `SeatDAO` | `seats` | `findById`, `findByAircraft`, `findByAircraftAndClass`, `updateMetadata` |
| `FlightSeatInventoryDAO` | `flight_seat_inventory` | `holdSeat` (locked UPDATE), `releaseSeat`, `confirmSeatBooking`, `expireStaleHolds` |
| `BookingDAO` | `bookings`, `booking_seats` | Insert, status update, seat association, retrieval with joins |
| `FlightDAO` | `flights` | Search, CRUD, `decrementSeats`, `incrementSeats` (both transactional) |
| `UserDAO` | `users` | Find by email, insert, email-exists check |
| `PassengerInfoDAO` | `passenger_details` | Insert within caller transaction, find by booking |
| `PaymentDAO` | `payments` | Insert, find by booking, revenue sum |
| `AircraftDAO` | `aircraft` | findAll (active), findById |

#### Model Classes

| Class | Maps to |
|---|---|
| `Seat` | `seats` |
| `Booking` | `bookings` |
| `Flight` | `flights` |
| `User` | `users` |
| `Aircraft` | `aircraft` |
| `FlightSeatInventory` | `flight_seat_inventory` |
| `PassengerInfo` | `passenger_details` |
| `Payment` | `payments` |
| `SeatPreference` | `seat_preferences` |
| `dto/AircraftLayout` | Transient — aircraft cabin layout descriptor |
| `dto/SeatInfo` | Transient — combined seat + inventory status for API responses |
| `dto/SeatRecommendation` | Transient — scored seat recommendation |
| `dto/PriceBreakdown` | Defined but **not used** in any active code path |

#### Filters

| Class | URL pattern | Responsibility |
|---|---|---|
| `AuthFilter` | `/passenger/*`, `/admin/*` | Redirect unauthenticated users to login; block non-admins from `/admin/*` |
| `CsrfFilter` | `/*` | POST/PUT/DELETE: validate `_csrf` param or `X-CSRF-Token` header; skip `/auth/*` |
| `EncodingFilter` | `/*` | Force UTF-8 on all requests and responses |

#### Database Files

| File | Purpose |
|---|---|
| `sql/schema.sql` | Full schema: users, aircraft, flights, seats, bookings, booking_seats, payments, boarding_passes + seed data |
| `sql/01_seat_selection_enhancement.sql` | Extends seats with 7 metadata columns; creates `flight_seat_inventory` and `seat_preferences`; seeds inventory; adds `sp_expire_seat_holds` stored procedure |
| `sql/02_passenger_details.sql` | Creates `passenger_details`; adds `notes` to payments; adds `passenger_order` to booking_seats |

#### CSS/JS Files

| File | Purpose |
|---|---|
| `src/main/webapp/assets/css/seatSelection.css` | All seat selection page styles |
| `src/main/webapp/assets/css/main.css` | Global application styles |
| `src/main/webapp/assets/js/seatSelection.js` | Entire seat selection frontend logic (IIFE module) |
| `src/main/webapp/assets/js/main.js` | Shared utilities: alert auto-dismiss, nav toggle, confirm dialogs |

#### Config Files

| File | Purpose |
|---|---|
| `src/main/webapp/WEB-INF/web.xml` | Servlet mappings, filter chain, session config (60 min timeout, HttpOnly cookies), error pages |
| `pom.xml` | Maven build: Java 17, Jakarta Servlet 6.0, JSTL 3.0, MySQL 8.3.0, BCrypt 0.10.2, Logback |
| `src/main/resources/db.properties` | JDBC URL, username, password (read by `DatabaseUtil`) |
| `src/main/resources/logback.xml` | Logging configuration |

---

## Part 2 — Complete Execution Flow

```
1. User visits /home or /auth/login
   └── AuthServlet.doGet("/login") → forwards to views/public/login.jsp

2. User submits credentials (POST /auth/login)
   └── AuthServlet.handleLogin()
       └── AuthService.login(email, password)
           └── UserDAO.findByEmail()   → SELECT from users WHERE email = ?
           └── PasswordUtil.verify()   → BCrypt check
       → On success: session.setAttribute("loggedInUser", user)
       → Redirect: /passenger/dashboard

3. User searches for a flight (GET /flights/search?origin=JFK&destination=LAX&date=…)
   └── FlightSearchServlet.doGet()
       └── FlightService.searchFlights()
           └── FlightDAO.search()     → SELECT … WHERE origin_code=? AND destination_code=? AND DATE(departure_time)=?
       → Forwards to views/public/flightSearch.jsp with List<Flight>

4. User selects a flight → GET /passenger/bookings?flightId=X
   └── BookingServlet.showNewBookingForm()  → forwards to newBooking.jsp

5. User picks class + passenger count → POST /passenger/bookings
   └── BookingServlet.handleNewBookingPost()
       └── Validates seatClass, numPassengers (1–9), flight status, available seats
       → Sets session attrs: pendingFlightId, pendingSeatClass, pendingPassengers, pendingBasePrice
       → Redirect: /passenger/seats/select?flightId=X&seatClass=Y&passengers=N&baseFare=P

6. Seat selection page loads → GET /passenger/seats/select
   └── SeatSelectionServlet.handleSeatPage()
       └── Cross-checks URL flightId against session pendingFlightId (CSRF guard)
       └── FlightDAO.findById()   → load flight
       → Sets request attrs: flight, seatClass, passengers, baseFare, flightId
       → Forwards to seatSelection.jsp

7. JSP renders → browser executes inline <script>:
       window.seatSelectionApp.init({ flightId, numPassengers, baseFare, seatClass })

8. JavaScript calls GET /passenger/seats/api?flightId=X
   └── SeatSelectionServlet.handleApiSeatMap()
       └── SeatSelectionService.getFlightSeatMap(flightId)
           └── FlightDAO.findById()
           └── FlightSeatInventoryDAO.getSeatsForFlight()
               → If empty: SeatSelectionService.ensureInventorySeeded()
                  → INSERT IGNORE INTO flight_seat_inventory SELECT …
           └── SeatDAO.findByAircraft()
           → Builds Map<Long, SeatInfo> merging seat metadata + inventory status
       → Returns JSON {success:true, seats:[{seatId, seatNumber, class, position, status, price, …}]}

9. _renderCabinDiagram() builds seat grid DOM:
   - Groups seats by row (regex on seatNumber)
   - Sorts rows numerically, columns alphabetically
   - Inserts aisle gap between columns C and D (3-3 layout)
   - Calls _buildSeatElement(seat) for each seat
   - Available seats: green (.seat-available), cursor:pointer, click/keydown listeners
   - OCCUPIED: grey (.seat-occupied), cursor:not-allowed, no event listener
   - HOLD: orange (.seat-hold), animated pulse, cursor:not-allowed
   - Already selected: yellow (.seat-selected) via state.selectedSeats Map

10. User clicks a seat → _handleSeatClick(seat)
    → If status !== 'AVAILABLE': shows error
    → Otherwise: state.currentDetailSeat = seat; _showSeatDetail(seat) opens modal

11. Modal displays: seatNumber, class, position, legroom, recline, exitRow,
    washroom distance, galley distance, price
    "Select Seat" button: _selectSeatFromDetail() → _toggleSeatSelection(seatId)
    Toggle adds/removes seat from state.selectedSeats Map
    Cap enforced: selectedSeats.size cannot exceed numPassengers

12. When all required seats selected → _syncButtonStates() enables "Hold Seats" button

13. User clicks "Hold Seats (10 min)" → _holdSeats()
    → POST /passenger/seats/api/hold  {flightId, seatIds, numPassengers, seatClass}
       + X-CSRF-Token header
    └── SeatSelectionServlet.handleApiHold()
        └── SeatSelectionService.validateSeatSelection() → checks class, count, availability
        └── SeatSelectionService.holdSeats()
            → conn.setAutoCommit(false), TRANSACTION_REPEATABLE_READ
            → For each seatId: FlightSeatInventoryDAO.holdSeat(conn, …)
               SQL: UPDATE flight_seat_inventory
                    SET availability_status='HOLD', hold_expires_at=NOW()+10min, booked_by_user_id=?
                    WHERE flight_id=? AND seat_id=? AND availability_status='AVAILABLE'
            → If any UPDATE returns 0 rows: conn.rollback(), return false (409 Conflict)
            → On all success: conn.commit()
        → Returns JSON {success:true, holdId:"HOLD-{flightId}-{userId}", upgradeCost:X.XX}
    → JS receives: state.holdId = holdId; state.holdExpiresAt = now + 10 min
    → _startHoldTimer(): setInterval every 1 second, counts down on "Hold Seats" button label
    → "Confirm & Continue" button enabled

14. Hold expires (if no confirmation):
    → JS interval fires when diff <= 0: clears timer, clears state.selectedSeats
    → Shows error "Hold expired — please re-select your seats"
    → DB: expired hold stays HOLD until sp_expire_seat_holds() runs (manual/scheduled)
      (see §6 for full expiry analysis)

15. User clicks "Confirm & Continue" → _confirmSeats()
    → POST /passenger/seats/confirm  {seatIds: "101,102"}
       + X-CSRF-Token header
    └── SeatSelectionServlet.handleConfirmBooking()
        → Reads flightId, seatClass, numPax, basePrice from session (never from browser)
        → Validates seat count matches numPax
        → For each seatId: SeatDAO.findById() → verifies class matches session class
        → SeatSelectionService.calculateSeatUpgradeCost()
        → Calculates total price (class multiplier × numPax × basePrice + upgrades)
        → session.setAttribute("confirmedSeatIds", seatIds)
        → session.setAttribute("seatUpgradeCost", upgrades)
        → session.setAttribute("estimatedTotal", totalPrice)
        → Returns JSON {success:true, redirectUrl:"/aeroconnect/passenger/booking/passengers"}
    → JS: window.location.href = result.redirectUrl

16. Passenger details page → GET /passenger/booking/passengers
    └── PassengerDetailsServlet.doGet()
        → Reads confirmedSeatIds from session
        → SeatDAO.findById() for each → resolves seat numbers for display
        → Forwards to passengerDetails.jsp with List<Seat>, numPassengers

17. User submits passenger form → POST /passenger/booking/passengers
    └── PassengerDetailsServlet.doPost()
        → For each passenger i (1..numPax):
          params: pax{i}_firstName, pax{i}_lastName, pax{i}_dob, pax{i}_gender,
                  pax{i}_passport, pax{i}_nationality
        → ValidationUtil.sanitise() on all string inputs
        → Validates: firstName/lastName required; DOB parses as LocalDate; passport matches [A-Z0-9]{6,12}
        → Builds List<PassengerInfo>
        → session.setAttribute("pendingPassengerDetails", passengers)
        → Redirect: /passenger/booking/review

18. Review page → GET /passenger/booking/review
    └── BookingReviewServlet.doGet()
        → Reads all pending session attrs
        → FlightDAO.findById(), SeatDAO.findById() per seat
        → Forwards to bookingReview.jsp with flight, seats, passengers, price breakdown

19. User submits → POST /passenger/booking/pay (from review page form)
    └── PaymentServlet.doPost()
        → Validates card form fields (name, 13-19 digit number, MM/YY expiry, 3-4 digit CVV)
        → Test card 4000...0002 simulates decline
        → Reads all session booking data
        → Recalculates total server-side (never trusts session price)
        → Opens REPEATABLE_READ transaction:
          a. For each seatId: inventoryDAO.confirmSeatBooking() 
             SQL: UPDATE flight_seat_inventory SET availability_status='OCCUPIED', hold_expires_at=NULL
                  WHERE flight_id=? AND seat_id=? AND (availability_status='HOLD' OR availability_status='AVAILABLE')
          b. FlightDAO.decrementSeats() — conditional UPDATE: available_X = available_X - N WHERE available_X >= N
          c. BookingDAO.insert() — INSERT into bookings (reference generated by BookingReferenceUtil)
          d. BookingDAO.addSeatToBooking() — INSERT into booking_seats (one per seat/passenger)
          e. BookingDAO.updateSeatsConfirmed() — records seats_confirmed_at and total_seat_upgrades
          f. PassengerInfoDAO.insert() — INSERT into passenger_details (one per passenger)
          g. PaymentDAO.insert() — INSERT into payments (COMPLETED, TXN-UUID ref)
        → conn.commit()
        → Clears all pending session attrs (9 attributes removed)
        → Redirect: /passenger/bookings?id={bookingId}&created=true

20. Booking detail page → GET /passenger/bookings?id=X&created=true
    └── BookingServlet.showBookingDetail()
        → Verifies booking.userId == session user (ownership check)
        → Loads Seats, PassengerInfos, Payments
        → Sets successMsg "🎉 Booking confirmed! …"
        → Forwards to bookingDetail.jsp

21. E-ticket → GET /passenger/bookings/ticket?id=X
    └── ETicketServlet.doGet()
        → Ownership check + status must be CONFIRMED
        → Loads seats and passengers
        → Forwards to eTicket.jsp (printable HTML)
```

---

## Part 3 — Frontend Implementation

### 3.1 seatSelection.jsp

**How JSP receives data:** `SeatSelectionServlet.handleSeatPage()` calls `req.setAttribute()` for `flight`, `seatClass`, `passengers`, `baseFare`, `flightId`. JSP accesses these via EL (`${flight.flightNumber}`, etc.).

**JSTL usage:** Only `<c:out>` and `<fmt:formatNumber>` are needed in this JSP — none appear because all dynamic content is rendered by JavaScript, not by JSTL loops. JSTL is used heavily in `bookingReview.jsp` and `passengerDetails.jsp`.

**How seat information is passed to JavaScript:** Via an inline `<script>` block at the bottom of the JSP:
```html
<script>
  document.addEventListener('DOMContentLoaded', function() {
    window.seatSelectionApp.init({
      flightId:      ${flightId},
      numPassengers: ${passengers},
      baseFare:      ${baseFare},
      seatClass:     '${seatClass}'
    });
  });
</script>
```
This passes the four values as literals into JavaScript. The seat data itself is **not** embedded in the page HTML — it is fetched asynchronously by JavaScript after page load.

**CSRF token injection:**
```html
<meta name="csrf-token" content="${sessionScope._csrfToken}">
```
JavaScript reads this via `document.querySelector('meta[name="csrf-token"]')`.

**Modal:** The `#seatDetailModal` div is present in the HTML with `display:none`. JavaScript shows it via `_showSeatDetail()` / `_closeSeatDetail()` by toggling `el.style.display`. It is a fixed-position overlay using `z-index:1000`. The modal overlay (`#modalOverlay`) covers the full viewport and closes on click.

**Seat grid container:** `<div class="seat-grid" id="seatGrid">` — empty on load; entirely populated by `_renderCabinDiagram()` in JavaScript.

**Selected seats display:** The booking panel shows `<span id="selectedCount">` and `<span id="statusIndicator">`. When selection is incomplete, `statusIndicator` shows "N more needed" in amber. When complete, it shows "✓ Complete" in green.

**Hold countdown:** The "Hold Seats (10 min)" button text is overwritten every second by `_startHoldTimer()` to show `M:SS` remaining.

**Booking controls:** The two buttons `#holdBtn` and `#confirmBtn` start disabled. `#holdBtn` enables when `selectedSeats.size === numPassengers`. `#confirmBtn` enables only after a successful hold response sets `state.holdId`.

---

### 3.2 CSS (seatSelection.css)

**Layout:** `.seat-selection-container` is a `display:flex` with `gap:2rem`. Left column (`.cabin-wrapper`, `flex:1`) contains the diagram. Right column (`.booking-panel`, fixed `width:320px`, `position:sticky; top:20px`) is the booking panel.

**Seat dimensions:** `width:2.5rem; height:2.5rem` on desktop; shrinks to `2rem` at 768px and `1.75rem` at 640px.

**Seat colors:**
- `.seat-available` — `background:#10b981` (green); hover `#059669` with `transform:scale(1.1)`
- `.seat-occupied` — `background:#9ca3af` (grey)
- `.seat-selected` — `background:#eab308 !important` (yellow) with ring shadow
- `.seat-hold` — `background:#f97316` (orange) with `@keyframes pulse` (opacity 1→0.7→1, 2s)
- Default (unavailable, no class) — `background:#e5e7eb`

**Extra legroom indicator:** `.seat-legroom` adds `box-shadow: inset 0 0 0 2px #3b82f6` (blue inner border). `.seat-exit` adds a red inner border.

**Cabin diagram:** `.cabin-diagram` has a `linear-gradient(135deg, #f3f4f6, #e5e7eb)` background, 8px border-radius, and `overflow-x:auto` for horizontal scroll on small screens.

**Aisle gap:** Rendered as an inline `<span style="width:1.5rem;display:inline-block">` between columns C and D in each row.

**Responsive:** At ≤1024px the layout stacks vertically. The booking panel becomes `width:100%; position:static`.

**Accessibility:** `prefers-reduced-motion` media query disables all transitions and animations. `prefers-contrast:more` increases border widths. Seats and buttons have `outline:2px solid #3b82f6` on focus.

---

### 3.3 JavaScript (seatSelection.js)

The module is an IIFE that returns `{init}`. All state is private.

**State object:**
```javascript
const state = {
  flightId, numPassengers, baseFare, seatClass,
  selectedSeats: new Map(),   // seatId → SeatInfo
  allSeats: new Map(),        // seatId → SeatInfo
  recommendedSeats: [],
  currentDetailSeat: null,
  holdId: null,
  holdExpiresAt: null,
  holdTimer: null
};
```

**`init(config)`** — Entry point. Copies config into state, calls `_updatePassengerCount()`, `_loadSeatMap()`, `_setupEventListeners()`.

**`_setupEventListeners()`** — Attaches all event handlers via `addEventListener`. No inline `onclick` attributes anywhere. Uses event delegation on `#recommendationsList` for dynamically generated recommendation card "Select" buttons (looks for `[data-rec-seat-id]` on click target).

**`_loadSeatMap()`** — `fetch(API_BASE + '?flightId=' + state.flightId)`. On success: populates `state.allSeats` Map, calls `_renderCabinDiagram()`, `_updatePricing()`.

**`_renderCabinDiagram()`** — Groups `state.allSeats` by row (regex `seatNumber.match(/^(\d+)/)[1]`), sorts rows numerically, iterates seats in each row sorted by last character (letter). Adds `.aisle-gap` spacer at column index 3 (between C and D). Calls `_buildSeatElement(seat)` for each seat.

**`_buildSeatElement(seat)`** — Creates `<div class="seat seat-{status}">`. Adds `seat-legroom` / `seat-exit` classes. Overrides with `seat-selected` if in `state.selectedSeats`. Adds click + keydown (Enter/Space) handlers only for available seats.

**`_handleSeatClick(seat)`** — Guards against non-AVAILABLE. Sets `state.currentDetailSeat`, calls `_showSeatDetail(seat)`.

**`_showSeatDetail(seat)`** — Populates all modal `#detail*` elements. Updates "Select Seat" / "Deselect Seat" button text based on current selection. Shows modal + overlay, moves focus to button.

**`_closeSeatDetail()`** — Hides modal + overlay, nulls `state.currentDetailSeat`.

**`_toggleSeatSelection(seatId)`** — Central selection logic. Deselects if already in Map. Selects only if `state.selectedSeats.size < state.numPassengers`. Calls `_updateUI()`.

**`_selectSeatFromDetail()`** — Calls `_toggleSeatSelection(currentDetailSeat.seatId)` then `_closeSeatDetail()`.

**`_getRecommendations()`** — Reads checked preference checkboxes, fetches `/api/recommend`. Calls `_renderRecommendations()` on success.

**`_renderRecommendations()`** — Builds DOM: `.recommendation-item` divs with seat number, score, reasons, and a button with `data-rec-seat-id` for event delegation. Shows `#recommendationsSection`.

**`_holdSeats()`** — Validates count, disables button, POSTs to `/api/hold`. On success: sets `state.holdId`, `state.holdExpiresAt = now + 10 min`, calls `_startHoldTimer()`, enables `#confirmBtn`.

**`_startHoldTimer()`** — `setInterval(1000)`. Each tick: checks `state.holdExpiresAt - Date.now()`. On expiry: clears interval, nulls hold state, clears selectedSeats, shows error, calls `_updateUI()`. Otherwise: writes `M:SS` to `#holdBtn.textContent`.

**`_confirmSeats()`** — Validates count and `state.holdId`, POSTs to `/confirm`. On success: shows success message, `setTimeout(800)` then `window.location.href = result.redirectUrl`.

**`_updateUI()`** — Calls `_updateSelectedCount()`, `_updatePricing()`, `_renderCabinDiagram()`, `_syncButtonStates()`, `_syncRecommendationLabels()`.

**`_syncButtonStates()`** — `#holdBtn` enabled when count matches AND no active timer. `#confirmBtn` enabled when `state.holdId` is set.

**`_updatePricing()`** — Sums `seat.price` from `state.selectedSeats`. Displays base (`baseFare × numPassengers`), seat upgrades, and total.

**`_flashAlert(msg, cls)`** — Creates `.alert` div, prepends to `<main>`, removes after 5 seconds.

**`_esc(str)`** — HTML-escapes `& < > "` for safe insertion into innerHTML.

---

## Part 4 — Backend Implementation

### 4.1 SeatSelectionServlet

**URL mapping:** `/passenger/seats/*`
**Authentication:** Manual check at top of `doGet` and `doPost` — if `session.getAttribute("loggedInUser") == null`, redirect to login (GET) or return 401 JSON (POST APIs).

**GET /select:** Reads URL params, cross-checks `flightId` against `session.pendingFlightId`. If mismatch: redirects to search. Loads flight via `FlightDAO.findById()`. Forwards to `seatSelection.jsp`.

**GET /api:** Returns full seat map as JSON array. Calls `SeatSelectionService.getFlightSeatMap()`. Each entry: `{seatId, seatNumber, class, position, window, aisle, legroom, exitRow, status, price, washroom, galley, recline}`.

**GET /api/recommend:** Params: `flightId, seatClass, preferences` (comma-separated), `numSeats`. Calls `SeatSelectionService.recommendSeats()`. Returns `{seatId, seatNumber, score, reasons[]}`. Validates `numSeats` 1–9.

**POST /api/hold:** Params: `flightId, seatIds` (CSV), `numPassengers, seatClass`. Verifies count. Calls `validateSeatSelection` then `holdSeats`. Returns `{holdId, upgradeCost}`.

**POST /api/release:** Params: `flightId, seatIds`. Calls `SeatSelectionService.releaseSeats()`.

**POST /confirm:** Reads `seatIds` from request; all other booking parameters from session only. Validates seatId class against session class (prevents selecting wrong class via manipulated request). Calculates pricing server-side. Stores `confirmedSeatIds`, `seatUpgradeCost`, `estimatedTotal` in session. Returns `{success, redirectUrl}`.

**Exception handling:** SQL exceptions caught in `doPost`, logged, and return 500 JSON.

---

### 4.2 SeatSelectionService

**`getFlightSeatMap(flightId)`** — Auto-seeds `flight_seat_inventory` via `ensureInventorySeeded()` using `INSERT IGNORE … SELECT` if no rows exist. Merges `List<Seat>` with `Map<Long, FlightSeatInventory>` to build `Map<Long, SeatInfo>`.

**`recommendSeats(flightId, aircraftId, seatClass, preferences, numSeats)`** — Calls `getAircraftLayout(flightId)` to get row count, delegates to `SeatRecommendationEngine`.

**`validateSeatSelection(flightId, seatIds, numPassengers, seatClass)`** — Verifies count, class match, and each seat's status is AVAILABLE or a valid (non-expired) HOLD. Uses `FlightSeatInventory.isHoldValid()`.

**`holdSeats(flightId, seatIds, userId)`** — Opens REPEATABLE_READ transaction. Calls `inventoryDAO.holdSeat(conn, …)` per seat. If any returns `false` (0 rows affected), rolls back and returns `false`. Atomicity: all-or-nothing.

**`confirmSeatBooking(flightId, bookingId, seatIds, userId)`** — Opens REPEATABLE_READ transaction. Calls `inventoryDAO.confirmSeatBooking(conn, …)` per seat. Same rollback-on-failure pattern. Called by `SeatSelectionService`; the actual call in production is from `PaymentServlet` directly to `inventoryDAO.confirmSeatBooking()`.

**`calculateSeatUpgradeCost(seatIds)`** — Sums `seat_price_adjustment` from `seats` table for each given seat ID.

**`expireStaleHolds()`** — Delegates to `inventoryDAO.expireStaleHolds()`. **Not called on a schedule** — must be triggered externally (see §6).

**`ensureInventorySeeded(flightId, aircraftId)`** — `INSERT IGNORE INTO flight_seat_inventory … SELECT … FROM seats WHERE aircraft_id = ?`. Safe to call concurrently due to `IGNORE`.

---

### 4.3 SeatRecommendationEngine

**Scoring weights (compiled constants):**
- Window seat match: +30
- Aisle seat match: +15
- Extra legroom match: +25
- Quiet zone (distance from galley/washroom > 5 rows): +10 each
- Front of plane (row ≤ totalRows/3): +15
- Exit row: +10
- Low price (no price adjustment): +10
- Middle seat (not preferred): −15
- Too close to galley/washroom (< 3 rows): −10 each
- No recline: −5

Base score: 50. Clamped to 0–100.

Returns top 3–5 recommendations (numSeats + 2, capped at 5).

---

### 4.4 FlightSeatInventoryDAO

**Key SQL queries:**

```sql
-- holdSeat(): atomic hold — only succeeds if AVAILABLE
UPDATE flight_seat_inventory
SET availability_status = 'HOLD',
    hold_expires_at = ?,          -- LocalDateTime.now().plusMinutes(10)
    booked_by_user_id = ?,
    updated_at = CURRENT_TIMESTAMP
WHERE flight_id = ? AND seat_id = ?
  AND availability_status = 'AVAILABLE'

-- releaseSeat(): unconditional release
UPDATE flight_seat_inventory
SET availability_status = 'AVAILABLE',
    hold_expires_at = NULL,
    booked_by_user_id = NULL,
    updated_at = CURRENT_TIMESTAMP
WHERE flight_id = ? AND seat_id = ?

-- confirmSeatBooking(): confirms HOLD or AVAILABLE → OCCUPIED
UPDATE flight_seat_inventory
SET availability_status = 'OCCUPIED',
    hold_expires_at = NULL,
    booked_by_user_id = ?,
    updated_at = CURRENT_TIMESTAMP
WHERE flight_id = ? AND seat_id = ?
  AND (availability_status = 'HOLD' OR availability_status = 'AVAILABLE')

-- expireStaleHolds():
UPDATE flight_seat_inventory
SET availability_status = 'AVAILABLE',
    hold_expires_at = NULL,
    booked_by_user_id = NULL
WHERE availability_status = 'HOLD'
  AND hold_expires_at < NOW()
```

**Concurrency note:** The `SQL_FIND_BY_FLIGHT_FOR_UPDATE` query (`SELECT … FOR UPDATE`) is defined as a constant but **not called anywhere in the DAO's public methods**. The concurrency protection comes instead from the conditional `WHERE availability_status = 'AVAILABLE'` clause in `holdSeat()`, which acts as an optimistic lock — only one `UPDATE` can claim a seat first; subsequent ones find `availability_status ≠ 'AVAILABLE'` and return 0 rows.

**Transaction management:** `holdSeat` and `confirmSeatBooking` require a caller-provided `Connection`. Read-only methods open their own connections via `DatabaseUtil.getConnection()`.

---

### 4.5 PaymentServlet (booking transaction)

The final booking is created atomically in a single REPEATABLE_READ transaction spanning 7 operations:

1. `inventoryDAO.confirmSeatBooking()` × numSeats → OCCUPIED
2. `FlightDAO.decrementSeats()` → `UPDATE flights SET available_X = available_X - N WHERE id=? AND available_X >= N`
3. `BookingDAO.insert()` → `INSERT INTO bookings`
4. `BookingDAO.addSeatToBooking()` × numSeats → `INSERT INTO booking_seats`
5. `BookingDAO.updateSeatsConfirmed()` → records upgrade fees
6. `PassengerInfoDAO.insert()` × numPassengers → `INSERT INTO passenger_details`
7. `PaymentDAO.insert()` → `INSERT INTO payments (COMPLETED)`

If any step fails, the entire transaction rolls back. The booking reference is generated by `BookingReferenceUtil.generate()`: format `ARC` + 6 characters from `[ABCDEFGHJKLMNPQRSTUVWXYZ23456789]` via `SecureRandom`.

---

## Part 5 — Database Design

### 5.1 Table Descriptions

**`users`**
- PK: `id BIGINT UNSIGNED AUTO_INCREMENT`
- `email VARCHAR(255) NOT NULL UNIQUE`
- `password_hash VARCHAR(72)` — BCrypt hash
- `role ENUM('PASSENGER','ADMIN') DEFAULT 'PASSENGER'`
- `is_active BOOLEAN DEFAULT TRUE`

**`aircraft`**
- PK: `id`; `registration VARCHAR(20) UNIQUE`
- `model, manufacturer, total_seats, economy_seats, business_seats, first_class_seats`

**`flights`**
- PK: `id`; FK → `aircraft.id`
- `flight_number VARCHAR(20) UNIQUE`
- `origin_code CHAR(3)`, `destination_code CHAR(3)` — IATA codes
- `departure_time, arrival_time DATETIME`
- `base_price DECIMAL(10,2)`
- `status ENUM('SCHEDULED','BOARDING','DEPARTED','ARRIVED','CANCELLED','DELAYED')`
- `available_economy, available_business, available_first INT` — denormalized counters, decremented by `PaymentServlet`, incremented by cancellation

**`seats`** (extended by migration 01)
- PK: `id`; FK → `aircraft.id`
- `seat_number VARCHAR(5)` — e.g. "12A"; UNIQUE per aircraft
- `seat_class ENUM('ECONOMY','BUSINESS','FIRST')`
- `is_window, is_aisle BOOLEAN`
- Added by migration 01: `has_extra_legroom, recline_type ENUM('STANDARD','LIMITED','NONE'), is_exit_row, is_bulk_head, seat_price_adjustment DECIMAL(6,2), distance_from_washroom INT, distance_from_galley INT, updated_at`

**`bookings`** (extended by migration 01)
- PK: `id`; FK → `users.id`, `flights.id`
- `booking_reference VARCHAR(10) UNIQUE` — format ARC + 6 chars
- `seat_class ENUM('ECONOMY','BUSINESS','FIRST')`
- `num_passengers INT`
- `total_price DECIMAL(10,2)`
- `status ENUM('PENDING','CONFIRMED','CANCELLED','COMPLETED')`
- Added by migration 01: `seats_confirmed_at TIMESTAMP, total_seat_upgrades DECIMAL(10,2)`

**`booking_seats`**
- PK: `id`; FKs → `bookings.id`, `seats.id`
- `passenger_name VARCHAR(200)`
- `UNIQUE KEY uq_booking_seat (booking_id, seat_id)` — prevents duplicate seat assignment per booking
- Added by migration 02: `passenger_order INT DEFAULT 1`

**`flight_seat_inventory`** (created by migration 01)
- PK: `id`; FKs → `flights.id`, `seats.id`, `users.id` (booked_by_user_id, SET NULL on user delete)
- `availability_status ENUM('AVAILABLE','OCCUPIED','HOLD') DEFAULT 'AVAILABLE'`
- `hold_expires_at TIMESTAMP DEFAULT NULL`
- `booked_by_user_id BIGINT UNSIGNED DEFAULT NULL`
- `special_status VARCHAR(50)` — for BLOCKED/MAINTENANCE (defined but not set by any code path)
- `UNIQUE KEY uq_flight_seat (flight_id, seat_id)` — prevents duplicate inventory rows

**`seat_preferences`** (created by migration 01)
- PK: `id`; FK → `bookings.id`
- `has_infant, has_pet BOOLEAN`
- `UNIQUE KEY uq_booking_prefs (booking_id)`
- **Status: Defined in DB and model but never written or read by any active code path.** The `SeatInfo` DTO has `nearbyInfant/nearbyPet` fields with a `// TODO` comment in `SeatSelectionService.getFlightSeatMap()`.

**`payments`**
- PK: `id`; FK → `bookings.id`
- `method ENUM('CREDIT_CARD','DEBIT_CARD','BANK_TRANSFER','WALLET')`
- `status ENUM('PENDING','COMPLETED','FAILED','REFUNDED')`
- `transaction_ref VARCHAR(100)` — format `TXN-{UUID[:12]}`
- `paid_at TIMESTAMP`

**`passenger_details`** (created by migration 02)
- PK: `id`; FKs → `bookings.id`, `seats.id`
- `first_name, last_name, date_of_birth, gender, passport_number, nationality`
- `passenger_order INT` — 1 = primary

**`boarding_passes`** (defined in schema.sql)
- PK: `id`; FKs → `bookings.id`, `seats.id`
- `barcode VARCHAR(100) UNIQUE`
- **Status: Table created but no code inserts into it.** The ETicket page shows booking data, not boarding pass records.

### 5.2 Seed Data

Migration 01 seeds `flight_seat_inventory` for all flights:
```sql
INSERT INTO flight_seat_inventory (flight_id, seat_id, availability_status)
SELECT f.id, s.id, 'AVAILABLE'
FROM flights f CROSS JOIN seats s WHERE s.aircraft_id = f.aircraft_id
ON DUPLICATE KEY UPDATE availability_status = availability_status;
```

Aircraft 1 (Boeing 737-800) specific seat enhancements:
- Business seats: `has_extra_legroom=TRUE, seat_price_adjustment=50.00`
- Rows 7–8: `is_exit_row=TRUE, distance_from_washroom=12, distance_from_galley=8`
- Row 4: `is_bulk_head=TRUE, distance_from_galley=2, distance_from_washroom=15`

---

## Part 6 — Five-Minute Hold System

**Actual hold duration:** The hold is **10 minutes**, not 5. `SeatSelectionService.HOLD_DURATION_MINUTES = 10`. JavaScript also uses `10 * 60_000`. The user-facing button says "Hold Seats (10 min)".

**Step 1 — First seat selection:** Clicking a seat opens the detail modal. No hold is created yet. The hold is created only when the user clicks "Hold Seats (10 min)" button after selecting all required seats.

**Step 2 — Hold creation:** JavaScript `_holdSeats()` POSTs to `/api/hold`. `SeatSelectionService.holdSeats()` runs:
1. Opens REPEATABLE_READ transaction
2. For each seatId: `UPDATE flight_seat_inventory SET status='HOLD', hold_expires_at=NOW()+10min, booked_by_user_id=? WHERE flight_id=? AND seat_id=? AND status='AVAILABLE'`
3. If any returns 0 rows → rollback all; return 409
4. If all succeed → commit

**Step 3 — Where the hold is stored:** In `flight_seat_inventory.hold_expires_at` (server-side `TIMESTAMP`) and `flight_seat_inventory.booked_by_user_id`. The JavaScript also stores `state.holdExpiresAt = new Date(Date.now() + 10 * 60_000)` client-side for the countdown display.

**Step 4 — Expiry timestamp:** Server: `LocalDateTime.now().plusMinutes(10)`. Client: `Date.now() + 600_000ms`. These are computed independently on their respective clocks — there is no timestamp synchronisation between server and client. If the clocks differ, the client countdown may show incorrect remaining time, but the server enforces the actual expiry.

**Step 5 — How JS knows remaining time:** It doesn't poll the server. It computes the difference between `state.holdExpiresAt` (set when hold was created) and `Date.now()` on each 1-second interval tick.

**Step 6 — Selecting another seat:** `_toggleSeatSelection()` changes `state.selectedSeats` only. No new hold API call is made; the existing hold remains for the previously-held seats. If the user wants to hold different seats, they must release first (but there is no UI for that — the existing hold is replaced only when the user selects a different set and clicks "Hold Seats" again, which creates a new hold for the new set without releasing the old hold from the DB).

**Step 7 — Timer reset:** The timer does **not** reset on new seat selection. It resets only when "Hold Seats" is clicked again (a new hold replaces the timer).

**Step 8 — Page refresh:** `state.holdExpiresAt` and `state.holdId` live in JavaScript memory. A refresh clears them. The user sees the seat map freshly loaded with the held seats shown as HOLD (orange, not clickable). The hold remains in the DB until it expires. The user cannot see their own hold as "selected" after refresh, but other users will see those seats as HOLD.

**Step 9 — Browser close:** JavaScript state is lost. Same as refresh. The hold remains in the DB, keeping the seat unavailable until `hold_expires_at` passes.

**Step 10 — When 5 minutes expire (actually 10):**
- **Frontend:** `_startHoldTimer()` detects `diff <= 0`, clears interval, clears `state.selectedSeats`, shows error message, calls `_updateUI()` which re-renders the diagram. But the seat map data shown is stale (not re-fetched). The user needs to click "Get Recommendations" or trigger a reload to see the freed seat.
- **Backend:** The seat remains in HOLD status until `sp_expire_seat_holds()` is called. There is no background job in the Java code — `SeatSelectionService.expireStaleHolds()` is defined but never called on a schedule. The stored procedure in migration 01 must be called externally (e.g., via MySQL Event Scheduler or a cron calling the SP). Until it runs, the seat appears as HOLD in the map.

**Step 11 — How expired holds are released:** Manually via `sp_expire_seat_holds()` SP (SQL migration 01) or programmatically via `FlightSeatInventoryDAO.expireStaleHolds()`. Neither is wired to a timer or scheduler in the Java application.

**Step 12 — Can another user select an expired seat?** Yes, but only after the cleanup runs. If the cleanup hasn't run, the seat appears HOLD (orange) to other users and the `holdSeat()` UPDATE will fail (status is not AVAILABLE). After cleanup, it reverts to AVAILABLE and is selectable.

**Step 13 — Backend prevention of booking an expired hold:** `PaymentServlet` calls `inventoryDAO.confirmSeatBooking()` which only succeeds if `availability_status = 'HOLD' OR availability_status = 'AVAILABLE'`. An expired hold that hasn't been cleaned up still has status HOLD, so the confirmation would succeed. If the hold was cleaned up, it has status AVAILABLE, so confirmation also succeeds. The hold expiry time is not re-checked at confirmation time — only at the hold creation step.

**Frontend countdown vs server-side expiry:** The JS countdown is cosmetic. It tells the user how long they have. The actual hold lives in the DB timestamp and is enforced by the conditional WHERE clause in `holdSeat()` and by the cleanup procedure. A user who ignores the countdown and tries to book after expiry will succeed only if the hold hasn't been cleaned up and their hold row is still present.

---

## Part 7 — Concurrency and Race Conditions

**Protection mechanism:** Conditional `UPDATE` with `WHERE availability_status = 'AVAILABLE'`. MySQL executes this atomically at the row level. If two users attempt `holdSeat()` for the same seat simultaneously:

- User A's UPDATE runs first: finds status = 'AVAILABLE', sets it to 'HOLD', returns 1 row affected → success.
- User B's UPDATE runs: finds status = 'HOLD' (not 'AVAILABLE'), returns 0 rows → `holdSeat()` returns false → `holdSeats()` rolls back → returns 409 to User B's browser → JavaScript shows "Could not hold seats — please try again".

**Transaction isolation level:** `TRANSACTION_REPEATABLE_READ` is set before hold and confirm operations. This prevents non-repeatable reads within the transaction but does not prevent phantom rows.

**`SELECT … FOR UPDATE`:** The constant `SQL_FIND_BY_FLIGHT_FOR_UPDATE` is defined in `FlightSeatInventoryDAO` but **never called in any method**. The locking is entirely via the conditional UPDATE, not pessimistic SELECT FOR UPDATE.

**`UNIQUE KEY uq_flight_seat (flight_id, seat_id)`:** Prevents duplicate inventory rows but does not prevent double booking.

**`UNIQUE KEY uq_booking_seat (booking_id, seat_id)`:** Prevents the same seat being added twice to the same booking, but does not prevent two different bookings from getting the same seat (that is handled by the OCCUPIED status check in `confirmSeatBooking()`).

**Realistic scenario — User A and User B both click seat 12A:**

1. Both browsers call GET `/api?flightId=X`. Both receive `{status: "AVAILABLE"}`.
2. Both click seat 12A, open the modal, click "Select Seat".
3. Both click "Hold Seats".
4. Both POSTs reach `SeatSelectionServlet.handleApiHold()` near-simultaneously.
5. MySQL serialises the two UPDATE statements on seat 12A's row.
6. User A's UPDATE: `... WHERE ... AND availability_status = 'AVAILABLE'` → 1 row changed. Hold committed.
7. User B's UPDATE: same seat, now has `availability_status = 'HOLD'` → 0 rows changed → `holdSeat()` returns false → rollback → 409 → JS shows error.
8. User B sees "Could not hold seats — please try again". The seat map (if reloaded) now shows seat 12A as HOLD/orange.

**What is NOT protected:**
- No re-check of hold ownership at confirmation. The `confirmSeatBooking()` SQL accepts both HOLD and AVAILABLE. If User A's hold expired and was cleaned up before payment, any user (including User B) could confirm that seat.
- No `SELECT FOR UPDATE` to prevent dirty reads between validateSeatSelection and holdSeat.
- The `validateSeatSelection()` call in `handleApiHold()` is a separate read without locking. Between that read and the `holdSeat()` UPDATE, another thread could change the seat status (TOCTOU gap — mitigated in practice by the conditional UPDATE but not eliminated).

---

## Part 8 — Seat State Management

**States and colors:**

| State | CSS class | Color | Selectable |
|---|---|---|---|
| AVAILABLE | `.seat-available` | Green `#10b981` | Yes |
| OCCUPIED | `.seat-occupied` | Grey `#9ca3af` | No |
| HOLD (other user) | `.seat-hold` | Orange `#f97316` | No |
| Selected (current user) | `.seat-selected` | Yellow `#eab308` | Toggleable |
| Extra legroom | `.seat-legroom` (modifier) | Blue inner border | Modifier only |
| Exit row | `.seat-exit` (modifier) | Red inner border | Modifier only |

**Transitions:**

```
AVAILABLE → HOLD       (holdSeat() → SQL UPDATE WHERE status='AVAILABLE')
HOLD      → AVAILABLE  (releaseSeat() or expireStaleHolds())
HOLD      → OCCUPIED   (confirmSeatBooking() WHERE status='HOLD' OR 'AVAILABLE')
AVAILABLE → OCCUPIED   (confirmSeatBooking() — covers case where hold expired but seat not yet cleaned)
OCCUPIED  → AVAILABLE  (releaseSeat() on booking cancellation via BookingServlet.handleCancelBooking())
```

**How frontend gets correct state:** On page load, `_loadSeatMap()` fetches `/api` which reads the current `flight_seat_inventory.availability_status` from the DB. After that, the seat map is **not refreshed automatically** — it only re-renders from the in-memory `state.allSeats` Map. If another user grabs a seat after the initial load, the first user's map becomes stale.

**Refresh mechanism:** There is no polling or WebSocket. The map refreshes when the user manually reloads the page or navigates away and back.

---

## Part 9 — Booking Confirmation

**Request payload to `/confirm`:**
- Form-encoded: `seatIds=101,102` (comma-separated)
- Header: `X-CSRF-Token: <token>`

**Backend validation in `handleConfirmBooking()`:**
1. `seatIdsParam` must be non-null and non-blank.
2. `flightId, seatClass, numPax, basePrice` read from session — if any is null, session expired (400).
3. Parsed seatIds count must equal session `numPax`.
4. For each seatId: `SeatDAO.findById()` — seat must exist AND `seat.getSeatClass().name().equals(seatClass)` from session (class tampering check).
5. Upgrade cost calculated server-side.
6. Total price calculated server-side.
7. Session updated with `confirmedSeatIds`, `seatUpgradeCost`, `estimatedTotal`.

**Hold ownership validation:** No explicit check at this step. The class check and count check are performed. The hold ownership is enforced implicitly when `PaymentServlet` calls `confirmSeatBooking()` which only succeeds if the row's status allows it.

**Expiry validation:** Not performed at the `/confirm` step. Performed only implicitly at payment when the UPDATE condition `status = 'HOLD' OR status = 'AVAILABLE'` is evaluated.

**What if confirmation fails halfway:**
- `PaymentServlet` rolls back the entire transaction on any failure.
- Seats remain in HOLD/AVAILABLE status.
- No booking record is created.
- No payment record is created.
- Session booking attributes are **not** cleared on failure.
- User is redirected back to payment.jsp with error message.

**Booking ID generation:** MySQL `AUTO_INCREMENT` via JDBC `Statement.RETURN_GENERATED_KEYS`. Booking reference is a separate field generated by `BookingReferenceUtil.generate()` (ARC + 6 chars from SecureRandom).

**Booking-seat association:** `booking_seats` table rows inserted one per seat. Each row has `passenger_name` (taken from `PassengerInfo.getFullName()`).

---

## Part 10 — Security

### Implemented mechanisms

**Authentication:** Session-based. `AuthServlet` stores the `User` object in `HttpSession` on successful BCrypt verify. `AuthFilter` checks for `loggedInUser` on all `/passenger/*` and `/admin/*` requests.

**Session management:** Session timeout 60 minutes (web.xml). `HttpOnly` cookie flag set. Session invalidated on logout. New session created on login (`req.getSession(true)`).

**CSRF protection:** `CsrfFilter` enforces a `_csrf` form parameter or `X-CSRF-Token` header on all POST/PUT/DELETE requests except `/auth/*`. Token is a 24-byte `SecureRandom`-generated value, Base64-URL-encoded, stored per session. The token is injected into pages via `<meta name="csrf-token">` (for JS) and `<input type="hidden" name="_csrf">` (for forms).

**SQL injection prevention:** All queries use `PreparedStatement` with `?` placeholders. No string concatenation in SQL queries. `seat_class` values are validated against an enum before use.

**Input validation:** `ValidationUtil` validates email format (regex), phone format, passport format (`[A-Z0-9]{6,12}`), password complexity. `sanitise()` trims and returns null for blank strings.

**Authorization:** `AuthFilter` blocks non-admins from `/admin/*`. `BookingServlet` and `ETicketServlet` verify `booking.getUserId().equals(user.getId())` before returning booking data.

**Server-side booking validation:** Class, count, and pricing are re-derived from session in `SeatSelectionServlet.handleConfirmBooking()`. Total price is recalculated in `PaymentServlet.doPost()` and never taken from the browser.

**Duplicate booking prevention:** `uq_booking_seat(booking_id, seat_id)` prevents the same seat being assigned twice to one booking. The `WHERE status='AVAILABLE'` condition in `holdSeat()` and `WHERE status IN ('HOLD','AVAILABLE')` in `confirmSeatBooking()` prevent double-booking at the inventory level.

### Security weaknesses identified

1. **db.properties contains plaintext credentials** in the repository (`password=sehaj@sqlRootPass123`). Should use environment variables or a vault. The code supports env-var override but the default file exposes credentials.

2. **No server-side hold expiry check at confirmation.** `PaymentServlet` does not verify `hold_expires_at > NOW()` before confirming. An expired hold with `status='HOLD'` (not yet cleaned up) can still be confirmed successfully.

3. **`SELECT … FOR UPDATE` defined but unused.** The constant `SQL_FIND_BY_FLIGHT_FOR_UPDATE` exists in `FlightSeatInventoryDAO` but is never called. The optimistic conditional UPDATE provides adequate protection in most cases but under extreme concurrency is not equivalent to pessimistic locking.

4. **No background scheduler for stale hold cleanup.** `SeatSelectionService.expireStaleHolds()` exists but is never called on a schedule. Seats can remain HOLD indefinitely until a manual trigger.

5. **No rate limiting.** The hold and confirm endpoints have no rate limiting. A malicious user could spam the hold endpoint to briefly lock many seats.

6. **Stale seat map on client.** No polling or WebSocket means the displayed seat state can lag behind actual DB state. A user could click a seat shown as AVAILABLE that was just held by another user. The hold API call will correctly reject it (409), but the UX is poor.

7. **Hold can be bypassed.** `SeatSelectionServlet.handleConfirmBooking()` stores `confirmedSeatIds` from the request without verifying that the user actually holds those seats in `flight_seat_inventory`. A user could call `/confirm` with seat IDs they never called `/api/hold` on. The class check is performed but no hold ownership check.

8. **`PriceBreakdown` DTO unused.** The `dto/PriceBreakdown.java` class is defined but not used in any code path.

9. **`seat_preferences` and `boarding_passes` tables unused.** Both are created by SQL scripts and have model classes but no code path writes to them.

10. **No HTTPS enforcement.** The application has no redirect from HTTP to HTTPS. HttpOnly is set but `Secure` flag is not in web.xml's `<cookie-config>`.

---

## Part 11 — Real-World Scenarios

### Scenario A: One user selects three available seats and confirms within five minutes

1. User searches, selects flight, opens seat map. JS loads `/api`, renders all seats.
2. User clicks seats 7A, 7B, 7C. Each click opens modal; "Select Seat" toggles. After 3 selections, `statusIndicator` shows "✓ Complete", `#holdBtn` enables.
3. "Hold Seats (10 min)" clicked. POST to `/api/hold` with `seatIds=7A_id,7B_id,7C_id`. Server runs REPEATABLE_READ transaction; 3 UPDATEs succeed; commit.
4. JS receives `{success:true}`, starts 10-minute countdown on button.
5. "Confirm & Continue" button enabled. User clicks it.
6. POST to `/confirm`. Server validates class, count, seat classes. Stores in session. Returns redirect URL.
7. JS navigates to `/passenger/booking/passengers`.
8. User fills passenger details. POST validated. Session gets `pendingPassengerDetails`.
9. Review page loaded. User clicks "Proceed to Payment".
10. User enters card details. POST to `/passenger/booking/pay`.
11. Server: REPEATABLE_READ transaction. 3 `confirmSeatBooking()` UPDATEs → OCCUPIED. `decrementSeats()` runs. `bookings` row inserted. 3 `booking_seats` rows. `passenger_details` rows. Payment row inserted. Commit.
12. Session cleared. Redirect to `/passenger/bookings?id=X&created=true`.
13. Booking detail shows success message and reference.

### Scenario B: User selects a seat but does not confirm before ten minutes

1. User selects seats, clicks "Hold Seats". Seats set to HOLD in DB.
2. User leaves the tab open but idle.
3. After 10 minutes: JS `_startHoldTimer()` detects `diff <= 0`. Clears timer, clears `state.selectedSeats`, shows "Hold expired — please re-select your seats". `#confirmBtn` disabled.
4. User now must re-select and re-hold.
5. DB: seats remain HOLD until `sp_expire_seat_holds()` runs. If it runs, seats revert to AVAILABLE. If it hasn't run, those seats appear HOLD (orange) even though the hold expired — another user cannot hold them until cleanup runs.

### Scenario C: Two users attempt to reserve the same seat

(Detailed in §7.) User B receives a 409 "Could not hold seats" response. Seat belongs to User A.

### Scenario D: User refreshes the page after selecting seats

1. `state.holdId` and `state.selectedSeats` are lost. The page reloads and re-fetches the seat map.
2. If the user had already called `holdSeats()`: seats appear HOLD (orange) in the map. They cannot be re-selected. The user is effectively stuck — they can see their seats are held but cannot interact with them from the UI. They must wait for the hold to expire naturally.
3. If the user had NOT called `holdSeats()`: seats appear AVAILABLE (green) again and can be re-selected normally.
4. The session `confirmedSeatIds` and `holdId` are NOT stored in the HTTP session — only in JS state — so the hold persists in the DB but is invisible to the refreshed page.

### Scenario E: User tries to confirm an expired reservation

(Covered in §6.) The `/confirm` endpoint does not check expiry. The hold status in the DB determines outcome:
- If hold still in DB as HOLD (not yet cleaned): confirmation succeeds. `confirmSeatBooking()` accepts HOLD status.
- If hold cleaned to AVAILABLE: confirmation also succeeds (the WHERE clause accepts AVAILABLE too).
- The user effectively gets the booking regardless of the hold being "expired" from a UI perspective, as long as no one else grabbed the seat.

This is a security/correctness gap: the hold timer is not enforced at booking time.

### Scenario F: User manipulates the frontend to select a grey seat

1. User uses browser DevTools to change a `.seat-occupied` element's class to `.seat-available` and fires a click event.
2. `_buildSeatElement()` checks `seat.status === 'AVAILABLE'` before attaching click handlers. A DOM class change doesn't change `seat.status` in `state.allSeats`. The click handler won't be attached — the DOM manipulation has no effect.
3. Even if the user crafts a direct `fetch('/api/hold', {body: 'seatIds=X'})` call with a valid CSRF token, the server's `holdSeat()` SQL checks `WHERE availability_status = 'AVAILABLE'`. An OCCUPIED seat returns 0 rows → 409.
4. Even if the user bypasses the hold entirely and POSTs to `/confirm` with an occupied seat ID, `PaymentServlet`'s `confirmSeatBooking()` checks `WHERE availability_status IN ('HOLD','AVAILABLE')`. An OCCUPIED seat won't match → `ok = false` → transaction rollback → error message.

---

## Part 12 — Testing

**No test files exist in this repository.** There is no `src/test/` directory. There are no JUnit, Mockito, or Selenium files. The `test_db.sh` file at the project root appears to be a database connection test script, not a Java test.

The only operational evidence of testing found:
- `PaymentServlet` documents a test card `4000...0002` that simulates a decline.
- `bookingReview.jsp` shows a "🧪 Test Mode: No real payment is processed" notice.
- Seed data in `schema.sql` includes a sample passenger user `john.doe@example.com / Pass@1234`.
- SQL migration 01 includes commented-out verification queries for checking seat counts and inventory.

**To run the application:** Build with `mvn clean package`, deploy `target/aeroconnect.war` to Tomcat 10.1, run the SQL scripts in order (`schema.sql`, `01_seat_selection_enhancement.sql`, `02_passenger_details.sql`).

---

## Part 13 — Conclusions and Recommendations

### What is fully working
- Complete booking workflow from search to confirmation
- Interactive seat map with dynamic rendering, hold, and confirmation
- Concurrency protection via conditional UPDATE
- CSRF protection on all state-changing requests
- BCrypt password hashing
- Atomic payment/booking transaction
- Booking cancellation with seat release and refund record

### Missing / Incomplete
- **No background scheduler** for hold expiry. Add a `ServletContextListener` with a `ScheduledExecutorService` calling `seatService.expireStaleHolds()` every 5 minutes.
- **No test coverage** of any kind. Priority: unit tests for `SeatSelectionService.holdSeats()` and `PaymentServlet`'s transaction logic.
- **`seat_preferences` and `boarding_passes`** tables are defined but never used.
- **`dto/PriceBreakdown`** is defined but unused — either wire it into `SeatSelectionService` or remove it.
- **No seat map refresh** after holds change. Add a polling interval (e.g., every 30 seconds) or a simple "Refresh Map" button.

### Recommended Fixes (priority order)
1. Move `db.properties` credentials to environment variables; add the file to `.gitignore`.
2. Add a hold expiry scheduler (`ScheduledExecutorService` in a `ServletContextListener`).
3. Add hold ownership verification in `handleConfirmBooking()`: check that each `seatId` in `confirmedSeatIds` has `booked_by_user_id = current user` in `flight_seat_inventory`.
4. Add `hold_expires_at > NOW()` check in `PaymentServlet` before the transaction begins.
5. Set `Secure` flag on session cookie in `web.xml` for production deployments.
6. Add rate limiting on `/api/hold` per user (e.g., token bucket in a filter).
7. Add seat map auto-refresh or polling.
8. Wire `SeatRecommendationEngine` to use `SELECT … FOR UPDATE` (via `SQL_FIND_BY_FLIGHT_FOR_UPDATE`) under heavy concurrent load, or document the optimistic-lock design explicitly.
