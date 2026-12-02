<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <jsp:include page="../common/head.jsp"/>
    <title>Passenger Details — AeroConnect</title>
    <style>
        .steps { display:flex; gap:.5rem; margin-bottom:2rem; flex-wrap:wrap; }
        .step  { padding:.35rem .9rem; border-radius:var(--radius-full);
                 font-size:.8rem; font-weight:600; background:var(--color-gray-200);
                 color:var(--color-gray-600); }
        .step.done   { background:var(--color-sky-light); color:var(--color-sky-dark); }
        .step.active { background:var(--color-sky-dark);  color:#fff; }

        .pax-card { border:1px solid var(--color-gray-200); border-radius:var(--radius-lg);
                    padding:1.5rem; margin-bottom:1.5rem; background:#fff; }
        .pax-card-title { font-weight:700; font-size:1rem; color:var(--color-sky-dark);
                          margin-bottom:1.25rem; padding-bottom:.6rem;
                          border-bottom:1px solid var(--color-gray-200); }
        .form-row { display:grid; grid-template-columns:1fr 1fr; gap:1rem; }
        @media(max-width:600px){ .form-row { grid-template-columns:1fr; } }
        .form-row-3 { display:grid; grid-template-columns:1fr 1fr 1fr; gap:1rem; }
        @media(max-width:720px){ .form-row-3 { grid-template-columns:1fr 1fr; } }
        @media(max-width:480px){ .form-row-3 { grid-template-columns:1fr; } }

        .seat-tag { display:inline-block; padding:.2rem .7rem;
                    background:var(--color-sky-light); color:var(--color-sky-dark);
                    border-radius:var(--radius-sm); font-size:.8rem; font-weight:700;
                    margin-left:.5rem; }
        .primary-badge { font-size:.7rem; background:#dcfce7; color:#166534;
                         padding:.15rem .5rem; border-radius:var(--radius-full);
                         font-weight:600; margin-left:.5rem; vertical-align:middle; }
    </style>
</head>
<body class="page-wrapper">
<jsp:include page="../common/navbar.jsp"/>

<main class="main-content" id="main-content">
<div class="container" style="max-width:800px;">

    <!-- Booking progress steps -->
    <div class="steps" role="list" aria-label="Booking progress">
        <span class="step done"  role="listitem">1. Search</span>
        <span class="step done"  role="listitem">2. Select Flight</span>
        <span class="step done"  role="listitem">3. Choose Seats</span>
        <span class="step active" role="listitem">4. Passenger Details</span>
        <span class="step"       role="listitem">5. Review &amp; Pay</span>
        <span class="step"       role="listitem">6. Confirmation</span>
    </div>

    <h1 class="page-title" style="margin-bottom:.5rem;">Passenger Details</h1>
    <p style="color:var(--color-gray-600); margin-bottom:1.75rem; font-size:.9rem;">
        Enter details for each passenger. Fields marked * are required.
    </p>

    <!-- Validation errors -->
    <c:if test="${not empty errors}">
        <div class="alert alert-error" role="alert" style="margin-bottom:1.5rem;">
            <strong>Please fix the following errors:</strong>
            <ul style="margin:.5rem 0 0 1.25rem; padding:0;">
                <c:forEach var="err" items="${errors}">
                    <li><c:out value="${err}"/></li>
                </c:forEach>
            </ul>
        </div>
    </c:if>

    <form method="POST" action="${pageContext.request.contextPath}/passenger/booking/passengers"
          id="paxForm" novalidate>
        <input type="hidden" name="_csrf" value="${sessionScope._csrfToken}">

        <c:forEach var="seat" items="${seats}" varStatus="loop">
            <div class="pax-card">
                <div class="pax-card-title">
                    Passenger ${loop.index + 1}
                    <span class="seat-tag">Seat ${seat.seatNumber}</span>
                    <c:if test="${loop.index == 0}">
                        <span class="primary-badge">Primary</span>
                    </c:if>
                </div>

                <input type="hidden" name="pax${loop.index + 1}_seatId" value="${seat.id}">

                <div class="form-row" style="margin-bottom:1rem;">
                    <div class="form-group" style="margin-bottom:0;">
                        <label class="form-label" for="p${loop.index+1}_fn">
                            First Name *
                        </label>
                        <input type="text" id="p${loop.index+1}_fn"
                               name="pax${loop.index+1}_firstName"
                               class="form-control"
                               placeholder="e.g. Jane"
                               maxlength="100" required autocomplete="given-name">
                    </div>
                    <div class="form-group" style="margin-bottom:0;">
                        <label class="form-label" for="p${loop.index+1}_ln">
                            Last Name *
                        </label>
                        <input type="text" id="p${loop.index+1}_ln"
                               name="pax${loop.index+1}_lastName"
                               class="form-control"
                               placeholder="e.g. Smith"
                               maxlength="100" required autocomplete="family-name">
                    </div>
                </div>

                <div class="form-row-3" style="margin-bottom:1rem;">
                    <div class="form-group" style="margin-bottom:0;">
                        <label class="form-label" for="p${loop.index+1}_dob">
                            Date of Birth
                        </label>
                        <input type="date" id="p${loop.index+1}_dob"
                               name="pax${loop.index+1}_dob"
                               class="form-control"
                               max="${pageContext.request.contextPath}"
                               autocomplete="bday">
                    </div>
                    <div class="form-group" style="margin-bottom:0;">
                        <label class="form-label" for="p${loop.index+1}_gen">Gender</label>
                        <select id="p${loop.index+1}_gen"
                                name="pax${loop.index+1}_gender"
                                class="form-control">
                            <option value="">— Select —</option>
                            <option value="MALE">Male</option>
                            <option value="FEMALE">Female</option>
                            <option value="OTHER">Other</option>
                            <option value="PREFER_NOT_TO_SAY">Prefer not to say</option>
                        </select>
                    </div>
                    <div class="form-group" style="margin-bottom:0;">
                        <label class="form-label" for="p${loop.index+1}_nat">Nationality</label>
                        <input type="text" id="p${loop.index+1}_nat"
                               name="pax${loop.index+1}_nationality"
                               class="form-control"
                               placeholder="e.g. American"
                               maxlength="100">
                    </div>
                </div>

                <div class="form-group">
                    <label class="form-label" for="p${loop.index+1}_pass">
                        Passport / ID Number
                    </label>
                    <input type="text" id="p${loop.index+1}_pass"
                           name="pax${loop.index+1}_passport"
                           class="form-control"
                           placeholder="e.g. A12345678 (6-12 alphanumeric)"
                           maxlength="50"
                           style="text-transform:uppercase">
                    <p class="form-hint">Optional. Required for international flights.</p>
                </div>
            </div>
        </c:forEach>

        <!-- Navigation buttons -->
        <div style="display:flex; justify-content:space-between; align-items:center; margin-top:1rem;">
            <a href="${pageContext.request.contextPath}/passenger/seats/select?flightId=${sessionScope.pendingFlightId}&seatClass=${sessionScope.pendingSeatClass}&passengers=${sessionScope.pendingPassengers}&baseFare=${sessionScope.pendingBasePrice}"
               class="btn btn-secondary">
                ← Back to Seat Selection
            </a>
            <button type="submit" class="btn btn-primary" style="padding:.75rem 2rem; font-size:1rem;">
                Continue to Review →
            </button>
        </div>
    </form>

</div>
</main>

<jsp:include page="../common/footer.jsp"/>
<script src="${pageContext.request.contextPath}/assets/js/main.js"></script>
<script>
/* Set max date for DOB inputs to today */
(function () {
    var today = new Date().toISOString().split('T')[0];
    document.querySelectorAll('input[type="date"]').forEach(function (el) {
        el.setAttribute('max', today);
    });

    /* Auto-uppercase passport fields */
    document.querySelectorAll('input[name$="_passport"]').forEach(function (el) {
        el.addEventListener('input', function () {
            var pos = this.selectionStart;
            this.value = this.value.toUpperCase();
            this.setSelectionRange(pos, pos);
        });
    });
})();
</script>
</body>
</html>
