// API Base URL
const API_BASE_URL = 'http://localhost:8080/api';

// Global variables
let currentUser = null;

// Initialize dashboard
document.addEventListener('DOMContentLoaded', function() {
    // First check authentication
    if (!checkAuthentication()) {
        return; // Stop if authentication fails
    }
    
    // Then load user data and initialize
    loadUserData();
    initializeEventListeners();
    
    // Only load stats if we're on the dashboard view
    const dashboardView = document.getElementById('dashboardView');
    if (dashboardView && dashboardView.classList.contains('active')) {
        loadDashboardStats();
    }
});

// Check if user is authenticated
function checkAuthentication() {
    const token = localStorage.getItem('token');
    if (!token) {
        window.location.href = 'login.html';
        return false;
    }

    // Verify token is valid and user is admin
    const userStr = localStorage.getItem('user');
    if (!userStr) {
        console.error('User data not found in localStorage');
        window.location.href = 'login.html';
        return false;
    }

    try {
        currentUser = JSON.parse(userStr);
        console.log('Current user:', currentUser);
        
        // Check if role exists and is ADMIN
        if (!currentUser.role) {
            console.error('Role not found in user data');
            showMessage('User role not found. Please login again.', 'error');
            setTimeout(() => {
                window.location.href = 'login.html';
            }, 2000);
            return false;
        }
        
        if (currentUser.role !== 'ADMIN') {
            console.error('User is not admin. Role:', currentUser.role);
            showMessage('Access denied. Admin privileges required.', 'error');
            setTimeout(() => {
                window.location.href = 'login.html';
            }, 2000);
            return false;
        }
        
        console.log('Admin authentication verified');
        return true;
    } catch (e) {
        console.error('Error parsing user data:', e);
        window.location.href = 'login.html';
        return false;
    }
}

// Load user data
function loadUserData() {
    const userStr = localStorage.getItem('user');
    if (userStr) {
        try {
            const user = JSON.parse(userStr);
            const welcomeMessage = document.getElementById('welcomeMessage');
            if (welcomeMessage) {
                welcomeMessage.textContent = `Welcome, ${user.firstName || 'Admin'}!`;
            }
        } catch (e) {
            console.error('Error loading user data:', e);
        }
    }
}

// Initialize event listeners
function initializeEventListeners() {
    // Navigation
    document.getElementById('navDashboard').addEventListener('click', () => showView('dashboard'));
    document.getElementById('navUsers').addEventListener('click', () => showView('users'));
    document.getElementById('navResponders').addEventListener('click', () => showView('responders'));
    document.getElementById('navEmergencies').addEventListener('click', () => showView('emergencies'));

    // Logout
    document.getElementById('logoutBtn').addEventListener('click', handleLogout);
}

// Show view
function showView(viewName) {
    // Hide all views
    document.querySelectorAll('.content-section').forEach(section => {
        section.classList.remove('active');
    });

    // Remove active class from all nav items
    document.querySelectorAll('.nav-item').forEach(item => {
        item.classList.remove('active');
    });

    // Show selected view
    const view = document.getElementById(`${viewName}View`);
    if (view) {
        view.classList.add('active');
    }

    // Add active class to nav item
    const navItem = document.getElementById(`nav${viewName.charAt(0).toUpperCase() + viewName.slice(1)}`);
    if (navItem) {
        navItem.classList.add('active');
    }

    // Load data for the view
    switch(viewName) {
        case 'dashboard':
            loadDashboardStats();
            break;
        case 'users':
            loadUsers();
            break;
        case 'responders':
            loadResponders();
            break;
        case 'emergencies':
            loadEmergencies();
            break;
    }
}

// Load dashboard statistics
async function loadDashboardStats() {
    const token = localStorage.getItem('token');
    if (!token) {
        console.error('No token found');
        return;
    }

    // Double-check user is admin before making request
    const userStr = localStorage.getItem('user');
    if (userStr) {
        try {
            const user = JSON.parse(userStr);
            if (user.role !== 'ADMIN') {
                console.error('User is not admin, redirecting...');
                showMessage('Access denied. Admin privileges required.', 'error');
                setTimeout(() => window.location.href = 'login.html', 2000);
                return;
            }
        } catch (e) {
            console.error('Error parsing user data:', e);
        }
    }

    try {
        const response = await fetch(`${API_BASE_URL}/admin/stats`, {
            headers: {
                'Authorization': `Bearer ${token}`,
                'Content-Type': 'application/json'
            }
        });

        if (response.ok) {
            const stats = await response.json();
            updateStatsDisplay(stats);
        } else if (response.status === 403) {
            const errorData = await response.json().catch(() => ({ error: 'Access denied' }));
            console.error('403 Forbidden:', errorData);
            showMessage(errorData.error || 'Access denied. Admin privileges required.', 'error');
            // Don't auto-redirect on first 403, might be a temporary issue
            // Only redirect if user explicitly tries to access admin features
        } else {
            const error = await response.json().catch(() => ({ error: 'Failed to load statistics' }));
            showMessage(error.error || 'Failed to load statistics', 'error');
        }
    } catch (error) {
        console.error('Error loading stats:', error);
        showMessage('Network error. Please check your connection.', 'error');
    }
}

// Update stats display
function updateStatsDisplay(stats) {
    document.getElementById('totalUsers').textContent = stats.totalUsers || 0;
    document.getElementById('totalResponders').textContent = stats.totalResponders || 0;
    document.getElementById('verifiedResponders').textContent = stats.verifiedResponders || 0;
    document.getElementById('totalEmergencies').textContent = stats.totalEmergencies || 0;
    document.getElementById('todayEmergencies').textContent = stats.todayEmergencies || 0;
    document.getElementById('pendingEmergencies').textContent = stats.pendingEmergencies || 0;
    document.getElementById('inProgressEmergencies').textContent = stats.inProgressEmergencies || 0;
    document.getElementById('completedEmergencies').textContent = stats.completedEmergencies || 0;
    
    const avgTime = stats.avgResponseTimeMinutes;
    if (avgTime && avgTime > 0) {
        document.getElementById('avgResponseTime').textContent = Math.round(avgTime);
    } else {
        document.getElementById('avgResponseTime').textContent = '--';
    }
}

// Load users
async function loadUsers() {
    const token = localStorage.getItem('token');
    if (!token) return;

    const tableBody = document.getElementById('usersTableBody');
    if (!tableBody) return;

    tableBody.innerHTML = '<tr><td colspan="5" class="loading">Loading users...</td></tr>';

    try {
        const response = await fetch(`${API_BASE_URL}/admin/users`, {
            headers: {
                'Authorization': `Bearer ${token}`,
                'Content-Type': 'application/json'
            }
        });

        if (response.ok) {
            const users = await response.json();
            document.getElementById('usersCount').textContent = `${users.length} users`;
            
            if (users.length === 0) {
                tableBody.innerHTML = '<tr><td colspan="5" class="empty-state"><div class="empty-state-icon">◉</div><p>No users found</p></td></tr>';
            } else {
                tableBody.innerHTML = users.map(user => `
                    <tr>
                        <td><strong>${escapeHtml(user.fullName)}</strong></td>
                        <td>${escapeHtml(user.email)}</td>
                        <td>
                            <span class="status-badge ${user.isVerified ? 'verified' : 'unverified'}">
                                ${user.isVerified ? 'Verified' : 'Unverified'}
                            </span>
                        </td>
                        <td>${user.emergencyCount || 0}</td>
                        <td>${formatDate(user.createdAt)}</td>
                    </tr>
                `).join('');
            }
        } else if (response.status === 403) {
            showMessage('Access denied. Admin privileges required.', 'error');
        } else {
            const error = await response.json();
            showMessage(error.error || 'Failed to load users', 'error');
            tableBody.innerHTML = '<tr><td colspan="5" class="empty-state"><p>Failed to load users</p></td></tr>';
        }
    } catch (error) {
        console.error('Error loading users:', error);
        showMessage('Network error. Please check your connection.', 'error');
        tableBody.innerHTML = '<tr><td colspan="5" class="empty-state"><p>Network error</p></td></tr>';
    }
}

// Load responders
async function loadResponders() {
    const token = localStorage.getItem('token');
    if (!token) return;

    const tableBody = document.getElementById('respondersTableBody');
    if (!tableBody) return;

    tableBody.innerHTML = '<tr><td colspan="7" class="loading">Loading responders...</td></tr>';

    try {
        const response = await fetch(`${API_BASE_URL}/admin/responders`, {
            headers: {
                'Authorization': `Bearer ${token}`,
                'Content-Type': 'application/json'
            }
        });

        if (response.ok) {
            const responders = await response.json();
            document.getElementById('respondersCount').textContent = `${responders.length} responders`;
            
            if (responders.length === 0) {
                tableBody.innerHTML = '<tr><td colspan="7" class="empty-state"><div class="empty-state-icon">◉</div><p>No responders found</p></td></tr>';
            } else {
                tableBody.innerHTML = responders.map(responder => `
                    <tr>
                        <td><strong>${escapeHtml(responder.fullName)}</strong></td>
                        <td>${escapeHtml(responder.email)}</td>
                        <td>
                            <span class="status-badge ${responder.isVerified ? 'verified' : 'unverified'}">
                                ${responder.isVerified ? 'Verified' : 'Unverified'}
                            </span>
                        </td>
                        <td>${responder.totalJobs || 0}</td>
                        <td>${responder.completedJobs || 0}</td>
                        <td>
                            ${responder.rating > 0 ? `
                                <span class="rating">
                                    ★ <span class="rating-value">${responder.rating.toFixed(1)}</span>
                                </span>
                            ` : '<span style="color: #999;">No rating</span>'}
                        </td>
                        <td>${formatDate(responder.createdAt)}</td>
                    </tr>
                `).join('');
            }
        } else if (response.status === 403) {
            showMessage('Access denied. Admin privileges required.', 'error');
        } else {
            const error = await response.json();
            showMessage(error.error || 'Failed to load responders', 'error');
            tableBody.innerHTML = '<tr><td colspan="7" class="empty-state"><p>Failed to load responders</p></td></tr>';
        }
    } catch (error) {
        console.error('Error loading responders:', error);
        showMessage('Network error. Please check your connection.', 'error');
        tableBody.innerHTML = '<tr><td colspan="7" class="empty-state"><p>Network error</p></td></tr>';
    }
}

// Load emergencies
async function loadEmergencies() {
    const token = localStorage.getItem('token');
    if (!token) return;

    const tableBody = document.getElementById('emergenciesTableBody');
    if (!tableBody) return;

    tableBody.innerHTML = '<tr><td colspan="7" class="loading">Loading emergencies...</td></tr>';

    try {
        const response = await fetch(`${API_BASE_URL}/admin/emergencies`, {
            headers: {
                'Authorization': `Bearer ${token}`,
                'Content-Type': 'application/json'
            }
        });

        if (response.ok) {
            const emergencies = await response.json();
            document.getElementById('emergenciesCount').textContent = `${emergencies.length} emergencies`;
            
            if (emergencies.length === 0) {
                tableBody.innerHTML = '<tr><td colspan="7" class="empty-state"><div class="empty-state-icon">⚠</div><p>No emergencies found</p></td></tr>';
            } else {
                tableBody.innerHTML = emergencies.map(emergency => `
                    <tr>
                        <td>#${emergency.id}</td>
                        <td>${escapeHtml(emergency.userName)}</td>
                        <td>
                            <span style="text-transform: capitalize;">${escapeHtml(emergency.emergencyType || emergency.autoCategory || 'Unknown')}</span>
                        </td>
                        <td>
                            <span class="status-badge ${emergency.status.toLowerCase().replace('_', '-')}">
                                ${emergency.status}
                            </span>
                        </td>
                        <td>${emergency.responderName ? escapeHtml(emergency.responderName) : '<span style="color: #999;">Not assigned</span>'}</td>
                        <td>${formatDateTime(emergency.createdAt)}</td>
                        <td>
                            ${emergency.latitude && emergency.longitude ? `
                                <a href="https://www.google.com/maps?q=${emergency.latitude},${emergency.longitude}" 
                                   target="_blank" 
                                   style="color: #667eea; text-decoration: none; font-size: 12px;">
                                    View Map
                                </a>
                            ` : '-'}
                        </td>
                    </tr>
                `).join('');
            }
        } else if (response.status === 403) {
            showMessage('Access denied. Admin privileges required.', 'error');
        } else {
            const error = await response.json();
            showMessage(error.error || 'Failed to load emergencies', 'error');
            tableBody.innerHTML = '<tr><td colspan="7" class="empty-state"><p>Failed to load emergencies</p></td></tr>';
        }
    } catch (error) {
        console.error('Error loading emergencies:', error);
        showMessage('Network error. Please check your connection.', 'error');
        tableBody.innerHTML = '<tr><td colspan="7" class="empty-state"><p>Network error</p></td></tr>';
    }
}

// Utility functions
function escapeHtml(text) {
    if (!text) return '';
    const div = document.createElement('div');
    div.textContent = text;
    return div.innerHTML;
}

function formatDate(dateString) {
    if (!dateString) return '-';
    const date = new Date(dateString);
    return date.toLocaleDateString('en-US', { year: 'numeric', month: 'short', day: 'numeric' });
}

function formatDateTime(dateString) {
    if (!dateString) return '-';
    const date = new Date(dateString);
    return date.toLocaleString('en-US', { 
        year: 'numeric', 
        month: 'short', 
        day: 'numeric',
        hour: '2-digit',
        minute: '2-digit'
    });
}

function showMessage(message, type) {
    const container = document.getElementById('messageContainer');
    if (!container) return;

    const messageDiv = document.createElement('div');
    messageDiv.className = `message ${type}`;
    messageDiv.textContent = message;
    
    container.appendChild(messageDiv);
    
    setTimeout(() => {
        messageDiv.classList.add('show');
    }, 10);
    
    setTimeout(() => {
        messageDiv.classList.remove('show');
        setTimeout(() => messageDiv.remove(), 300);
    }, 3000);
}

function handleLogout() {
    localStorage.removeItem('token');
    localStorage.removeItem('user');
    window.location.href = 'login.html';
}

