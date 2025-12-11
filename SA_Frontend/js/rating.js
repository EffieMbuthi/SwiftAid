// API Base URL
const API_BASE_URL = 'http://localhost:8080/api';

// Get JWT token from localStorage
function getToken() {
    const token = localStorage.getItem('token');
    if (!token) {
        window.location.href = 'login.html';
        return null;
    }
    return token;
}

// Get URL parameters
function getUrlParameter(name) {
    const urlParams = new URLSearchParams(window.location.search);
    return urlParams.get(name);
}

// Initialize rating page
document.addEventListener('DOMContentLoaded', function() {
    checkAuthentication();
    loadRatingData();
    // Only initialize star rating and form if we have assignment data
    const assignmentId = getUrlParameter('assignmentId');
    if (assignmentId) {
        initializeStarRating();
        initializeForm();
    }
});

// Check authentication
function checkAuthentication() {
    const token = localStorage.getItem('token');
    const user = JSON.parse(localStorage.getItem('user') || '{}');
    
    if (!token || user.role !== 'USER') {
        window.location.href = 'login.html';
        return;
    }
}

// Load rating data from URL parameters or localStorage
function loadRatingData() {
    const assignmentId = getUrlParameter('assignmentId') || localStorage.getItem('pendingRatingAssignmentId');
    const emergencyId = getUrlParameter('emergencyId') || localStorage.getItem('pendingRatingEmergencyId');
    const responderId = getUrlParameter('responderId') || localStorage.getItem('pendingRatingResponderId');
    
    if (!assignmentId) {
        // Try to get assignment ID from emergency status
        if (emergencyId) {
            loadAssignmentFromEmergency(emergencyId);
            return;
        }
        // If no rating data, show list of completed emergencies that can be rated
        loadCompletedEmergenciesForRating();
        return;
    }
    
    // Set form values
    document.getElementById('assignmentId').value = assignmentId;
    if (emergencyId) document.getElementById('emergencyId').value = emergencyId;
    if (responderId) document.getElementById('responderId').value = responderId;
    
    // Load responder and emergency info
    if (responderId && emergencyId) {
        loadResponderInfo(responderId, emergencyId);
    }
}

// Load completed emergencies that can be rated
async function loadCompletedEmergenciesForRating() {
    const token = getToken();
    if (!token) return;
    
    try {
        // Get all emergencies for the user
        const response = await fetch(`${API_BASE_URL}/emergency/my-emergencies`, {
            headers: {
                'Authorization': `Bearer ${token}`,
                'Content-Type': 'application/json'
            }
        });
        
        if (response.ok) {
            const emergencies = await response.json();
            const completedEmergencies = emergencies.filter(e => e.status === 'DONE' && e.assignmentId);
            
            if (completedEmergencies.length === 0) {
                // Show message and redirect
                showStatus('No completed emergencies to rate. Redirecting to dashboard...', 'info');
                setTimeout(() => {
                    window.location.href = 'dashboard.html';
                }, 3000);
                return;
            }
            
            // Show list of emergencies to rate
            displayEmergenciesToRate(completedEmergencies);
        } else {
            showStatus('Failed to load emergencies. Redirecting to dashboard...', 'error');
            setTimeout(() => {
                window.location.href = 'dashboard.html';
            }, 2000);
        }
    } catch (error) {
        console.error('Error loading emergencies:', error);
        showStatus('Error loading emergencies. Redirecting to dashboard...', 'error');
        setTimeout(() => {
            window.location.href = 'dashboard.html';
        }, 2000);
    }
}

// Display list of emergencies that can be rated
function displayEmergenciesToRate(emergencies) {
    const ratingCard = document.querySelector('.rating-card');
    if (!ratingCard) return;
    
    ratingCard.innerHTML = `
        <div class="rating-header">
            <h1>Rate Your Experience</h1>
            <p>Select an emergency to rate the responder</p>
        </div>
        <div class="emergencies-list" id="emergenciesList">
            ${emergencies.map(emergency => `
                <div class="emergency-item" onclick="selectEmergencyToRate(${emergency.id}, ${emergency.assignmentId}, ${emergency.responderId})">
                    <div class="emergency-info">
                        <h3>${escapeHtml(emergency.emergencyType || 'Emergency')}</h3>
                        <p><strong>Responder:</strong> ${escapeHtml(emergency.responderName || 'Unknown')}</p>
                        <p><strong>Completed:</strong> ${new Date(emergency.completedAt).toLocaleDateString()}</p>
                    </div>
                    <div class="rate-button">Rate →</div>
                </div>
            `).join('')}
        </div>
        <div class="rating-actions">
            <a href="dashboard.html" class="btn-skip">Back to Dashboard</a>
        </div>
    `;
}

// Select emergency to rate
function selectEmergencyToRate(emergencyId, assignmentId, responderId) {
    window.location.href = `rate-responder.html?assignmentId=${assignmentId}&emergencyId=${emergencyId}&responderId=${responderId}`;
}

// Escape HTML
function escapeHtml(text) {
    const div = document.createElement('div');
    div.textContent = text;
    return div.innerHTML;
}

// Load assignment ID from emergency status
async function loadAssignmentFromEmergency(emergencyId) {
    const token = getToken();
    if (!token) return;
    
    try {
        const response = await fetch(`${API_BASE_URL}/emergency/status/${emergencyId}`, {
            headers: {
                'Authorization': `Bearer ${token}`,
                'Content-Type': 'application/json'
            }
        });
        
        if (response.ok) {
            const status = await response.json();
            if (status.assignmentId && status.hasResponder) {
                document.getElementById('assignmentId').value = status.assignmentId;
                document.getElementById('emergencyId').value = emergencyId;
                document.getElementById('responderId').value = status.responderId || '';
                loadResponderInfo(status.responderId || '', emergencyId);
            } else {
                window.location.href = 'dashboard.html';
            }
        } else {
            window.location.href = 'dashboard.html';
        }
    } catch (error) {
        console.error('Error loading assignment:', error);
        window.location.href = 'dashboard.html';
    }
}

// Load responder information
async function loadResponderInfo(responderId, emergencyId) {
    const token = getToken();
    if (!token) return;

    try {
        // Get emergency info to show type and responder name
        const emergencyResponse = await fetch(`${API_BASE_URL}/emergency/status/${emergencyId}`, {
            headers: {
                'Authorization': `Bearer ${token}`,
                'Content-Type': 'application/json'
            }
        });

        if (emergencyResponse.ok) {
            const emergency = await emergencyResponse.json();
            if (emergency.responderName) {
                document.getElementById('responderName').textContent = emergency.responderName;
                document.getElementById('responderInitial').textContent = emergency.responderName.charAt(0).toUpperCase();
            }
            
            // Update emergency type if available
            // You could fetch emergency details to show type
        }
    } catch (error) {
        console.error('Error loading responder info:', error);
    }
}

// Initialize star rating
function initializeStarRating() {
    const stars = document.querySelectorAll('.star');
    const ratingInput = document.getElementById('rating');
    
    stars.forEach(star => {
        star.addEventListener('click', function() {
            const rating = parseInt(this.getAttribute('data-rating'));
            ratingInput.value = rating;
            
            // Update star display
            stars.forEach((s, index) => {
                if (index < rating) {
                    s.classList.add('selected');
                    s.classList.remove('active');
                } else {
                    s.classList.remove('selected', 'active');
                }
            });
            
            // Clear error
            document.getElementById('ratingError').textContent = '';
        });
        
        star.addEventListener('mouseenter', function() {
            const rating = parseInt(this.getAttribute('data-rating'));
            stars.forEach((s, index) => {
                if (index < rating) {
                    s.classList.add('active');
                } else {
                    s.classList.remove('active');
                }
            });
        });
    });
    
    // Remove active class on mouse leave
    document.querySelector('.star-rating').addEventListener('mouseleave', function() {
        const selectedRating = parseInt(ratingInput.value) || 0;
        stars.forEach((s, index) => {
            if (index < selectedRating) {
                s.classList.add('selected');
            } else {
                s.classList.remove('selected');
            }
            s.classList.remove('active');
        });
    });
}

// Initialize form submission
function initializeForm() {
    const form = document.getElementById('ratingForm');
    if (form) {
        form.addEventListener('submit', async function(e) {
            e.preventDefault();
            
            const token = getToken();
            if (!token) return;
            
            const rating = document.getElementById('rating').value;
            if (!rating) {
                document.getElementById('ratingError').textContent = 'Please select a rating';
                return;
            }
            
            const assignmentId = document.getElementById('assignmentId').value;
            const comment = document.getElementById('comment').value.trim();
            
            const submitBtn = document.getElementById('submitRatingBtn');
            submitBtn.disabled = true;
            submitBtn.textContent = 'Submitting...';
            
            hideStatus();
            
            try {
                const response = await fetch(`${API_BASE_URL}/reviews/submit`, {
                    method: 'POST',
                    headers: {
                        'Authorization': `Bearer ${token}`,
                        'Content-Type': 'application/json'
                    },
                    body: JSON.stringify({
                        assignmentId: parseInt(assignmentId),
                        emergencyId: parseInt(document.getElementById('emergencyId').value),
                        responderId: parseInt(document.getElementById('responderId').value),
                        rating: parseInt(rating),
                        comment: comment || null
                    })
                });
                
                const data = await response.json();
                
                if (response.ok) {
                    showStatus('Thank you for your feedback!', 'success');
                    
                    // Clear pending rating data
                    localStorage.removeItem('pendingRatingAssignmentId');
                    localStorage.removeItem('pendingRatingEmergencyId');
                    localStorage.removeItem('pendingRatingResponderId');
                    
                    // Redirect to dashboard after 2 seconds
                    setTimeout(() => {
                        window.location.href = 'dashboard.html';
                    }, 2000);
                } else {
                    showStatus(data.error || 'Failed to submit rating. Please try again.', 'error');
                    submitBtn.disabled = false;
                    submitBtn.textContent = 'Submit Rating';
                }
            } catch (error) {
                console.error('Error submitting rating:', error);
                showStatus('Network error. Please check your connection and try again.', 'error');
                submitBtn.disabled = false;
                submitBtn.textContent = 'Submit Rating';
            }
        });
    }
}

// Show status message
function showStatus(message, type = 'success') {
    const statusDiv = document.getElementById('ratingStatus');
    statusDiv.textContent = message;
    statusDiv.className = `rating-status ${type}`;
    statusDiv.style.display = 'block';
    statusDiv.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
}

// Hide status message
function hideStatus() {
    const statusDiv = document.getElementById('ratingStatus');
    statusDiv.style.display = 'none';
}

