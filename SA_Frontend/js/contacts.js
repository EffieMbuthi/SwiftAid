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

// Check authentication on page load
document.addEventListener('DOMContentLoaded', function() {
    const token = getToken();
    if (!token) {
        return;
    }

    // Load contacts on page load
    loadContacts();

    // Handle form submission
    const contactForm = document.getElementById('contactForm');
    if (contactForm) {
        contactForm.addEventListener('submit', handleFormSubmit);
    }
});

// Load all contacts
async function loadContacts() {
    const token = getToken();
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
            localStorage.removeItem('token');
            localStorage.removeItem('user');
            window.location.href = 'login.html';
            return;
        }

        if (!response.ok) {
            const error = await response.json();
            showError('Failed to load contacts: ' + (error.error || 'Unknown error'));
            contactsList.innerHTML = '<div class="empty-state">Failed to load contacts</div>';
            return;
        }

        const contacts = await response.json();
        displayContacts(contacts);
    } catch (error) {
        console.error('Error loading contacts:', error);
        contactsList.innerHTML = '<div class="empty-state">Error loading contacts. Please try again.</div>';
    }
}

// Display contacts in the list
function displayContacts(contacts) {
    const contactsList = document.getElementById('contactsList');

    if (contacts.length === 0) {
        contactsList.innerHTML = '<div class="empty-state">No emergency contacts yet. Add your first contact above.</div>';
        return;
    }

    contactsList.innerHTML = contacts.map(contact => `
        <div class="contact-item" data-id="${contact.id}">
            <div class="contact-info">
                <h3>${escapeHtml(contact.fullName)}</h3>
                <p><strong>Phone:</strong> ${escapeHtml(contact.phone)}</p>
                ${contact.email ? `<p><strong>Email:</strong> ${escapeHtml(contact.email)}</p>` : ''}
                ${contact.relationship ? `<p><strong>Relationship:</strong> ${escapeHtml(contact.relationship)}</p>` : ''}
            </div>
            <div class="contact-actions">
                <button class="btn-edit" onclick="editContact(${contact.id})">Edit</button>
                <button class="btn-delete" onclick="deleteContact(${contact.id})">Delete</button>
            </div>
        </div>
    `).join('');
}

// Handle form submission (create or update)
async function handleFormSubmit(e) {
    e.preventDefault();
    clearErrors();

    const token = getToken();
    if (!token) return;

    const contactId = document.getElementById('contactId').value;
    const formData = {
        fullName: document.getElementById('fullName').value.trim(),
        phone: document.getElementById('phone').value.trim(),
        email: document.getElementById('email').value.trim() || null,
        relationship: document.getElementById('relationship').value.trim() || null
    };

    // Client-side validation
    if (!validateContactForm(formData)) {
        return;
    }

    const submitBtn = document.getElementById('submitBtn');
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
            localStorage.removeItem('token');
            localStorage.removeItem('user');
            window.location.href = 'login.html';
            return;
        }

        const data = await response.json();

        if (response.ok) {
            showSuccess(contactId ? 'Contact updated successfully!' : 'Contact added successfully!');
            resetForm();
            loadContacts();
        } else {
            handleErrors(data);
        }
    } catch (error) {
        console.error('Error saving contact:', error);
        showError('Network error. Please check if the backend server is running.');
    } finally {
        submitBtn.disabled = false;
        submitBtn.textContent = contactId ? 'Update Contact' : 'Add Contact';
    }
}

// Edit contact
async function editContact(id) {
    const token = getToken();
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
            showError('Failed to load contact for editing');
            return;
        }

        const contacts = await response.json();
        const contact = contacts.find(c => c.id === id);

        if (!contact) {
            showError('Contact not found');
            return;
        }

        // Populate form
        document.getElementById('contactId').value = contact.id;
        document.getElementById('fullName').value = contact.fullName;
        document.getElementById('phone').value = contact.phone;
        document.getElementById('email').value = contact.email || '';
        document.getElementById('relationship').value = contact.relationship || '';

        // Update form title and button
        document.getElementById('formTitle').textContent = 'Edit Emergency Contact';
        document.getElementById('submitBtn').textContent = 'Update Contact';
        document.getElementById('cancelBtn').style.display = 'block';

        // Scroll to form
        document.querySelector('.contact-form').scrollIntoView({ behavior: 'smooth' });
    } catch (error) {
        console.error('Error loading contact:', error);
        showError('Failed to load contact for editing');
    }
}

// Cancel edit mode
function cancelEdit() {
    resetForm();
}

// Reset form to add mode
function resetForm() {
    document.getElementById('contactForm').reset();
    document.getElementById('contactId').value = '';
    document.getElementById('formTitle').textContent = 'Add Emergency Contact';
    document.getElementById('submitBtn').textContent = 'Add Contact';
    document.getElementById('cancelBtn').style.display = 'none';
    clearErrors();
}

// Delete contact
async function deleteContact(id) {
    const token = getToken();
    if (!token) return;

    if (!confirm('Are you sure you want to delete this contact?')) {
        return;
    }

    try {
        const response = await fetch(`${API_BASE_URL}/contacts/${id}`, {
            method: 'DELETE',
            headers: {
                'Authorization': `Bearer ${token}`,
                'Content-Type': 'application/json'
            }
        });

        if (response.status === 401 || response.status === 403) {
            localStorage.removeItem('token');
            localStorage.removeItem('user');
            window.location.href = 'login.html';
            return;
        }

        if (response.ok) {
            showSuccess('Contact deleted successfully!');
            loadContacts();
        } else {
            const error = await response.json();
            showError(error.error || 'Failed to delete contact');
        }
    } catch (error) {
        console.error('Error deleting contact:', error);
        showError('Network error. Please try again.');
    }
}

// Validation
function validateContactForm(formData) {
    let isValid = true;

    if (!formData.fullName || formData.fullName.length < 2) {
        showError('fullName', 'Full name must be at least 2 characters long.');
        isValid = false;
    }

    if (!formData.phone) {
        showError('phone', 'Phone number is required.');
        isValid = false;
    } else {
        // Basic phone validation
        const phoneRegex = /^[+]?[(]?[0-9]{1,4}[)]?[-\\s.]?[(]?[0-9]{1,4}[)]?[-\\s.]?[0-9]{1,9}$/;
        if (!phoneRegex.test(formData.phone)) {
            showError('phone', 'Invalid phone number format. Please enter a valid phone number.');
            isValid = false;
        }
    }

    if (formData.email && formData.email.trim()) {
        const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
        if (!emailRegex.test(formData.email)) {
            showError('email', 'Invalid email format.');
            isValid = false;
        }
    }

    return isValid;
}

// Error handling
function clearErrors() {
    const errorElements = document.querySelectorAll('.error-message');
    errorElements.forEach(el => {
        el.textContent = '';
        el.style.display = 'none';
    });

    const inputs = document.querySelectorAll('input');
    inputs.forEach(input => {
        input.classList.remove('error');
    });
}

function showError(fieldId, message) {
    if (typeof fieldId === 'string' && fieldId.includes('Error')) {
        // Direct error element ID
        const errorElement = document.getElementById(fieldId);
        const inputElement = document.getElementById(fieldId.replace('Error', ''));
        
        if (errorElement) {
            errorElement.textContent = message;
            errorElement.style.display = 'block';
        }
        
        if (inputElement) {
            inputElement.classList.add('error');
        }
    } else if (typeof fieldId === 'string') {
        // Field name
        const errorElement = document.getElementById(fieldId + 'Error');
        const inputElement = document.getElementById(fieldId);
        
        if (errorElement) {
            errorElement.textContent = message;
            errorElement.style.display = 'block';
        }
        
        if (inputElement) {
            inputElement.classList.add('error');
        }
    } else {
        // Global error message
        const errorDiv = document.createElement('div');
        errorDiv.className = 'error-message';
        errorDiv.style.display = 'block';
        errorDiv.style.marginBottom = '15px';
        errorDiv.style.padding = '10px';
        errorDiv.style.background = '#fee';
        errorDiv.style.borderRadius = '4px';
        errorDiv.style.borderLeft = '4px solid #e74c3c';
        errorDiv.textContent = fieldId;
        
        const form = document.getElementById('contactForm');
        if (form) {
            form.insertBefore(errorDiv, form.firstChild);
            setTimeout(() => errorDiv.remove(), 5000);
        }
    }
}

function handleErrors(data) {
    if (data.error) {
        showError(data.error);
    } else if (typeof data === 'object') {
        Object.keys(data).forEach(key => {
            showError(key, data[key]);
        });
    }
}

function showSuccess(message) {
    const successDiv = document.createElement('div');
    successDiv.className = 'success-message';
    successDiv.textContent = message;
    
    const container = document.querySelector('.contacts-container');
    if (container) {
        container.insertBefore(successDiv, container.firstChild);
        setTimeout(() => successDiv.remove(), 5000);
    }
}

function escapeHtml(text) {
    const div = document.createElement('div');
    div.textContent = text;
    return div.innerHTML;
}

// Logout function
function logout() {
    localStorage.removeItem('token');
    localStorage.removeItem('user');
    window.location.href = 'login.html';
}

