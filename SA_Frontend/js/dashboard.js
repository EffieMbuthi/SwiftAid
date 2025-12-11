// API Base URL
const API_BASE_URL = 'http://localhost:8080/api';

// Global variables
let currentLocation = null;
let locationError = null;
let editingContactId = null;
let currentEmergencyId = null;
let emergencyStatusInterval = null;

// Initialize dashboard
document.addEventListener('DOMContentLoaded', function() {
    checkAuthentication();
    loadUserData();
    initializeEventListeners();
    requestLocation();
    updateQuickStats();
    checkForActiveEmergency();
});

// Check if user is authenticated
function checkAuthentication() {
    const token = localStorage.getItem('token');
    if (!token) {
        window.location.href = 'login.html';
        return;
    }
}

// Load user data and display welcome message
function loadUserData() {
    const userStr = localStorage.getItem('user');
    if (userStr) {
        try {
            const user = JSON.parse(userStr);
            const firstName = user.firstName || 'User';
            document.getElementById('welcomeMessage').textContent = `Welcome, ${firstName}!`;
        } catch (e) {
            console.error('Error parsing user data:', e);
        }
    }
}

// Initialize event listeners
function initializeEventListeners() {
    // Navigation
    document.getElementById('navDashboard').addEventListener('click', () => showView('dashboard'));
    document.getElementById('navContacts').addEventListener('click', () => showView('contacts'));

    // SOS Button
    const sosButton = document.getElementById('sosButton');
    if (sosButton) {
        sosButton.addEventListener('click', openEmergencyModal);
    }

    // Close tracking button
    const closeTrackingBtn = document.getElementById('closeTrackingBtn');
    if (closeTrackingBtn) {
        closeTrackingBtn.addEventListener('click', closeTrackingView);
    }

    // Emergency type selection - trigger location request
    const emergencyTypeOptions = document.querySelectorAll('.emergency-type-option');
    emergencyTypeOptions.forEach(option => {
        const radio = option.querySelector('input[type="radio"]');
        if (radio) {
            radio.addEventListener('change', function() {
                if (this.checked) {
                    handleEmergencyTypeSelection(this.value);
                }
            });
        }
    });

    // Emergency Modal
    const closeModal = document.getElementById('closeModal');
    const cancelBtn = document.getElementById('cancelBtn');
    const modal = document.getElementById('emergencyModal');

    if (closeModal) {
        closeModal.addEventListener('click', closeEmergencyModal);
    }

    if (cancelBtn) {
        cancelBtn.addEventListener('click', closeEmergencyModal);
    }

    if (modal) {
        modal.addEventListener('click', function(e) {
            if (e.target === modal) {
                closeEmergencyModal();
            }
        });
    }

    // Emergency type radio buttons
    const emergencyTypeInputs = document.querySelectorAll('input[name="emergencyType"]');
    emergencyTypeInputs.forEach(input => {
        input.addEventListener('change', function() {
            const descriptionGroup = document.getElementById('descriptionGroup');
            // Show description field for "other" type only
            if (this.value === 'other') {
                descriptionGroup.style.display = 'block';
                document.getElementById('description').required = true;
            } else {
                descriptionGroup.style.display = 'none';
                document.getElementById('description').required = false;
                document.getElementById('description').value = '';
            }
        });
    });

    // Emergency form submission
    const emergencyForm = document.getElementById('emergencyForm');
    if (emergencyForm) {
        emergencyForm.addEventListener('submit', handleEmergencySubmit);
    }

    // Contacts
    document.getElementById('addContactBtn').addEventListener('click', openContactForm);
    document.getElementById('closeContactModal').addEventListener('click', closeContactForm);
    document.getElementById('cancelContactBtn').addEventListener('click', closeContactForm);
    document.getElementById('contactForm').addEventListener('submit', handleContactFormSubmit);

    // Logout
    document.getElementById('logoutBtn').addEventListener('click', handleLogout);
}

// Show specific view
function showView(viewName) {
    // Update navigation
    document.querySelectorAll('.nav-item').forEach(item => {
        item.classList.remove('active');
    });

    if (viewName === 'dashboard') {
        document.getElementById('navDashboard').classList.add('active');
        document.getElementById('dashboardView').classList.add('active');
        document.getElementById('contactsView').classList.remove('active');
    } else if (viewName === 'contacts') {
        document.getElementById('navContacts').classList.add('active');
        document.getElementById('dashboardView').classList.remove('active');
        document.getElementById('contactsView').classList.add('active');
        loadContacts();
    }
}

// Update quick stats
async function updateQuickStats() {
    const token = localStorage.getItem('token');
    if (!token) return;

    try {
        // Get user's emergencies to calculate response time
        const response = await fetch(`${API_BASE_URL}/emergency/my-emergencies`, {
            method: 'GET',
            headers: {
                'Authorization': `Bearer ${token}`,
                'Content-Type': 'application/json'
            }
        });

        if (response.ok) {
            const emergencies = await response.json();
            
            // Filter only completed emergencies (status = DONE) that have a completedAt timestamp
            const completedEmergencies = emergencies.filter(e => 
                e.status === 'DONE' && e.completedAt
            );
            
            if (completedEmergencies.length > 0) {
                // Calculate average response time from creation to completion
                const responseTimes = completedEmergencies.map(e => {
                    const created = new Date(e.createdAt);
                    const completed = new Date(e.completedAt);
                    return (completed - created) / 1000 / 60; // minutes
                });

                const avgTime = responseTimes.reduce((a, b) => a + b, 0) / responseTimes.length;
                document.getElementById('responseTime').textContent = avgTime.toFixed(1) + ' min';
            } else {
                document.getElementById('responseTime').textContent = 'N/A';
            }
        }
    } catch (error) {
        console.error('Error updating stats:', error);
        document.getElementById('responseTime').textContent = 'N/A';
    }
}

// Request user location
function requestLocation(callback) {
    if (!navigator.geolocation) {
        showMessage('Geolocation is not supported by your browser.', 'error');
        if (callback) callback(false);
        return;
    }

    const options = {
        enableHighAccuracy: true,
        timeout: 10000,
        maximumAge: 0
    };

    navigator.geolocation.getCurrentPosition(
        function(position) {
            currentLocation = {
                latitude: position.coords.latitude,
                longitude: position.coords.longitude
            };
            locationError = null;
            console.log('Location obtained:', currentLocation);
            if (callback) callback(true);
        },
        function(error) {
            locationError = error;
            console.warn('Location error:', error);
            if (callback) callback(false);
        },
        options
    );
}

// Handle emergency type selection
async function handleEmergencyTypeSelection(emergencyType) {
    // Show location preview section
    const locationSection = document.getElementById('locationPreviewSection');
    if (locationSection) {
        locationSection.style.display = 'block';
    }

    // Update status
    const locationStatus = document.getElementById('locationStatus');
    if (locationStatus) {
        locationStatus.innerHTML = '<span class="status-loading">Getting your location...</span>';
    }

    // Hide address and map initially
    const locationAddress = document.getElementById('locationAddress');
    const locationMapPreview = document.getElementById('locationMapPreview');
    if (locationAddress) locationAddress.innerHTML = '';
    if (locationMapPreview) locationMapPreview.innerHTML = '';

    // Request location immediately
    if (!currentLocation) {
        requestLocation((success) => {
            if (success && currentLocation) {
                showLocationPreview();
            } else {
                showLocationError();
            }
        });
    } else {
        // Location already available
        showLocationPreview();
    }
}

// Show location preview with map and address
async function showLocationPreview() {
    if (!currentLocation) {
        showLocationError();
        return;
    }

    const locationStatus = document.getElementById('locationStatus');
    const locationAddress = document.getElementById('locationAddress');
    const locationMapPreview = document.getElementById('locationMapPreview');

    // Update status
    if (locationStatus) {
        locationStatus.innerHTML = '<span class="status-success">✓ Location found</span>';
    }

    // Get address using reverse geocoding (using OpenStreetMap Nominatim API)
    try {
        const address = await getAddressFromCoordinates(currentLocation.latitude, currentLocation.longitude);
        if (locationAddress) {
            locationAddress.innerHTML = `
                <div class="address-display">
                    <strong>📍 ${address}</strong>
                    <div class="coordinates-display">${currentLocation.latitude.toFixed(6)}, ${currentLocation.longitude.toFixed(6)}</div>
                </div>
            `;
        }
    } catch (error) {
        console.error('Error getting address:', error);
        if (locationAddress) {
            locationAddress.innerHTML = `
                <div class="address-display">
                    <strong>📍 Location:</strong>
                    <div class="coordinates-display">${currentLocation.latitude.toFixed(6)}, ${currentLocation.longitude.toFixed(6)}</div>
                </div>
            `;
        }
    }

    // Show map preview
    if (locationMapPreview) {
        showMapPreview(currentLocation.latitude, currentLocation.longitude);
    }
}

// Get address from coordinates using OpenStreetMap Nominatim
async function getAddressFromCoordinates(lat, lng) {
    try {
        const response = await fetch(
            `https://nominatim.openstreetmap.org/reverse?format=json&lat=${lat}&lon=${lng}&zoom=18&addressdetails=1`,
            {
                headers: {
                    'User-Agent': 'SwiftAid Emergency App'
                }
            }
        );
        
        if (response.ok) {
            const data = await response.json();
            if (data.address) {
                // Build a readable address
                const addr = data.address;
                const parts = [];
                if (addr.road) parts.push(addr.road);
                if (addr.suburb || addr.neighbourhood) parts.push(addr.suburb || addr.neighbourhood);
                if (addr.city || addr.town || addr.village) parts.push(addr.city || addr.town || addr.village);
                if (addr.county) parts.push(addr.county);
                
                return parts.length > 0 ? parts.join(', ') : data.display_name || 'Location identified';
            }
            return data.display_name || 'Location identified';
        }
        return 'Location identified';
    } catch (error) {
        console.error('Reverse geocoding error:', error);
        return 'Location identified';
    }
}

// Show map preview in modal
function showMapPreview(lat, lng) {
    const locationMapPreview = document.getElementById('locationMapPreview');
    if (!locationMapPreview) return;

    // Nairobi to Thika bounds
    const nairobiThikaBounds = {
        minLat: -1.35,
        maxLat: -1.00,
        minLng: 36.70,
        maxLng: 37.15
    };

    // Constrain location to bounds
    const constrainedLat = Math.max(nairobiThikaBounds.minLat, Math.min(nairobiThikaBounds.maxLat, lat));
    const constrainedLng = Math.max(nairobiThikaBounds.minLng, Math.min(nairobiThikaBounds.maxLng, lng));

    // Use bounding box for Nairobi-Thika area
    const bbox = `${nairobiThikaBounds.minLng},${nairobiThikaBounds.minLat},${nairobiThikaBounds.maxLng},${nairobiThikaBounds.maxLat}`;

    locationMapPreview.innerHTML = `
        <div class="map-preview-container">
            <iframe
                width="100%"
                height="200"
                style="border:0; border-radius: 8px;"
                loading="lazy"
                allowfullscreen
                src="https://www.openstreetmap.org/export/embed.html?bbox=${bbox}&layer=mapnik&marker=${constrainedLat},${constrainedLng}">
            </iframe>
        </div>
    `;
}

// Show location error
function showLocationError() {
    const locationStatus = document.getElementById('locationStatus');
    const locationAddress = document.getElementById('locationAddress');
    
    if (locationStatus) {
        locationStatus.innerHTML = '<span class="status-error">⚠ Location access denied</span>';
    }
    
    if (locationAddress) {
        const selectedType = document.querySelector('input[name="emergencyType"]:checked')?.value || '';
        locationAddress.innerHTML = `
            <div class="address-display error">
                <p>Please enable location access to continue. Your location is required for emergency services.</p>
                <button class="btn btn-primary" id="retryLocationBtn" style="margin-top: 10px;">
                    Try Again
                </button>
            </div>
        `;
        
        // Add event listener to retry button
        const retryBtn = document.getElementById('retryLocationBtn');
        if (retryBtn) {
            retryBtn.addEventListener('click', function() {
                requestLocation((success) => {
                    if (success && currentLocation) {
                        showLocationPreview();
                    } else {
                        showLocationError();
                    }
                });
            });
        }
    }
}

// Open emergency modal
function openEmergencyModal() {
    const modal = document.getElementById('emergencyModal');
    if (modal) {
        modal.classList.add('show');
        document.body.style.overflow = 'hidden';
        
        // Hide location preview section initially
        const locationSection = document.getElementById('locationPreviewSection');
        if (locationSection) {
            locationSection.style.display = 'none';
        }
    }
}

// Close emergency modal
function closeEmergencyModal() {
    const modal = document.getElementById('emergencyModal');
    if (modal) {
        modal.classList.remove('show');
        document.body.style.overflow = '';
        
        const form = document.getElementById('emergencyForm');
        if (form) {
            form.reset();
            document.getElementById('descriptionGroup').style.display = 'none';
        }
        
        // Hide location preview section
        const locationSection = document.getElementById('locationPreviewSection');
        if (locationSection) {
            locationSection.style.display = 'none';
        }
    }
}

// Handle emergency form submission
async function handleEmergencySubmit(e) {
    e.preventDefault();
    clearEmergencyErrors();

    const emergencyType = document.querySelector('input[name="emergencyType"]:checked');
    if (!emergencyType) {
        showMessage('Please select an emergency type.', 'error');
        return;
    }

    const description = document.getElementById('description').value.trim();
    if (emergencyType.value === 'other' && !description) {
        showError('description', 'Please describe the emergency situation.');
        return;
    }

    if (!currentLocation) {
        showMessage('Location is required. Please allow location access and try again.', 'error');
        requestLocation();
        return;
    }

    const loadingOverlay = document.getElementById('loadingOverlay');
    if (loadingOverlay) {
        loadingOverlay.style.display = 'flex';
    }

    const submitBtn = document.getElementById('submitEmergencyBtn');
    if (submitBtn) {
        submitBtn.disabled = true;
    }

    try {
        const token = localStorage.getItem('token');
        if (!token) {
            throw new Error('Not authenticated. Please login again.');
        }

        const requestData = {
            emergencyType: emergencyType.value,
            description: description || null,
            latitude: currentLocation.latitude,
            longitude: currentLocation.longitude
        };

        const response = await fetch(`${API_BASE_URL}/emergency/create`, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                'Authorization': `Bearer ${token}`
            },
            body: JSON.stringify(requestData)
        });

        const data = await response.json();

        if (response.ok) {
            showMessage('Emergency alert sent successfully! Help is on the way.', 'success');
            closeEmergencyModal();
            updateQuickStats();
            // Show map view with emergency tracking
            showEmergencyMapView(data.id, currentLocation.latitude, currentLocation.longitude);
        } else {
            showMessage(data.error || 'Failed to send emergency alert.', 'error');
        }
    } catch (error) {
        console.error('Emergency submission error:', error);
        showMessage('Failed to send emergency alert. Please try again.', 'error');
    } finally {
        if (loadingOverlay) {
            loadingOverlay.style.display = 'none';
        }
        if (submitBtn) {
            submitBtn.disabled = false;
        }
    }
}

// Load contacts
async function loadContacts() {
    const token = localStorage.getItem('token');
    if (!token) return;

    const contactsList = document.getElementById('contactsList');
    contactsList.innerHTML = '<div class="loading">Loading contacts...</div>';

    try {
        const response = await fetch(`${API_BASE_URL}/contacts`, {
            method: 'GET',
            headers: {
                'Authorization': `Bearer ${token}`,
                'Content-Type': 'application/json'
            }
        });

        if (response.status === 401 || response.status === 403) {
            handleLogout();
            return;
        }

        if (!response.ok) {
            const error = await response.json();
            contactsList.innerHTML = '<div class="empty-contacts"><div class="empty-contacts-icon">📞</div><p>Failed to load contacts</p></div>';
            return;
        }

        const contacts = await response.json();
        displayContacts(contacts);
    } catch (error) {
        console.error('Error loading contacts:', error);
        contactsList.innerHTML = '<div class="empty-contacts"><div class="empty-contacts-icon">📞</div><p>Error loading contacts. Please try again.</p></div>';
    }
}

// Display contacts
function displayContacts(contacts) {
    const contactsList = document.getElementById('contactsList');

    if (contacts.length === 0) {
        contactsList.innerHTML = `
            <div class="empty-contacts">
                <div class="empty-contacts-icon">☎</div>
                <p>No emergency contacts yet. Click "+ New Contact" to add your first contact.</p>
            </div>
        `;
        return;
    }

    contactsList.innerHTML = contacts.map(contact => `
        <div class="contact-item" data-id="${contact.id}">
            <div class="contact-info">
                <div class="contact-name">${escapeHtml(contact.fullName)}</div>
                <div class="contact-details">
                    <span class="contact-phone">${escapeHtml(contact.phone)}</span>
                    ${contact.email ? `<span class="contact-email">${escapeHtml(contact.email)}</span>` : ''}
                    ${contact.relationship ? `<span class="contact-relationship">${escapeHtml(contact.relationship)}</span>` : ''}
                </div>
            </div>
            <div class="contact-actions">
                <button class="btn-edit" onclick="editContact(${contact.id})">Edit</button>
                <button class="btn-delete" onclick="deleteContact(${contact.id})">Delete</button>
            </div>
        </div>
    `).join('');
}

// Open contact form
function openContactForm() {
    editingContactId = null;
    document.getElementById('contactForm').reset();
    document.getElementById('contactId').value = '';
    document.getElementById('contactFormTitle').textContent = 'Add New Contact';
    document.getElementById('submitContactBtn').textContent = 'Save Contact';
    document.getElementById('contactFormModal').classList.add('show');
    document.body.style.overflow = 'hidden';
}

// Close contact form
function closeContactForm() {
    document.getElementById('contactFormModal').classList.remove('show');
    document.body.style.overflow = '';
    editingContactId = null;
    document.getElementById('contactForm').reset();
    clearContactErrors();
}

// Edit contact
async function editContact(id) {
    const token = localStorage.getItem('token');
    if (!token) return;

    try {
        const response = await fetch(`${API_BASE_URL}/contacts`, {
            method: 'GET',
            headers: {
                'Authorization': `Bearer ${token}`,
                'Content-Type': 'application/json'
            }
        });

        if (!response.ok) {
            showMessage('Failed to load contact for editing', 'error');
            return;
        }

        const contacts = await response.json();
        const contact = contacts.find(c => c.id === id);

        if (!contact) {
            showMessage('Contact not found', 'error');
            return;
        }

        editingContactId = id;
        document.getElementById('contactId').value = contact.id;
        document.getElementById('fullName').value = contact.fullName;
        document.getElementById('phone').value = contact.phone;
        document.getElementById('email').value = contact.email || '';
        document.getElementById('relationship').value = contact.relationship || '';

        document.getElementById('contactFormTitle').textContent = 'Edit Contact';
        document.getElementById('submitContactBtn').textContent = 'Update Contact';
        document.getElementById('contactFormModal').classList.add('show');
        document.body.style.overflow = 'hidden';
    } catch (error) {
        console.error('Error loading contact:', error);
        showMessage('Failed to load contact for editing', 'error');
    }
}

// Handle contact form submission
async function handleContactFormSubmit(e) {
    e.preventDefault();
    clearContactErrors();

    const token = localStorage.getItem('token');
    if (!token) return;

    const contactId = document.getElementById('contactId').value;
    const formData = {
        fullName: document.getElementById('fullName').value.trim(),
        phone: document.getElementById('phone').value.trim(),
        email: document.getElementById('email').value.trim() || null,
        relationship: document.getElementById('relationship').value.trim() || null
    };

    // Validation
    if (!formData.fullName || formData.fullName.length < 2) {
        showContactError('fullName', 'Full name must be at least 2 characters long.');
        return;
    }

    if (!formData.phone) {
        showContactError('phone', 'Phone number is required.');
        return;
    }

    if (formData.email && !isValidEmail(formData.email)) {
        showContactError('email', 'Invalid email format.');
        return;
    }

    const submitBtn = document.getElementById('submitContactBtn');
    submitBtn.disabled = true;
    submitBtn.textContent = contactId ? 'Updating...' : 'Adding...';

    try {
        const url = contactId 
            ? `${API_BASE_URL}/contacts/${contactId}`
            : `${API_BASE_URL}/contacts`;
        
        const method = contactId ? 'PUT' : 'POST';

        const response = await fetch(url, {
            method: method,
            headers: {
                'Authorization': `Bearer ${token}`,
                'Content-Type': 'application/json'
            },
            body: JSON.stringify(formData)
        });

        if (response.status === 401 || response.status === 403) {
            handleLogout();
            return;
        }

        const data = await response.json();

        if (response.ok) {
            showMessage(contactId ? 'Contact updated successfully!' : 'Contact added successfully!', 'success');
            closeContactForm();
            loadContacts();
        } else {
            if (data.error) {
                showMessage(data.error, 'error');
            } else if (typeof data === 'object') {
                Object.keys(data).forEach(key => {
                    showContactError(key, data[key]);
                });
            }
        }
    } catch (error) {
        console.error('Error saving contact:', error);
        showMessage('Network error. Please check if the backend server is running.', 'error');
    } finally {
        submitBtn.disabled = false;
        submitBtn.textContent = contactId ? 'Update Contact' : 'Save Contact';
    }
}

// Delete contact
async function deleteContact(id) {
    if (!confirm('Are you sure you want to delete this contact?')) {
        return;
    }

    const token = localStorage.getItem('token');
    if (!token) return;

    try {
        const response = await fetch(`${API_BASE_URL}/contacts/${id}`, {
            method: 'DELETE',
            headers: {
                'Authorization': `Bearer ${token}`,
                'Content-Type': 'application/json'
            }
        });

        if (response.status === 401 || response.status === 403) {
            handleLogout();
            return;
        }

        if (response.ok) {
            showMessage('Contact deleted successfully!', 'success');
            loadContacts();
        } else {
            const error = await response.json();
            showMessage(error.error || 'Failed to delete contact', 'error');
        }
    } catch (error) {
        console.error('Error deleting contact:', error);
        showMessage('Network error. Please try again.', 'error');
    }
}

// Utility functions
function clearEmergencyErrors() {
    const errorElements = document.querySelectorAll('#emergencyForm .error-message');
    errorElements.forEach(el => {
        el.textContent = '';
        el.style.display = 'none';
    });
}

function clearContactErrors() {
    const errorElements = document.querySelectorAll('#contactForm .error-message');
    errorElements.forEach(el => {
        el.textContent = '';
        el.style.display = 'none';
    });
}

function showError(fieldId, message) {
    const errorElement = document.getElementById(fieldId + 'Error');
    if (errorElement) {
        errorElement.textContent = message;
        errorElement.style.display = 'block';
    }
}

function showContactError(fieldId, message) {
    const errorElement = document.getElementById(fieldId + 'Error');
    if (errorElement) {
        errorElement.textContent = message;
        errorElement.style.display = 'block';
    }
    const inputElement = document.getElementById(fieldId);
    if (inputElement) {
        inputElement.classList.add('error');
    }
}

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

function isValidEmail(email) {
    const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
    return emailRegex.test(email);
}

function escapeHtml(text) {
    const div = document.createElement('div');
    div.textContent = text;
    return div.innerHTML;
}

// Show emergency map view
function showEmergencyMapView(emergencyId, userLat, userLng) {
    currentEmergencyId = emergencyId;
    
    // Hide SOS button, show tracking view
    document.getElementById('sosCard').style.display = 'none';
    document.getElementById('emergencyTrackingView').style.display = 'block';
    
    // Initialize map
    initializeMap(userLat, userLng);
    
    // Start polling for responder assignment
    startEmergencyStatusPolling(emergencyId);
}

// Initialize map with user location (Nairobi to Thika bounds)
function initializeMap(userLat, userLng) {
    const mapContainer = document.getElementById('emergencyMap');
    
    // Nairobi to Thika bounds
    // Nairobi: approximately -1.2921, 36.8219
    // Thika: approximately -1.0332, 37.0694
    // Bounding box: minLng, minLat, maxLng, maxLat
    const nairobiThikaBounds = {
        minLat: -1.35,  // South boundary (slightly below Nairobi)
        maxLat: -1.00,  // North boundary (slightly above Thika)
        minLng: 36.70,  // West boundary
        maxLng: 37.15   // East boundary (slightly east of Thika)
    };
    
    // Constrain user location to bounds if outside
    const constrainedLat = Math.max(nairobiThikaBounds.minLat, Math.min(nairobiThikaBounds.maxLat, userLat));
    const constrainedLng = Math.max(nairobiThikaBounds.minLng, Math.min(nairobiThikaBounds.maxLng, userLng));
    
    // Calculate appropriate zoom level to show the area
    // Use a bounding box that shows Nairobi to Thika area
    const bbox = `${nairobiThikaBounds.minLng},${nairobiThikaBounds.minLat},${nairobiThikaBounds.maxLng},${nairobiThikaBounds.maxLat}`;
    
    mapContainer.innerHTML = `
        <div style="width: 100%; height: 100%; position: relative;">
            <iframe
                width="100%"
                height="100%"
                style="border:0"
                loading="lazy"
                allowfullscreen
                src="https://www.openstreetmap.org/export/embed.html?bbox=${bbox}&layer=mapnik&marker=${constrainedLat},${constrainedLng}">
            </iframe>
            <div style="position: absolute; bottom: 10px; left: 10px; background: white; padding: 8px 12px; border-radius: 4px; box-shadow: 0 2px 4px rgba(0,0,0,0.2); font-size: 12px;">
                <strong>Your Location:</strong> ${constrainedLat.toFixed(6)}, ${constrainedLng.toFixed(6)}
            </div>
        </div>
    `;
    
    console.log('Map initialized at:', constrainedLat, constrainedLng, 'within Nairobi-Thika bounds');
}

// Start polling for emergency status
function startEmergencyStatusPolling(emergencyId) {
    // Poll immediately
    checkEmergencyStatus(emergencyId);
    
    // Then poll every 5 seconds
    emergencyStatusInterval = setInterval(() => {
        checkEmergencyStatus(emergencyId);
    }, 5000);
}

// Check emergency status and update UI
async function checkEmergencyStatus(emergencyId) {
    const token = localStorage.getItem('token');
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
            updateEmergencyTrackingUI(status);
            
            // Stop polling if emergency is done
            if (status.status === 'DONE') {
                stopEmergencyStatusPolling();
            }
        }
    } catch (error) {
        console.error('Error checking emergency status:', error);
    }
}

// Update emergency tracking UI
function updateEmergencyTrackingUI(status) {
    // Update status badge
    const statusBadge = document.getElementById('trackingStatusBadge');
    const statusText = document.getElementById('trackingStatusText');
    
    if (status.hasResponder) {
        statusBadge.className = 'status-badge assigned';
        statusText.textContent = 'Responder on the way';
        
        // Show responder info
        document.getElementById('responderInfo').style.display = 'block';
        document.getElementById('responderName').textContent = status.responderName || 'Unknown';
        document.getElementById('responderPhone').textContent = status.responderPhone || 'Not available';
        document.getElementById('responderEmail').textContent = status.responderEmail || 'Not available';
        
        // Show responder legend
        document.getElementById('responderLegend').style.display = 'flex';
        
        // Update map (always call to ensure Nairobi-Thika bounds are applied)
        updateMapWithResponderLocation(
            status.latitude, 
            status.longitude,
            status.responderLatitude,
            status.responderLongitude
        );
    } else {
        statusBadge.className = 'status-badge waiting';
        statusText.textContent = 'Waiting for responder...';
        document.getElementById('responderInfo').style.display = 'none';
        document.getElementById('responderLegend').style.display = 'none';
    }
    
    // Update status based on emergency status
    if (status.status === 'IN_PROGRESS') {
        statusText.textContent = 'Responder on the way';
    } else if (status.status === 'DONE') {
        statusBadge.className = 'status-badge completed';
        statusText.textContent = 'Emergency resolved';
        stopEmergencyStatusPolling();
        // Check if rating is needed
        checkAndShowRating(status);
    }
}

// Check if rating is needed and show rating page
async function checkAndShowRating(status) {
    const token = localStorage.getItem('token');
    if (!token) return;
    
    // Check if review already exists for this assignment
    if (status.assignmentId) {
        try {
            const reviewCheck = await fetch(`${API_BASE_URL}/reviews/check/${status.assignmentId}`, {
                headers: {
                    'Authorization': `Bearer ${token}`,
                    'Content-Type': 'application/json'
                }
            });
            
            if (reviewCheck.ok) {
                const reviewData = await reviewCheck.json();
                if (reviewData.exists) {
                    // Review already submitted, don't show rating page
                    return;
                }
            }
        } catch (error) {
            console.error('Error checking review:', error);
        }
    }
    
    // Show rating page if assignment ID is available
    if (status.assignmentId && status.hasResponder && status.responderId) {
        // Redirect to rating page after a short delay
        setTimeout(() => {
            window.location.href = `rate-responder.html?assignmentId=${status.assignmentId}&emergencyId=${status.id}&responderId=${status.responderId}`;
        }, 3000);
    }
}

// Update map with responder location (constrained to Nairobi-Thika bounds)
function updateMapWithResponderLocation(userLat, userLng, responderLat, responderLng) {
    const mapContainer = document.getElementById('emergencyMap');
    
    // Nairobi to Thika bounds
    const nairobiThikaBounds = {
        minLat: -1.35,
        maxLat: -1.00,
        minLng: 36.70,
        maxLng: 37.15
    };
    
    // Constrain locations to bounds
    const constrainedUserLat = Math.max(nairobiThikaBounds.minLat, Math.min(nairobiThikaBounds.maxLat, userLat));
    const constrainedUserLng = Math.max(nairobiThikaBounds.minLng, Math.min(nairobiThikaBounds.maxLng, userLng));
    const constrainedResponderLat = responderLat ? Math.max(nairobiThikaBounds.minLat, Math.min(nairobiThikaBounds.maxLat, responderLat)) : null;
    const constrainedResponderLng = responderLng ? Math.max(nairobiThikaBounds.minLng, Math.min(nairobiThikaBounds.maxLng, responderLng)) : null;
    
    // Calculate bounds to show both locations, but constrained to Nairobi-Thika area
    let minLat, maxLat, minLng, maxLng;
    
    if (constrainedResponderLat && constrainedResponderLng) {
        // Both locations available - show both with padding
        minLat = Math.max(nairobiThikaBounds.minLat, Math.min(constrainedUserLat, constrainedResponderLat) - 0.05);
        maxLat = Math.min(nairobiThikaBounds.maxLat, Math.max(constrainedUserLat, constrainedResponderLat) + 0.05);
        minLng = Math.max(nairobiThikaBounds.minLng, Math.min(constrainedUserLng, constrainedResponderLng) - 0.05);
        maxLng = Math.min(nairobiThikaBounds.maxLng, Math.max(constrainedUserLng, constrainedResponderLng) + 0.05);
    } else {
        // Only user location - use full Nairobi-Thika bounds
        minLat = nairobiThikaBounds.minLat;
        maxLat = nairobiThikaBounds.maxLat;
        minLng = nairobiThikaBounds.minLng;
        maxLng = nairobiThikaBounds.maxLng;
    }
    
    const bbox = `${minLng},${minLat},${maxLng},${maxLat}`;
    
    // Build marker string
    let markers = `marker=${constrainedUserLat},${constrainedUserLng}`;
    if (constrainedResponderLat && constrainedResponderLng) {
        markers += `&marker=${constrainedResponderLat},${constrainedResponderLng}`;
    }
    
    mapContainer.innerHTML = `
        <div style="width: 100%; height: 100%; position: relative;">
            <iframe
                width="100%"
                height="100%"
                style="border:0"
                loading="lazy"
                allowfullscreen
                src="https://www.openstreetmap.org/export/embed.html?bbox=${bbox}&layer=mapnik&${markers}">
            </iframe>
            <div style="position: absolute; bottom: 10px; left: 10px; background: white; padding: 8px 12px; border-radius: 4px; box-shadow: 0 2px 4px rgba(0,0,0,0.2); font-size: 12px;">
                <div><strong>Your Location:</strong> ${constrainedUserLat.toFixed(6)}, ${constrainedUserLng.toFixed(6)}</div>
                ${constrainedResponderLat && constrainedResponderLng ? 
                    `<div style="margin-top: 4px;"><strong>Responder:</strong> ${constrainedResponderLat.toFixed(6)}, ${constrainedResponderLng.toFixed(6)}</div>` : 
                    '<div style="margin-top: 4px; color: #999;">Responder location updating...</div>'
                }
            </div>
        </div>
    `;
}

// Stop polling
function stopEmergencyStatusPolling() {
    if (emergencyStatusInterval) {
        clearInterval(emergencyStatusInterval);
        emergencyStatusInterval = null;
    }
}

// Close tracking view
function closeTrackingView() {
    if (confirm('Are you sure you want to close the emergency tracking? You can still check your emergencies later.')) {
        document.getElementById('emergencyTrackingView').style.display = 'none';
        document.getElementById('sosCard').style.display = 'block';
        stopEmergencyStatusPolling();
        currentEmergencyId = null;
    }
}

// Check for active emergency on page load
async function checkForActiveEmergency() {
    const token = localStorage.getItem('token');
    if (!token) return;

    try {
        const response = await fetch(`${API_BASE_URL}/emergency/my-emergencies`, {
            headers: {
                'Authorization': `Bearer ${token}`,
                'Content-Type': 'application/json'
            }
        });

        if (response.ok) {
            const emergencies = await response.json();
            // Find the most recent IN_PROGRESS or PENDING emergency
            const activeEmergency = emergencies
                .filter(e => e.status === 'PENDING' || e.status === 'IN_PROGRESS')
                .sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt))[0];
            
            if (activeEmergency) {
                currentEmergencyId = activeEmergency.id;
                showEmergencyMapView(
                    activeEmergency.id,
                    activeEmergency.latitude,
                    activeEmergency.longitude
                );
            }
        }
    } catch (error) {
        console.error('Error checking for active emergency:', error);
    }
}

function handleLogout() {
    stopEmergencyStatusPolling();
    localStorage.removeItem('token');
    localStorage.removeItem('user');
    window.location.href = 'login.html';
}
