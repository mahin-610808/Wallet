// static/js/app.js

// Global variables
let sessionId = null;
let currentUser = null;

// Check if user is logged in
function checkAuth() {
    sessionId = localStorage.getItem('sessionId');
    currentUser = JSON.parse(localStorage.getItem('currentUser'));

    if (!sessionId || !currentUser) {
        if (window.location.pathname !== '/' &&
            window.location.pathname !== '/signup' &&
            window.location.pathname !== '/signin') {
            window.location.href = '/signin';
        }
    }
}

// Save session
function saveSession(sessionId, user) {
    localStorage.setItem('sessionId', sessionId);
    localStorage.setItem('currentUser', JSON.stringify(user));
}

// Clear session
function clearSession() {
    localStorage.removeItem('sessionId');
    localStorage.removeItem('currentUser');
    sessionId = null;
    currentUser = null;
}

// Logout
async function logout() {
    try {
        const response = await fetch('/api/logout', {
            method: 'POST',
            headers: {
                'Session-Id': sessionId
            }
        });

        if (response.ok) {
            clearSession();
            window.location.href = '/';
        }
    } catch (error) {
        console.error('Logout error:', error);
    }
}

// Show alert message
function showAlert(message, type = 'success') {
    const alertDiv = document.createElement('div');
    alertDiv.className = `alert ${type}`;
    alertDiv.textContent = message;
    alertDiv.style.cssText = `
        position: fixed;
        top: 20px;
        right: 20px;
        padding: 15px 20px;
        border-radius: 8px;
        color: white;
        z-index: 1000;
        animation: slideIn 0.3s ease;
    `;

    if (type === 'success') {
        alertDiv.style.backgroundColor = '#00b894';
    } else {
        alertDiv.style.backgroundColor = '#ff4757';
    }

    document.body.appendChild(alertDiv);

    setTimeout(() => {
        alertDiv.remove();
    }, 3000);
}

// Format currency
function formatCurrency(amount) {
    return '৳ ' + parseInt(amount).toLocaleString('bn-BD');
}

// Refresh balance
async function refreshBalance() {
    if (!currentUser) return;

    try {
        const response = await fetch(`/api/balance?phone=${currentUser.phone}`, {
            headers: {
                'Session-Id': sessionId
            }
        });

        const data = await response.json();

        if (data.success) {
            const balanceElement = document.getElementById('balanceAmount');
            if (balanceElement) {
                balanceElement.textContent = formatCurrency(data.balance);
            }

            const lastUpdateElement = document.getElementById('lastUpdate');
            if (lastUpdateElement) {
                lastUpdateElement.textContent = new Date().toLocaleString();
            }

            currentUser.balance = data.balance;
            localStorage.setItem('currentUser', JSON.stringify(currentUser));
        }
    } catch (error) {
        console.error('Refresh balance error:', error);
    }
}

// Load balance on transaction pages
async function loadCurrentBalance() {
    if (!currentUser) return;

    try {
        const response = await fetch(`/api/balance?phone=${currentUser.phone}`, {
            headers: {
                'Session-Id': sessionId
            }
        });

        const data = await response.json();

        if (data.success) {
            const balanceElement = document.getElementById('currentBalance');
            if (balanceElement) {
                balanceElement.textContent = formatCurrency(data.balance);
            }
        }
    } catch (error) {
        console.error('Load balance error:', error);
    }
}

// Signup form handler
if (document.getElementById('signupForm')) {
    document.getElementById('signupForm').addEventListener('submit', async (e) => {
        e.preventDefault();

        const phone = document.getElementById('phone').value;
        const pin = document.getElementById('pin').value;
        const confirmPin = document.getElementById('confirmPin').value;

        if (phone.length !== 11 || !phone.startsWith('01')) {
            showAlert('সঠিক মোবাইল নম্বর দিন (01XXXXXXXXX)', 'error');
            return;
        }

        if (pin.length !== 4 || !/^\d+$/.test(pin)) {
            showAlert('পিন অবশ্যই ৪ ডিজিটের হতে হবে', 'error');
            return;
        }

        if (pin !== confirmPin) {
            showAlert('পিন মিলছে না', 'error');
            return;
        }

        try {
            const response = await fetch('/api/signup', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json'
                },
                body: JSON.stringify({ phone, pin })
            });

            const data = await response.json();

            if (data.success) {
                showAlert('একাউন্ট সফলভাবে তৈরি হয়েছে! এখন লগইন করুন।', 'success');
                setTimeout(() => {
                    window.location.href = '/signin';
                }, 2000);
            } else {
                showAlert(data.message, 'error');
            }
        } catch (error) {
            console.error('Signup error:', error);
            showAlert('সার্ভার এরর! পরে আবার চেষ্টা করুন।', 'error');
        }
    });
}

// Signin form handler
if (document.getElementById('signinForm')) {
    document.getElementById('signinForm').addEventListener('submit', async (e) => {
        e.preventDefault();

        const phone = document.getElementById('phone').value;
        const pin = document.getElementById('pin').value;

        try {
            const response = await fetch('/api/signin', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json'
                },
                body: JSON.stringify({ phone, pin })
            });

            const data = await response.json();

            if (data.success) {
                saveSession(data.data.sessionId, {
                    phone: data.data.phone,
                    balance: data.data.balance
                });

                showAlert('লগইন সফল!', 'success');
                setTimeout(() => {
                    window.location.href = '/dashboard';
                }, 1000);
            } else {
                showAlert(data.message, 'error');
            }
        } catch (error) {
            console.error('Signin error:', error);
            showAlert('সার্ভার এরর! পরে আবার চেষ্টা করুন।', 'error');
        }
    });
}

// Send money form handler
if (document.getElementById('sendMoneyForm')) {
    loadCurrentBalance();

    const amountInput = document.getElementById('amount');
    const totalAmountSpan = document.getElementById('totalAmount');

    if (amountInput) {
        amountInput.addEventListener('input', () => {
            const amount = parseInt(amountInput.value) || 0;
            if (totalAmountSpan) {
                totalAmountSpan.textContent = formatCurrency(amount);
            }
        });
    }

    document.getElementById('sendMoneyForm').addEventListener('submit', async (e) => {
        e.preventDefault();

        const toPhone = document.getElementById('toPhone').value;
        const amount = parseInt(document.getElementById('amount').value);

        if (toPhone.length !== 11 || !toPhone.startsWith('01')) {
            showAlert('সঠিক রিসিভার নম্বর দিন', 'error');
            return;
        }

        if (amount < 10) {
            showAlert('নূন্যতম ১০ টাকা পাঠাতে পারবেন', 'error');
            return;
        }

        try {
            const response = await fetch('/api/sendmoney', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    'Session-Id': sessionId
                },
                body: JSON.stringify({
                    fromPhone: currentUser.phone,
                    toPhone: toPhone,
                    amount: amount
                })
            });

            const data = await response.json();

            if (data.success) {
                showAlert('টাকা সফলভাবে পাঠানো হয়েছে!', 'success');
                setTimeout(() => {
                    window.location.href = '/dashboard';
                }, 2000);
            } else {
                showAlert(data.message, 'error');
            }
        } catch (error) {
            console.error('Send money error:', error);
            showAlert('সার্ভার এরর! পরে আবার চেষ্টা করুন।', 'error');
        }
    });
}

// Cash In form handler
if (document.getElementById('cashinForm')) {
    loadCurrentBalance();

    document.getElementById('cashinForm').addEventListener('submit', async (e) => {
        e.preventDefault();

        const amount = parseInt(document.getElementById('amount').value);

        if (amount < 10) {
            showAlert('নূন্যতম ১০ টাকা ক্যাশ ইন করতে পারবেন', 'error');
            return;
        }

        try {
            const response = await fetch('/api/cashin', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    'Session-Id': sessionId
                },
                body: JSON.stringify({
                    phone: currentUser.phone,
                    amount: amount
                })
            });

            const data = await response.json();

            if (data.success) {
                showAlert('ক্যাশ ইন সফল!', 'success');
                setTimeout(() => {
                    window.location.href = '/dashboard';
                }, 2000);
            } else {
                showAlert(data.message, 'error');
            }
        } catch (error) {
            console.error('Cash in error:', error);
            showAlert('সার্ভার এরর! পরে আবার চেষ্টা করুন।', 'error');
        }
    });
}

// Cash Out form handler
if (document.getElementById('cashoutForm')) {
    loadCurrentBalance();

    const amountInput = document.getElementById('amount');
    const feeSpan = document.getElementById('fee');
    const totalSpan = document.getElementById('totalAmount');

    if (amountInput) {
        amountInput.addEventListener('input', () => {
            const amount = parseInt(amountInput.value) || 0;
            const fee = Math.floor(amount / 100);
            const total = amount + fee;

            if (feeSpan) feeSpan.textContent = formatCurrency(fee);
            if (totalSpan) totalSpan.textContent = formatCurrency(total);
        });
    }

    document.getElementById('cashoutForm').addEventListener('submit', async (e) => {
        e.preventDefault();

        const amount = parseInt(document.getElementById('amount').value);

        if (amount < 10) {
            showAlert('নূন্যতম ১০ টাকা ক্যাশ আউট করতে পারবেন', 'error');
            return;
        }

        try {
            const response = await fetch('/api/cashout', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    'Session-Id': sessionId
                },
                body: JSON.stringify({
                    phone: currentUser.phone,
                    amount: amount
                })
            });

            const data = await response.json();

            if (data.success) {
                showAlert('ক্যাশ আউট সফল!', 'success');
                setTimeout(() => {
                    window.location.href = '/dashboard';
                }, 2000);
            } else {
                showAlert(data.message, 'error');
            }
        } catch (error) {
            console.error('Cash out error:', error);
            showAlert('সার্ভার এরর! পরে আবার চেষ্টা করুন।', 'error');
        }
    });
}

// Mobile Recharge form handler
if (document.getElementById('rechargeForm')) {
    loadCurrentBalance();

    document.getElementById('rechargeForm').addEventListener('submit', async (e) => {
        e.preventDefault();

        const operator = parseInt(document.getElementById('operator').value);
        const mobileNumber = document.getElementById('mobileNumber').value;
        const amount = parseInt(document.getElementById('amount').value);

        if (!operator) {
            showAlert('অপারেটর নির্বাচন করুন', 'error');
            return;
        }

        if (mobileNumber.length !== 11) {
            showAlert('সঠিক মোবাইল নম্বর দিন', 'error');
            return;
        }

        if (amount < 10) {
            showAlert('নূন্যতম ১০ টাকা রিচার্জ করতে পারবেন', 'error');
            return;
        }

        try {
            const response = await fetch('/api/recharge', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    'Session-Id': sessionId
                },
                body: JSON.stringify({
                    phone: currentUser.phone,
                    amount: amount
                })
            });

            const data = await response.json();

            if (data.success) {
                showAlert('রিচার্জ সফল!', 'success');
                setTimeout(() => {
                    window.location.href = '/dashboard';
                }, 2000);
            } else {
                showAlert(data.message, 'error');
            }
        } catch (error) {
            console.error('Recharge error:', error);
            showAlert('সার্ভার এরর! পরে আবার চেষ্টা করুন।', 'error');
        }
    });
}

// Payment form handler
if (document.getElementById('paymentForm')) {
    loadCurrentBalance();

    const amountInput = document.getElementById('amount');
    const feeSpan = document.getElementById('fee');
    const totalSpan = document.getElementById('totalAmount');

    if (amountInput) {
        amountInput.addEventListener('input', () => {
            const amount = parseInt(amountInput.value) || 0;
            const fee = Math.floor(amount / 100);
            const total = amount + fee;

            if (feeSpan) feeSpan.textContent = formatCurrency(fee);
            if (totalSpan) totalSpan.textContent = formatCurrency(total);
        });
    }

    document.getElementById('paymentForm').addEventListener('submit', async (e) => {
        e.preventDefault();

        const amount = parseInt(document.getElementById('amount').value);

        if (amount < 10) {
            showAlert('নূন্যতম ১০ টাকা পেমেন্ট করতে পারবেন', 'error');
            return;
        }

        try {
            const response = await fetch('/api/payment', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    'Session-Id': sessionId
                },
                body: JSON.stringify({
                    phone: currentUser.phone,
                    amount: amount
                })
            });

            const data = await response.json();

            if (data.success) {
                showAlert('পেমেন্ট সফল!', 'success');
                setTimeout(() => {
                    window.location.href = '/dashboard';
                }, 2000);
            } else {
                showAlert(data.message, 'error');
            }
        } catch (error) {
            console.error('Payment error:', error);
            showAlert('সার্ভার এরর! পরে আবার চেষ্টা করুন।', 'error');
        }
    });
}



// Profile page - FIXED VERSION
if (window.location.pathname === '/profile') {
    console.log("=== PROFILE PAGE LOADED ===");

    // Make sure currentUser is loaded
    if (!currentUser) {
        console.log("currentUser is null, loading from localStorage");
        currentUser = JSON.parse(localStorage.getItem('currentUser'));
        sessionId = localStorage.getItem('sessionId');
    }

    console.log("Current User:", currentUser);
    console.log("Session ID:", sessionId);

    if (currentUser && currentUser.phone) {
        // Set phone number
        const phoneElement = document.getElementById('profilePhone');
        if (phoneElement) {
            phoneElement.textContent = currentUser.phone;
            console.log("Phone set to:", currentUser.phone);
        } else {
            console.error("profilePhone element not found!");
        }

        // Set account date
        const dateElement = document.getElementById('accountDate');
        if (dateElement) {
            dateElement.textContent = new Date().getFullYear().toString();
        }

        // Function to load balance from server
        async function loadProfileBalance() {
            console.log("Fetching balance from server...");
            try {
                const response = await fetch(`/api/balance?phone=${currentUser.phone}`, {
                    headers: {
                        'Session-Id': sessionId
                    }
                });

                console.log("API Response status:", response.status);
                const data = await response.json();
                console.log("Balance API data:", data);

                if (data.success) {
                    const balanceElement = document.getElementById('profileBalance');
                    if (balanceElement) {
                        balanceElement.textContent = formatCurrency(data.balance);
                        console.log("Balance updated to:", formatCurrency(data.balance));
                    }
                    // Update currentUser balance
                    currentUser.balance = data.balance;
                    localStorage.setItem('currentUser', JSON.stringify(currentUser));
                } else {
                    console.error("API returned success=false:", data.message);
                    // Fallback to localStorage
                    const balanceElement = document.getElementById('profileBalance');
                    if (balanceElement && currentUser.balance) {
                        balanceElement.textContent = formatCurrency(currentUser.balance);
                    }
                }
            } catch (error) {
                console.error('Profile balance error:', error);
                const balanceElement = document.getElementById('profileBalance');
                if (balanceElement && currentUser.balance) {
                    balanceElement.textContent = formatCurrency(currentUser.balance);
                }
            }
        }

        // Load balance immediately
        loadProfileBalance();

        // Auto refresh every 30 seconds
        const intervalId = setInterval(loadProfileBalance, 30000);
        console.log("Auto-refresh set every 30 seconds");

    } else {
        console.error("No user logged in! Redirecting to signin...");
        window.location.href = '/signin';
    }
}

// Dashboard initialization
if (window.location.pathname === '/dashboard') {
    if (currentUser) {
        const welcomeElement = document.getElementById('welcomeUser');
        if (welcomeElement) {
            welcomeElement.textContent = `স্বাগতম, ${currentUser.phone}`;
        }
        refreshBalance();
        setInterval(refreshBalance, 30000);
    }
}

// Initialize
checkAuth();