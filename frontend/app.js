const API_BASE = 'http://localhost:8080/api';

// Application State
let state = {
    token: localStorage.getItem('token') || null,
    username: localStorage.getItem('username') || null,
    role: localStorage.getItem('role') || null,
    userId: localStorage.getItem('userId') || null,
    appliances: [],
    technicians: []
};

// Initialize App
document.addEventListener('DOMContentLoaded', () => {
    // Set purchase & warranty dates default in modals
    const today = new Date().toISOString().split('T')[0];
    const purchaseInput = document.getElementById('appliancePurchaseInput');
    if (purchaseInput) purchaseInput.value = today;

    const oneYearLater = new Date();
    oneYearLater.setFullYear(oneYearLater.getFullYear() + 1);
    const warrantyInput = document.getElementById('applianceWarrantyInput');
    if (warrantyInput) warrantyInput.value = oneYearLater.toISOString().split('T')[0];

    // Check if user is already logged in
    if (state.token) {
        showAuthenticatedUI();
    } else {
        showLoginUI();
    }
});

// ================= AUTHENTICATION ACTIONS =================

function switchAuthTab(tab) {
    const tabLogin = document.getElementById('tabLogin');
    const tabRegister = document.getElementById('tabRegister');
    const loginForm = document.getElementById('loginForm');
    const registerForm = document.getElementById('registerForm');

    if (tab === 'login') {
        tabLogin.classList.add('active');
        tabRegister.classList.remove('active');
        loginForm.style.display = 'block';
        registerForm.style.display = 'none';
    } else {
        tabLogin.classList.remove('active');
        tabRegister.classList.add('active');
        loginForm.style.display = 'none';
        registerForm.style.display = 'block';
    }
}

function fillDemoCreds(username, password) {
    document.getElementById('loginUsername').value = username;
    document.getElementById('loginPassword').value = password;
    showToast(`Filled credentials for ${username}`, 'info');
}

async function handleLogin(e) {
    e.preventDefault();
    const usernameInput = document.getElementById('loginUsername').value;
    const passwordInput = document.getElementById('loginPassword').value;

    try {
        const res = await fetch(`${API_BASE}/auth/login`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ username: usernameInput, password: passwordInput })
        });

        if (!res.ok) {
            const errText = await res.text();
            throw new Error(errText || 'Invalid credentials');
        }

        const data = await res.json();
        
        // Save to state & storage
        state.token = data.token;
        state.username = data.username;
        state.role = data.role;
        state.userId = data.id;

        localStorage.setItem('token', data.token);
        localStorage.setItem('username', data.username);
        localStorage.setItem('role', data.role);
        localStorage.setItem('userId', data.id);

        showToast(`Successfully logged in as ${data.username}`, 'success');
        showAuthenticatedUI();

    } catch (err) {
        showToast(err.message, 'error');
    }
}

async function handleRegister(e) {
    e.preventDefault();
    const usernameInput = document.getElementById('registerUsername').value;
    const emailInput = document.getElementById('registerEmail').value;
    const passwordInput = document.getElementById('registerPassword').value;
    const roleInput = document.getElementById('registerRole').value;

    try {
        const res = await fetch(`${API_BASE}/auth/register`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ username: usernameInput, email: emailInput, password: passwordInput, role: roleInput })
        });

        if (!res.ok) {
            const errText = await res.text();
            throw new Error(errText || 'Registration failed');
        }

        showToast('Registration successful! Please log in.', 'success');
        switchAuthTab('login');
        document.getElementById('loginUsername').value = usernameInput;
        document.getElementById('loginPassword').value = '';

    } catch (err) {
        showToast(err.message, 'error');
    }
}

function logout() {
    state.token = null;
    state.username = null;
    state.role = null;
    state.userId = null;

    localStorage.clear();

    showToast('Logged out successfully', 'info');
    showLoginUI();
}

// ================= UI ROUTING / CONTROLS =================

function showLoginUI() {
    document.getElementById('appHeader').style.display = 'none';
    document.getElementById('authSection').style.display = 'block';
    document.getElementById('homeownerDashboard').style.display = 'none';
    document.getElementById('technicianDashboard').style.display = 'none';
}

function showAuthenticatedUI() {
    document.getElementById('authSection').style.display = 'none';
    document.getElementById('appHeader').style.display = 'flex';
    document.getElementById('navUsername').textContent = state.username;
    
    const roleBadge = document.getElementById('navRole');
    roleBadge.textContent = state.role;
    roleBadge.className = `role ${state.role.toLowerCase()}`;

    if (state.role === 'HOMEOWNER') {
        document.getElementById('homeownerDashboard').style.display = 'block';
        document.getElementById('technicianDashboard').style.display = 'none';
        switchHomeownerView('overview');
    } else if (state.role === 'TECHNICIAN') {
        document.getElementById('homeownerDashboard').style.display = 'none';
        document.getElementById('technicianDashboard').style.display = 'block';
        switchTechnicianView('overview');
    }
}

function getHeaders() {
    return {
        'Content-Type': 'application/json',
        'Authorization': `Bearer ${state.token}`
    };
}

// ================= PROFILE ACTIONS =================

async function loadProfileData(prefix) {
    try {
        const res = await fetch(`${API_BASE}/profile`, { headers: getHeaders() });
        if (!res.ok) throw new Error('Failed to load profile');
        const profile = await res.json();
        
        document.getElementById(`${prefix}Username`).value = profile.username;
        document.getElementById(`${prefix}Role`).value = profile.role;
        document.getElementById(`${prefix}Email`).value = profile.email;
        if (document.getElementById(`${prefix}Password`)) {
            document.getElementById(`${prefix}Password`).value = '';
        }
    } catch (err) {
        showToast(err.message, 'error');
    }
}

async function handleUpdateProfile(e) {
    e.preventDefault();
    const prefix = 'profile';
    const username = document.getElementById(`${prefix}Username`).value;
    const email = document.getElementById(`${prefix}Email`).value;
    const password = document.getElementById(`${prefix}Password`).value;

    const payload = { username, email };
    if (password && password.trim() !== '') {
        payload.password = password;
    }

    try {
        const res = await fetch(`${API_BASE}/profile`, {
            method: 'PUT',
            headers: getHeaders(),
            body: JSON.stringify(payload)
        });

        if (!res.ok) {
            const txt = await res.text();
            throw new Error(txt || 'Failed to update profile');
        }
        
        const data = await res.json();
        
        // Update local state and UI
        if (data.username) {
            state.username = data.username;
            localStorage.setItem('username', data.username);
            document.getElementById('navUsername').textContent = data.username;
        }

        showToast('Profile updated successfully!', 'success');
        loadProfileData(prefix);
    } catch (err) {
        showToast(err.message, 'error');
    }
}


// ================= HOMEOWNER VIEW CONTROLLER =================

function switchHomeownerView(view) {
    const views = ['overview', 'appliances', 'book', 'history', 'profile'];
    views.forEach(v => {
        const div = document.getElementById(`hoView${v.charAt(0).toUpperCase() + v.slice(1)}`);
        const tabBtn = document.getElementById(`hoTab${v.charAt(0).toUpperCase() + v.slice(1)}`);
        if (v === view) {
            div.style.display = 'block';
            tabBtn.classList.add('active');
        } else {
            div.style.display = 'none';
            tabBtn.classList.remove('active');
        }
    });

    if (view === 'overview') {
        loadHomeownerDashboardData();
    } else if (view === 'appliances') {
        loadHomeownerAppliances();
    } else if (view === 'book') {
        loadHomeownerBookingPage();
    } else if (view === 'history') {
        loadHomeownerHistory();
    } else if (view === 'profile') {
        loadProfileData('profile');
    }
}

// Homeowner Data Loaders
async function loadHomeownerDashboardData() {
    try {
        // 1. Stats
        const statsRes = await fetch(`${API_BASE}/homeowner/dashboard-stats`, { headers: getHeaders() });
        if (statsRes.ok) {
            const stats = await statsRes.json();
            document.getElementById('statTotalAppliances').textContent = stats.totalAppliances;
            document.getElementById('statActiveBookings').textContent = stats.activeBookings;
            document.getElementById('statUpcomingServices').textContent = stats.upcomingServices;
            document.getElementById('statCompletedTasks').textContent = stats.completedTasks;
        }

        // 2. Reminders
        const remindersRes = await fetch(`${API_BASE}/homeowner/reminders`, { headers: getHeaders() });
        if (remindersRes.ok) {
            const reminders = await remindersRes.json();
            renderReminders(reminders);
        }

        // 3. Active Bookings tracker
        const bookingsRes = await fetch(`${API_BASE}/homeowner/bookings`, { headers: getHeaders() });
        if (bookingsRes.ok) {
            const bookings = await bookingsRes.json();
            renderActiveBookingsTracker(bookings);
        }

        // Pre-load appliances state in memory
        const appRes = await fetch(`${API_BASE}/homeowner/appliances`, { headers: getHeaders() });
        if (appRes.ok) {
            state.appliances = await appRes.json();
        }

        // 4. Activity log feed
        const activitiesRes = await fetch(`${API_BASE}/profile/activities`, { headers: getHeaders() });
        if (activitiesRes.ok) {
            const activities = await activitiesRes.json();
            renderRecentActivities(activities);
        }

    } catch (err) {
        showToast(err.message, 'error');
    }
}

function renderReminders(reminders) {
    const container = document.getElementById('remindersContainer');
    container.innerHTML = '';

    if (reminders.length === 0) {
        container.innerHTML = `
            <div style="padding: 1.5rem; text-align: center; color: var(--text-secondary);">
                <i class="fa-solid fa-bell-slash" style="font-size: 2rem; margin-bottom: 0.5rem; opacity: 0.5;"></i>
                <p>No active maintenance alerts or warranty reminders.</p>
            </div>
        `;
        return;
    }

    reminders.forEach(reminder => {
        const item = document.createElement('div');
        let styleClass = 'info'; // default
        let icon = '<i class="fa-solid fa-circle-info"></i>';

        if (reminder.toLowerCase().includes('expire') || reminder.toLowerCase().includes('overdue')) {
            styleClass = 'danger';
            icon = '<i class="fa-solid fa-triangle-exclamation"></i>';
        } else if (reminder.toLowerCase().includes('due in') || reminder.toLowerCase().includes('due next week') || reminder.toLowerCase().includes('replacement due')) {
            styleClass = 'warning';
            icon = '<i class="fa-solid fa-circle-exclamation"></i>';
        } else if (reminder.toLowerCase().includes('schedule')) {
            styleClass = 'success';
            icon = '<i class="fa-solid fa-calendar-check"></i>';
        }

        item.className = `notification-item ${styleClass}`;
        item.innerHTML = `${icon} <span style="margin-left: 0.5rem;">${reminder}</span>`;
        container.appendChild(item);
    });
}

function renderActiveBookingsTracker(bookings) {
    const container = document.getElementById('activeBookingsList');
    container.innerHTML = '';

    const activeList = bookings.filter(b => b.status !== 'COMPLETED');

    if (activeList.length === 0) {
        container.innerHTML = `
            <div style="padding: 1.5rem; text-align: center; color: var(--text-secondary);">
                <p>No active technician bookings.</p>
            </div>
        `;
        return;
    }

    activeList.forEach(booking => {
        const item = document.createElement('div');
        item.className = 'glass';
        item.style.padding = '1rem';
        item.style.borderLeft = '4px solid';
        
        let borderCol = 'var(--color-warning)';
        let statusBadge = 'PENDING';
        if (booking.status === 'ACCEPTED') {
            borderCol = 'var(--color-info)';
            statusBadge = 'ACCEPTED';
        } else if (booking.status === 'IN_PROGRESS') {
            borderCol = 'var(--color-warning)';
            statusBadge = 'IN PROGRESS';
        }

        item.style.borderLeftColor = borderCol;

        item.innerHTML = `
            <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 0.5rem;">
                <strong style="font-size: 1rem;">${booking.applianceName}</strong>
                <span class="status-pill ${booking.status.toLowerCase()}">${statusBadge}</span>
            </div>
            <div style="font-size: 0.85rem; color: var(--text-secondary); margin-bottom: 0.75rem;">
                <p><strong>Issue:</strong> ${booking.description}</p>
                <p><strong>Specialist:</strong> ${booking.technicianType}</p>
                <p><strong>Preferred Visit:</strong> ${booking.preferredDateTime}</p>
            </div>
            <div style="display: flex; justify-content: flex-end;">
                <button class="btn btn-primary" style="font-size: 0.8rem; padding: 0.35rem 0.75rem; background: var(--gradient-success); color: white;" onclick="openCompleteServiceModal(${booking.id})">
                    Complete Service <i class="fa-solid fa-circle-check"></i>
                </button>
            </div>
        `;
        container.appendChild(item);
    });
}

function renderRecentActivities(activities) {
    const container = document.getElementById('activitiesContainer');
    container.innerHTML = '';

    if (activities.length === 0) {
        container.innerHTML = `
            <div style="padding: 1.5rem; text-align: center; color: var(--text-secondary);">
                <p>No recent activity logged.</p>
            </div>
        `;
        return;
    }

    activities.forEach(act => {
        const item = document.createElement('div');
        item.className = 'glass';
        item.style.padding = '0.75rem 1rem';
        item.style.display = 'flex';
        item.style.alignItems = 'center';
        item.style.gap = '0.75rem';
        item.style.fontSize = '0.85rem';

        let icon = '<i class="fa-solid fa-clock-rotate-left" style="color: var(--color-info);"></i>';
        const txt = act.activityText.toLowerCase();

        if (txt.includes('registered')) {
            icon = '<i class="fa-solid fa-circle-plus" style="color: var(--color-success);"></i>';
        } else if (txt.includes('requested') || txt.includes('booking')) {
            icon = '<i class="fa-solid fa-calendar-plus" style="color: var(--color-warning);"></i>';
        } else if (txt.includes('completed') || txt.includes('resolved') || txt.includes('service completed')) {
            icon = '<i class="fa-solid fa-circle-check" style="color: var(--color-success);"></i>';
        } else if (txt.includes('updated') || txt.includes('profile')) {
            icon = '<i class="fa-solid fa-user-pen" style="color: var(--color-info);"></i>';
        }

        // Format timestamp
        const timeStr = act.timestamp ? act.timestamp.replace('T', ' ').substring(0, 16) : '';

        item.innerHTML = `
            <span style="font-size: 1.25rem;">${icon}</span>
            <div style="flex: 1;">
                <p style="margin-bottom: 0.15rem;">${act.activityText}</p>
                <small style="color: var(--text-secondary); font-size: 0.75rem;">${timeStr}</small>
            </div>
        `;
        container.appendChild(item);
    });
}

async function loadHomeownerAppliances() {
    try {
        const appRes = await fetch(`${API_BASE}/homeowner/appliances`, { headers: getHeaders() });
        if (!appRes.ok) throw new Error('Failed to load appliances');
        state.appliances = await appRes.json();
        
        const grid = document.getElementById('appliancesGrid');
        grid.innerHTML = '';

        if (state.appliances.length === 0) {
            grid.innerHTML = `
                <div class="glass" style="grid-column: 1/-1; padding: 3rem; text-align: center; color: var(--text-secondary);">
                    <i class="fa-solid fa-plug" style="font-size: 3rem; margin-bottom: 1rem; color: var(--border-color);"></i>
                    <p>No registered household appliances found.</p>
                    <p style="font-size: 0.85rem; margin-top: 0.5rem;">Click "Add Appliance" to register your first device.</p>
                </div>
            `;
            return;
        }

        state.appliances.forEach(app => {
            let iconClass = 'fa-plug';
            const typeLower = app.type.toLowerCase();
            if (typeLower.includes('air conditioner') || typeLower.includes('ac')) iconClass = 'fa-snowflake';
            else if (typeLower.includes('fridge') || typeLower.includes('refrigerator')) iconClass = 'fa-kitchen-set';
            else if (typeLower.includes('wash') || typeLower.includes('washing')) iconClass = 'fa-soap';
            else if (typeLower.includes('tv') || typeLower.includes('television')) iconClass = 'fa-tv';
            else if (typeLower.includes('water purifier') || typeLower.includes('purifier')) iconClass = 'fa-faucet-drip';
            else if (typeLower.includes('fan')) iconClass = 'fa-fan';
            else if (typeLower.includes('inverter')) iconClass = 'fa-car-battery';
            else if (typeLower.includes('water motor') || typeLower.includes('motor')) iconClass = 'fa-gears';

            const lastService = app.lastServiceDate ? app.lastServiceDate : 'Never Serviced';

            const card = document.createElement('div');
            card.className = 'appliance-card glass';
            card.innerHTML = `
                <div class="appliance-header">
                    <i class="fa-solid ${iconClass} appliance-icon"></i>
                    <span class="status-pill ${app.status.toLowerCase()}">${app.status.replace('_', ' ')}</span>
                </div>
                <div class="appliance-body">
                    <h3>${app.name}</h3>
                    <p class="appliance-type">${app.brand} &bull; ${app.type}</p>
                    <div class="appliance-meta">
                        <span>SN: <strong>${app.serialNumber}</strong></span>
                        <span>Purchased: <strong>${app.purchaseDate}</strong></span>
                        <span>Warranty Expiry: <strong>${app.warrantyExpiryDate}</strong></span>
                        <span>Last Service: <strong>${lastService}</strong></span>
                    </div>
                </div>
            `;
            grid.appendChild(card);
        });

    } catch (err) {
        showToast(err.message, 'error');
    }
}

async function loadHomeownerBookingPage() {
    try {
        const appRes = await fetch(`${API_BASE}/homeowner/appliances`, { headers: getHeaders() });
        if (!appRes.ok) throw new Error('Failed to load appliances');
        state.appliances = await appRes.json();

        const select = document.getElementById('bookAppliance');
        select.innerHTML = '<option value="">-- Choose Appliance --</option>';

        state.appliances.forEach(app => {
            select.innerHTML += `<option value="${app.id}">${app.name} (${app.brand} - ${app.type})</option>`;
        });
    } catch (err) {
        showToast(err.message, 'error');
    }
}

async function loadHomeownerHistory() {
    try {
        const res = await fetch(`${API_BASE}/homeowner/history`, { headers: getHeaders() });
        if (!res.ok) throw new Error('Failed to load history');
        const historyList = await res.json();

        const tbody = document.getElementById('historyTableBody');
        tbody.innerHTML = '';

        if (historyList.length === 0) {
            tbody.innerHTML = `
                <tr>
                    <td colspan="5" style="text-align: center; color: var(--text-secondary); padding: 2rem;">
                        No completed maintenance records found.
                    </td>
                </tr>
            `;
            return;
        }

        // Sort by serviceDate descending
        historyList.sort((a, b) => new Date(b.serviceDate) - new Date(a.serviceDate));

        historyList.forEach(hist => {
            const row = document.createElement('tr');
            row.innerHTML = `
                <td><strong>${hist.serviceDate}</strong></td>
                <td>${hist.applianceName}</td>
                <td>${hist.technicianName}</td>
                <td><strong style="color: var(--color-success);">₹${hist.repairCost.toFixed(2)}</strong></td>
                <td>
                    <div style="font-size: 0.85rem; color: var(--text-secondary); max-width: 400px;" title="${hist.serviceRemarks}">
                        ${hist.serviceRemarks}
                    </div>
                </td>
            `;
            tbody.appendChild(row);
        });
    } catch (err) {
        showToast(err.message, 'error');
    }
}

async function handleAddAppliance(e) {
    e.preventDefault();
    const payload = {
        name: document.getElementById('applianceNameInput').value,
        brand: document.getElementById('applianceBrandInput').value,
        type: document.getElementById('applianceTypeInput').value,
        serialNumber: document.getElementById('applianceSerialInput').value,
        purchaseDate: document.getElementById('appliancePurchaseInput').value,
        warrantyExpiryDate: document.getElementById('applianceWarrantyInput').value
    };

    const lastService = document.getElementById('applianceLastServiceInput').value;
    if (lastService && lastService.trim() !== '') {
        payload.lastServiceDate = lastService;
    }

    try {
        const res = await fetch(`${API_BASE}/homeowner/appliances`, {
            method: 'POST',
            headers: getHeaders(),
            body: JSON.stringify(payload)
        });

        if (!res.ok) throw new Error('Could not register appliance');

        showToast('Appliance registered successfully!', 'success');
        closeModal('addApplianceModal');
        e.target.reset();
        
        // Reset default dates
        document.getElementById('appliancePurchaseInput').value = new Date().toISOString().split('T')[0];
        const oneYearLater = new Date();
        oneYearLater.setFullYear(oneYearLater.getFullYear() + 1);
        document.getElementById('applianceWarrantyInput').value = oneYearLater.toISOString().split('T')[0];

        loadHomeownerAppliances();

    } catch (err) {
        showToast(err.message, 'error');
    }
}

async function handleBookTechnician(e) {
    e.preventDefault();
    const payload = {
        applianceId: document.getElementById('bookAppliance').value,
        technicianType: document.getElementById('bookTechType').value,
        preferredDateTime: document.getElementById('bookPreferredDateTime').value,
        description: document.getElementById('bookDescription').value,
        location: document.getElementById('bookLocation').value
    };

    if (!payload.applianceId) {
        showToast('Please select an appliance', 'error');
        return;
    }

    try {
        const res = await fetch(`${API_BASE}/homeowner/bookings`, {
            method: 'POST',
            headers: getHeaders(),
            body: JSON.stringify(payload)
        });

        if (!res.ok) throw new Error('Booking registration failed');

        showToast('Booking requested successfully! Technician will be allocated.', 'success');
        e.target.reset();
        switchHomeownerView('overview');
    } catch (err) {
        showToast(err.message, 'error');
    }
}


// ================= HOMEOWNER BOOKING RESOLUTION =================

function openCompleteServiceModal(bookingId) {
    document.getElementById('submitReportJobId').value = bookingId;
    document.getElementById('serviceReportInput').value = '';
    document.getElementById('repairCostInput').value = '0.00';
    openModal('submitReportModal');
}

async function handleCompleteService(e) {
    e.preventDefault();
    const bookingId = document.getElementById('submitReportJobId').value;
    const serviceRemarks = document.getElementById('serviceReportInput').value;
    const repairCost = parseFloat(document.getElementById('repairCostInput').value);

    try {
        if (state.role === 'TECHNICIAN') {
            const res = await fetch(`${API_BASE}/technician/bookings/${bookingId}/status`, {
                method: 'PUT',
                headers: getHeaders(),
                body: JSON.stringify({ 
                    status: 'COMPLETED',
                    serviceRemarks: serviceRemarks, 
                    repairCost: repairCost 
                })
            });

            if (!res.ok) throw new Error('Failed to resolve completed service');
            showToast('Service resolved and reported successfully!', 'success');
            closeModal('submitReportModal');
            switchTechnicianView('overview');
        } else {
            const res = await fetch(`${API_BASE}/homeowner/bookings/${bookingId}/complete`, {
                method: 'PUT',
                headers: getHeaders(),
                body: JSON.stringify({ 
                    serviceRemarks: serviceRemarks, 
                    repairCost: repairCost 
                })
            });

            if (!res.ok) throw new Error('Failed to log completed service');
            showToast('Service resolution logged successfully!', 'success');
            closeModal('submitReportModal');
            switchHomeownerView('overview');
        }
    } catch (err) {
        showToast(err.message, 'error');
    }
}


// ================= GLOBAL HELPERS & UTILITIES =================

function openModal(modalId) {
    document.getElementById(modalId).classList.add('active');
}

// Global modal close function
function closeModal(modalId) {
    document.getElementById(modalId).classList.remove('active');
}

// Make sure modal clicks on close or backdrop work properly
window.addEventListener('click', (e) => {
    if (e.target.classList.contains('modal-overlay')) {
        e.target.classList.remove('active');
    }
});

function showToast(message, type = 'info') {
    const toast = document.getElementById('toast');
    const toastMsg = document.getElementById('toastMessage');
    const toastIcon = document.getElementById('toastIcon');

    toastMsg.textContent = message;
    
    // Set icons
    if (type === 'success') {
        toastIcon.innerHTML = '<i class="fa-solid fa-circle-check"></i>';
    } else if (type === 'error') {
        toastIcon.innerHTML = '<i class="fa-solid fa-circle-xmark"></i>';
    } else if (type === 'warning') {
        toastIcon.innerHTML = '<i class="fa-solid fa-triangle-exclamation"></i>';
    } else {
        toastIcon.innerHTML = '<i class="fa-solid fa-circle-info"></i>';
    }

    toast.className = `toast show ${type}`;

    setTimeout(() => {
        toast.classList.remove('show');
    }, 4000);
}

// ================= TECHNICIAN WORKSPACE CONTROLS =================

function switchTechnicianView(view) {
    const views = ['overview', 'available', 'active', 'history', 'profile'];
    views.forEach(v => {
        const div = document.getElementById(`techView${v.charAt(0).toUpperCase() + v.slice(1)}`);
        const tabBtn = document.getElementById(`techTab${v.charAt(0).toUpperCase() + v.slice(1)}`);
        if (div) {
            div.style.display = v === view ? 'block' : 'none';
        }
        if (tabBtn) {
            if (v === view) {
                tabBtn.classList.add('active');
            } else {
                tabBtn.classList.remove('active');
            }
        }
    });

    if (view === 'overview') {
        loadTechDashboardData();
    } else if (view === 'available') {
        loadTechAvailableBookings();
    } else if (view === 'active') {
        loadTechActiveBookings();
    } else if (view === 'history') {
        loadTechHistory();
    } else if (view === 'profile') {
        loadProfileData('techProfile');
    }
}

async function loadTechDashboardData() {
    try {
        // 1. Fetch dashboard stats from new endpoint
        const statsRes = await fetch(`${API_BASE}/technician/dashboard-stats`, { headers: getHeaders() });
        if (statsRes.ok) {
            const stats = await statsRes.json();
            document.getElementById('techStatAvailableJobs').textContent = stats.availableJobs;
            document.getElementById('techStatAcceptedJobs').textContent = stats.acceptedJobs;
            document.getElementById('techStatInProgressJobs').textContent = stats.inProgressJobs;
            document.getElementById('techStatCompletedJobs').textContent = stats.completedJobs;
            document.getElementById('techStatTotalEarnings').textContent = '₹' + Number(stats.totalEarnings).toLocaleString('en-IN');
            document.getElementById('techStatMonthlyEarnings').textContent = '₹' + Number(stats.monthlyEarnings).toLocaleString('en-IN');

            // Performance Metrics
            const totalHandled = stats.completedJobs + stats.activeJobs;
            const completionRate = totalHandled > 0 ? Math.round((stats.completedJobs / totalHandled) * 100) : 0;
            document.getElementById('techMetricCompletionRate').textContent = completionRate + '%';
            document.getElementById('techMetricCompletionBar').style.width = completionRate + '%';

            const maxWorkload = 10; // assume max 10 concurrent jobs
            const workloadPct = Math.min((stats.activeJobs / maxWorkload) * 100, 100);
            document.getElementById('techMetricWorkload').textContent = stats.activeJobs + ' jobs';
            document.getElementById('techMetricWorkloadBar').style.width = workloadPct + '%';
            // Color workload bar based on load
            const workloadBar = document.getElementById('techMetricWorkloadBar');
            if (workloadPct > 70) {
                workloadBar.className = 'progress-bar-fill warning';
            } else {
                workloadBar.className = 'progress-bar-fill info';
            }

            document.getElementById('techMetricAvgCost').textContent = '₹' + Number(stats.avgRepairCost).toLocaleString('en-IN');
            document.getElementById('techMetricMonthlyJobs').textContent = stats.monthlyJobs;
        }

        // 2. Active bookings list
        const activeRes = await fetch(`${API_BASE}/technician/bookings`, { headers: getHeaders() });
        if (activeRes.ok) {
            const active = await activeRes.json();
            const myActive = active.filter(b => b.status === 'ACCEPTED' || b.status === 'IN_PROGRESS');
            renderTechOverviewActiveJobs(myActive);
        }

        // 3. Activity feed
        const actRes = await fetch(`${API_BASE}/profile/activities`, { headers: getHeaders() });
        if (actRes.ok) {
            const activities = await actRes.json();
            renderTechActivities(activities);
        }
    } catch (err) {
        showToast(err.message, 'error');
    }
}

function renderTechOverviewActiveJobs(activeBookings) {
    const container = document.getElementById('techOverviewActiveJobsList');
    container.innerHTML = '';
    
    if (activeBookings.length === 0) {
        container.innerHTML = `
            <div style="padding: 1.5rem; text-align: center; color: var(--text-secondary); grid-column: 1/-1;">
                <i class="fa-solid fa-clipboard-check" style="font-size: 2.5rem; margin-bottom: 0.75rem; opacity: 0.4;"></i>
                <p>No active claims. Accept available tasks from the "Available Tasks" tab.</p>
            </div>
        `;
        return;
    }

    activeBookings.forEach(b => {
        const card = document.createElement('div');
        card.className = 'panel glass';
        card.style.background = 'rgba(255, 255, 255, 0.01)';
        card.style.border = '1px solid var(--border-color)';
        card.style.padding = '1rem';
        
        let borderCol = 'var(--color-info)';
        let statusLabel = 'ACCEPTED';
        if (b.status === 'IN_PROGRESS') {
            borderCol = 'var(--color-warning)';
            statusLabel = 'IN PROGRESS';
        }
        card.style.borderLeft = `4px solid ${borderCol}`;
        
        card.innerHTML = `
            <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 0.5rem;">
                <strong style="font-size: 0.95rem;">${b.applianceName}</strong>
                <span class="status-pill ${b.status.toLowerCase()}" style="font-size: 0.7rem; padding: 0.15rem 0.4rem;">${statusLabel}</span>
            </div>
            <div style="font-size: 0.8rem; color: var(--text-secondary);">
                <p><strong>Issue:</strong> ${b.description}</p>
                <p><strong>Customer:</strong> ${b.homeownerName}</p>
                <p><strong>Type:</strong> ${b.technicianType}</p>
                <p><strong>Location:</strong> ${b.location || 'N/A'}</p>
                <p><strong>Schedule:</strong> ${b.preferredDateTime}</p>
            </div>
        `;
        container.appendChild(card);
    });
}

function renderTechActivities(activities) {
    const container = document.getElementById('techActivitiesContainer');
    container.innerHTML = '';
    if (activities.length === 0) {
        container.innerHTML = `
            <div style="padding: 1.5rem; text-align: center; color: var(--text-secondary);">
                <i class="fa-solid fa-clock-rotate-left" style="font-size: 2rem; margin-bottom: 0.5rem; opacity: 0.4;"></i>
                <p>No recent activity logged.</p>
            </div>`;
        return;
    }
    activities.forEach(act => {
        const item = document.createElement('div');
        item.className = 'glass';
        item.style.padding = '0.75rem 1rem';
        item.style.display = 'flex';
        item.style.alignItems = 'center';
        item.style.gap = '0.75rem';
        item.style.fontSize = '0.85rem';

        let icon = '<i class="fa-solid fa-clock-rotate-left" style="color: var(--color-info);"></i>';
        const txt = act.activityText.toLowerCase();
        if (txt.includes('accepted')) {
            icon = '<i class="fa-solid fa-circle-check" style="color: var(--color-success);"></i>';
        } else if (txt.includes('started') || txt.includes('service for')) {
            icon = '<i class="fa-solid fa-screwdriver-wrench" style="color: var(--color-warning);"></i>';
        } else if (txt.includes('completed') || txt.includes('resolved') || txt.includes('service completed')) {
            icon = '<i class="fa-solid fa-circle-check" style="color: var(--color-success);"></i>';
        } else if (txt.includes('profile') || txt.includes('updated')) {
            icon = '<i class="fa-solid fa-user-pen" style="color: var(--color-info);"></i>';
        }

        const timeStr = act.timestamp ? act.timestamp.replace('T', ' ').substring(0, 16) : '';
        item.innerHTML = `
            <span style="font-size: 1.25rem;">${icon}</span>
            <div style="flex: 1;">
                <p style="margin-bottom: 0.15rem;">${act.activityText}</p>
                <small style="color: var(--text-secondary); font-size: 0.75rem;">${timeStr}</small>
            </div>
        `;
        container.appendChild(item);
    });
}

async function loadTechAvailableBookings() {
    try {
        const res = await fetch(`${API_BASE}/technician/bookings/available`, { headers: getHeaders() });
        if (!res.ok) throw new Error('Failed to load available bookings');
        const bookings = await res.json();

        const container = document.getElementById('techAvailableBookingsList');
        container.innerHTML = '';

        if (bookings.length === 0) {
            container.innerHTML = `
                <div class="glass" style="grid-column: 1/-1; padding: 2rem; text-align: center; color: var(--text-secondary);">
                    <p><i class="fa-solid fa-circle-check" style="font-size: 2rem; margin-bottom: 1rem; color: var(--color-success);"></i></p>
                    <p>All tasks claimed! No available bookings in pool.</p>
                </div>
            `;
            return;
        }

        bookings.forEach(b => {
            const card = document.createElement('div');
            card.className = 'panel glass';
            card.style.borderLeft = '4px solid var(--color-warning)';
            card.innerHTML = `
                <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 0.5rem;">
                    <strong style="font-size: 1.05rem;">${b.applianceName}</strong>
                    <span class="status-pill pending">PENDING</span>
                </div>
                <div style="font-size: 0.85rem; color: var(--text-secondary); margin-bottom: 1rem;">
                    <p><strong>Category:</strong> ${b.technicianType}</p>
                    <p><strong>Appliance:</strong> ${b.applianceType} — ${b.applianceBrand || 'N/A'}</p>
                    <p><strong>Serial No:</strong> ${b.serialNumber || 'N/A'}</p>
                    <p><strong>Issue:</strong> ${b.description}</p>
                    <p><strong>Homeowner:</strong> ${b.homeownerName}</p>
                    <p><strong>Location:</strong> ${b.location || 'N/A'}</p>
                    <p><strong>Preferred:</strong> ${b.preferredDateTime}</p>
                    <p><strong>Booked On:</strong> ${b.bookingDate || 'N/A'}</p>
                </div>
                <button class="btn btn-primary" style="width: 100%; font-size: 0.85rem; background: var(--gradient-warning); color: white;" onclick="handleAcceptBooking(${b.id})">
                    Accept Task <i class="fa-solid fa-check"></i>
                </button>
            `;
            container.appendChild(card);
        });
    } catch (err) {
        showToast(err.message, 'error');
    }
}

async function loadTechActiveBookings() {
    try {
        const res = await fetch(`${API_BASE}/technician/bookings`, { headers: getHeaders() });
        if (!res.ok) throw new Error('Failed to load active bookings');
        const bookings = await res.json();

        const container = document.getElementById('techActiveBookingsList');
        container.innerHTML = '';

        const activeBookings = bookings.filter(b => b.status === 'ACCEPTED' || b.status === 'IN_PROGRESS');

        if (activeBookings.length === 0) {
            container.innerHTML = `
                <div class="glass" style="grid-column: 1/-1; padding: 2rem; text-align: center; color: var(--text-secondary);">
                    <p><i class="fa-solid fa-list-check" style="font-size: 2rem; margin-bottom: 1rem; color: var(--color-info);"></i></p>
                    <p>No active claims. Claim available tasks from the Available tab.</p>
                </div>
            `;
            return;
        }

        activeBookings.forEach(b => {
            const card = document.createElement('div');
            card.className = 'panel glass';
            
            let borderCol = 'var(--color-info)';
            let actionBtn = '';
            
            if (b.status === 'ACCEPTED') {
                borderCol = 'var(--color-info)';
                actionBtn = `
                    <button class="btn btn-primary" style="width: 100%; font-size: 0.85rem; background: var(--gradient-info); color: white;" onclick="handleStartWork(${b.id})">
                        Start Work <i class="fa-solid fa-play"></i>
                    </button>
                `;
            } else if (b.status === 'IN_PROGRESS') {
                borderCol = 'var(--color-warning)';
                actionBtn = `
                    <button class="btn btn-primary" style="width: 100%; font-size: 0.85rem; background: var(--gradient-success); color: white;" onclick="openTechResolveModal(${b.id})">
                        Complete & Resolve <i class="fa-solid fa-circle-check"></i>
                    </button>
                `;
            }

            card.style.borderLeft = `4px solid ${borderCol}`;
            card.innerHTML = `
                <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 0.5rem;">
                    <strong style="font-size: 1.05rem;">${b.applianceName}</strong>
                    <span class="status-pill ${b.status.toLowerCase()}">${b.status.replace('_', ' ')}</span>
                </div>
                <div style="font-size: 0.85rem; color: var(--text-secondary); margin-bottom: 1rem;">
                    <p><strong>Appliance:</strong> ${b.applianceType} — ${b.applianceBrand || 'N/A'}</p>
                    <p><strong>Serial No:</strong> ${b.serialNumber || 'N/A'}</p>
                    <p><strong>Issue:</strong> ${b.description}</p>
                    <p><strong>Homeowner:</strong> ${b.homeownerName}</p>
                    <p><strong>Location:</strong> ${b.location || 'N/A'}</p>
                    <p><strong>Preferred:</strong> ${b.preferredDateTime}</p>
                </div>
                ${actionBtn}
            `;
            container.appendChild(card);
        });
    } catch (err) {
        showToast(err.message, 'error');
    }
}

// ================= TECHNICIAN SERVICE HISTORY =================

async function loadTechHistory() {
    try {
        const res = await fetch(`${API_BASE}/technician/history`, { headers: getHeaders() });
        if (!res.ok) throw new Error('Failed to load service history');
        const history = await res.json();

        // Update summary cards
        const totalJobs = history.length;
        const totalEarnings = history.reduce((sum, h) => sum + (h.repairCost || 0), 0);
        const avgCost = totalJobs > 0 ? Math.round((totalEarnings / totalJobs) * 100) / 100 : 0;

        document.getElementById('techHistTotalJobs').textContent = totalJobs;
        document.getElementById('techHistTotalEarnings').textContent = '₹' + Number(totalEarnings).toLocaleString('en-IN');
        document.getElementById('techHistAvgCost').textContent = '₹' + Number(avgCost).toLocaleString('en-IN');

        // Render table
        const tbody = document.getElementById('techHistoryTableBody');
        tbody.innerHTML = '';

        if (history.length === 0) {
            tbody.innerHTML = `
                <tr>
                    <td colspan="6" style="text-align: center; padding: 2rem; color: var(--text-secondary);">
                        <i class="fa-solid fa-receipt" style="font-size: 2rem; margin-bottom: 0.5rem; opacity: 0.4; display: block;"></i>
                        No completed services yet. Complete your first task to see it here.
                    </td>
                </tr>
            `;
            return;
        }

        // Sort by most recent first
        history.sort((a, b) => new Date(b.serviceDate) - new Date(a.serviceDate));

        history.forEach(h => {
            const row = document.createElement('tr');
            row.innerHTML = `
                <td>${h.serviceDate || 'N/A'}</td>
                <td><strong>${h.applianceName}</strong></td>
                <td>${h.applianceType || 'N/A'} — ${h.applianceBrand || 'N/A'}</td>
                <td>${h.homeownerName || 'N/A'}</td>
                <td style="font-weight: 600; color: var(--color-success);">₹${Number(h.repairCost || 0).toLocaleString('en-IN')}</td>
                <td style="max-width: 250px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;" title="${h.serviceRemarks || ''}">${h.serviceRemarks || 'No remarks'}</td>
            `;
            tbody.appendChild(row);
        });

    } catch (err) {
        showToast(err.message, 'error');
    }
}

// ================= TECHNICIAN BOOKING ACTIONS =================

async function handleAcceptBooking(bookingId) {
    try {
        const res = await fetch(`${API_BASE}/technician/bookings/${bookingId}/accept`, {
            method: 'PUT',
            headers: getHeaders()
        });
        if (!res.ok) throw new Error('Failed to accept booking');
        showToast('Task accepted successfully!', 'success');
        loadTechAvailableBookings();
    } catch (err) {
        showToast(err.message, 'error');
    }
}

async function handleStartWork(bookingId) {
    try {
        const res = await fetch(`${API_BASE}/technician/bookings/${bookingId}/status`, {
            method: 'PUT',
            headers: getHeaders(),
            body: JSON.stringify({ status: 'IN_PROGRESS' })
        });
        if (!res.ok) throw new Error('Failed to start work');
        showToast('Work status updated to In Progress', 'info');
        loadTechActiveBookings();
    } catch (err) {
        showToast(err.message, 'error');
    }
}

function openTechResolveModal(bookingId) {
    document.getElementById('submitReportJobId').value = bookingId;
    document.getElementById('serviceReportInput').value = '';
    document.getElementById('repairCostInput').value = '0.00';
    openModal('submitReportModal');
}

// Bind to window for global onclick selectors
window.switchTechnicianView = switchTechnicianView;
window.handleAcceptBooking = handleAcceptBooking;
window.handleStartWork = handleStartWork;
window.openTechResolveModal = openTechResolveModal;
window.loadTechAvailableBookings = loadTechAvailableBookings;
window.loadTechActiveBookings = loadTechActiveBookings;

