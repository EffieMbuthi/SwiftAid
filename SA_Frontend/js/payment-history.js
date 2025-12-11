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

// Format date
function formatDate(dateString) {
    if (!dateString) return 'N/A';
    const date = new Date(dateString);
    return date.toLocaleString('en-US', {
        year: 'numeric',
        month: 'short',
        day: 'numeric',
        hour: '2-digit',
        minute: '2-digit'
    });
}

// Format amount
function formatAmount(amount) {
    return `KES ${amount.toLocaleString()}`;
}

// Get status badge class
function getStatusClass(status) {
    return status.toLowerCase();
}

// Display payments
function displayPayments(payments, filter = 'all') {
    const paymentList = document.getElementById('paymentList');
    
    if (!payments || payments.length === 0) {
        paymentList.innerHTML = `
            <div class="empty-state">
                <div class="empty-state-icon">—</div>
                <h3>No payments found</h3>
                <p>You haven't made any payments yet.</p>
                <a href="payment.html" class="btn-secondary" style="margin-top: 20px;">Make Your First Payment</a>
            </div>
        `;
        return;
    }

    // Filter payments
    const filteredPayments = filter === 'all' 
        ? payments 
        : payments.filter(p => p.status === filter);

    if (filteredPayments.length === 0) {
        paymentList.innerHTML = `
            <div class="empty-state">
                <div class="empty-state-icon">—</div>
                <h3>No ${filter.toLowerCase()} payments</h3>
                <p>Try selecting a different filter.</p>
            </div>
        `;
        return;
    }

    // Sort by date (newest first)
    filteredPayments.sort((a, b) => {
        const dateA = new Date(a.createdAt || 0);
        const dateB = new Date(b.createdAt || 0);
        return dateB - dateA;
    });

    paymentList.innerHTML = filteredPayments.map(payment => {
        const statusClass = getStatusClass(payment.status);
        const statusText = payment.status.charAt(0) + payment.status.slice(1).toLowerCase();
        
        return `
            <div class="payment-item">
                <div class="payment-icon">$</div>
                <div class="payment-info">
                    <h3>${payment.accountReference || 'Payment'}</h3>
                    <p><strong>Phone:</strong> ${payment.phoneNumber}</p>
                    <p><strong>Date:</strong> ${formatDate(payment.createdAt)}</p>
                    ${payment.transactionDesc ? `<p><strong>Description:</strong> ${payment.transactionDesc}</p>` : ''}
                    ${payment.mpesaReceiptNumber ? `<p><strong>Receipt:</strong> ${payment.mpesaReceiptNumber}</p>` : ''}
                </div>
                <div class="payment-right">
                    <div class="payment-amount">${formatAmount(payment.amount)}</div>
                    <span class="payment-status-badge ${statusClass}">${statusText}</span>
                </div>
            </div>
        `;
    }).join('');
}

// Load payments
async function loadPayments() {
    const token = getToken();
    if (!token) return;

    const paymentList = document.getElementById('paymentList');
    paymentList.innerHTML = `
        <div class="empty-state">
            <div class="empty-state-icon">—</div>
            <h3>Loading payments...</h3>
        </div>
    `;

    try {
        const response = await fetch(`${API_BASE_URL}/payments/my-payments`, {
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
            paymentList.innerHTML = `
                <div class="empty-state">
                    <div class="empty-state-icon">×</div>
                    <h3>Error loading payments</h3>
                    <p>${error.error || 'Unknown error'}</p>
                </div>
            `;
            return;
        }

        const payments = await response.json();
        displayPayments(payments, 'all');
    } catch (error) {
        console.error('Error loading payments:', error);
        paymentList.innerHTML = `
            <div class="empty-state">
                <div class="empty-state-icon">×</div>
                <h3>Error loading payments</h3>
                <p>Please check your connection and try again.</p>
            </div>
        `;
    }
}

// Filter buttons
document.addEventListener('DOMContentLoaded', function() {
    loadPayments();

    const filterButtons = document.querySelectorAll('.filter-btn');
    filterButtons.forEach(btn => {
        btn.addEventListener('click', function() {
            // Update active state
            filterButtons.forEach(b => b.classList.remove('active'));
            this.classList.add('active');

            // Reload with filter
            const filter = this.getAttribute('data-filter');
            loadPayments().then(() => {
                // Re-apply filter after loading
                const token = getToken();
                if (!token) return;

                fetch(`${API_BASE_URL}/payments/my-payments`, {
                    method: 'GET',
                    headers: {
                        'Authorization': `Bearer ${token}`,
                        'Content-Type': 'application/json'
                    }
                })
                .then(response => response.json())
                .then(payments => {
                    displayPayments(payments, filter);
                })
                .catch(error => {
                    console.error('Error filtering payments:', error);
                });
            });
        });
    });
});

