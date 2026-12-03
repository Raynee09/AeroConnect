<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <jsp:include page="../common/head.jsp"/>
    <title>Review Booking — AeroConnect</title>
    <style>
        .steps { display:flex; gap:.5rem; margin-bottom:2rem; flex-wrap:wrap; }
        .step  { padding:.35rem .9rem; border-radius:var(--radius-full);
                 font-size:.8rem; font-weight:600; background:var(--color-gray-200);
                 color:var(--color-gray-600); }
        .step.done   { background:var(--color-sky-light); color:var(--color-sky-dark); }
        .step.active { background:var(--color-sky-dark);  color:#fff; }

        .review-layout { display:grid; grid-template-columns:1fr 360px; gap:2rem; align-items:start; }
        @media(max-width:900px){ .review-layout { grid-template-columns:1fr; } }

        .section-label { font-size:.7rem; font-weight:700; text-transform:uppercase;
                         letter-spacing:.08em; color:var(--color-taupe);
                         margin-bottom:.6rem; }
        .info-row  { display:flex; justify-content:space-between;
                     padding:.45rem 0; border-bottom:1px solid var(--color-gray-200);
                     font-size:.9rem; }
        .info-row:last-child { border-bottom:none; }
        .info-row strong { color:var(--color-gray-800); }

        .passenger-row { display:flex; align-items:center; gap:.75rem;
                         padding:.6rem 0; border-bottom:1px solid var(--color-gray-200); }
        .passenger-row:last-child { border-bottom:none; }
        .pax-avatar { width:2rem; height:2rem; border-radius:50%;
                      background:var(--color-sky-light); color:var(--color-sky-dark);
                      display:flex; align-items:center; justify-content:center;
                      font-size:.8rem; font-weight:700; flex-shrink:0; }
        .seat-pill  { padding:.15rem .55rem; border-radius:var(--radius-sm);
                      background:var(--color-sky-light); color:var(--color-sky-dark);
                      font-size:.75rem; font-weight:700; margin-left:auto; }

        .price-row  { display:flex; justify-content:space-between;
                      padding:.4rem 0; font-size:.9rem; }
        .price-row.total { font-size:1.1rem; font-weight:700;
                           border-top:2px solid var(--color-gray-200);
                           margin-top:.5rem; padding-top:.75rem;
                           color:var(--color-sky-dark); }
        .price-row.sub   { color:var(--color-gray-600); }

        .notice-box { background:#fef9c3; border-left:3px solid #fbbf24;
                      padding:.75rem 1rem; border-radius:var(--radius-sm);
                      font-size:.8rem; color:#78350f; margin-top:1rem; }
        .pay-btn    { width:100%; padding:.9rem; font-size:1.05rem;
                      margin-top:1rem; border-radius:var(--radius-md); }
    </style>
</head>
<body class="page-wrapper">
<jsp:include page="../common/navbar.jsp"/>

<main class="main-content" id="main-content">
<div class="container" style="max-width:1050px;">

    <div class="steps" role="list" aria-label="Booking progress">
        <span class="step done"  role="listitem">1. Search</span>
        <span class="step done"  role="listitem">2. Select Flight</span>
        <span class="step done"  role="listitem">3. Choose Seats</span>
        <span class="step done"  role="listitem">4. Passenger Details</span>
        <span class="step active" role="listitem">5. Review &amp; Pay</span>
        <span class="step"       role="listitem">6. Confirmation</span>
    </div>

    <h1 class="page-title" style="margin-bottom:1.75rem;">Review Your Booking</h1>

    <div class="review-layout">

        <!-- ============ LEFT: booking summary ============ -->
        <div>

            <!-- Flight info -->
            <div class="card" style="margin-bottom:1.5rem;">
                <div class="card-header" style="font-weight:700;">✈ Flight Details</div>
                <div class="card-body">
                    <div class="flight-route" style="margin-bottom:1rem;">
                        <div class="flight-airport">
                            <div class="code">${flight.originCode}</div>
                            <div class="city">${flight.originCity}</div>
                            <div style="font-size:.75rem;color:var(--color-taupe);">${flight.departureTime24}</div>
                        </div>
                        <div class="flight-arrow">
                            <div class="flight-arrow-line">✈</div>
                            <div class="duration">${flight.durationFormatted}</div>
                        </div>
                        <div class="flight-airport">
                            <div class="code">${flight.destinationCode}</div>
                            <div class="city">${flight.destinationCity}</div>
                            <div style="font-size:.75rem;color:var(--color-taupe);">${flight.arrivalTime24}</div>
                        </div>
                    </div>
                    <div class="info-row">
                        <span>Flight Number</span><strong>${flight.flightNumber}</strong>
                    </div>
                    <div class="info-row">
                        <span>Date</span><strong>${flight.departureFormatted}</strong>
                    </div>
                    <div class="info-row">
                        <span>Aircraft</span><strong>${flight.aircraft.model}</strong>
                    </div>
                    <div class="info-row">
                        <span>Cabin Class</span><strong>${seatClass}</strong>
                    </div>
                </div>
            </div>

            <!-- Passengers + seats -->
            <div class="card" style="margin-bottom:1.5rem;">
                <div class="card-header" style="font-weight:700;">👤 Passengers</div>
                <div class="card-body">
                    <c:choose>
                        <c:when test="${not empty passengers}">
                            <c:forEach var="pax" items="${passengers}" varStatus="loop">
                                <div class="passenger-row">
                                    <div class="pax-avatar">${loop.index + 1}</div>
                                    <div>
                                        <div style="font-weight:600;">${pax.firstName} ${pax.lastName}</div>
                                        <div style="font-size:.8rem; color:var(--color-taupe);">
                                            <c:if test="${not empty pax.dateOfBirth}">DOB: ${pax.dateOfBirth}&nbsp;&nbsp;</c:if>
                                            <c:if test="${not empty pax.passportNumber}">Passport: ${pax.passportNumber}</c:if>
                                        </div>
                                    </div>
                                    <c:set var="paxSeat" value="${seats[loop.index]}"/>
                                    <c:if test="${not empty paxSeat}">
                                        <span class="seat-pill">Seat ${paxSeat.seatNumber}</span>
                                    </c:if>
                                </div>
                            </c:forEach>
                        </c:when>
                        <c:otherwise>
                            <p style="color:var(--color-gray-600); font-size:.9rem;">No passenger details recorded.</p>
                        </c:otherwise>
                    </c:choose>
                </div>
            </div>

        </div><!-- /left -->

        <!-- ============ RIGHT: price + pay ============ -->
        <div>
            <div class="card" style="position:sticky; top:1.5rem;">
                <div class="card-header" style="font-weight:700;">💳 Payment Summary</div>
                <div class="card-body">

                    <div class="section-label">Fare Breakdown</div>

                    <div class="price-row sub">
                        <span>Base fare / seat</span>
                        <span>&#8377;<fmt:formatNumber value="${baseFarePerSeat}" pattern="#,##0.00"/></span>
                    </div>
                    <div class="price-row sub">
                        <span>Class &amp; passengers</span>
                        <span>${multiplierLabel} &times; ${numPassengers}</span>
                    </div>
                    <div class="price-row sub">
                        <span>Fare subtotal</span>
                        <span>&#8377;<fmt:formatNumber value="${baseFareTotal}" pattern="#,##0.00"/></span>
                    </div>
                    <c:if test="${upgradesCost > 0}">
                    <div class="price-row sub">
                        <span>Seat upgrades</span>
                        <span>+&#8377;<fmt:formatNumber value="${upgradesCost}" pattern="#,##0.00"/></span>
                    </div>
                    </c:if>
                    <div class="price-row total">
                        <span>Total</span>
                        <span>&#8377;<fmt:formatNumber value="${totalPrice}" pattern="#,##0.00"/></span>
                    </div>

                    <div class="notice-box">
                        🧪 <strong>Test Mode:</strong> No real payment is processed.
                        Use the test card details on the next screen.
                    </div>

                    <form method="POST" action="${pageContext.request.contextPath}/passenger/booking/pay">
                        <input type="hidden" name="_csrf" value="${sessionScope._csrfToken}">
                        <button type="submit" class="btn btn-primary pay-btn">
                            Proceed to Payment →
                        </button>
                    </form>

                    <a href="${pageContext.request.contextPath}/passenger/booking/passengers"
                       class="btn btn-secondary btn-block" style="margin-top:.6rem;">
                        ← Edit Passengers
                    </a>
                </div>
            </div>
        </div><!-- /right -->

    </div>

</div>
</main>

<jsp:include page="../common/footer.jsp"/>
<script src="${pageContext.request.contextPath}/assets/js/main.js"></script>
</body>
</html>
