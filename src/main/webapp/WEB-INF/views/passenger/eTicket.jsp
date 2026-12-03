<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>E-Ticket ${booking.bookingReference} — AeroConnect</title>
    <style>
        /* ---- Reset for print-friendly output ---- */
        *, *::before, *::after { box-sizing: border-box; margin: 0; padding: 0; }
        body { font-family: 'Segoe UI', Arial, sans-serif; background: #f4f4f0;
               color: #2c2825; padding: 2rem; }

        .ticket-wrapper { max-width: 760px; margin: 0 auto; }

        /* ---- Top print/close bar (hidden when printing) ---- */
        .screen-only { margin-bottom: 1.5rem; display: flex; gap: .75rem; align-items: center; }
        @media print { .screen-only { display: none !important; } }

        /* ---- Ticket card ---- */
        .ticket { background: #fff; border-radius: 12px;
                  box-shadow: 0 4px 20px rgba(44,40,37,.12); overflow: hidden; }

        /* Header strip */
        .ticket-header { background: linear-gradient(135deg, #4aaacf 0%, #2d7fa8 100%);
                         color: #fff; padding: 2rem 2.5rem; }
        .ticket-brand  { font-size: 1.6rem; font-weight: 800; letter-spacing: -.01em;
                         margin-bottom: .25rem; }
        .ticket-brand span { opacity: .75; }
        .ticket-type   { font-size: .8rem; letter-spacing: .12em; text-transform: uppercase;
                         opacity: .85; }

        /* Route strip */
        .route-strip   { background: #1a6a95; color: #fff;
                         padding: 1.5rem 2.5rem;
                         display: flex; align-items: center; justify-content: space-between; }
        .airport       { text-align: center; }
        .airport .code { font-size: 2.75rem; font-weight: 800; line-height: 1; letter-spacing: -.02em; }
        .airport .city { font-size: .8rem; opacity: .8; margin-top: .2rem; }
        .airport .time { font-size: 1rem; font-weight: 600; margin-top: .3rem; }
        .route-mid     { text-align: center; flex: 1; padding: 0 1.5rem; }
        .route-mid .plane { font-size: 1.75rem; display: block; }
        .route-mid .dur   { font-size: .75rem; opacity: .75; margin-top: .2rem; }

        /* Info section */
        .ticket-body   { padding: 2rem 2.5rem; }
        .info-grid     { display: grid; grid-template-columns: repeat(3, 1fr);
                         gap: 1.25rem; margin-bottom: 1.75rem; }
        @media(max-width:580px){ .info-grid { grid-template-columns: 1fr 1fr; } }
        .info-cell     { }
        .info-label    { font-size: .65rem; text-transform: uppercase; letter-spacing: .1em;
                         color: #867c77; font-weight: 700; margin-bottom: .25rem; }
        .info-value    { font-size: .95rem; font-weight: 600; color: #2c2825; }

        /* Passengers table */
        .section-title { font-size: .75rem; text-transform: uppercase; letter-spacing: .1em;
                         font-weight: 700; color: #867c77; border-bottom: 1px solid #e8e8e0;
                         padding-bottom: .5rem; margin-bottom: 1rem; }
        .pax-table     { width: 100%; border-collapse: collapse; font-size: .9rem; }
        .pax-table th  { text-align: left; font-size: .7rem; text-transform: uppercase;
                         letter-spacing: .08em; color: #867c77; font-weight: 700;
                         padding: .4rem .6rem; border-bottom: 2px solid #e8e8e0; }
        .pax-table td  { padding: .55rem .6rem; border-bottom: 1px solid #f4f4f0; }
        .pax-table tr:last-child td { border-bottom: none; }

        /* Barcode-style decorative stripe */
        .ticket-footer { border-top: 2px dashed #e8e8e0; margin: 0 2.5rem;
                         padding: 1.25rem 0; display: flex;
                         justify-content: space-between; align-items: center;
                         flex-wrap: wrap; gap: .75rem; }
        .pnr-block     { }
        .pnr-block .label { font-size: .65rem; text-transform: uppercase;
                            letter-spacing: .1em; color: #867c77; font-weight: 700; }
        .pnr-block .value { font-size: 1.75rem; font-weight: 800; letter-spacing: .15em;
                            color: #4aaacf; }
        .barcode-visual { font-family: monospace; font-size: .55rem; letter-spacing: .05em;
                          color: #2c2825; opacity: .5; word-break: break-all;
                          max-width: 280px; }
        .ticket-bottom-pad { padding: 1.25rem 2.5rem; background: #fafaf7;
                             font-size: .75rem; color: #867c77; }

        /* Status badge */
        .status-badge { display: inline-block; padding: .25rem .75rem;
                        border-radius: 999px; font-size: .7rem; font-weight: 700;
                        text-transform: uppercase; background: #dcfce7; color: #166534; }

        /* Print button */
        .btn-print { background: #4aaacf; color: #fff; border: none;
                     padding: .6rem 1.5rem; border-radius: 6px; font-size: .9rem;
                     font-weight: 600; cursor: pointer; }
        .btn-close { background: #fff; color: #2c2825; border: 1px solid #e8e8e0;
                     padding: .6rem 1.25rem; border-radius: 6px; font-size: .9rem;
                     font-weight: 600; cursor: pointer; text-decoration: none;
                     display: inline-block; }
    </style>
</head>
<body>
<div class="ticket-wrapper">

    <!-- Print / close bar (screen only) -->
    <div class="screen-only">
        <button class="btn-print" onclick="window.print()">🖨 Print / Save as PDF</button>
        <a href="${pageContext.request.contextPath}/passenger/bookings?id=${booking.id}"
           class="btn-close">← Back to Booking</a>
        <span class="status-badge">${booking.status}</span>
    </div>

    <!-- ===== E-Ticket ===== -->
    <div class="ticket">

        <!-- Brand header -->
        <div class="ticket-header">
            <div class="ticket-brand">✈ Aero<span>Connect</span></div>
            <div class="ticket-type">Electronic Ticket &nbsp;·&nbsp; Confirmation Copy</div>
        </div>

        <!-- Route -->
        <div class="route-strip" role="img" aria-label="Flight from ${booking.flight.originCode} to ${booking.flight.destinationCode}">
            <div class="airport">
                <div class="code">${booking.flight.originCode}</div>
                <div class="city">${booking.flight.originCity}</div>
                <div class="time">${booking.flight.departureTime24}</div>
            </div>
            <div class="route-mid">
                <span class="plane" aria-hidden="true">✈</span>
                <div class="dur">${booking.flight.durationFormatted}</div>
            </div>
            <div class="airport">
                <div class="code">${booking.flight.destinationCode}</div>
                <div class="city">${booking.flight.destinationCity}</div>
                <div class="time">${booking.flight.arrivalTime24}</div>
            </div>
        </div>

        <!-- Info grid -->
        <div class="ticket-body">
            <div class="info-grid">
                <div class="info-cell">
                    <div class="info-label">Flight</div>
                    <div class="info-value">${booking.flight.flightNumber}</div>
                </div>
                <div class="info-cell">
                    <div class="info-label">Date</div>
                    <div class="info-value">${booking.flight.departureFormatted}</div>
                </div>
                <div class="info-cell">
                    <div class="info-label">Cabin Class</div>
                    <div class="info-value">${booking.seatClass}</div>
                </div>
                <div class="info-cell">
                    <div class="info-label">Passengers</div>
                    <div class="info-value">${booking.numPassengers}</div>
                </div>
                <div class="info-cell">
                    <div class="info-label">Total Paid</div>
                    <div class="info-value">&#8377;<fmt:formatNumber value="${booking.totalPrice}" pattern="#,##0.00"/></div>
                </div>
                <div class="info-cell">
                    <div class="info-label">Booked</div>
                    <div class="info-value">${booking.createdAtFormatted}</div>
                </div>
            </div>

            <!-- Passengers -->
            <div class="section-title">Passenger Details</div>
            <table class="pax-table" role="table">
                <thead>
                    <tr>
                        <th>#</th>
                        <th>Passenger Name</th>
                        <th>Seat</th>
                        <th>Passport</th>
                    </tr>
                </thead>
                <tbody>
                    <c:choose>
                        <c:when test="${not empty passengers}">
                            <c:forEach var="pax" items="${passengers}" varStatus="loop">
                            <tr>
                                <td>${loop.index + 1}</td>
                                <td><strong>${pax.firstName} ${pax.lastName}</strong></td>
                                <td>
                                    <c:if test="${not empty pax.seatNumber}">
                                        ${pax.seatNumber}
                                    </c:if>
                                </td>
                                <td style="font-size:.8rem; color:#6b7280;">
                                    <c:choose>
                                        <c:when test="${not empty pax.passportNumber}">${pax.passportNumber}</c:when>
                                        <c:otherwise>—</c:otherwise>
                                    </c:choose>
                                </td>
                            </tr>
                            </c:forEach>
                        </c:when>
                        <c:otherwise>
                            <c:forEach var="seat" items="${seats}" varStatus="loop">
                            <tr>
                                <td>${loop.index + 1}</td>
                                <td><strong>${booking.user.firstName} ${booking.user.lastName}
                                    <c:if test="${booking.numPassengers > 1}"> (${loop.index + 1})</c:if>
                                </strong></td>
                                <td>${seat.seatNumber}</td>
                                <td style="color:#6b7280;">—</td>
                            </tr>
                            </c:forEach>
                        </c:otherwise>
                    </c:choose>
                </tbody>
            </table>
        </div>

        <!-- Footer: PNR + decorative barcode -->
        <div class="ticket-footer">
            <div class="pnr-block">
                <div class="label">Booking Reference / PNR</div>
                <div class="value">${booking.bookingReference}</div>
            </div>
            <div class="barcode-visual" aria-hidden="true">
                ||||| || ||| ||||| | ||||| ||| || ||||| || ||| |||||
                | ||||| ||| || ||||| || ||| ||||| | ||||| ||| || ||
                ${booking.bookingReference} ${booking.flight.flightNumber}
            </div>
        </div>

        <!-- Bottom note -->
        <div class="ticket-bottom-pad">
            ⚠ This is a simulated e-ticket generated by AeroConnect (university demonstration project).
            It is not valid for travel. Please present this confirmation at the AeroConnect demo check-in desk.
        </div>

    </div><!-- /ticket -->

</div><!-- /ticket-wrapper -->
</body>
</html>
