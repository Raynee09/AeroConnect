
window.seatSelectionApp = (() => {
    'use strict';

    const state = {
        flightId: null,
        contextPath: '',
        numPassengers: 1,
        baseFare: 199.99,
        seatClass: 'ECONOMY',
        selectedSeats: new Map(),
        allSeats: new Map(),
        recommendedSeats: [],
        currentDetailSeat: null,
        holdId: null,
        holdExpiresAt: null,
        holdTimer: null
    };

    // Build API URLs using the actual Tomcat application context.
    function apiUrl(path = '') {
        return `${state.contextPath}/passenger/seats/api${path}`;
    }

    function confirmUrl() {
        return `${state.contextPath}/passenger/seats/confirm`;
    }

    // Read CSRF token injected by JSP.
    function _csrfToken() {
        const el = document.querySelector('meta[name="csrf-token"]');
        return el ? el.getAttribute('content') : '';
    }

    // Initialize application.
    function init(config = {}) {
        // Prefer JSP context path; fallback to current page URL.
        const pagePath = window.location.pathname;
        const contextMatch = pagePath.match(
            /^(.*?)\/passenger\/seats(?:\/|$)/
        );

        state.contextPath = (
            config.contextPath ||
            (contextMatch ? contextMatch[1] : '')
        ).replace(/\/$/, '');

        state.flightId = config.flightId;
        state.numPassengers = Number(config.numPassengers) || 1;
        state.baseFare = config.baseFare != null
            ? Number(config.baseFare)
            : 199.99;
        state.seatClass = config.seatClass || 'ECONOMY';

        console.log('AeroConnect context:', state.contextPath);
        console.log('AeroConnect hold endpoint:', apiUrl('/hold'));

        _updatePassengerCount();
        _setupEventListeners();
        _loadSeatMap();
    }

    // Set up event listeners.
    function _setupEventListeners() {
        _on('recommendBtn', 'click', _getRecommendations);
        _on('holdBtn', 'click', _holdSeats);
        _on('confirmBtn', 'click', _confirmSeats);

        _on('selectSeatBtn', 'click', _selectSeatFromDetail);
        _on('modalCloseBtn', 'click', _closeSeatDetail);
        _on('modalCancelBtn', 'click', _closeSeatDetail);
        _on('modalOverlay', 'click', _closeSeatDetail);

        const recList = document.getElementById('recommendationsList');

        if (recList) {
            recList.addEventListener('click', (e) => {
                const btn = e.target.closest('[data-rec-seat-id]');

                if (btn) {
                    _selectRecommendedSeat(
                        Number(btn.dataset.recSeatId)
                    );
                }
            });
        }

        document.addEventListener('keydown', (e) => {
            if (e.key === 'Escape') {
                _closeSeatDetail();
            }
        });
    }

    function _on(id, event, handler) {
        const el = document.getElementById(id);

        if (el) {
            el.addEventListener(event, handler);
        } else {
            console.warn(`seatSelection: element #${id} not found`);
        }
    }

    // Load seat map.
    function _loadSeatMap() {
        _showLoading(true);

        console.log('Context path:', state.contextPath);
        console.log('API URL:', apiUrl());
        console.log('Flight ID:', state.flightId);

        fetch(`${apiUrl()}?flightId=${state.flightId}`)
            .then(r => {
                if (!r.ok) {
                    throw new Error('HTTP ' + r.status);
                }
                return r.json();
            })
            .then(data => {
                if (!data.success) {
                    throw new Error(data.error || 'Server error');
                }

                state.allSeats.clear();

                data.seats.forEach(s => {
                    state.allSeats.set(Number(s.seatId), s);
                });

                _renderCabinDiagram();
                _updatePricing();
            })
            .catch(err => {
                console.error('loadSeatMap:', err);
                _showError(
                    'Could not load seat map — ' + err.message
                );
            })
            .finally(() => _showLoading(false));
    }

    // Render aircraft cabin.
    function _renderCabinDiagram() {
        const grid = document.getElementById('seatGrid');

        if (!grid) return;

        grid.innerHTML = '';

        const byRow = new Map();

        state.allSeats.forEach(seat => {
            const row = seat.seatNumber.match(/^(\d+)/)[1];

            if (!byRow.has(row)) {
                byRow.set(row, []);
            }

            byRow.get(row).push(seat);
        });

        const rows = [...byRow.keys()].sort(
            (a, b) => Number(a) - Number(b)
        );

        rows.forEach(rowNum => {
            const seats = byRow.get(rowNum)
                .sort((a, b) =>
                    a.seatNumber.slice(-1).localeCompare(
                        b.seatNumber.slice(-1)
                    )
                );

            const rowDiv = document.createElement('div');
            rowDiv.className = 'seat-row';

            const lbl = document.createElement('span');
            lbl.className = 'row-number';
            lbl.textContent = rowNum;

            rowDiv.appendChild(lbl);

            let colIndex = 0;

            seats.forEach(seat => {
                if (colIndex === 3) {
                    const gap = document.createElement('span');
                    gap.className = 'aisle-gap';
                    gap.style.cssText =
                        'width:1.5rem;display:inline-block;';

                    rowDiv.appendChild(gap);
                }

                colIndex++;

                const el = _buildSeatElement(seat);
                rowDiv.appendChild(el);
            });

            grid.appendChild(rowDiv);
        });
    }

    // Create individual seat element.
    function _buildSeatElement(seat) {
        const el = document.createElement('div');
        const seatId = Number(seat.seatId);

        const statusClass =
            'seat-' + (seat.status || 'available').toLowerCase();

        el.className = 'seat ' + statusClass;

        if (seat.legroom) {
            el.classList.add('seat-legroom');
        }

        if (seat.exitRow) {
            el.classList.add('seat-exit');
        }

        if (state.selectedSeats.has(seatId)) {
            el.classList.add('seat-selected');
        }

        el.dataset.seatId = seatId;
        el.setAttribute(
            'title',
            `${seat.seatNumber} · ${seat.position || ''}`
        );
        el.setAttribute(
            'aria-label',
            `Seat ${seat.seatNumber}`
        );

        el.textContent = seat.seatNumber;

        const available = seat.status === 'AVAILABLE';

        el.style.cursor = available ? 'pointer' : 'not-allowed';

        if (available) {
            el.setAttribute('role', 'button');
            el.setAttribute('tabindex', '0');

            el.addEventListener('click', () => {
                _handleSeatClick(seat);
            });

            el.addEventListener('keydown', (e) => {
                if (e.key === 'Enter' || e.key === ' ') {
                    e.preventDefault();
                    _handleSeatClick(seat);
                }
            });
        }

        return el;
    }

    // Handle seat click.
    function _handleSeatClick(seat) {
        if (seat.status !== 'AVAILABLE') {
            _showError('This seat is not available');
            return;
        }

        state.currentDetailSeat = seat;
        _showSeatDetail(seat);
    }

    // Display seat detail modal.
    function _showSeatDetail(seat) {
        const seatId = Number(seat.seatId);

        _setText('seatDetailTitle', `Seat ${seat.seatNumber}`);
        _setText('detailSeatNumber', seat.seatNumber);

        _setText(
            'detailClass',
            _capitalize(seat.class || 'Economy')
        );

        _setText(
            'detailPosition',
            _capitalize(seat.position || 'Unknown')
        );

        _setText(
            'detailLegroom',
            seat.legroom ? 'Extra Legroom' : 'Standard'
        );

        _setText(
            'detailRecline',
            _capitalize(seat.recline || 'Standard')
        );

        _setText(
            'detailExitRow',
            seat.exitRow ? 'Yes' : 'No'
        );

        _setText(
            'detailWashroom',
            seat.washroom != null
                ? seat.washroom + ' rows'
                : 'N/A'
        );

        _setText(
            'detailGalley',
            seat.galley != null
                ? seat.galley + ' rows'
                : 'N/A'
        );

        _setText(
            'detailPrice',
            '₹' + (Number(seat.price) || 0).toFixed(2)
        );

        const btn = document.getElementById('selectSeatBtn');

        if (btn) {
            btn.textContent = state.selectedSeats.has(seatId)
                ? 'Deselect Seat'
                : 'Select Seat';
        }

        _setVisible('seatDetailModal', true);
        _setVisible('modalOverlay', true);

        if (btn) btn.focus();
    }

    function _closeSeatDetail() {
        _setVisible('seatDetailModal', false);
        _setVisible('modalOverlay', false);

        state.currentDetailSeat = null;
    }

    // Toggle seat selection.
    function _toggleSeatSelection(seatId) {
        seatId = Number(seatId);

        const seat = state.allSeats.get(seatId);

        if (!seat) {
            _showError('Seat not found');
            return;
        }

        if (
            seat.status !== 'AVAILABLE' &&
            !state.selectedSeats.has(seatId)
        ) {
            _showError('This seat is not available');
            return;
        }

        if (state.selectedSeats.has(seatId)) {
            state.selectedSeats.delete(seatId);
        } else {
            if (state.selectedSeats.size >= state.numPassengers) {
                _showError(
                    `You can only select ${state.numPassengers} seat(s) for this booking`
                );
                return;
            }

            state.selectedSeats.set(seatId, seat);
        }

        _updateUI();
    }

    function _selectSeatFromDetail() {
        if (!state.currentDetailSeat) return;

        const seatId = Number(
            state.currentDetailSeat.seatId
        );

        _toggleSeatSelection(seatId);
        _closeSeatDetail();
    }

    function _selectRecommendedSeat(seatId) {
        _toggleSeatSelection(Number(seatId));
    }

    // Get seat recommendations.
    function _getRecommendations() {
        const prefs = [
            ...document.querySelectorAll(
                'input[name="pref"]:checked'
            )
        ].map(el => el.value).join(',');

        fetch(
            `${apiUrl('/recommend')}?flightId=${state.flightId}` +
            `&seatClass=${encodeURIComponent(state.seatClass)}` +
            `&preferences=${encodeURIComponent(prefs)}` +
            `&numSeats=${state.numPassengers}`,
            {
                headers: {
                    'X-CSRF-Token': _csrfToken()
                }
            }
        )
            .then(r => r.json())
            .then(data => {
                if (!data.success) {
                    throw new Error(data.error || 'Server error');
                }

                state.recommendedSeats =
                    data.recommendations || [];

                _renderRecommendations();
            })
            .catch(err => {
                console.error('getRecommendations:', err);

                _showError(
                    'Could not load recommendations — ' + err.message
                );
            });
    }

    // Render recommendation cards.
    function _renderRecommendations() {
        const list = document.getElementById(
            'recommendationsList'
        );

        if (!list) return;

        list.innerHTML = '';

        if (state.recommendedSeats.length === 0) {
            list.textContent =
                'No recommendations available for selected preferences.';

            document.getElementById(
                'recommendationsSection'
            ).style.display = 'block';

            return;
        }

        state.recommendedSeats.forEach(rec => {
            const item = document.createElement('div');
            item.className = 'recommendation-item';

            const header = document.createElement('div');
            header.className = 'rec-header';

            header.innerHTML = `
                <strong>${_esc(rec.seatNumber)}</strong>
                <span>Score: ${Number(rec.score)}/100</span>
            `;

            const reasons = document.createElement('div');
            reasons.className = 'rec-reasons';
            reasons.textContent =
                (rec.reasons || []).join(' · ');

            const btn = document.createElement('button');
            btn.className = 'btn btn-sm btn-primary';
            btn.type = 'button';

            btn.dataset.recSeatId = Number(rec.seatId);

            btn.textContent =
                state.selectedSeats.has(Number(rec.seatId))
                    ? 'Deselect'
                    : 'Select';

            item.appendChild(header);
            item.appendChild(reasons);
            item.appendChild(btn);

            list.appendChild(item);
        });

        document.getElementById(
            'recommendationsSection'
        ).style.display = 'block';
    }

    // Hold selected seats.
    function _holdSeats() {
        if (state.selectedSeats.size === 0) {
            _showError('Select at least one seat first');
            return;
        }

        if (state.selectedSeats.size !== state.numPassengers) {
            _showError(
                `Please select exactly ${state.numPassengers} seat(s) before holding`
            );
            return;
        }

        const holdBtn = document.getElementById('holdBtn');

        holdBtn.disabled = true;
        holdBtn.textContent = 'Holding…';

        const seatIds = [
            ...state.selectedSeats.keys()
        ].join(',');

        fetch(apiUrl('/hold'), {
            method: 'POST',

            headers: {
                'Content-Type':
                    'application/x-www-form-urlencoded',

                'X-CSRF-Token': _csrfToken()
            },

            body: new URLSearchParams({
                flightId: state.flightId,
                seatIds: seatIds,
                numPassengers: state.selectedSeats.size,
                seatClass: state.seatClass
            })
        })
            .then(async response => {
                const responseText = await response.text();

                let result;

                try {
                    result = JSON.parse(responseText);
                } catch (error) {
                    throw new Error(
                        `Hold request failed (HTTP ${response.status}). ` +
                        'Server returned a non-JSON response; verify the application URL, login session and CSRF token.'
                    );
                }

                if (!response.ok) {
                    throw new Error(
                        result.error ||
                        `Hold request failed (HTTP ${response.status})`
                    );
                }

                return result;
            })
            .then(result => {
                if (!result.success) {
                    throw new Error(result.error || 'Hold failed');
                }

                state.holdId = result.holdId;

                // ORIGINAL 10-MINUTE DURATION PRESERVED.
                state.holdExpiresAt =
                    new Date(Date.now() + 10 * 60_000);

                _startHoldTimer();

                _showSuccess(
                    'Seats held for 10 minutes — confirm before the timer expires'
                );

                document.getElementById(
                    'confirmBtn'
                ).disabled = false;
            })
            .catch(err => {
                console.error('holdSeats:', err);

                _showError(err.message);

                holdBtn.disabled =
                    state.selectedSeats.size !== state.numPassengers;

                holdBtn.textContent = 'Hold Seats (10 min)';
            });
    }

    // Start existing hold countdown.
    function _startHoldTimer() {
        if (state.holdTimer) {
            clearInterval(state.holdTimer);
        }

        state.holdTimer = setInterval(() => {
            const diff = state.holdExpiresAt - Date.now();

            if (diff <= 0) {
                clearInterval(state.holdTimer);

                state.holdTimer = null;
                state.holdId = null;
                state.holdExpiresAt = null;

                state.selectedSeats.clear();

                _showError(
                    'Hold expired — please re-select your seats'
                );

                _updateUI();
                return;
            }

            const m = Math.floor(diff / 60_000);

            const s = Math.floor(
                (diff % 60_000) / 1000
            );

            const holdBtn = document.getElementById('holdBtn');

            if (holdBtn) {
                holdBtn.textContent =
                    `Hold Seats (${m}:${String(s).padStart(2, '0')})`;
            }
        }, 1000);
    }

    // Confirm selected seats.
    function _confirmSeats() {
        if (state.selectedSeats.size === 0) {
            _showError('Please select your seats first');
            return;
        }

        if (state.selectedSeats.size !== state.numPassengers) {
            _showError(
                `Please select exactly ${state.numPassengers} seat(s)`
            );
            return;
        }

        if (!state.holdId) {
            _showError(
                'Please hold your seats first before confirming'
            );
            return;
        }

        const confirmBtn =
            document.getElementById('confirmBtn');

        confirmBtn.disabled = true;
        confirmBtn.textContent = 'Confirming…';

        fetch(confirmUrl(), {
            method: 'POST',

            headers: {
                'Content-Type':
                    'application/x-www-form-urlencoded',

                'X-CSRF-Token': _csrfToken()
            },

            body: new URLSearchParams({
                seatIds: [
                    ...state.selectedSeats.keys()
                ].join(',')
            })
        })
            .then(r => r.json())
            .then(result => {
                if (!result.success) {
                    throw new Error(
                        result.error || 'Confirmation failed'
                    );
                }

                _showSuccess(
                    'Seats confirmed! Proceeding to passenger details…'
                );

                setTimeout(() => {
                    window.location.href = result.redirectUrl;
                }, 800);
            })
            .catch(err => {
                console.error('confirmSeats:', err);

                _showError(err.message);

                confirmBtn.disabled = false;
                confirmBtn.textContent = 'Confirm & Continue';
            });
    }

    // Synchronize UI.
    function _updateUI() {
        _updateSelectedCount();
        _updatePricing();
        _renderCabinDiagram();
        _syncButtonStates();
        _syncRecommendationLabels();
    }

    function _syncButtonStates() {
        const ready =
            state.selectedSeats.size === state.numPassengers;

        const held = !!state.holdId;

        const holdBtn = document.getElementById('holdBtn');
        const confirmBtn = document.getElementById('confirmBtn');

        if (holdBtn && !state.holdTimer) {
            holdBtn.disabled = !ready;
        }

        if (
            confirmBtn &&
            confirmBtn.textContent !== 'Confirming…'
        ) {
            confirmBtn.disabled = !held;
        }
    }

    function _syncRecommendationLabels() {
        document.querySelectorAll(
            '[data-rec-seat-id]'
        ).forEach(btn => {
            const id = Number(btn.dataset.recSeatId);

            btn.textContent =
                state.selectedSeats.has(id)
                    ? 'Deselect'
                    : 'Select';
        });
    }

    function _updatePassengerCount() {
        _setText('passengerCount', state.numPassengers);
    }

    function _updateSelectedCount() {
        const n = state.selectedSeats.size;
        const remaining = state.numPassengers - n;

        _setText('selectedCount', n);

        const ind = document.getElementById('statusIndicator');

        if (!ind) return;

        if (n === 0) {
            ind.textContent = '';
            ind.style.color = '';
        } else if (n < state.numPassengers) {
            ind.textContent = `(${remaining} more needed)`;
            ind.style.color = '#f59e0b';
        } else {
            ind.textContent = '✓ Complete';
            ind.style.color = '#10b981';
        }
    }

    function _updatePricing() {
        let upgrades = 0;

        state.selectedSeats.forEach(seat => {
            upgrades += Number(seat.price) || 0;
        });

        const base = state.baseFare * state.numPassengers;
        const total = base + upgrades;

        _setText('baseFare', '₹' + base.toFixed(2));
        _setText('seatUpgrades', '₹' + upgrades.toFixed(2));
        _setText('totalPrice', '₹' + total.toFixed(2));
    }

    function _showLoading(show) {
        const grid = document.getElementById('seatGrid');

        if (grid && show) {
            grid.innerHTML =
                '<p style="text-align:center;padding:2rem;color:#6b7280">Loading seats…</p>';
        }
    }

    function _showError(msg) {
        _flashAlert(msg, 'alert-error');
    }

    function _showSuccess(msg) {
        _flashAlert(msg, 'alert-success');
    }

    function _flashAlert(msg, cls) {
        const main = document.querySelector('main');

        if (!main) return;

        const div = document.createElement('div');

        div.className = `alert ${cls}`;
        div.setAttribute('role', 'alert');
        div.textContent = msg;

        main.insertBefore(div, main.firstChild);

        setTimeout(() => div.remove(), 5000);
    }

    function _setText(id, text) {
        const el = document.getElementById(id);

        if (el) {
            el.textContent = text;
        }
    }

    function _setVisible(id, visible) {
        const el = document.getElementById(id);

        if (el) {
            el.style.display = visible ? 'block' : 'none';
        }
    }

    function _capitalize(str) {
        if (!str) return '';

        return str.charAt(0).toUpperCase() +
            str.slice(1).toLowerCase();
    }

    function _esc(str) {
        return String(str)
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;');
    }

    // Expose initialization only.
    return { init };

})();
