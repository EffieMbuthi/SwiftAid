// API Base URL - Update this to match your backend URL
const API_BASE_URL = 'http://localhost:8080/api';

// Registration form handler
document.addEventListener('DOMContentLoaded', function() {
    const emailForm = document.getElementById('emailForm');
    const registerForm = document.getElementById('registerForm');
    const loginForm = document.getElementById('loginForm');
    const otpForm = document.getElementById('otpForm');
    const accountTypeSelect = document.getElementById('accountType');
    const certificateCodeGroup = document.getElementById('certificateCodeGroup');
    const otpSection = document.getElementById('otpSection');
    const emailStep = document.getElementById('emailStep');
    const registerFormSection = document.getElementById('registerFormSection');
    
    let verifiedEmail = '';

    // Show/hide certificate code field based on account type
    if (accountTypeSelect) {
        accountTypeSelect.addEventListener('change', function() {
            if (this.value === 'RESPONDER') {
                certificateCodeGroup.style.display = 'block';
                document.getElementById('certificateCode').required = true;
            } else {
                certificateCodeGroup.style.display = 'none';
                document.getElementById('certificateCode').required = false;
            }
        });
    }

    // Step 1: Email form submission - Send OTP
    if (emailForm) {
        console.log('Email form found, attaching event listener');
        
        // Also add click handler to button as backup
        const sendOtpBtn = document.getElementById('sendOtpBtn');
        if (sendOtpBtn) {
            sendOtpBtn.addEventListener('click', function(e) {
                console.log('Send OTP button clicked');
            });
        }
        
        emailForm.addEventListener('submit', async function(e) {
            e.preventDefault();
            console.log('Email form submitted');
            clearErrors('emailForm');

            const emailInput = document.getElementById('emailInput');
            if (!emailInput) {
                console.error('Email input field not found');
                return;
            }

            const email = emailInput.value.trim();
            console.log('Email entered:', email);

            if (!email || !isValidEmail(email)) {
                showError('emailInput', 'Please enter a valid email address.');
                return;
            }

            const sendOtpBtn = document.getElementById('sendOtpBtn');
            if (!sendOtpBtn) {
                console.error('Send OTP button not found');
                return;
            }

            sendOtpBtn.disabled = true;
            sendOtpBtn.textContent = 'Sending OTP...';

            try {
                const url = `${API_BASE_URL}/auth/send-email-otp`;
                console.log('Sending request to:', url);
                console.log('Request body:', JSON.stringify({ email: email }));
                
                const response = await fetch(url, {
                    method: 'POST',
                    headers: {
                        'Content-Type': 'application/json',
                        'Accept': 'application/json'
                    },
                    body: JSON.stringify({ email: email }),
                    mode: 'cors'
                });

                console.log('Response status:', response.status);
                console.log('Response headers:', response.headers);
                
                if (!response.ok) {
                    const errorText = await response.text();
                    console.error('Error response:', errorText);
                    try {
                        const errorData = JSON.parse(errorText);
                        handleErrors(errorData, 'emailForm');
                    } catch (e) {
                        showError('emailInput', 'Server error: ' + errorText);
                    }
                    return;
                }
                
                const data = await response.json();
                console.log('Response data:', data);

                if (response.ok) {
                    verifiedEmail = email;
                    emailStep.style.display = 'none';
                    otpSection.style.display = 'block';
                    showSuccess('OTP sent! Please check the backend console for your OTP code.');
                }
            } catch (error) {
                console.error('Send OTP error:', error);
                console.error('Error details:', error.message);
                
                // More specific error messages
                if (error.message.includes('Failed to fetch') || error.message.includes('NetworkError')) {
                    showError('emailInput', 'Cannot connect to backend. Make sure:\n1. Backend is running on http://localhost:8080\n2. You are accessing the frontend via HTTP (not file://)\n3. No firewall is blocking the connection');
                } else {
                    showError('emailInput', 'Error: ' + error.message);
                }
            } finally {
                sendOtpBtn.disabled = false;
                sendOtpBtn.textContent = 'Send OTP';
            }
        });
    } else {
        console.error('Email form not found!');
    }

    // Step 2: OTP verification form submission
    if (otpForm) {
        otpForm.addEventListener('submit', async function(e) {
            e.preventDefault();
            clearErrors('otpForm');

            const otp = document.getElementById('otp').value.trim();

            if (!otp || !/^\d{6}$/.test(otp)) {
                showError('otp', 'Please enter a valid 6-digit OTP code.');
                return;
            }

            const submitBtn = otpForm.querySelector('button[type="submit"]');
            submitBtn.disabled = true;
            submitBtn.textContent = 'Verifying...';

            try {
                const response = await fetch(`${API_BASE_URL}/auth/verify-email-otp`, {
                    method: 'POST',
                    headers: {
                        'Content-Type': 'application/json'
                    },
                    body: JSON.stringify({
                        email: verifiedEmail,
                        otp: otp
                    })
                });

                const data = await response.json();

                if (response.ok) {
                    showSuccess('Email verified! Please complete your registration.');
                    otpSection.style.display = 'none';
                    registerFormSection.style.display = 'block';
                    // Pre-fill email field in registration form
                    const emailInput = document.querySelector('#registerFormSection input[name="email"]');
                    if (emailInput) {
                        emailInput.value = verifiedEmail;
                    }
                } else {
                    handleErrors(data, 'otpForm');
                }
            } catch (error) {
                showError('otpForm', 'Network error. Please try again.');
                console.error('OTP verification error:', error);
            } finally {
                submitBtn.disabled = false;
                submitBtn.textContent = 'Verify OTP';
            }
        });
    }

    // Step 3: Registration form submission
    if (registerForm) {
        registerForm.addEventListener('submit', async function(e) {
            e.preventDefault();
            clearErrors('registerForm');

            const formData = {
                firstName: document.getElementById('firstName').value.trim(),
                lastName: document.getElementById('lastName').value.trim(),
                email: verifiedEmail, // Use verified email
                password: document.getElementById('password').value,
                accountType: document.getElementById('accountType').value,
                certificateCode: document.getElementById('certificateCode').value.trim()
            };

            // Client-side validation
            if (!validateRegistrationForm(formData)) {
                return;
            }

            const registerBtn = document.getElementById('registerBtn');
            registerBtn.disabled = true;
            registerBtn.textContent = 'Registering...';

            try {
                const response = await fetch(`${API_BASE_URL}/auth/register`, {
                    method: 'POST',
                    headers: {
                        'Content-Type': 'application/json'
                    },
                    body: JSON.stringify(formData)
                });

                const data = await response.json();

                if (response.ok) {
                    showSuccess('Registration successful! Redirecting to login...');
                    setTimeout(() => {
                        window.location.href = 'login.html';
                    }, 2000);
                } else {
                    handleErrors(data, 'registerForm');
                }
            } catch (error) {
                showError('registerForm', 'Network error. Please check if the backend server is running.');
                console.error('Registration error:', error);
            } finally {
                registerBtn.disabled = false;
                registerBtn.textContent = 'Complete Registration';
            }
        });
    }

    // Login form submission
    if (loginForm) {
        loginForm.addEventListener('submit', async function(e) {
            e.preventDefault();
            clearErrors('loginForm');

            const formData = {
                email: document.getElementById('email').value.trim(),
                password: document.getElementById('password').value
            };

            // Client-side validation
            if (!formData.email || !formData.password) {
                showError('loginForm', 'Please fill in all fields.');
                return;
            }

            if (!isValidEmail(formData.email)) {
                showError('loginForm', 'Please enter a valid email address.');
                return;
            }

            const loginBtn = document.getElementById('loginBtn');
            loginBtn.disabled = true;
            loginBtn.textContent = 'Logging in...';

            try {
                const response = await fetch(`${API_BASE_URL}/auth/login`, {
                    method: 'POST',
                    headers: {
                        'Content-Type': 'application/json'
                    },
                    body: JSON.stringify(formData)
                });

                const data = await response.json();

                if (response.ok) {
                    // Store JWT token
                    localStorage.setItem('token', data.token);
                    
                    // Debug: Log the role received from backend
                    console.log('Login response data:', data);
                    console.log('Role received:', data.role);
                    
                    const userData = {
                        id: data.id,
                        email: data.email,
                        role: data.role,
                        firstName: data.firstName,
                        lastName: data.lastName
                    };
                    
                    localStorage.setItem('user', JSON.stringify(userData));
                    console.log('User data stored:', userData);

                    showSuccess('Login successful! Redirecting...');
                    setTimeout(() => {
                        // Redirect based on role
                        if (data.role === 'RESPONDER') {
                            window.location.href = 'responder-dashboard.html';
                        } else if (data.role === 'ADMIN') {
                            window.location.href = 'admin-dashboard.html';
                        } else {
                            window.location.href = 'dashboard.html';
                        }
                    }, 1000);
                } else {
                    handleErrors(data, 'loginForm');
                }
            } catch (error) {
                showError('loginForm', 'Network error. Please check if the backend server is running.');
                console.error('Login error:', error);
            } finally {
                loginBtn.disabled = false;
                loginBtn.textContent = 'Login';
            }
        });
    }
});

// Validation functions
function validateRegistrationForm(formData) {
    let isValid = true;

    if (!formData.firstName || formData.firstName.length < 2) {
        showError('firstName', 'First name must be at least 2 characters long.');
        isValid = false;
    }

    if (!formData.lastName || formData.lastName.length < 2) {
        showError('lastName', 'Last name must be at least 2 characters long.');
        isValid = false;
    }

    if (!formData.email || !isValidEmail(formData.email)) {
        showError('email', 'Please enter a valid email address.');
        isValid = false;
    }

    if (!formData.password || formData.password.length < 8) {
        showError('password', 'Password must be at least 8 characters long.');
        isValid = false;
    }

    if (!formData.accountType) {
        showError('accountType', 'Please select an account type.');
        isValid = false;
    }

    if (formData.accountType === 'RESPONDER' && !formData.certificateCode) {
        showError('certificateCode', 'Certificate code is required for responder registration.');
        isValid = false;
    }

    return isValid;
}

function isValidEmail(email) {
    const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
    return emailRegex.test(email);
}

// Error handling functions
function clearErrors(formId) {
    const form = document.getElementById(formId);
    if (!form) return;
    
    const errorElements = form.querySelectorAll('.error-message');
    errorElements.forEach(el => {
        el.textContent = '';
        el.style.display = 'none';
    });

    const inputs = form.querySelectorAll('input, select');
    inputs.forEach(input => {
        input.classList.remove('error');
    });
}

function showError(fieldId, message) {
    const errorElement = document.getElementById(fieldId + 'Error');
    const inputElement = document.getElementById(fieldId);
    
    if (errorElement) {
        errorElement.textContent = message;
        errorElement.style.display = 'block';
    } else {
        // If error element not found, create one or show alert
        console.error('Error element not found for:', fieldId);
        alert(message);
    }
    
    if (inputElement) {
        inputElement.classList.add('error');
    }
}

function handleErrors(data, formId) {
    if (data.error) {
        // Single error message
        const errorDiv = document.createElement('div');
        errorDiv.className = 'error-message';
        errorDiv.style.display = 'block';
        errorDiv.style.marginBottom = '15px';
        errorDiv.style.padding = '10px';
        errorDiv.style.background = '#fee';
        errorDiv.style.borderRadius = '4px';
        errorDiv.style.borderLeft = '4px solid #e74c3c';
        errorDiv.textContent = data.error;
        
        const form = document.getElementById(formId);
        if (form) {
            form.insertBefore(errorDiv, form.firstChild);
            setTimeout(() => errorDiv.remove(), 5000);
        }
    } else if (typeof data === 'object') {
        // Multiple field errors
        Object.keys(data).forEach(key => {
            showError(key, data[key]);
        });
    }
}

function showSuccess(message) {
    const successDiv = document.createElement('div');
    successDiv.className = 'success-message';
    successDiv.textContent = message;
    
    const card = document.querySelector('.auth-card');
    if (card) {
        card.insertBefore(successDiv, card.firstChild);
        setTimeout(() => successDiv.remove(), 5000);
    }
}
