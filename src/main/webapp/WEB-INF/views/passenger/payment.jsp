<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <jsp:include page="../common/head.jsp"/>
    <title>Payment — AeroConnect</title>
    <style>
        .steps { display:flex; gap:.5rem; margin-bottom:2rem; flex-wrap:wrap; }
        .step  { padding:.35rem .9rem; border-radius:var(--radius-full);
                 font-size:.8rem; font-weight:600; background:var(--color-gray-200);
                 color:var(--color-gray-600); }
        .step.done   { background:var(--color-sky-light); color:var(--color-sky-dark); }
        .step.active { background:var(--color-sky-dark);  color:#fff; }

        .pay-layout { display:grid; grid-template-columns:1fr 340px; gap:2rem; align-items:start; }
        @media(max-width:860px){ .pay-layout { grid-template-columns:1fr; } }

        /* Card form */
        .card-form   { background:#fff; border:1px solid var(--color-gray-200);
                       border-radius:var(--radius-lg); padding:2rem; }
        .card-form h2{ font-size:1.1rem; font-weight:700; margin-bottom:1.5rem; }
        .card-brand  { display:flex; gap:.6rem; margin-bottom:1.5rem; align-items:center; }
        .brand-pill  { padding:.25rem .75rem; border:1px solid var(--color-gray-200);
                       border-radius:var(--radius-sm); font-size:.75rem; font-weight:600;
                       color:var(--color-gray-600); background:var(--color-gray-100); }

        /* Fake card preview */
        .card-preview{ background:linear-gradient(135deg,#4aaacf,#2d7fa8);
                       border-radius:var(--radius-lg); padding:1.5rem 1.75rem;
                       color:#fff; margin-bottom:1.5rem; position:relative; min-height:140px; }
        .card-chip    { width:36px; height:28px; border-radius:4px;
                        background:linear-gradient(135deg,#f0c060,#c8992e);
                        margin-bottom:1rem; }
        .card-num-preview { font-size:1.1rem; letter-spacing:.18em; font-weight:600;
                            margin-bottom:.8rem; font-family:var(--font-mono); }
        .card-bottom  { display:flex; justify-content:space-between; font-size:.8rem; opacity:.85; }

        .form-row-2  { display:grid; grid-template-columns:1fr 1fr; gap:1rem; }
        @media(max-width:500px){ .form-row-2 { grid-template-columns:1fr; } }

        /* Test mode banner */
        .test-banner { background:#fef3c7; border:1px solid #fcd34d;
                       border-radius:var(--radius-md); padding:1rem 1.25rem;
                       font-size:.85rem; margin-bottom:1.5rem; }
        .test-banner strong { color:#92400e; }
        .test-card-row { display:flex; align-items:center; justify-content:space-between;
                         margin-top:.4rem; }
        .copy-btn { font-size:.75rem; padding:.2rem .6rem; }

        /* Total box */
        .total-box   { background:#fff; border:1px solid var(--color-gray-200);
                       border-radius:var(--radius-lg); padding:1.5rem; }
        .total-label { font-size:.7rem; text-transform:uppercase; font-weight:700;
                       letter-spacing:.08em; color:var(--color-taupe); margin-bottom:.5rem; }
        .total-amount{ font-size:2.25rem; font-weight:700; color:var(--color-sky-dark); }
        .total-note  { font-size:.75rem; color:var(--color-gray-600); margin-top:.35rem; }
        .pay-submit  { width:100%; padding:.85rem; font-size:1.05rem;
                       margin-top:1.25rem; }
        .secure-note { display:flex; align-items:center; gap:.4rem; font-size:.75rem;
                       color:var(--color-gray-600); justify-content:center;
                       margin-top:.75rem; }
    </style>
</head>
<body class="page-wrapper">
<jsp:include page="../common/navbar.jsp"/>

<main class="main-content" id="main-content">
<div class="container" style="max-width:950px;">

    <div class="steps" role="list" aria-label="Booking progress">
        <span class="step done"  role="listitem">1. Search</span>
        <span class="step done"  role="listitem">2. Select Flight</span>
        <span class="step done"  role="listitem">3. Choose Seats</span>
        <span class="step done"  role="listitem">4. Passenger Details</span>
        <span class="step active" role="listitem">5. Review &amp; Pay</span>
        <span class="step"       role="listitem">6. Confirmation</span>
    </div>

    <h1 class="page-title" style="margin-bottom:1.75rem;">Secure Payment</h1>

    <!-- Error banner -->
    <c:if test="${not empty error}">
        <div class="alert alert-error" role="alert" style="margin-bottom:1.5rem;">
            <strong>Payment failed:</strong> <c:out value="${error}"/>
        </div>
    </c:if>

    <!-- Test-mode info banner -->
    <div class="test-banner" role="note" aria-label="Test mode information">
        🧪 <strong>Test Mode — no real payment is processed.</strong><br>
        <div class="test-card-row">
            <span>Success card:&nbsp;
                <code id="successCard" style="font-weight:700;">4111 1111 1111 1111</code>
            </span>
            <button type="button" class="btn btn-sm btn-secondary copy-btn"
                    onclick="copyCard('successCard')">Copy</button>
        </div>
        <div class="test-card-row" style="margin-top:.3rem;">
            <span>Decline card:&nbsp;
                <code id="failCard" style="color:#b91c1c; font-weight:700;">4000 0000 0000 0002</code>
            </span>
            <button type="button" class="btn btn-sm btn-secondary copy-btn"
                    onclick="copyCard('failCard')">Copy</button>
        </div>
        <div style="margin-top:.4rem; color:#78350f; font-size:.8rem;">
            Use any future expiry (e.g. 12/27) and any 3-digit CVV.
        </div>
    </div>

    <div class="pay-layout">

        <!-- ===== Left: card form ===== -->
        <div class="card-form">
            <h2>Card Details</h2>

            <div class="card-brand" aria-label="Accepted card brands">
                <span class="brand-pill">VISA</span>
                <span class="brand-pill">Mastercard</span>
                <span class="brand-pill">Amex</span>
                <span class="brand-pill">Discover</span>
            </div>

            <!-- Visual card preview -->
            <div class="card-preview" aria-hidden="true">
                <div class="card-chip"></div>
                <div class="card-num-preview" id="cardPreview">•••• •••• •••• ••••</div>
                <div class="card-bottom">
                    <div>
                        <div style="font-size:.65rem; opacity:.7; margin-bottom:.1rem;">CARDHOLDER</div>
                        <div id="namePreview">YOUR NAME</div>
                    </div>
                    <div style="text-align:right;">
                        <div style="font-size:.65rem; opacity:.7; margin-bottom:.1rem;">EXPIRES</div>
                        <div id="expiryPreview">MM/YY</div>
                    </div>
                </div>
            </div>

            <form method="POST" action="${pageContext.request.contextPath}/passenger/booking/pay"
                  id="payForm" novalidate>
                    <input type="hidden" name="_csrf" value="${sessionScope._csrfToken}">

                <div class="form-group">
                    <label class="form-label" for="cardName">Cardholder Name *</label>
                    <input type="text" id="cardName" name="cardName" class="form-control"
                           placeholder="Name as it appears on card"
                           maxlength="80" required autocomplete="cc-name">
                </div>

                <div class="form-group">
                    <label class="form-label" for="cardNumber">Card Number *</label>
                    <input type="text" id="cardNumber" name="cardNumber" class="form-control"
                           placeholder="1234 5678 9012 3456"
                           maxlength="19" required autocomplete="cc-number"
                           inputmode="numeric">
                </div>

                <div class="form-row-2">
                    <div class="form-group" style="margin-bottom:0;">
                        <label class="form-label" for="expiry">Expiry (MM/YY) *</label>
                        <input type="text" id="expiry" name="expiry" class="form-control"
                               placeholder="MM/YY" maxlength="5" required
                               autocomplete="cc-exp" inputmode="numeric">
                    </div>
                    <div class="form-group" style="margin-bottom:0;">
                        <label class="form-label" for="cvv">CVV *</label>
                        <input type="password" id="cvv" name="cvv" class="form-control"
                               placeholder="•••" maxlength="4" required
                               autocomplete="cc-csc" inputmode="numeric">
                    </div>
                </div>

                <div class="form-group" style="margin-top:1rem;">
                    <label class="form-label" for="paymentMethod">Payment Method</label>
                    <select id="paymentMethod" name="paymentMethod" class="form-control">
                        <option value="CREDIT_CARD">Credit Card</option>
                        <option value="DEBIT_CARD">Debit Card</option>
                    </select>
                </div>

                <input type="hidden" name="confirmed" value="true">

                <button type="submit" id="payBtn" class="btn btn-primary pay-submit">
                    Pay &#8377;<fmt:formatNumber value="${totalPrice}" pattern="#,##0.00"/> Now
                </button>

                <div class="secure-note">
                    🔒 Secured by AeroConnect test payment gateway
                </div>
            </form>
        </div><!-- /card-form -->

        <!-- ===== Right: total summary ===== -->
        <div>
            <div class="total-box" style="margin-bottom:1rem;">
                <div class="total-label">Amount Due</div>
                <div class="total-amount">
                    &#8377;<fmt:formatNumber value="${totalPrice}" pattern="#,##0.00"/>
                </div>
                <div class="total-note">INR · Includes all fees &amp; seat upgrades</div>
            </div>

            <div class="card" style="font-size:.85rem;">
                <div class="card-body" style="display:grid; gap:.5rem; padding:1rem 1.25rem;">
                    <div style="font-weight:700; margin-bottom:.25rem;">What's included</div>
                    <div style="color:var(--color-gray-600);">
                        ✔ ${sessionScope.pendingPassengers} passenger<c:if test="${sessionScope.pendingPassengers != 1}">s</c:if>
                    </div>
                    <div style="color:var(--color-gray-600);">✔ Seat selection</div>
                    <div style="color:var(--color-gray-600);">✔ Booking confirmation</div>
                    <div style="color:var(--color-gray-600);">✔ E-ticket</div>
                </div>
            </div>

            <a href="${pageContext.request.contextPath}/passenger/booking/review"
               class="btn btn-secondary btn-block" style="margin-top:1rem;">
                ← Back to Review
            </a>
        </div>

    </div>

</div>
</main>

<jsp:include page="../common/footer.jsp"/>
<script src="${pageContext.request.contextPath}/assets/js/main.js"></script>
<script>
(function () {
    /* ---- Live card preview ---- */
    var nameEl    = document.getElementById('cardName');
    var numberEl  = document.getElementById('cardNumber');
    var expiryEl  = document.getElementById('expiry');
    var previewN  = document.getElementById('cardPreview');
    var previewNm = document.getElementById('namePreview');
    var previewE  = document.getElementById('expiryPreview');

    if (nameEl)   nameEl.addEventListener('input',  function () {
        previewNm.textContent = this.value.toUpperCase() || 'YOUR NAME';
    });
    if (numberEl) numberEl.addEventListener('input', function () {
        /* format as groups of 4 */
        var v = this.value.replace(/\D/g, '').substring(0, 16);
        this.value = v.replace(/(.{4})/g, '$1 ').trim();
        var masked = v.padEnd(16, '•');
        previewN.textContent = masked.replace(/(.{4})/g, '$1 ').trim();
    });
    if (expiryEl) expiryEl.addEventListener('input', function () {
        var v = this.value.replace(/\D/g, '').substring(0, 4);
        if (v.length > 2) v = v.slice(0,2) + '/' + v.slice(2);
        this.value = v;
        previewE.textContent = this.value || 'MM/YY';
    });

    /* ---- Prevent double-submit ---- */
    document.getElementById('payForm').addEventListener('submit', function () {
        var btn = document.getElementById('payBtn');
        btn.disabled = true;
        btn.textContent = 'Processing…';
    });
})();

function copyCard(id) {
    var text = document.getElementById(id).textContent.trim();
    navigator.clipboard.writeText(text).then(function () {
        alert('Copied: ' + text);
    });
}
</script>
</body>
</html>
