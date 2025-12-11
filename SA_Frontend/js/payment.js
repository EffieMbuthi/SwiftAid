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

// Format phone number to ensure it starts with 254
function formatPhoneNumber(phone) {
    phone = phone.replace(/\s+/g, '').replace(/^\+/, '');
    if (phone.startsWith('0')) {
        phone = '254' + phone.substring(1);
    } else if (!phone.startsWith('254')) {
        phone = '254' + phone;
    }
    return phone;
}

// Show status message
function showStatus(message, type = 'info') {
    const statusDiv = document.getElementById('paymentStatus');
    statusDiv.textContent = message;
    statusDiv.className = `payment-status ${type}`;
    statusDiv.style.display = 'block';
    
    // Scroll to status
    statusDiv.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
}

// Hide status message
function hideStatus() {
    const statusDiv = document.getElementById('paymentStatus');
    statusDiv.style.display = 'none';
}

// Check payment status periodically
let statusCheckInterval = null;

function startStatusCheck(checkoutRequestID) {
    // Clear any existing interval
    if (statusCheckInterval) {
        clearInterval(statusCheckInterval);
    }

    let attempts = 0;
    const maxAttempts = 30; // Check for 5 minutes (30 * 10 seconds)

    statusCheckInterval = setInterval(async () => {
        attempts++;
        
        if (attempts > maxAttempts) {
            clearInterval(statusCheckInterval);
            showStatus('Payment status check timed out. Please check your payment history.', 'error');
            return;
        }

        try {
            const token = getToken();
            if (!token) return;

            const response = await fetch(`${API_BASE_URL}/payments/status/${checkoutRequestID}`, {
                method: 'GET',
                headers: {
                    'Authorization': `Bearer ${token}`,
                    'Content-Type': 'application/json'
                }
            });

            if (response.ok) {
                const payment = await response.json();
                
                if (payment.status === 'COMPLETED') {
                    clearInterval(statusCheckInterval);
                    showStatus('Payment completed successfully!', 'success');
                    const payButton = document.getElementById('payButton');
                    payButton.disabled = false;
                    document.getElementById('payButtonText').textContent = 'Pay with M-Pesa';
                    document.getElementById('payButtonLoader').style.display = 'none';
                    const iconSend = payButton.querySelector('.icon-send');
                    if (iconSend) iconSend.style.display = 'inline';
                    
                    // Redirect to payment history after 3 seconds
                    setTimeout(() => {
                        window.location.href = 'payment-history.html';
                    }, 3000);
                } else if (payment.status === 'FAILED' || payment.status === 'CANCELLED') {
                    clearInterval(statusCheckInterval);
                    showStatus(`Payment ${payment.status.toLowerCase()}. ${payment.resultDesc || ''}`, 'error');
                    const payButton = document.getElementById('payButton');
                    payButton.disabled = false;
                    document.getElementById('payButtonText').textContent = 'Pay with M-Pesa';
                    document.getElementById('payButtonLoader').style.display = 'none';
                    const iconSend = payButton.querySelector('.icon-send');
                    if (iconSend) iconSend.style.display = 'inline';
                }
                // If still PENDING, continue checking
            }
        } catch (error) {
            console.error('Error checking payment status:', error);
        }
    }, 10000); // Check every 10 seconds
}

// Payment form submission
document.addEventListener('DOMContentLoaded', function() {
    const paymentForm = document.getElementById('paymentForm');
    const payButton = document.getElementById('payButton');
    const payButtonText = document.getElementById('payButtonText');
    const payButtonLoader = document.getElementById('payButtonLoader');

    if (paymentForm) {
        paymentForm.addEventListener('submit', async function(e) {
            e.preventDefault();

            const token = getToken();
            if (!token) return;

            // Get form data
            let phoneNumber = document.getElementById('phoneNumber').value.trim();
            const amount = parseInt(document.getElementById('amount').value);
            const accountReference = document.getElementById('accountReference').value.trim();
            const transactionDesc = document.getElementById('transactionDesc').value.trim();

            // Validate and format phone number
            phoneNumber = formatPhoneNumber(phoneNumber);
            
            if (!/^254\d{9}$/.test(phoneNumber)) {
                showStatus('Please enter a valid phone number in format 254XXXXXXXXX', 'error');
                return;
            }

            if (amount < 1) {
                showStatus('Amount must be at least 1 KES', 'error');
                return;
            }

            // Disable button and show loading
            payButton.disabled = true;
            payButtonText.textContent = 'Processing...';
            payButtonLoader.style.display = 'inline-block';
            const iconSend = payButton.querySelector('.icon-send');
            if (iconSend) iconSend.style.display = 'none';
            hideStatus();

            try {
                const response = await fetch(`${API_BASE_URL}/payments/stk-push`, {
                    method: 'POST',
                    headers: {
                        'Authorization': `Bearer ${token}`,
                        'Content-Type': 'application/json'
                    },
                    body: JSON.stringify({
                        phoneNumber: phoneNumber,
                        amount: amount,
                        accountReference: accountReference || 'SwiftAid Payment',
                        transactionDesc: transactionDesc || 'Payment for SwiftAid service'
                    })
                });

                const data = await response.json();

                if (response.ok && data.success !== false) {
                    // Show success message
                    showStatus('Payment request sent! Check your phone for M-Pesa prompt.', 'info');
                    
                    // Show instructions
                    document.getElementById('paymentInstructions').style.display = 'block';
                    document.getElementById('checkoutRequestID').textContent = data.checkoutRequestID || '-';
                    
                    // Start checking payment status
                    if (data.checkoutRequestID) {
                        startStatusCheck(data.checkoutRequestID);
                    }
                } else {
                    // Show error
                    showStatus(data.message || data.error || 'Failed to initiate payment. Please try again.', 'error');
                    payButton.disabled = false;
                    payButtonText.textContent = 'Pay with M-Pesa';
                    payButtonLoader.style.display = 'none';
                    const iconSend = payButton.querySelector('.icon-send');
                    if (iconSend) iconSend.style.display = 'inline';
                }
            } catch (error) {
                console.error('Error initiating payment:', error);
                showStatus('Network error. Please check your connection and try again.', 'error');
                payButton.disabled = false;
                payButtonText.textContent = 'Pay with M-Pesa';
                payButtonLoader.style.display = 'none';
                const iconSend = payButton.querySelector('.icon-send');
                if (iconSend) iconSend.style.display = 'inline';
            }
        });
    }

    // Auto-format phone number input
    const phoneInput = document.getElementById('phoneNumber');
    if (phoneInput) {
        phoneInput.addEventListener('input', function(e) {
            let value = e.target.value.replace(/\D/g, '');
            if (value.startsWith('0')) {
                value = '254' + value.substring(1);
            } else if (value && !value.startsWith('254')) {
                value = '254' + value;
            }
            e.target.value = value;
        });
    }
});

