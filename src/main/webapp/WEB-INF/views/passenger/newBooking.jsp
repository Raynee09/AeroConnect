<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <jsp:include page="../common/head.jsp"/>
    <title>Book Flight ${flight.flightNumber} — AeroConnect</title>
    <style>
        .booking-layout  { display:grid; grid-template-columns:1fr 380px; gap:2rem; align-items:start; }
        @media(max-width:900px){ .booking-layout { grid-template-columns:1fr; } }

        .summary-card    { position:sticky; top:1.5rem; }

        .step-badge      { display:inline-flex; align-items:center; justify-content:center;
                           width:1.75rem; height:1.75rem; border-radius:50%;
                           background:var(--color-sky-dark); color:#fff;
                           font-size:.8rem; font-weight:700; margin-right:.5rem; }

        .class-grid      { display:grid; grid-template-columns:repeat(3,1fr); gap:1rem; margin-bottom:1.5rem; }
        @media(max-width:600px){ .class-grid { grid-template-columns:1fr; } }

        .class-option    { border:2px solid #e5e7eb; border-radius:8px; padding:1rem;
                           cursor:pointer; transition:all .2s; text-align:center; }
        .class-option:hover          { border-color:var(--color-sky-dark); }
        .class-option.selected       { border-color:var(--color-sky-dark);
                                       background:rgba(59,130,246,.06); }
        .class-option input[type=radio] { display:none; }
        .class-name      { font-weight:700; font-size:1rem; margin-bottom:.25rem; }
        .class-price     { font-size:1.25rem; font-weight:700; color:var(--color-sky-dark); }
        .class-avail     { font-size:.75rem; color:#6b7280; margin-top:.25rem; }

        .pax-stepper     { display:flex; align-items:center; gap:1rem; }
        .pax-stepper button { width:2.25rem; height:2.25rem; border-radius:50%;
                              border:1px solid #d1d5db; background:#fff; font-size:1.25rem;
                              cursor:pointer; transition:background .2s; line-height:1; }
        .pax-stepper button:hover:not(:disabled) { background:#f3f4f6; }
        .pax-stepper button:disabled { opacity:.4; cursor:not-allowed; }
        .pax-count       { font-size:1.5rem; font-weight:700; min-width:2rem; text-align:center; }

        .price-row       { display:flex; justify-content:space-between; margin-bottom:.5rem;
                           font-size:.9rem; }
        .price-total     { display:flex; justify-content:space-between; font-size:1.2rem;
                           font-weight:700; padding-top:.75rem; border-top:2px solid #e5e7eb;
                           margin-top:.75rem; color:var(--color-sky-dark); }

        .avail-badge     { display:inline-block; padding:.2rem .6rem; border-radius:999px;
                           font-size:.7rem; font-weight:600; margin-left:.5rem; }
        .avail-ok  { background:#dcfce7; color:#166534; }
        .avail-low { background:#fef9c3; color:#854d0e; }
        .avail-none{ background:#fee2e2; color:#991b1b; }
    </style>
</head>
<body class="page-wrapper">
<jsp:include page="../common/navbar.jsp"/>

<main class="main-content" id="main-content">
<div class="container" style="max-width:1100px;">

    <!-- Breadcrumb -->
    <nav style="font-size:.85rem; color:#6b7280; margin-bottom:1.5rem;">
        <a href="${pageContext.request.contextPath}/flights/search">Search</a>
        &rsaquo; <strong>Book Flight</strong>
    </nav>

    <h1 class="page-title" style="margin-bottom:1.75rem;">
        Book Flight <span style="color:var(--color-sky-dark);">${flight.flightNumber}</span>
    </h1>

    <!-- Error / info banner -->
    <c:if test="${not empty error}">
        <div class="alert alert-error" role="alert" style="margin-bottom:1.5rem;">${error}</div>
    </c:if>

    <form method="POST" action="${pageContext.request.contextPath}/passenger/bookings"
          id="bookingForm" novalidate>

        <input type="hidden" name="flightId" value="${flight.id}">
        <input type="hidden" name="seatClass" id="hiddenSeatClass" value="ECONOMY">
        <input type="hidden" name="numPassengers" id="hiddenNumPassengers" value="1">
        <input type="hidden" name="_csrf" value="${sessionScope._csrfToken}">

        <div class="booking-layout">

            <!-- ======= LEFT: booking options ======= -->
            <div>

                <!-- Step 1: Flight info -->
                <div class="card" style="margin-bottom:1.5rem;">
                    <div class="card-header">
                        <span class="step-badge">1</span> Your Flight
                    </div>
                    <div class="card-body">
                        <div class="flight-route" style="margin-bottom:1rem;">
                            <div class="flight-airport">
                                <div class="code">${flight.originCode}</div>
                                <div class="city">${flight.originCity}</div>
                                <div style="font-size:.75rem;color:#6b7280;">${flight.departureTime24}</div>
                            </div>
                            <div class="flight-arrow">
                                <div class="flight-arrow-line">✈</div>
                                <div class="duration">${flight.durationFormatted}</div>
                            </div>
                            <div class="flight-airport">
                                <div class="code">${flight.destinationCode}</div>
                                <div class="city">${flight.destinationCity}</div>
                                <div style="font-size:.75rem;color:#6b7280;">${flight.arrivalTime24}</div>
                            </div>
                        </div>
                        <div style="display:grid;grid-template-columns:1fr 1fr 1fr;gap:1rem;font-size:.85rem;">
                            <div>
                                <div style="color:#6b7280;">Date</div>
                                <div style="font-weight:600;">${flight.departureFormatted}</div>
                            </div>
                            <div>
                                <div style="color:#6b7280;">Aircraft</div>
                                <div style="font-weight:600;">${flight.aircraft.model}</div>
                            </div>
                            <div>
                                <div style="color:#6b7280;">Status</div>
                                <div style="font-weight:600;">${flight.status}</div>
                            </div>
                        </div>
                    </div>
                </div>

                <!-- Step 2: Seat class -->
                <div class="card" style="margin-bottom:1.5rem;">
                    <div class="card-header">
                        <span class="step-badge">2</span> Choose Seat Class
                    </div>
                    <div class="card-body">
                        <div class="class-grid" id="classGrid">

                            <!-- Economy -->
                            <label class="class-option selected" id="opt-ECONOMY">
                                <input type="radio" name="_seatClass" value="ECONOMY" checked>
                                <div class="class-name">Economy</div>
                                <div class="class-price">
                                    &#8377;<fmt:formatNumber value="${flight.basePrice}" pattern="#,##0.00"/>
                                </div>
                                <div class="class-avail">
                                    <c:choose>
                                        <c:when test="${flight.availableEconomy == 0}">
                                            <span class="avail-badge avail-none">Sold out</span>
                                        </c:when>
                                        <c:when test="${flight.availableEconomy <= 10}">
                                            <span class="avail-badge avail-low">${flight.availableEconomy} left</span>
                                        </c:when>
                                        <c:otherwise>
                                            <span class="avail-badge avail-ok">${flight.availableEconomy} seats</span>
                                        </c:otherwise>
                                    </c:choose>
                                </div>
                            </label>

                            <!-- Business -->
                            <label class="class-option" id="opt-BUSINESS"
                                   <c:if test="${flight.availableBusiness == 0}">style="opacity:.5;pointer-events:none;"</c:if>>
                                <input type="radio" name="_seatClass" value="BUSINESS"
                                       <c:if test="${flight.availableBusiness == 0}">disabled</c:if>>
                                <div class="class-name">Business</div>
                                <div class="class-price">
                                    &#8377;<fmt:formatNumber value="${flight.basePrice * 1.8}" pattern="#,##0.00"/>
                                </div>
                                <div class="class-avail">
                                    <c:choose>
                                        <c:when test="${flight.availableBusiness == 0}">
                                            <span class="avail-badge avail-none">Sold out</span>
                                        </c:when>
                                        <c:when test="${flight.availableBusiness <= 5}">
                                            <span class="avail-badge avail-low">${flight.availableBusiness} left</span>
                                        </c:when>
                                        <c:otherwise>
                                            <span class="avail-badge avail-ok">${flight.availableBusiness} seats</span>
                                        </c:otherwise>
                                    </c:choose>
                                </div>
                            </label>

                            <!-- First Class -->
                            <label class="class-option" id="opt-FIRST"
                                   <c:if test="${flight.availableFirst == 0}">style="opacity:.5;pointer-events:none;"</c:if>>
                                <input type="radio" name="_seatClass" value="FIRST"
                                       <c:if test="${flight.availableFirst == 0}">disabled</c:if>>
                                <div class="class-name">First Class</div>
                                <div class="class-price">
                                    &#8377;<fmt:formatNumber value="${flight.basePrice * 2.5}" pattern="#,##0.00"/>
                                </div>
                                <div class="class-avail">
                                    <c:choose>
                                        <c:when test="${flight.availableFirst == 0}">
                                            <span class="avail-badge avail-none">Sold out</span>
                                        </c:when>
                                        <c:when test="${flight.availableFirst <= 3}">
                                            <span class="avail-badge avail-low">${flight.availableFirst} left</span>
                                        </c:when>
                                        <c:otherwise>
                                            <span class="avail-badge avail-ok">${flight.availableFirst} seats</span>
                                        </c:otherwise>
                                    </c:choose>
                                </div>
                            </label>

                        </div>
                    </div>
                </div>

                <!-- Step 3: Passengers -->
                <div class="card" style="margin-bottom:1.5rem;">
                    <div class="card-header">
                        <span class="step-badge">3</span> Number of Passengers
                    </div>
                    <div class="card-body">
                        <div class="pax-stepper">
                            <button type="button" id="paxDown" onclick="changePax(-1)" disabled>−</button>
                            <span class="pax-count" id="paxDisplay">1</span>
                            <button type="button" id="paxUp"   onclick="changePax(1)">+</button>
                            <span style="color:#6b7280; font-size:.9rem;" id="paxLabel">passenger</span>
                        </div>
                        <p style="font-size:.8rem; color:#9ca3af; margin-top:.75rem;">
                            Maximum 9 passengers per booking.
                        </p>
                    </div>
                </div>

            </div><!-- /left -->

            <!-- ======= RIGHT: price summary ======= -->
            <div class="summary-card">
                <div class="card">
                    <div class="card-header" style="font-weight:700;">
                        Price Summary
                    </div>
                    <div class="card-body">

                        <div class="price-row">
                            <span>Base fare</span>
                            <span id="summBaseFare">
                                &#8377;<fmt:formatNumber value="${flight.basePrice}" pattern="#,##0.00"/>
                            </span>
                        </div>
                        <div class="price-row">
                            <span>Class multiplier</span>
                            <span id="summMultiplier">× 1.0</span>
                        </div>
                        <div class="price-row">
                            <span>Passengers</span>
                            <span id="summPax">× 1</span>
                        </div>
                        <div class="price-total">
                            <span>Total</span>
                            <span id="summTotal">
                                &#8377;<fmt:formatNumber value="${flight.basePrice}" pattern="#,##0.00"/>
                            </span>
                        </div>

                        <button type="submit" class="btn btn-primary btn-block"
                                style="margin-top:1.5rem; padding:.85rem; font-size:1rem;"
                                id="confirmBtn">
                            Choose Seats &rarr;
                        </button>

                        <p style="font-size:.75rem; color:#9ca3af; margin-top:.75rem; text-align:center;">
                            Next: pick your exact seats on the aircraft map.
                        </p>
                    </div>
                </div>

                <!-- Flight quick-ref -->
                <div class="card" style="margin-top:1rem; font-size:.85rem;">
                    <div class="card-body" style="padding:1rem 1.25rem; display:grid; gap:.4rem;">
                        <div class="price-row" style="margin:0;">
                            <span style="color:#6b7280;">Flight</span>
                            <strong>${flight.flightNumber}</strong>
                        </div>
                        <div class="price-row" style="margin:0;">
                            <span style="color:#6b7280;">Route</span>
                            <strong>${flight.originCode} → ${flight.destinationCode}</strong>
                        </div>
                        <div class="price-row" style="margin:0;">
                            <span style="color:#6b7280;">Departure</span>
                            <strong>${flight.departureFormatted}</strong>
                        </div>
                        <div class="price-row" style="margin:0;">
                            <span style="color:#6b7280;">Duration</span>
                            <strong>${flight.durationFormatted}</strong>
                        </div>
                    </div>
                </div>
            </div><!-- /right -->

        </div><!-- /booking-layout -->
    </form>

</div>
</main>

<jsp:include page="../common/footer.jsp"/>
<script src="${pageContext.request.contextPath}/assets/js/main.js"></script>
<script>
(function () {
    // --- state ---
    const BASE_PRICE   = ${flight.basePrice};
    const MULTIPLIERS  = { ECONOMY: 1.0, BUSINESS: 1.8, FIRST: 2.5 };
    let   seatClass    = 'ECONOMY';
    let   pax          = 1;
    const MAX_PAX      = 9;

    // --- seat class selection ---
    document.querySelectorAll('input[name="_seatClass"]').forEach(function (radio) {
        radio.addEventListener('change', function () {
            document.querySelectorAll('.class-option').forEach(function (el) {
                el.classList.remove('selected');
            });
            document.getElementById('opt-' + this.value).classList.add('selected');
            seatClass = this.value;
            document.getElementById('hiddenSeatClass').value = seatClass;
            recalc();
        });
    });

    // --- passenger stepper ---
    window.changePax = function (delta) {
        pax = Math.max(1, Math.min(MAX_PAX, pax + delta));
        document.getElementById('paxDisplay').textContent = pax;
        document.getElementById('hiddenNumPassengers').value = pax;
        document.getElementById('paxDown').disabled = (pax <= 1);
        document.getElementById('paxUp').disabled   = (pax >= MAX_PAX);
        document.getElementById('paxLabel').textContent = pax === 1 ? 'passenger' : 'passengers';
        recalc();
    };

    // --- price recalculation ---
    function recalc () {
        var mult  = MULTIPLIERS[seatClass];
        var total = BASE_PRICE * mult * pax;
        document.getElementById('summBaseFare').textContent   = '₹' + fmt(BASE_PRICE);
        document.getElementById('summMultiplier').textContent = '× ' + mult.toFixed(1);
        document.getElementById('summPax').textContent        = '× ' + pax;
        document.getElementById('summTotal').textContent      = '₹' + fmt(total);
    }

    function fmt (n) {
        return n.toFixed(2).replace(/\B(?=(\d{3})+(?!\d))/g, ',');
    }

    recalc(); // init
})();
</script>
</body>
</html>
