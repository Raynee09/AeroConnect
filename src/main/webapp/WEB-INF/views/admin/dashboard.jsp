<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <jsp:include page="../common/head.jsp"/>
    <title>Admin Dashboard — AeroConnect</title>
    <style>
        .stat-grid  { display:grid; grid-template-columns:repeat(auto-fit,minmax(170px,1fr));
                      gap:1rem; margin-bottom:2rem; }
        .stat-card  { background:#fff; border:1px solid var(--color-gray-200);
                      border-radius:var(--radius-lg); padding:1.25rem 1.5rem;
                      display:flex; flex-direction:column; gap:.35rem; }
        .stat-icon  { font-size:1.6rem; }
        .stat-label { font-size:.75rem; font-weight:600; text-transform:uppercase;
                      letter-spacing:.08em; color:var(--color-taupe); }
        .stat-value { font-size:1.75rem; font-weight:700; color:var(--color-sky-dark); }
        .stat-sub   { font-size:.75rem; color:var(--color-gray-600); }

        .revenue-card { background:linear-gradient(135deg,#4aaacf,#2d7fa8);
                        color:#fff; border:none; }
        .revenue-card .stat-label { color:rgba(255,255,255,.8); }
        .revenue-card .stat-value { color:#fff; }
        .revenue-card .stat-sub   { color:rgba(255,255,255,.7); }

        .booking-breakdown { display:grid; grid-template-columns:repeat(3,1fr);
                             gap:.6rem; margin-bottom:2rem; }
        @media(max-width:600px){ .booking-breakdown { grid-template-columns:1fr; } }
        .breakdown-item { background:#fff; border:1px solid var(--color-gray-200);
                          border-radius:var(--radius-md); padding:.85rem 1rem;
                          display:flex; align-items:center; gap:.75rem; }
        .breakdown-dot  { width:.7rem; height:.7rem; border-radius:50%; flex-shrink:0; }
        .dot-confirmed  { background:#22c55e; }
        .dot-pending    { background:#f59e0b; }
        .dot-cancelled  { background:#ef4444; }
        .breakdown-num  { font-size:1.35rem; font-weight:700; }
        .breakdown-lbl  { font-size:.75rem; color:var(--color-gray-600); }

        .quick-actions { display:flex; gap:.75rem; margin-bottom:2rem; flex-wrap:wrap; }
    </style>
</head>
<body class="page-wrapper">

<jsp:include page="../common/navbar.jsp"/>

<div class="admin-layout">
    <jsp:include page="../common/adminSidebar.jsp"/>

    <main class="admin-main" id="main-content">
        <h1 class="page-title">Admin Dashboard</h1>
        <p class="page-subtitle">System overview and recent activity.</p>

        <!-- === Main stats === -->
        <div class="stat-grid">
            <div class="stat-card revenue-card">
                <div class="stat-icon">💰</div>
                <div class="stat-label">Total Revenue</div>
                <div class="stat-value">&#8377;<fmt:formatNumber value="${totalRevenue}" pattern="#,##0.00"/></div>
                <div class="stat-sub">From completed payments</div>
            </div>
            <div class="stat-card">
                <div class="stat-icon">🎫</div>
                <div class="stat-label">Total Bookings</div>
                <div class="stat-value">${totalBookings}</div>
                <div class="stat-sub">${confirmedSeats} confirmed seats</div>
            </div>
            <div class="stat-card">
                <div class="stat-icon">👤</div>
                <div class="stat-label">Passengers</div>
                <div class="stat-value">${totalPassengers}</div>
                <div class="stat-sub">Registered accounts</div>
            </div>
            <div class="stat-card">
                <div class="stat-icon">✈</div>
                <div class="stat-label">Flights</div>
                <div class="stat-value">${totalFlights}</div>
                <div class="stat-sub">In the system</div>
            </div>
        </div>

        <!-- === Booking breakdown === -->
        <h2 class="section-title" style="margin-bottom:.75rem;">Booking Status</h2>
        <div class="booking-breakdown">
            <div class="breakdown-item">
                <div class="breakdown-dot dot-confirmed"></div>
                <div>
                    <div class="breakdown-num">${confirmedCount}</div>
                    <div class="breakdown-lbl">Confirmed</div>
                </div>
            </div>
            <div class="breakdown-item">
                <div class="breakdown-dot dot-pending"></div>
                <div>
                    <div class="breakdown-num">${pendingCount}</div>
                    <div class="breakdown-lbl">Pending</div>
                </div>
            </div>
            <div class="breakdown-item">
                <div class="breakdown-dot dot-cancelled"></div>
                <div>
                    <div class="breakdown-num">${cancelledCount}</div>
                    <div class="breakdown-lbl">Cancelled</div>
                </div>
            </div>
        </div>

        <!-- === Quick actions === -->
        <div class="quick-actions">
            <a href="${pageContext.request.contextPath}/admin/flights?action=new" class="btn btn-primary">+ Add Flight</a>
            <a href="${pageContext.request.contextPath}/admin/flights"    class="btn btn-outline">Manage Flights</a>
            <a href="${pageContext.request.contextPath}/admin/passengers" class="btn btn-outline">Manage Passengers</a>
            <a href="${pageContext.request.contextPath}/admin/bookings"   class="btn btn-outline">All Bookings</a>
        </div>

        <!-- === Recent bookings === -->
        <h2 class="section-title">Recent Bookings</h2>
        <c:choose>
            <c:when test="${empty recentBookings}">
                <p class="text-muted">No bookings yet.</p>
            </c:when>
            <c:otherwise>
                <div class="table-wrapper">
                    <table class="data-table" aria-label="Recent bookings">
                        <thead>
                            <tr>
                                <th>Reference</th>
                                <th>Passenger</th>
                                <th>Route</th>
                                <th>Departure</th>
                                <th>Total</th>
                                <th>Status</th>
                                <th></th>
                            </tr>
                        </thead>
                        <tbody>
                            <c:forEach var="booking" items="${recentBookings}">
                                <tr>
                                    <td><strong>${booking.bookingReference}</strong></td>
                                    <td>${booking.user.fullName}</td>
                                    <td>${booking.flight.originCode} → ${booking.flight.destinationCode}</td>
                                    <td>${booking.flight.departureFormatted}</td>
                                    <td>&#8377;<fmt:formatNumber value="${booking.totalPrice}" pattern="#,##0.00"/></td>
                                    <td>
                                        <span class="badge badge-${booking.status.name().toLowerCase()}">
                                            ${booking.status}
                                        </span>
                                    </td>
                                    <td>
                                        <a href="${pageContext.request.contextPath}/admin/bookings?id=${booking.id}"
                                           class="btn btn-sm btn-outline">View</a>
                                    </td>
                                </tr>
                            </c:forEach>
                        </tbody>
                    </table>
                </div>
            </c:otherwise>
        </c:choose>

    </main>
</div>

<jsp:include page="../common/footer.jsp"/>
<script src="${pageContext.request.contextPath}/assets/js/main.js"></script>
</body>
</html>
