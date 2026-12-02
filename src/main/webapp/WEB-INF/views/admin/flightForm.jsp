<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <jsp:include page="../common/head.jsp"/>
    <title><c:choose><c:when test="${editMode}">Edit</c:when><c:otherwise>New</c:otherwise></c:choose> Flight — AeroConnect</title>
    <style>
        .form-grid-2 { display:grid; grid-template-columns:1fr 1fr; gap:1rem; }
        .form-grid-3 { display:grid; grid-template-columns:1fr 1fr 1fr; gap:1rem; }
        @media(max-width:720px){ .form-grid-2,.form-grid-3 { grid-template-columns:1fr; } }
        .section-title { font-weight:700; font-size:.85rem; text-transform:uppercase;
                         letter-spacing:.08em; color:var(--color-taupe);
                         border-bottom:1px solid var(--color-gray-200);
                         padding-bottom:.5rem; margin-bottom:1rem; margin-top:1.5rem; }
        .section-title:first-of-type { margin-top:0; }
    </style>
</head>
<body class="page-wrapper">
<jsp:include page="../common/navbar.jsp"/>
<div class="admin-layout">
    <jsp:include page="../common/adminSidebar.jsp"/>
    <main class="admin-main" id="main-content">

        <div style="margin-bottom:1.5rem;">
            <a href="${pageContext.request.contextPath}/admin/flights"
               class="btn btn-sm btn-secondary">← Back to Flights</a>
        </div>

        <h1 class="page-title">
            <c:choose>
                <c:when test="${editMode}">Edit Flight ${flight.flightNumber}</c:when>
                <c:otherwise>Add New Flight</c:otherwise>
            </c:choose>
        </h1>

        <!-- Validation errors -->
        <c:if test="${not empty errors}">
            <div class="alert alert-error" role="alert" style="margin-bottom:1.5rem;">
                <strong>Please fix the following:</strong>
                <ul style="margin:.5rem 0 0 1.25rem; padding:0;">
                    <c:forEach var="e" items="${errors}"><li><c:out value="${e}"/></li></c:forEach>
                </ul>
            </div>
        </c:if>

        <div class="card" style="max-width:760px;">
            <div class="card-body">
                <form method="POST" action="${pageContext.request.contextPath}/admin/flights"
                      id="flightForm" novalidate>

                    <input type="hidden" name="action" value="${editMode ? 'update' : 'create'}">
                    <c:if test="${editMode}">
                        <input type="hidden" name="flightId" value="${flight.id}">
                    </c:if>
                    <input type="hidden" name="_csrf" value="${sessionScope._csrfToken}">

                    <!-- ===== Identification ===== -->
                    <div class="section-title">Flight Identification</div>
                    <div class="form-grid-2">
                        <div class="form-group">
                            <label class="form-label" for="flightNumber">Flight Number *</label>
                            <input type="text" id="flightNumber" name="flightNumber"
                                   class="form-control"
                                   value="${not empty flight ? flight.flightNumber : ''}"
                                   placeholder="e.g. AC101" maxlength="20"
                                   style="text-transform:uppercase" required>
                        </div>
                        <div class="form-group">
                            <label class="form-label" for="aircraftId">Aircraft *</label>
                            <select id="aircraftId" name="aircraftId" class="form-control" required>
                                <option value="">— Select Aircraft —</option>
                                <c:forEach var="ac" items="${aircraftList}">
                                    <option value="${ac.id}"
                                            <c:if test="${not empty flight and flight.aircraftId == ac.id}">selected</c:if>>
                                        ${ac.model} (${ac.registration}) — ${ac.totalSeats} seats
                                    </option>
                                </c:forEach>
                            </select>
                        </div>
                    </div>

                    <!-- ===== Route ===== -->
                    <div class="section-title">Route</div>
                    <div class="form-grid-2">
                        <div class="form-group">
                            <label class="form-label" for="originCode">Origin IATA Code *</label>
                            <input type="text" id="originCode" name="originCode"
                                   class="form-control"
                                   value="${not empty flight ? flight.originCode : ''}"
                                   placeholder="e.g. JFK" maxlength="3"
                                   style="text-transform:uppercase" required>
                        </div>
                        <div class="form-group">
                            <label class="form-label" for="originCity">Origin City *</label>
                            <input type="text" id="originCity" name="originCity"
                                   class="form-control"
                                   value="${not empty flight ? flight.originCity : ''}"
                                   placeholder="e.g. New York" maxlength="100" required>
                        </div>
                        <div class="form-group">
                            <label class="form-label" for="destinationCode">Destination IATA Code *</label>
                            <input type="text" id="destinationCode" name="destinationCode"
                                   class="form-control"
                                   value="${not empty flight ? flight.destinationCode : ''}"
                                   placeholder="e.g. LAX" maxlength="3"
                                   style="text-transform:uppercase" required>
                        </div>
                        <div class="form-group">
                            <label class="form-label" for="destinationCity">Destination City *</label>
                            <input type="text" id="destinationCity" name="destinationCity"
                                   class="form-control"
                                   value="${not empty flight ? flight.destinationCity : ''}"
                                   placeholder="e.g. Los Angeles" maxlength="100" required>
                        </div>
                    </div>

                    <!-- ===== Schedule ===== -->
                    <div class="section-title">Schedule</div>
                    <div class="form-grid-2">
                        <div class="form-group">
                            <label class="form-label" for="departureTime">Departure Date &amp; Time *</label>
                            <input type="datetime-local" id="departureTime" name="departureTime"
                                   class="form-control"
                                   value="${not empty flight ? flight.departureTimeForForm : ''}"
                                   required>
                        </div>
                        <div class="form-group">
                            <label class="form-label" for="arrivalTime">Arrival Date &amp; Time *</label>
                            <input type="datetime-local" id="arrivalTime" name="arrivalTime"
                                   class="form-control"
                                   value="${not empty flight ? flight.arrivalTimeForForm : ''}"
                                   required>
                        </div>
                    </div>

                    <!-- ===== Pricing ===== -->
                    <div class="section-title">Pricing</div>
                    <div class="form-grid-2">
                        <div class="form-group">
                            <label class="form-label" for="basePrice">Base Price (USD) *</label>
                            <input type="number" id="basePrice" name="basePrice"
                                   class="form-control"
                                   value="${not empty flight ? flight.basePrice : ''}"
                                   min="0.01" step="0.01" required>
                            <p class="form-hint">Economy base fare. Business/First multipliers are applied automatically.</p>
                        </div>
                    </div>

                    <!-- ===== Actions ===== -->
                    <div style="display:flex; gap:.75rem; margin-top:1.75rem; align-items:center;">
                        <button type="submit" class="btn btn-primary">
                            <c:choose>
                                <c:when test="${editMode}">Update Flight</c:when>
                                <c:otherwise>Create Flight</c:otherwise>
                            </c:choose>
                        </button>
                        <a href="${pageContext.request.contextPath}/admin/flights"
                           class="btn btn-secondary">Cancel</a>
                    </div>

                </form>
            </div>
        </div>
    </main>
</div>
<jsp:include page="../common/footer.jsp"/>
<script src="${pageContext.request.contextPath}/assets/js/main.js"></script>
<script>
/* Auto-uppercase IATA code inputs */
['flightNumber','originCode','destinationCode'].forEach(function (id) {
    var el = document.getElementById(id);
    if (el) el.addEventListener('input', function () {
        var pos = this.selectionStart;
        this.value = this.value.toUpperCase();
        this.setSelectionRange(pos, pos);
    });
});
</script>
</body>
</html>
