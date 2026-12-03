<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <jsp:include page="../common/head.jsp"/>
    <title>Booking ${booking.bookingReference} — AeroConnect</title>
    <style>
        .detail-grid { display:grid; grid-template-columns:1fr 1fr; gap:1rem; }
        @media(max-width:600px){ .detail-grid { grid-template-columns:1fr; } }

        .info-row   { display:flex; justify-content:space-between;
                      padding:.45rem 0; border-bottom:1px solid var(--color-gray-200);
                      font-size:.9rem; }
        .info-row:last-child { border-bottom:none; }
        .info-label { color:var(--color-gray-600); }

        .pax-row    { display:flex; align-items:center; gap:.75rem;
                      padding:.6rem 0; border-bottom:1px solid var(--color-gray-200); }
        .pax-row:last-child { border-bottom:none; }
        .pax-num    { width:1.75rem; height:1.75rem; border-radius:50%;
                      background:var(--color-sky-light); color:var(--color-sky-dark);
                      display:flex; align-items:center; justify-content:center;
                      font-size:.75rem; font-weight:700; flex-shrink:0; }
        .seat-pill  { margin-left:auto; padding:.15rem .6rem;
                      background:var(--color-sky-light); color:var(--color-sky-dark);
                      border-radius:var(--radius-sm); font-size:.75rem; font-weight:700; }

        /* Status badge colours */
        .badge { display:inline-block; padding:.3rem .8rem; border-radius:var(--radius-full);
                 font-size:.75rem; font-weight:700; text-transform:uppercase; }
        .badge-confirmed  { background:#dcfce7; color:#166534; }
        .badge-pending    { background:#fef9c3; color:#854d0e; }
        .badge-cancelled  { background:#fee2e2; color:#991b1b; }
        .badge-completed  { background:#dbeafe; color:#1e40af; }

        .payment-row { display:flex; justify-content:space-between; align-items:center;
                       padding:.5rem 0; border-bottom:1px solid var(--color-gray-200);
                       font-size:.85rem; }
        .payment-row:last-child { border-bottom:none; }

        .danger-zone { border:1px solid #fca5a5; border-radius:var(--radius-md);
                       padding:1.25rem 1.5rem; margin-top:1.5rem; background:#fff5f5; }
        .danger-zone h3 { color:#991b1b; font-size:.95rem; margin-bottom:.5rem; }
        .danger-zone p  { font-size:.8rem; color:#7f1d1d; margin-bottom:1rem; }
    </style>
</head>
<body class="page-wrapper">

<jsp:include page="../common/navbar.jsp"/>

<main class="main-content" id="main-content">
    <div class="container-narrow" style="max-width:760px;">

        <!-- Back + actions bar -->
        <div style="display:flex; justify-content:space-between; align-items:center;
                    flex-wrap:wrap; gap:.75rem; margin-bottom:1.5rem;">
            <a href="${pageContext.request.contextPath}/passenger/bookings"
               class="btn btn-sm btn-secondary">← Back to Bookings</a>
            <div style="display:flex; gap:.6rem; flex-wrap:wrap;">
                <c:if test="${booking.status.name() == 'CONFIRMED'}">
                    <a href="${pageContext.request.contextPath}/passenger/bookings/ticket?id=${booking.id}"
                       class="btn btn-sm btn-outline" target="_blank">
                        🎫 Download E-Ticket
                    </a>
                </c:if>
            </div>
        </div>

        <!-- Success / info banners -->
        <c:if test="${not empty successMsg}">
            <div class="alert alert-success" role="alert" style="margin-bottom:1.5rem;">
                ${successMsg}
            </div>
        </c:if>
        <c:if test="${param.cancelled == 'true'}">
            <div class="alert alert-info" role="alert" style="margin-bottom:1.5rem;">
                Your booking has been cancelled and your seats have been released.
            </div>
        </c:if>
        <c:if test="${param.info == 'already_cancelled'}">
            <div class="alert alert-info" role="alert" style="margin-bottom:1.5rem;">
                This booking was already cancelled.
            </div>
        </c:if>
        <c:if test="${not empty error}">
            <div class="alert alert-error" role="alert" style="margin-bottom:1.5rem;">
                ${error}
            </div>
        </c:if>

        <h1 class="page-title">Booking Details</h1>

        <!-- ===== Header card: reference + status ===== -->
        <div class="card" style="margin-bottom:1.5rem;">
            <div class="card-header" style="display:flex; justify-content:space-between; align-items:center; flex-wrap:wrap; gap:.5rem;">
                <div>
                    <div style="font-size:.7rem; font-weight:600; color:var(--color-taupe); text-transform:uppercase; letter-spacing:.06em;">
                        Booking Reference
                    </div>
                    <div style="font-size:1.6rem; font-weight:700; letter-spacing:.08em;">
                        ${booking.bookingReference}
                    </div>
                </div>
                <span class="badge badge-${booking.status.name().toLowerCase()}">
                    ${booking.status}
                </span>
            </div>
            <div class="card-body">

                <!-- Flight route -->
                <div class="flight-route" style="margin-bottom:1.25rem;">
                    <div class="flight-airport">
                        <div class="code">${booking.flight.originCode}</div>
                        <div class="city">${booking.flight.originCity}</div>
                        <div style="font-size:.7rem; color:var(--color-taupe);">${booking.flight.departureTime24}</div>
                    </div>
                    <div class="flight-arrow">
                        <div class="flight-arrow-line">✈</div>
                        <div class="duration">${booking.flight.durationFormatted}</div>
                    </div>
                    <div class="flight-airport">
                        <div class="code">${booking.flight.destinationCode}</div>
                        <div class="city">${booking.flight.destinationCity}</div>
                        <div style="font-size:.7rem; color:var(--color-taupe);">${booking.flight.arrivalTime24}</div>
                    </div>
                </div>

                <div class="detail-grid">
                    <div>
                        <div class="info-row"><span class="info-label">Flight</span>  <strong>${booking.flight.flightNumber}</strong></div>
                        <div class="info-row"><span class="info-label">Departure</span><strong>${booking.flight.departureFormatted}</strong></div>
                        <div class="info-row"><span class="info-label">Arrival</span>  <strong>${booking.flight.arrivalFormatted}</strong></div>
                    </div>
                    <div>
                        <div class="info-row"><span class="info-label">Cabin</span>      <strong>${booking.seatClass}</strong></div>
                        <div class="info-row"><span class="info-label">Passengers</span> <strong>${booking.numPassengers}</strong></div>
                        <div class="info-row"><span class="info-label">Booked on</span>  <strong>${booking.createdAtFormatted}</strong></div>
                    </div>
                </div>

                <div style="text-align:right; margin-top:1rem; padding-top:.75rem;
                            border-top:2px solid var(--color-gray-200);">
                    <span style="font-size:.75rem; color:var(--color-taupe);">Total Paid</span>
                    <div style="font-size:1.75rem; font-weight:700; color:var(--color-sky-dark);">
                        &#8377;<fmt:formatNumber value="${booking.totalPrice}" pattern="#,##0.00"/>
                    </div>
                </div>
            </div>
        </div>

        <!-- ===== Passengers & seats ===== -->
        <c:if test="${not empty passengers}">
        <div class="card" style="margin-bottom:1.5rem;">
            <div class="card-header" style="font-weight:700;">👤 Passengers &amp; Seats</div>
            <div class="card-body">
                <c:forEach var="pax" items="${passengers}" varStatus="loop">
                    <div class="pax-row">
                        <div class="pax-num">${loop.index + 1}</div>
                        <div>
                            <div style="font-weight:600;">${pax.firstName} ${pax.lastName}</div>
                            <div style="font-size:.8rem; color:var(--color-taupe);">
                                <c:if test="${not empty pax.dateOfBirth}">DOB: ${pax.dateOfBirth}&nbsp;&nbsp;</c:if>
                                <c:if test="${not empty pax.passportNumber}">Passport: ${pax.passportNumber}</c:if>
                            </div>
                        </div>
                        <c:if test="${not empty pax.seatNumber}">
                            <span class="seat-pill">Seat ${pax.seatNumber}</span>
                        </c:if>
                    </div>
                </c:forEach>
            </div>
        </div>
        </c:if>

        <!-- Seats-only fallback if passengers table was not populated -->
        <c:if test="${empty passengers and not empty seats}">
        <div class="card" style="margin-bottom:1.5rem;">
            <div class="card-header" style="font-weight:700;">💺 Assigned Seats</div>
            <div class="card-body">
                <c:forEach var="seat" items="${seats}" varStatus="loop">
                    <div class="pax-row">
                        <div class="pax-num">${loop.index + 1}</div>
                        <div style="font-weight:600;">Seat ${seat.seatNumber}</div>
                        <div style="margin-left:auto; font-size:.8rem; color:var(--color-taupe);">
                            ${seat.seatClass} · ${seat.seatPosition}
                        </div>
                    </div>
                </c:forEach>
            </div>
        </div>
        </c:if>

        <!-- ===== Payment history ===== -->
        <c:if test="${not empty payments}">
        <div class="card" style="margin-bottom:1.5rem;">
            <div class="card-header" style="font-weight:700;">💳 Payment History</div>
            <div class="card-body">
                <c:forEach var="pay" items="${payments}">
                    <div class="payment-row">
                        <div>
                            <div style="font-weight:600;">${pay.method}</div>
                            <div style="font-size:.75rem; color:var(--color-taupe);">${pay.transactionRef}</div>
                        </div>
                        <div style="text-align:right;">
                            <div style="font-weight:700;">
                                &#8377;<fmt:formatNumber value="${pay.amount}" pattern="#,##0.00"/>
                            </div>
                            <span class="badge badge-${pay.status.name().toLowerCase()}"
                                  style="font-size:.65rem; padding:.15rem .5rem;">
                                ${pay.status}
                            </span>
                        </div>
                    </div>
                </c:forEach>
            </div>
        </div>
        </c:if>

        <!-- ===== Cancel zone ===== -->
        <c:if test="${booking.status.name() == 'CONFIRMED' or booking.status.name() == 'PENDING'}">
        <div class="danger-zone">
            <h3>⚠ Cancel Booking</h3>
            <p>Cancelling this booking will release your seats and issue a full refund record.
               This action cannot be undone.</p>
            <form method="POST" action="${pageContext.request.contextPath}/passenger/bookings"
                  id="cancelForm" onsubmit="return confirmCancel();">
                <input type="hidden" name="action" value="cancel">
                <input type="hidden" name="id" value="${booking.id}">
                <input type="hidden" name="_csrf" value="${sessionScope._csrfToken}">
                <button type="submit" class="btn btn-sm"
                        style="background:#dc2626; color:#fff; border:none; padding:.5rem 1.25rem;">
                    Cancel This Booking
                </button>
            </form>
        </div>
        </c:if>

    </div>
</main>

<jsp:include page="../common/footer.jsp"/>
<script src="${pageContext.request.contextPath}/assets/js/main.js"></script>
<script>
function confirmCancel() {
    return window.confirm(
        'Are you sure you want to cancel this booking?\n' +
        'Your seats will be released and a refund record will be issued.'
    );
}
</script>
</body>
</html>
