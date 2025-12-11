// API Base URL
const API_BASE_URL = 'http://localhost:8080/api';

// Initialize dashboard
document.addEventListener('DOMContentLoaded', function() {
    checkAuthentication();
    loadProfileData();
    loadActiveEmergencies();
    initializeEventListeners();
    
    // Refresh active emergencies every 10 seconds for real-time updates
    setInterval(() => {
        loadActiveEmergencies();
        updateNotificationCount();
    }, 10000);
});

// Check authentication
function checkAuthentication() {
    const token = localStorage.getItem('token');
    const user = JSON.parse(localStorage.getItem('user') || '{}');
    
    if (!token || user.role !== 'RESPONDER') {
        window.location.href = 'login.html';
        return;
    }
}

// Initialize event listeners
function initializeEventListeners() {
    // Navigation
    document.getElementById('navDashboard').addEventListener('click', () => showView('dashboard'));
    document.getElementById('navPerformance').addEventListener('click', () => showView('performance'));
    document.getElementById('navEarnings').addEventListener('click', () => showView('earnings'));
    
    // Logout
    document.getElementById('logoutBtn').addEventListener('click', handleLogout);
}

// Show specific view
function showView(viewName) {
    // Update navigation
    document.querySelectorAll('.nav-item').forEach(item => {
        item.classList.remove('active');
    });

    // Hide all views
    document.querySelectorAll('.content-section').forEach(section => {
        section.classList.remove('active');
    });

    // Show selected view
    if (viewName === 'dashboard') {
        document.getElementById('navDashboard').classList.add('active');
        document.getElementById('dashboardView').classList.add('active');
        loadActiveEmergencies();
    } else if (viewName === 'performance') {
        document.getElementById('navPerformance').classList.add('active');
        document.getElementById('performanceView').classList.add('active');
        loadTodayPerformance();
    } else if (viewName === 'earnings') {
        document.getElementById('navEarnings').classList.add('active');
        document.getElementById('earningsView').classList.add('active');
        loadEarnings();
    }
}

// Load profile data
async function loadProfileData() {
    const token = localStorage.getItem('token');
    if (!token) return;

    try {
        const user = JSON.parse(localStorage.getItem('user') || '{}');
        const statsResponse = await fetch(`${API_BASE_URL}/responder/stats`, {
            headers: {
                'Authorization': `Bearer ${token}`,
                'Content-Type': 'application/json'
            }
        });

        if (statsResponse.ok) {
            const stats = await statsResponse.json();
            
            // Update profile
            const firstName = user.firstName || 'Responder';
            const lastName = user.lastName || '';
            const fullName = lastName ? `Dr. ${firstName} ${lastName}` : `Dr. ${firstName}`;
            
            document.getElementById('responderName').textContent = fullName;
            document.getElementById('avatarInitial').textContent = firstName.charAt(0).toUpperCase();
            
            // Update stats
            document.getElementById('rating').textContent = stats.averageRating ? stats.averageRating.toFixed(1) : 'N/A';
            document.getElementById('totalJobs').textContent = stats.totalJobs || 0;
            
            // Determine expert level
            const jobs = stats.totalJobs || 0;
            let level = 'Beginner';
            if (jobs >= 200) level = 'Expert';
            else if (jobs >= 100) level = 'Advanced';
            else if (jobs >= 50) level = 'Intermediate';
            document.getElementById('expertLevel').textContent = level;
            
            // Update notification count with actual active emergencies
            updateNotificationCount();
        } else {
            // Use basic user data if stats fail
            const firstName = user.firstName || 'Responder';
            document.getElementById('responderName').textContent = `Dr. ${firstName}`;
            document.getElementById('avatarInitial').textContent = firstName.charAt(0).toUpperCase();
        }
    } catch (error) {
        console.error('Error loading profile:', error);
        const user = JSON.parse(localStorage.getItem('user') || '{}');
        const firstName = user.firstName || 'Responder';
        document.getElementById('responderName').textContent = `Dr. ${firstName}`;
        document.getElementById('avatarInitial').textContent = firstName.charAt(0).toUpperCase();
    }
}

// Update notification count
async function updateNotificationCount() {
    const token = localStorage.getItem('token');
    if (!token) return;

    try {
        const response = await fetch(`${API_BASE_URL}/responder/active-emergencies`, {
            headers: {
                'Authorization': `Bearer ${token}`,
                'Content-Type': 'application/json'
            }
        });

        if (response.ok) {
            const emergencies = await response.json();
            const count = emergencies.length;
            const notificationBadge = document.getElementById('notificationCount');
            
            if (count > 0) {
                notificationBadge.textContent = count;
                notificationBadge.style.display = 'inline-block';
            } else {
                notificationBadge.style.display = 'none';
            }
        }
    } catch (error) {
        console.error('Error updating notification count:', error);
    }
}

// Load active emergencies
async function loadActiveEmergencies() {
    const token = localStorage.getItem('token');
    if (!token) return;

    const alertsContainer = document.getElementById('activeAlerts');
    alertsContainer.innerHTML = '<div class="loading">Loading emergencies...</div>';

    try {
        const response = await fetch(`${API_BASE_URL}/responder/active-emergencies`, {
            headers: {
                'Authorization': `Bearer ${token}`,
                'Content-Type': 'application/json'
            }
        });

        if (response.ok) {
            const emergencies = await response.json();
            document.getElementById('alertsCount').textContent = `(${emergencies.length} available)`;
            
            // Update notification count
            const notificationBadge = document.getElementById('notificationCount');
            if (emergencies.length > 0) {
                notificationBadge.textContent = emergencies.length;
                notificationBadge.style.display = 'inline-block';
            } else {
                notificationBadge.style.display = 'none';
            }
            
            if (emergencies.length === 0) {
                alertsContainer.innerHTML = `
                    <div class="empty-alerts">
                        <div class="empty-alerts-icon">⚠</div>
                        <p>No active emergency alerts at the moment.</p>
                        <p style="font-size: 12px; margin-top: 10px;">New emergencies will appear here automatically.</p>
                    </div>
                `;
            } else {
                alertsContainer.innerHTML = emergencies.map(emergency => `
                    <div class="alert-card">
                        <div class="alert-header">
                            <div>
                                <span class="priority-badge ${emergency.priority.toLowerCase()}">${emergency.priority} PRIORITY</span>
                                <span class="time-ago">${emergency.minutesAgo} min ago</span>
                            </div>
                            <div class="payment-info">
                                <div class="payment-amount">KES ${emergency.payment.toFixed(0)}</div>
                                <div class="payment-label">Payment</div>
                            </div>
                        </div>
                        <div class="patient-name">${escapeHtml(emergency.patientName)}</div>
                        <div class="condition">${escapeHtml(emergency.description || 'No description provided')}</div>
                        <div class="alert-details">
                            <span class="location-info">Westlands, Nairobi</span>
                            <span class="distance-info">${calculateDistance(emergency.latitude, emergency.longitude)} km away</span>
                        </div>
                        <div class="alert-actions">
                            <button class="btn-accept" onclick="acceptEmergency(${emergency.id})">
                                <span>✓</span> Accept Job
                            </button>
                            <button class="btn-details" onclick="showDetails(${emergency.id})">Details</button>
                        </div>
                    </div>
                `).join('');
            }
        } else {
            alertsContainer.innerHTML = '<div class="empty-alerts"><p>Failed to load emergencies. Please try again.</p></div>';
        }
    } catch (error) {
        console.error('Error loading emergencies:', error);
        alertsContainer.innerHTML = '<div class="empty-alerts"><p>Error loading emergencies. Please check your connection.</p></div>';
    }
}

// Accept emergency
async function acceptEmergency(emergencyId) {
    const token = localStorage.getItem('token');
    if (!token) return;

    if (!confirm('Are you sure you want to accept this emergency?')) {
        return;
    }

    try {
        const response = await fetch(`${API_BASE_URL}/responder/accept-emergency/${emergencyId}`, {
            method: 'POST',
            headers: {
                'Authorization': `Bearer ${token}`,
                'Content-Type': 'application/json'
            }
        });

        if (response.ok) {
            const data = await response.json();
            showMessage('Emergency accepted successfully! The user has been notified.', 'success');
            loadActiveEmergencies();
            loadProfileData(); // Refresh stats
        } else {
            const error = await response.json();
            showMessage(error.error || 'Failed to accept emergency', 'error');
        }
    } catch (error) {
        console.error('Error accepting emergency:', error);
        showMessage('Network error. Please try again.', 'error');
    }
}

// Show details (placeholder)
function showDetails(emergencyId) {
    showMessage('Details feature coming soon', 'success');
}

// Load today's performance
async function loadTodayPerformance() {
    const token = localStorage.getItem('token');
    if (!token) return;

    const container = document.getElementById('performanceContent');
    container.innerHTML = '<div class="loading">Loading performance data...</div>';

    try {
        const response = await fetch(`${API_BASE_URL}/responder/today-performance`, {
            headers: {
                'Authorization': `Bearer ${token}`,
                'Content-Type': 'application/json'
            }
        });

        if (response.ok) {
            const performance = await response.json();
            container.innerHTML = `
                <div class="performance-card blue">
                    <div class="performance-value">${performance.jobsDone || 0}</div>
                    <div class="performance-label">Jobs Done</div>
                </div>
                <div class="performance-card green">
                    <div class="performance-value">KES ${(performance.earned || 0).toFixed(0)}</div>
                    <div class="performance-label">Earned</div>
                </div>
                <div class="performance-card purple">
                    <div class="performance-value">${performance.avgTime ? performance.avgTime.toFixed(1) : '0.0'} min</div>
                    <div class="performance-label">Avg Time</div>
                </div>
                <div class="performance-card yellow">
                    <div class="performance-value">${performance.rating ? performance.rating.toFixed(1) : 'N/A'}</div>
                    <div class="performance-label">Rating</div>
                </div>
            `;
        } else {
            container.innerHTML = '<div class="empty-alerts"><p>No performance data available for today.</p></div>';
        }
    } catch (error) {
        console.error('Error loading performance:', error);
        container.innerHTML = '<div class="empty-alerts"><p>Error loading performance data.</p></div>';
    }
}

// Load earnings
async function loadEarnings() {
    const token = localStorage.getItem('token');
    if (!token) return;

    const container = document.getElementById('earningsContent');
    container.innerHTML = '<div class="loading">Loading earnings...</div>';

    try {
        const response = await fetch(`${API_BASE_URL}/responder/earnings`, {
            headers: {
                'Authorization': `Bearer ${token}`,
                'Content-Type': 'application/json'
            }
        });

        if (response.ok) {
            const earnings = await response.json();
            const recentJobs = earnings.recentJobs || [];
            
            container.innerHTML = `
                <div class="earnings-header">
                    <div class="earnings-header-left">
                        <h3>Total Earnings</h3>
                        <div class="earnings-amount">KES ${(earnings.totalEarnings || 0).toFixed(0)}</div>
                        <div class="earnings-period">This month</div>
                        <button class="withdraw-btn" onclick="showMessage('Withdrawal feature coming soon', 'success')">
                            Withdraw to M-PESA
                        </button>
                    </div>
                    <div class="earnings-header-right">◉</div>
                </div>
                <div class="recent-jobs-section">
                    <div class="recent-jobs-header">
                        <h3>Recent Jobs</h3>
                    </div>
                    ${recentJobs.length === 0 ? 
                        '<div class="empty-alerts"><p>No recent jobs yet.</p></div>' :
                        recentJobs.map(job => `
                            <div class="job-item">
                                <div class="job-info">
                                    <div class="job-name">${escapeHtml(job.patientName)}</div>
                                    <div class="job-meta">${job.jobId} • ${job.hoursAgo}h ago</div>
                                </div>
                                <div class="job-amount">
                                    <div class="job-amount-value">KES ${job.amount.toFixed(0)}</div>
                                    <div class="job-status ${job.paymentStatus === 'PAID' ? 'paid' : 'completed'}">
                                        ${job.paymentStatus === 'PAID' ? '✓ Paid' : 'Completed'}
                                    </div>
                                </div>
                            </div>
                        `).join('')
                    }
                </div>
            `;
        } else {
            container.innerHTML = '<div class="empty-alerts"><p>No earnings data available.</p></div>';
        }
    } catch (error) {
        console.error('Error loading earnings:', error);
        container.innerHTML = '<div class="empty-alerts"><p>Error loading earnings data.</p></div>';
    }
}


// Calculate distance (simplified - in a real app, use actual location)
function calculateDistance(lat, lng) {
    // Simplified distance calculation
    // In a real app, you'd calculate based on responder's current location
    return (Math.random() * 5 + 1).toFixed(1);
}

// Show message
function showMessage(message, type = 'success') {
    const container = document.getElementById('messageContainer');
    if (!container) return;

    const messageDiv = document.createElement('div');
    messageDiv.className = `message ${type}`;
    messageDiv.textContent = message;

    container.appendChild(messageDiv);

    setTimeout(() => {
        messageDiv.remove();
    }, 5000);
}

// Escape HTML
function escapeHtml(text) {
    const div = document.createElement('div');
    div.textContent = text;
    return div.innerHTML;
}

// Handle logout
function handleLogout() {
    localStorage.removeItem('token');
    localStorage.removeItem('user');
    window.location.href = 'login.html';
}

