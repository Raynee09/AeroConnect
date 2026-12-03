
<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <jsp:include page="../common/head.jsp"/>

    <link rel="stylesheet"
          href="${pageContext.request.contextPath}/assets/css/seatSelection.css">

    <title>Select Seats — ${flight.flightNumber} AeroConnect</title>

    <meta name="csrf-token" content="${sessionScope._csrfToken}">
</head>

<body class="page-wrapper">

<jsp:include page="../common/navbar.jsp"/>

<main class="main-content" id="main-content">

    <div class="seat-selection-container">

        <!-- LEFT COLUMN: AIRCRAFT CABIN DIAGRAM -->
        <div class="cabin-wrapper">

            <div class="cabin-header">
                <h2 class="cabin-title">Select Your Seats</h2>

                <p class="cabin-meta">
                    <span id="flightNumber">
                        Flight ${flight.flightNumber}
                    </span>

                    •

                    <span id="routeInfo">
                        ${flight.originCode} → ${flight.destinationCode}
                    </span>

                    •

                    <span>${flight.departureFormatted}</span>
                </p>
            </div>

            <!-- Aircraft Cabin -->
            <div class="cabin-diagram" id="cabinDiagram">

                <div class="cockpit">✈</div>

                <div class="seat-grid" id="seatGrid">
                    <!-- Seats populated dynamically by JavaScript -->
                </div>

                <div class="galley-rear">Galley</div>

            </div>

            <!-- Seat Legend -->
            <div class="legend">

                <div class="legend-item">
                    <div class="legend-color available"></div>
                    <span>Available</span>
                </div>

                <div class="legend-item">
                    <div class="legend-color occupied"></div>
                    <span>Occupied</span>
                </div>

                <div class="legend-item">
                    <div class="legend-color selected"></div>
                    <span>Selected</span>
                </div>

                <div class="legend-item">
                    <div class="legend-color hold"></div>
                    <span>On Hold</span>
                </div>

                <div class="legend-item">
                    <div class="legend-color legroom"></div>
                    <span>Extra Legroom</span>
                </div>

            </div>

        </div>


        <!-- RIGHT COLUMN: BOOKING PANEL -->
        <aside class="booking-panel">

            <!-- Seat Counter -->
            <div class="panel-section">

                <h3>Seat Selection</h3>

                <div class="seat-counter">

                    <div class="counter-item">
                        <span class="counter-label">Passengers:</span>
                        <span class="counter-value" id="passengerCount">0</span>
                    </div>

                    <div class="counter-item">
                        <span class="counter-label">Selected:</span>
                        <span class="counter-value" id="selectedCount">0</span>
                        <span class="counter-status" id="statusIndicator"></span>
                    </div>

                </div>

            </div>


            <!-- Seat Class -->
            <div class="panel-section">

                <label>Seat Class:</label>

                <div style="font-weight:700;
                            font-size:1rem;
                            padding:.5rem 0;
                            color:var(--color-sky-dark);">

                    ${seatClass}

                </div>

                <input type="hidden"
                       id="seatClassSelect"
                       value="${seatClass}">

            </div>


            <!-- Preferences -->
            <div class="panel-section">

                <h4>Preferences</h4>

                <div class="preferences-grid">

                    <label class="checkbox-label">
                        <input type="checkbox" name="pref" value="window">
                        Window
                    </label>

                    <label class="checkbox-label">
                        <input type="checkbox" name="pref" value="aisle">
                        Aisle
                    </label>

                    <label class="checkbox-label">
                        <input type="checkbox" name="pref" value="legroom">
                        Extra Legroom
                    </label>

                    <label class="checkbox-label">
                        <input type="checkbox" name="pref" value="quiet">
                        Quiet Zone
                    </label>

                    <label class="checkbox-label">
                        <input type="checkbox" name="pref" value="front">
                        Front
                    </label>

                    <label class="checkbox-label">
                        <input type="checkbox" name="pref" value="lowPrice">
                        Low Price
                    </label>

                </div>

                <button id="recommendBtn"
                        class="btn btn-secondary btn-small"
                        type="button">

                    Get Recommendations

                </button>

            </div>


            <!-- Recommendations -->
            <div class="panel-section"
                 id="recommendationsSection"
                 style="display:none;">

                <h4>Top Recommendations</h4>

                <div id="recommendationsList"
                     class="recommendations-list">
                    <!-- Recommendations populated by JavaScript -->
                </div>

            </div>


            <!-- Price Breakdown -->
            <div class="panel-section price-section">

                <h4>Price Breakdown</h4>

                <div class="price-item">
                    <span>Base Fare (per seat):</span>
                    <span id="baseFare">&#8377;0.00</span>
                </div>

                <div class="price-item">
                    <span>Seat Upgrades:</span>
                    <span id="seatUpgrades">&#8377;0.00</span>
                </div>

                <div class="divider"></div>

                <div class="price-item total">
                    <span>Total:</span>
                    <span id="totalPrice">&#8377;0.00</span>
                </div>

            </div>


            <!-- Action Buttons -->
            <div class="panel-section">

                <button id="holdBtn"
                        class="btn btn-primary btn-block"
                        type="button"
                        disabled>

                    Hold Seats (10 min)

                </button>

                <button id="confirmBtn"
                        class="btn btn-success btn-block"
                        type="button"
                        disabled
                        style="margin-top: 0.5rem;">

                    Confirm &amp; Continue

                </button>

            </div>

        </aside>

    </div>

</main>


<!-- SEAT DETAIL MODAL -->
<div id="seatDetailModal"
     class="modal"
     style="display:none;">

    <div class="modal-content">

        <div class="modal-header">

            <h3 id="seatDetailTitle">Seat</h3>

            <button class="modal-close"
                    id="modalCloseBtn"
                    type="button"
                    aria-label="Close seat detail">

                &times;

            </button>

        </div>


        <div class="modal-body">

            <div class="detail-grid">

                <div class="detail-item">
                    <span class="label">Seat Number:</span>
                    <span class="value" id="detailSeatNumber">12A</span>
                </div>

                <div class="detail-item">
                    <span class="label">Class:</span>
                    <span class="value" id="detailClass">Economy</span>
                </div>

                <div class="detail-item">
                    <span class="label">Position:</span>
                    <span class="value" id="detailPosition">Window</span>
                </div>

                <div class="detail-item">
                    <span class="label">Legroom:</span>
                    <span class="value" id="detailLegroom">Standard</span>
                </div>

                <div class="detail-item">
                    <span class="label">Recline:</span>
                    <span class="value" id="detailRecline">Standard</span>
                </div>

                <div class="detail-item">
                    <span class="label">Exit Row:</span>
                    <span class="value" id="detailExitRow">No</span>
                </div>

                <div class="detail-item">
                    <span class="label">Distance from Washroom:</span>
                    <span class="value" id="detailWashroom">5 rows</span>
                </div>

                <div class="detail-item">
                    <span class="label">Distance from Galley:</span>
                    <span class="value" id="detailGalley">3 rows</span>
                </div>

                <div class="detail-item">
                    <span class="label">Seat Price:</span>
                    <span class="value" id="detailPrice">&#8377;0.00</span>
                </div>

            </div>


            <div id="nearbyIndicators"
                 class="nearby-indicators"
                 style="display:none;">

                <p class="warning-icon">
                    WARNING: Nearby passengers may include infants or in-cabin pets
                </p>

            </div>

        </div>


        <div class="modal-footer">

            <button id="selectSeatBtn"
                    type="button"
                    class="btn btn-primary">

                Select Seat

            </button>

            <button id="modalCancelBtn"
                    type="button"
                    class="btn btn-secondary">

                Close

            </button>

        </div>

    </div>

</div>


<!-- MODAL OVERLAY -->
<div id="modalOverlay"
     class="modal-overlay"
     style="display:none;">
</div>


<jsp:include page="../common/footer.jsp"/>


<!-- SEAT SELECTION JAVASCRIPT -->
<script src="${pageContext.request.contextPath}/assets/js/seatSelection.js"></script>


<!-- JSP CONFIGURATION PASSED THROUGH HTML DATA ATTRIBUTES -->
<div id="seatSelectionConfig"
     data-context-path="${pageContext.request.contextPath}"
     data-flight-id="${flightId}"
     data-passengers="${passengers}"
     data-base-fare="${baseFare}"
     data-seat-class="${seatClass}">
</div>


<!-- INITIALIZE SEAT SELECTION -->
<script>

document.addEventListener('DOMContentLoaded', function() {

    const config = document.getElementById('seatSelectionConfig');

    if (!config) {
        console.error('Seat selection configuration not found.');
        return;
    }

    if (!window.seatSelectionApp ||
        typeof window.seatSelectionApp.init !== 'function') {

        console.error('Seat selection JavaScript failed to initialize.');
        return;
    }

    window.seatSelectionApp.init({
        contextPath: '${pageContext.request.contextPath}',
        flightId: ${flightId},
        numPassengers: ${passengers},
        baseFare: ${baseFare},
        seatClass: '${seatClass}'

    });

});

</script>

</body>
</html>
