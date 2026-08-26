// ===================================================
// NexBus — Bus Management System Interactive Web App
// ===================================================

const API_BASE = window.location.origin;

let allRoutes = [];
let currentBuses = [];
let activeBus = null;
let currentSeatsData = null;
let selectedSeats = []; // Array of seat objects {seat_id, seat_label, fare}

// Initialize on DOM ready
document.addEventListener('DOMContentLoaded', () => {
    initApp();
});

async function initApp() {
    // Set default travel date to today or tomorrow
    const dateInput = document.getElementById('travel-date');
    if (dateInput) {
        const today = new Date();
        today.setDate(today.getDate() + 1); // tomorrow by default
        dateInput.value = today.toISOString().split('T')[0];
        dateInput.min = new Date().toISOString().split('T')[0];
    }

    await loadRoutes();
    loadFleetDirectory();
    loadAdminStats();
}

// ==================== TAB NAVIGATION ====================
function switchTab(tabId) {
    document.querySelectorAll('.tab-pane').forEach(el => el.classList.remove('active'));
    document.querySelectorAll('.nav-btn').forEach(el => el.classList.remove('active'));

    const targetTab = document.getElementById(`tab-${tabId}`);
    const targetNav = document.getElementById(`nav-${tabId}`);

    if (targetTab) targetTab.classList.add('active');
    if (targetNav) targetNav.classList.add('active');

    if (tabId === 'admin') {
        loadAdminStats();
    } else if (tabId === 'fleet') {
        loadFleetDirectory();
    }
}

// ==================== ROUTE DISCOVERY & SEARCH ====================
async function loadRoutes() {
    try {
        const res = await fetch(`${API_BASE}/api/routes`);
        allRoutes = await res.json();

        const sourceSelect = document.getElementById('source-select');
        const destSelect = document.getElementById('destination-select');
        const chipsContainer = document.getElementById('quick-route-chips');

        const sources = [...new Set(allRoutes.map(r => r.source))];
        const destinations = [...new Set(allRoutes.map(r => r.destination))];

        // Populate Source Dropdown
        sourceSelect.innerHTML = '<option value="" disabled selected>Select Origin</option>';
        sources.forEach(src => {
            const opt = document.createElement('option');
            opt.value = src;
            opt.textContent = src;
            sourceSelect.appendChild(opt);
        });

        // Populate Destination Dropdown
        destSelect.innerHTML = '<option value="" disabled selected>Select Destination</option>';
        destinations.forEach(dst => {
            const opt = document.createElement('option');
            opt.value = dst;
            opt.textContent = dst;
            destSelect.appendChild(opt);
        });

        // Popular Route Chips
        chipsContainer.innerHTML = '';
        allRoutes.forEach(r => {
            const chip = document.createElement('button');
            chip.type = 'button';
            chip.className = 'route-chip';
            chip.textContent = `${r.source} → ${r.destination}`;
            chip.onclick = () => selectQuickRoute(r.source, r.destination);
            chipsContainer.appendChild(chip);
        });

        // Set default selection if available
        if (allRoutes.length > 0) {
            sourceSelect.value = allRoutes[0].source;
            destSelect.value = allRoutes[0].destination;
        }

    } catch (err) {
        showToast('Failed to load routes from database: ' + err.message, 'error');
    }
}

function handleSourceChange() {
    const src = document.getElementById('source-select').value;
    const destSelect = document.getElementById('destination-select');
    const validDests = allRoutes.filter(r => r.source.toLowerCase() === src.toLowerCase()).map(r => r.destination);

    if (validDests.length > 0) {
        destSelect.value = validDests[0];
    }
}

function selectQuickRoute(source, destination) {
    document.getElementById('source-select').value = source;
    document.getElementById('destination-select').value = destination;
    handleSearch(new Event('submit'));
}

function swapLocations() {
    const sourceSelect = document.getElementById('source-select');
    const destSelect = document.getElementById('destination-select');
    const temp = sourceSelect.value;
    sourceSelect.value = destSelect.value;
    destSelect.value = temp;
}

// ==================== SEARCH BUSES ====================
async function handleSearch(e) {
    if (e && e.preventDefault) e.preventDefault();

    const source = document.getElementById('source-select').value;
    const destination = document.getElementById('destination-select').value;
    const date = document.getElementById('travel-date').value;

    if (!source || !destination) {
        showToast('Please select both Origin and Destination cities.', 'error');
        return;
    }

    const searchBtn = document.getElementById('search-btn');
    searchBtn.disabled = true;
    searchBtn.innerHTML = 'Searching...';

    try {
        const res = await fetch(`${API_BASE}/api/buses?source=${encodeURIComponent(source)}&destination=${encodeURIComponent(destination)}`);
        currentBuses = await res.json();

        const resultsSection = document.getElementById('results-section');
        const resultsTitle = document.getElementById('results-title');
        const resultsSubtitle = document.getElementById('results-subtitle');

        resultsSection.classList.remove('hidden');
        resultsTitle.textContent = `${source} to ${destination}`;
        resultsSubtitle.textContent = `Found ${currentBuses.length} operational bus(es) for ${date}`;

        renderBusList(currentBuses);

        // Smooth scroll to results
        resultsSection.scrollIntoView({ behavior: 'smooth' });

    } catch (err) {
        showToast('Error searching buses: ' + err.message, 'error');
    } finally {
        searchBtn.disabled = false;
        searchBtn.innerHTML = `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="11" cy="11" r="8"></circle><line x1="21" y1="21" x2="16.65" y2="16.65"></line></svg> Search Buses`;
    }
}

function renderBusList(buses) {
    const list = document.getElementById('bus-list');
    list.innerHTML = '';

    if (buses.length === 0) {
        list.innerHTML = `
            <div style="text-align: center; padding: 3rem; background: var(--bg-card); border-radius: var(--radius-lg); border: 1px solid var(--border-subtle);">
                <p style="font-size: 1.2rem; font-weight: 700; color: var(--text-primary);">No Buses Found</p>
                <p style="color: var(--text-secondary); margin-top: 0.5rem;">There are currently no active buses scheduled on this route.</p>
            </div>
        `;
        return;
    }

    buses.forEach(bus => {
        const card = document.createElement('div');
        card.className = 'bus-card';

        const availColor = bus.available_seats > 5 ? 'var(--color-emerald)' : (bus.available_seats > 0 ? 'var(--color-amber)' : 'var(--color-rose)');

        card.innerHTML = `
            <div class="bus-info-main">
                <span class="bus-operator">${escapeHtml(bus.bus_name)}</span>
                <div class="bus-tags">
                    <span class="badge-bus-type">${escapeHtml(bus.bus_type)}</span>
                    <span class="badge-rating">★ ${bus.rating || '4.8'}</span>
                </div>
            </div>

            <div class="bus-schedule-box">
                <div class="time-point">
                    <div class="time-val">${bus.departure || '09:00 PM'}</div>
                    <div class="city-val">${escapeHtml(bus.source)}</div>
                </div>
                <div class="route-arrow-box">
                    <span class="duration-val">${bus.duration || '8h 30m'}</span>
                    <div class="route-arrow-line"></div>
                </div>
                <div class="time-point">
                    <div class="time-val">${bus.arrival || '06:30 AM'}</div>
                    <div class="city-val">${escapeHtml(bus.destination)}</div>
                </div>
            </div>

            <div class="bus-seats-box">
                <div class="seats-avail-count" style="color: ${availColor};">${bus.available_seats}</div>
                <span class="seats-avail-label">Seats Available (${bus.total_seats} Total)</span>
            </div>

            <div class="bus-action-box">
                <div class="bus-fare">₹${bus.fare}<small> / seat</small></div>
                <button class="btn-select-seats" onclick="openSeatModal(${bus.bus_id})" ${bus.available_seats === 0 ? 'disabled style="opacity:0.5;"' : ''}>
                    ${bus.available_seats === 0 ? 'Sold Out' : 'Select Seats →'}
                </button>
            </div>
        `;
        list.appendChild(card);
    });
}

function filterBuses() {
    const filter = document.getElementById('type-filter').value;
    if (filter === 'ALL') {
        renderBusList(currentBuses);
    } else {
        const filtered = currentBuses.filter(b => b.bus_type.toLowerCase().includes(filter.toLowerCase()));
        renderBusList(filtered);
    }
}

// ==================== INTERACTIVE SEAT STUDIO ====================
async function openSeatModal(busId) {
    selectedSeats = [];
    activeBus = currentBuses.find(b => b.bus_id === busId) || { bus_id: busId, bus_name: 'Bus #' + busId, bus_type: 'AC Sleeper', source: 'Source', destination: 'Destination', fare: 750 };

    document.getElementById('modal-bus-name').textContent = activeBus.bus_name;
    document.getElementById('modal-bus-type').textContent = activeBus.bus_type;
    document.getElementById('modal-route-text').textContent = `${activeBus.source} → ${activeBus.destination}`;

    const modal = document.getElementById('seat-modal');
    modal.classList.remove('hidden');

    const gridContainer = document.getElementById('seat-grid');
    gridContainer.innerHTML = '<div class="loading-spinner">Loading seats from MySQL...</div>';

    updateSelectedSeatsSummary();

    try {
        const res = await fetch(`${API_BASE}/api/seats?busId=${busId}`);
        currentSeatsData = await res.json();
        activeBus.fare = currentSeatsData.fare || 650;
        renderSeatGrid(currentSeatsData.seats);
    } catch (err) {
        gridContainer.innerHTML = `<div style="color: var(--color-rose);">Failed to load seats: ${err.message}</div>`;
    }
}

function closeSeatModal() {
    document.getElementById('seat-modal').classList.add('hidden');
    selectedSeats = [];
}

function renderSeatGrid(seats) {
    const gridContainer = document.getElementById('seat-grid');
    gridContainer.innerHTML = '';

    // Group seats by row_no
    const rows = {};
    seats.forEach(s => {
        if (!rows[s.row_no]) rows[s.row_no] = [];
        rows[s.row_no].push(s);
    });

    Object.keys(rows).sort((a,b) => a - b).forEach(rowKey => {
        const rowSeats = rows[rowKey].sort((a,b) => a.col_no - b.col_no);
        const rowEl = document.createElement('div');
        rowEl.className = 'seat-row';

        rowSeats.forEach((seat, idx) => {
            // Add aisle spacer between col 1 and 2 if 2+1 layout
            if (idx === 1 && rowSeats.length > 2) {
                const aisle = document.createElement('div');
                aisle.className = 'seat-aisle-spacer';
                rowEl.appendChild(aisle);
            }

            const btn = document.createElement('div');
            btn.className = `seat-btn ${seat.status === 0 ? 'available' : 'booked'}`;
            btn.textContent = seat.seat_label;
            btn.dataset.seatId = seat.seat_id;
            btn.dataset.seatLabel = seat.seat_label;

            if (seat.status === 0) {
                btn.onclick = () => toggleSeatSelection(seat, btn);
            }

            rowEl.appendChild(btn);
        });

        gridContainer.appendChild(rowEl);
    });
}

function toggleSeatSelection(seat, btnEl) {
    const idx = selectedSeats.findIndex(s => s.seat_id === seat.seat_id);

    if (idx > -1) {
        selectedSeats.splice(idx, 1);
        btnEl.classList.remove('selected');
    } else {
        if (selectedSeats.length >= 6) {
            showToast('You can select a maximum of 6 seats per booking.', 'error');
            return;
        }
        selectedSeats.push(seat);
        btnEl.classList.add('selected');
    }

    updateSelectedSeatsSummary();
}

function updateSelectedSeatsSummary() {
    const pillsContainer = document.getElementById('selected-seats-pills');
    const formContainer = document.getElementById('passengers-form-container');
    const confirmBtn = document.getElementById('confirm-booking-btn');

    if (selectedSeats.length === 0) {
        pillsContainer.innerHTML = '<span class="no-selection">No seats selected yet. Click seats on the layout.</span>';
        formContainer.innerHTML = '';
        confirmBtn.disabled = true;
        updateFareCalculation(0);
        return;
    }

    // Update Pills
    pillsContainer.innerHTML = '';
    selectedSeats.forEach(s => {
        const pill = document.createElement('span');
        pill.className = 'seat-pill';
        pill.textContent = s.seat_label;
        pillsContainer.appendChild(pill);
    });

    // Generate Passenger Input Forms
    // Preserve already typed names if user adds more seats
    const existingValues = [];
    formContainer.querySelectorAll('.passenger-form-card').forEach((card, i) => {
        existingValues[i] = {
            name: card.querySelector('.pass-name')?.value || '',
            email: card.querySelector('.pass-email')?.value || '',
            phone: card.querySelector('.pass-phone')?.value || '',
            gender: card.querySelector('.pass-gender')?.value || 'Male'
        };
    });

    formContainer.innerHTML = '';
    selectedSeats.forEach((seat, idx) => {
        const val = existingValues[idx] || { name: '', email: '', phone: '', gender: 'Male' };
        const card = document.createElement('div');
        card.className = 'passenger-form-card';
        card.innerHTML = `
            <div class="pass-card-title">
                <span>Passenger ${idx + 1} • <strong style="color:#ffffff;">Seat ${seat.seat_label}</strong></span>
            </div>
            <div class="pass-card-grid">
                <div class="pass-input-group">
                    <label>Full Name *</label>
                    <input type="text" class="pass-name" required placeholder="e.g. Siva Kumar" value="${escapeHtml(val.name)}">
                </div>
                <div class="pass-input-group">
                    <label>Gender *</label>
                    <select class="pass-gender">
                        <option value="Male" ${val.gender === 'Male' ? 'selected' : ''}>Male</option>
                        <option value="Female" ${val.gender === 'Female' ? 'selected' : ''}>Female</option>
                        <option value="Other" ${val.gender === 'Other' ? 'selected' : ''}>Other</option>
                    </select>
                </div>
                <div class="pass-input-group">
                    <label>Email Address *</label>
                    <input type="email" class="pass-email" required placeholder="siva@example.com" value="${escapeHtml(val.email)}">
                </div>
                <div class="pass-input-group">
                    <label>Phone Number *</label>
                    <input type="tel" class="pass-phone" required placeholder="9876543210" value="${escapeHtml(val.phone)}">
                </div>
            </div>
        `;
        formContainer.appendChild(card);
    });

    confirmBtn.disabled = false;
    updateFareCalculation(selectedSeats.length);
}

function updateFareCalculation(count) {
    const baseFarePerSeat = activeBus?.fare || 650;
    const baseTotal = baseFarePerSeat * count;
    const tax = Math.round(baseTotal * 0.05);
    const total = baseTotal + tax;

    document.getElementById('fare-calc-seats').textContent = count;
    document.getElementById('fare-base-amt').textContent = `₹${baseTotal}`;
    document.getElementById('fare-tax-amt').textContent = `₹${tax}`;
    document.getElementById('fare-total-amt').textContent = `₹${total}`;
}

// ==================== SUBMIT BOOKING TRANSACTION ====================
async function submitBooking() {
    if (selectedSeats.length === 0) return;

    const formCards = document.querySelectorAll('.passenger-form-card');
    const passengers = [];

    for (let i = 0; i < formCards.length; i++) {
        const card = formCards[i];
        const name = card.querySelector('.pass-name').value.trim();
        const email = card.querySelector('.pass-email').value.trim();
        const phone = card.querySelector('.pass-phone').value.trim();
        const gender = card.querySelector('.pass-gender').value;

        if (!name || !email || !phone) {
            showToast(`Please fill in all details for Passenger ${i + 1} (Seat ${selectedSeats[i].seat_label}).`, 'error');
            return;
        }

        passengers.push({
            seat_id: selectedSeats[i].seat_id,
            seat_label: selectedSeats[i].seat_label,
            name: name,
            email: email,
            phone_no: phone,
            gender: gender
        });
    }

    const travelDate = document.getElementById('travel-date')?.value || new Date().toISOString().split('T')[0];
    const confirmBtn = document.getElementById('confirm-booking-btn');
    confirmBtn.disabled = true;
    confirmBtn.textContent = 'Processing Transaction in MySQL...';

    const payload = {
        bus_id: activeBus.bus_id,
        source: activeBus.source,
        destination: activeBus.destination,
        journey_date: travelDate,
        passengers: passengers
    };

    try {
        const res = await fetch(`${API_BASE}/api/book`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
        });

        const data = await res.json();

        if (!res.ok || data.error) {
            throw new Error(data.error || 'Failed to complete booking.');
        }

        // Success!
        closeSeatModal();
        showToast(`🎉 Booking Confirmed! PNR: ${data.pnr}`, 'success');

        // Show Boarding Pass Modal
        await showBoardingPass(data.pnr);

        // Refresh search results & admin stats in background
        if (currentBuses.length > 0) {
            handleSearch(new Event('submit'));
        }
        loadAdminStats();

    } catch (err) {
        showToast(err.message, 'error');
    } finally {
        confirmBtn.disabled = false;
        confirmBtn.textContent = 'Confirm & Reserve Seats';
    }
}

// ==================== BOARDING PASS / TICKET DISPLAY ====================
async function showBoardingPass(pnr) {
    try {
        const res = await fetch(`${API_BASE}/api/pnr?pnr=${pnr}`);
        const data = await res.json();

        if (!res.ok || data.error) {
            throw new Error(data.error || 'Could not fetch ticket details.');
        }

        const modal = document.getElementById('ticket-modal');
        const content = document.getElementById('ticket-body-content');

        content.innerHTML = renderTicketHtml(data);
        modal.classList.remove('hidden');

    } catch (err) {
        showToast('Error loading ticket: ' + err.message, 'error');
    }
}

function renderTicketHtml(data) {
    const seatLabels = data.passengers.map(p => p.seat_label).join(', ');

    let passRows = '';
    data.passengers.forEach((p, i) => {
        passRows += `
            <tr>
                <td><strong>${p.seat_label}</strong></td>
                <td>${escapeHtml(p.name)}</td>
                <td>${escapeHtml(p.gender)}</td>
                <td>${escapeHtml(p.phone_no)}</td>
            </tr>
        `;
    });

    return `
        <div class="ticket-pass">
            <div class="ticket-top">
                <div>
                    <h3 style="font-size:1.25rem; font-weight:800; color:#ffffff;">${escapeHtml(data.bus_name)}</h3>
                    <span style="font-size:0.8rem; color:#a5b4fc;">${escapeHtml(data.bus_type)}</span>
                </div>
                <div class="ticket-pnr-box">
                    <span class="pnr-badge-tag">Confirmed PNR</span>
                    <span class="pnr-code-val">${data.pnr}</span>
                </div>
            </div>

            <div class="ticket-grid">
                <div class="ticket-item">
                    <span class="lbl">Route</span>
                    <span class="val">${escapeHtml(data.source)} → ${escapeHtml(data.destination)}</span>
                </div>
                <div class="ticket-item">
                    <span class="lbl">Journey Date</span>
                    <span class="val">${data.journey_date || 'Upcoming'}</span>
                </div>
                <div class="ticket-item">
                    <span class="lbl">Assigned Seats</span>
                    <span class="val" style="color:var(--color-emerald); font-family:var(--font-mono);">${seatLabels}</span>
                </div>
                <div class="ticket-item">
                    <span class="lbl">Total Paid</span>
                    <span class="val">₹${data.total_amount}</span>
                </div>
            </div>

            <div class="ticket-passengers-list">
                <table class="passengers-table">
                    <thead>
                        <tr>
                            <th>Seat</th>
                            <th>Passenger Name</th>
                            <th>Gender</th>
                            <th>Phone</th>
                        </tr>
                    </thead>
                    <tbody>
                        ${passRows}
                    </tbody>
                </table>
            </div>
        </div>
    `;
}

function closeTicketModal() {
    document.getElementById('ticket-modal').classList.add('hidden');
}

// ==================== PNR SEARCH & CANCELLATION ====================
async function handlePnrLookup(e) {
    if (e && e.preventDefault) e.preventDefault();

    const pnrInput = document.getElementById('pnr-input');
    const pnr = pnrInput.value.trim();
    const btn = document.getElementById('pnr-btn');

    if (!pnr) return;

    btn.disabled = true;
    btn.textContent = 'Searching...';

    try {
        const res = await fetch(`${API_BASE}/api/pnr?pnr=${pnr}`);
        const data = await res.json();

        const view = document.getElementById('pnr-ticket-view');
        view.classList.remove('hidden');

        if (!res.ok || data.error) {
            view.innerHTML = `
                <div style="background: var(--bg-card); border: 1px solid var(--border-subtle); padding: 2rem; border-radius: var(--radius-lg); text-align: center;">
                    <p style="color: var(--color-rose); font-weight: 700; font-size: 1.1rem;">PNR ${pnr} Not Found</p>
                    <p style="color: var(--text-secondary); margin-top: 0.5rem;">Please verify your 6-digit PNR number and try again.</p>
                </div>
            `;
            return;
        }

        view.innerHTML = `
            ${renderTicketHtml(data)}
            <div style="display: flex; justify-content: flex-end; gap: 1rem; margin-top: 1.25rem;">
                <button class="btn-secondary" onclick="window.print()">Print Ticket</button>
                <button class="btn-danger" onclick="confirmCancelBooking(${data.pnr})">Cancel This Booking</button>
            </div>
        `;

    } catch (err) {
        showToast('Error looking up PNR: ' + err.message, 'error');
    } finally {
        btn.disabled = false;
        btn.textContent = 'Retrieve Ticket';
    }
}

async function confirmCancelBooking(pnr) {
    if (!confirm(`Are you sure you want to cancel PNR ${pnr}? All reserved seats will be immediately released back to available status.`)) {
        return;
    }

    try {
        const res = await fetch(`${API_BASE}/api/cancel`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ pnr: pnr })
        });

        const data = await res.json();

        if (!res.ok || data.error) {
            throw new Error(data.error || 'Failed to cancel booking.');
        }

        showToast(`Booking for PNR ${pnr} cancelled successfully. Seats released!`, 'success');
        document.getElementById('pnr-ticket-view').classList.add('hidden');
        document.getElementById('pnr-input').value = '';

        // Reload admin stats & search
        loadAdminStats();
        if (currentBuses.length > 0) {
            handleSearch(new Event('submit'));
        }

    } catch (err) {
        showToast('Cancellation error: ' + err.message, 'error');
    }
}

// ==================== FLEET DIRECTORY ====================
async function loadFleetDirectory() {
    try {
        const res = await fetch(`${API_BASE}/api/all-buses`);
        const buses = await res.json();

        const grid = document.getElementById('fleet-grid');
        grid.innerHTML = '';

        buses.forEach(b => {
            const card = document.createElement('div');
            card.className = 'fleet-card';
            card.innerHTML = `
                <div style="display: flex; justify-content: space-between; align-items: flex-start;">
                    <div>
                        <h3 style="font-size: 1.15rem; font-weight: 700; color: #ffffff;">${escapeHtml(b.bus_name)}</h3>
                        <span class="badge-bus-type" style="margin-top: 0.3rem;">${escapeHtml(b.bus_type)}</span>
                    </div>
                    <span style="font-family: var(--font-mono); font-weight: 700; color: var(--color-emerald);">₹${b.fare}</span>
                </div>

                <div style="background: rgba(0,0,0,0.2); padding: 0.75rem; border-radius: var(--radius-sm); border: 1px solid var(--border-subtle); display: flex; justify-content: space-between; font-size: 0.85rem;">
                    <div><strong style="color:var(--text-muted);">Route:</strong> ${escapeHtml(b.source)} → ${escapeHtml(b.destination)}</div>
                    <div><strong style="color:var(--text-muted);">Seats:</strong> ${b.available_seats} / ${b.total_seats} avail</div>
                </div>

                <button class="btn-secondary" style="width: 100%; justify-content: center;" onclick="switchTab('booking'); selectQuickRoute('${escapeJsString(b.source)}', '${escapeJsString(b.destination)}')">
                    Book On This Bus →
                </button>
            `;
            grid.appendChild(card);
        });

    } catch (err) {
        console.error('Fleet loading failed:', err);
    }
}

// ==================== ADMIN ANALYTICS ====================
async function loadAdminStats() {
    try {
        const res = await fetch(`${API_BASE}/api/admin/stats`);
        const stats = await res.json();

        document.getElementById('stat-bookings').textContent = stats.total_bookings || 0;
        document.getElementById('stat-passengers').textContent = stats.total_passengers || 0;
        document.getElementById('stat-buses').textContent = stats.total_buses || 0;
        document.getElementById('stat-occupancy').textContent = `${stats.occupancy_rate || 0}%`;

        // Render Recent Transactions
        const tbody = document.getElementById('admin-recent-tbody');
        tbody.innerHTML = '';

        if (!stats.recent_bookings || stats.recent_bookings.length === 0) {
            tbody.innerHTML = '<tr><td colspan="7" class="text-center" style="padding:2rem; color:var(--text-muted);">No bookings recorded in MySQL yet.</td></tr>';
            return;
        }

        stats.recent_bookings.forEach(b => {
            const tr = document.createElement('tr');
            tr.innerHTML = `
                <td><strong style="font-family: var(--font-mono); color: #38bdf8;">${b.pnr}</strong></td>
                <td>${escapeHtml(b.bus_name)}</td>
                <td>${escapeHtml(b.source)} → ${escapeHtml(b.destination)}</td>
                <td><span class="badge-bus-type">${escapeHtml(b.bus_type)}</span></td>
                <td>${b.passengers} pax</td>
                <td style="font-size:0.8rem; color:var(--text-muted);">${b.booking_date || 'N/A'}</td>
                <td>
                    <button class="btn-danger" style="padding: 0.25rem 0.6rem; font-size: 0.75rem;" onclick="confirmCancelBooking(${b.pnr})">Cancel</button>
                </td>
            `;
            tbody.appendChild(tr);
        });

    } catch (err) {
        console.error('Admin stats error:', err);
    }
}

// ==================== UTILITY FUNCTIONS ====================
function showToast(msg, type = 'info') {
    const container = document.getElementById('toast-container');
    const toast = document.createElement('div');
    toast.className = `toast ${type}`;
    toast.textContent = msg;

    container.appendChild(toast);

    setTimeout(() => {
        toast.style.opacity = '0';
        toast.style.transform = 'translateY(10px)';
        toast.style.transition = 'all 0.3s ease';
        setTimeout(() => toast.remove(), 300);
    }, 4000);
}

function escapeHtml(str) {
    if (!str) return '';
    return String(str)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#039;');
}

function escapeJsString(str) {
    if (!str) return '';
    return String(str).replace(/'/g, "\\'");
}
