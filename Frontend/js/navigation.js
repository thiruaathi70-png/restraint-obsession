/**
 * RESTRAINT OBSESSION - NAVIGATION JAVASCRIPT
 * Handles active links, navigation behavior, back-to-top, and role quick-switch
 */

window.RO_CONFIG = window.RO_CONFIG || {
    RENDER_BACKEND_URL: 'https://restraint-obsession.onrender.com',
    API_BASE_URL: ''
};

if (typeof window.getContextPath !== 'function') {
    window.getContextPath = function () {
        const path = window.location.pathname;
        const lower = path.toLowerCase();
        if (lower.startsWith('/restraint')) {
            const nextSlash = path.indexOf('/', 1);
            return nextSlash !== -1 ? path.substring(0, nextSlash) : path;
        }
        return '';
    };
}

if (typeof window.getApiUrl !== 'function') {
    window.getApiUrl = function (endpoint) {
        const clean = endpoint.startsWith('/') ? endpoint : '/' + endpoint;
        const configuredBase = (window.RO_CONFIG && window.RO_CONFIG.API_BASE_URL)
            ? window.RO_CONFIG.API_BASE_URL.replace(/\/+$/, '')
            : '';
        if (configuredBase) {
            return configuredBase + clean;
        }
        return window.getContextPath() + clean;
    };
}

if (typeof window.getWsBaseUrl !== 'function') {
    window.getWsBaseUrl = function () {
        const loc = window.location;
        const hostLower = (loc.hostname || '').toLowerCase();
        if (hostLower.endsWith('.vercel.app') && window.RO_CONFIG && window.RO_CONFIG.RENDER_BACKEND_URL) {
            return window.RO_CONFIG.RENDER_BACKEND_URL
                .replace(/^https:/i, 'wss:')
                .replace(/^http:/i, 'ws:')
                .replace(/\/+$/, '');
        }
        const wsProto = loc.protocol === 'https:' ? 'wss:' : 'ws:';
        return `${wsProto}//${loc.host}${window.getContextPath()}`;
    };
}

if (typeof window.createAuthenticatedWebSocket !== 'function') {
    window.createAuthenticatedWebSocket = async function (wsPath) {
        const cleanPath = wsPath.startsWith('/') ? wsPath : '/' + wsPath;
        const baseWs = window.getWsBaseUrl();
        let wsUrl = `${baseWs}${cleanPath}`;
        try {
            const tokenRes = await fetch(window.getApiUrl('/api/auth/ws-token'), {
                method: 'POST',
                credentials: 'include',
                cache: 'no-store'
            });
            if (tokenRes.ok) {
                const tokenJson = await tokenRes.json();
                const token = tokenJson && tokenJson.data && tokenJson.data.wsToken;
                if (token) {
                    wsUrl += (wsUrl.includes('?') ? '&' : '?') + 'wsToken=' + encodeURIComponent(token);
                }
            }
        } catch (e) {
            // Fallback to cookie-based WS handshake if same-origin
        }
        return new WebSocket(wsUrl);
    };
}

if (!window.__roFetchPatched && typeof window.fetch === 'function') {
    window.__roFetchPatched = true;
    const origFetch = window.fetch.bind(window);
    window.fetch = function (input, init) {
        const urlStr = typeof input === 'string' ? input : (input && input.url ? input.url : '');
        if (urlStr.includes('/api/')) {
            const opts = init ? Object.assign({}, init) : {};
            if (!opts.credentials) {
                opts.credentials = 'include';
            }
            return origFetch(input, opts);
        }
        return origFetch(input, init);
    };
}

document.addEventListener('DOMContentLoaded', function () {
    initSharedSidebar();
    initActiveNav();
    initBackToTop();
    initNavbarSearch();
    updateFooterYear();
    initPublicAuthNavbar();
});

// Shared consistent sidebar component for Admin and Counselor portals
function initSharedSidebar() {
    const sidebar = document.querySelector('aside.sidebar');
    if (!sidebar) return;

    const pathLower = window.location.pathname.toLowerCase();
    const isAdmin = pathLower.includes('/admin/');
    const isCounselor = pathLower.includes('/counselor/');
    if (!isAdmin && !isCounselor) return;

    const currentPage = window.location.pathname.split('/').pop() || 'dashboard.html';
    const normalizedPage = currentPage === 'groups.html' ? 'support-groups.html' : currentPage;

    const renderNavSection = (heading, items) => {
        const links = items.map(item => {
            const isActive = normalizedPage.toLowerCase() === item.href.toLowerCase();
            return `<a href="${item.href}" class="nav-item-custom${isActive ? ' active' : ''}">`
                 + `<i class="bi ${item.icon}"></i> ${item.label}</a>`;
        }).join('');
        return `<div class="sidebar-heading">${heading}</div>${links}`;
    };

    if (isAdmin) {
        sidebar.innerHTML = `
            <div class="sidebar-header">
                <img src="../assets/Sunrise Wellness Leaf Emblem.png" class="sidebar-logo" alt="Logo">
                <div>
                    <div class="sidebar-brand-text">Restraint <span>Obsession</span></div>
                    <span class="sidebar-role-badge badge-admin">Admin Portal</span>
                </div>
            </div>
            <div class="sidebar-nav">
                ${renderNavSection('Core Management', [
                    { href: 'dashboard.html', icon: 'bi-grid-1x2-fill', label: 'Overview Dashboard' },
                    { href: 'counselors.html', icon: 'bi-person-badge-fill', label: 'Counselor Approvals' },
                    { href: 'users.html', icon: 'bi-people-fill', label: 'User Management' }
                ])}
                ${renderNavSection('Content &amp; Community', [
                    { href: 'rehabilitation-centers.html', icon: 'bi-hospital-fill', label: 'Rehab Centers' },
                    { href: 'support-groups.html', icon: 'bi-collection-fill', label: 'Group Management' },
                    { href: 'awareness-content.html', icon: 'bi-journal-richtext', label: 'Awareness Content' },
                    { href: 'discussions.html', icon: 'bi-chat-left-dots-fill', label: 'Discussions' }
                ])}
                ${renderNavSection('System &amp; Insights', [
                    { href: 'reports.html', icon: 'bi-bar-chart-line-fill', label: 'Analytics &amp; Reports' },
                    { href: 'notifications.html', icon: 'bi-bell-fill', label: 'Notifications' }
                ])}
            </div>
            <div class="sidebar-footer">
                <div class="d-flex align-items-center justify-content-between">
                    <a href="../index.html" class="btn btn-sm btn-outline-secondary rounded-pill">
                        <i class="bi bi-globe me-1"></i> Public Site
                    </a>
                    <a href="../login.html" class="btn btn-sm btn-outline-danger rounded-pill" onclick="return window.handleLogout ? window.handleLogout(event) : true;" title="Logout">
                        <i class="bi bi-box-arrow-right"></i>
                    </a>
                </div>
            </div>`;
    } else if (isCounselor) {
        sidebar.innerHTML = `
            <div class="sidebar-header">
                <img src="../assets/Sunrise Wellness Leaf Emblem.png" class="sidebar-logo" alt="Logo">
                <div>
                    <div class="sidebar-brand-text">Restraint <span>Obsession</span></div>
                    <span class="sidebar-role-badge badge-counselor">Doctor / Counselor</span>
                </div>
            </div>
            <div class="sidebar-nav">
                ${renderNavSection('Clinical Overview', [
                    { href: 'dashboard.html', icon: 'bi-grid-1x2-fill', label: 'Dashboard' },
                    { href: 'profile.html', icon: 'bi-person-bounding-box', label: 'Profile &amp; Hours' },
                    { href: 'members.html', icon: 'bi-person-heart', label: 'Assigned Members' }
                ])}
                ${renderNavSection('Appointments', [
                    { href: 'counseling-requests.html', icon: 'bi-inbox-fill', label: 'Requests Queue' },
                    { href: 'sessions.html', icon: 'bi-calendar2-check-fill', label: 'Counseling Sessions' }
                ])}
                ${renderNavSection('Community &amp; Impact', [
                    { href: 'support-groups.html', icon: 'bi-collection-fill', label: 'Groups' },
                    { href: 'discussions.html', icon: 'bi-chat-left-dots-fill', label: 'Q&amp;A Discussions' },
                    { href: 'reports.html', icon: 'bi-bar-chart-line-fill', label: 'Activity Reports' }
                ])}
                ${renderNavSection('Communications', [
                    { href: 'notifications.html', icon: 'bi-bell-fill', label: 'Notifications' }
                ])}
            </div>
            <div class="sidebar-footer">
                <div class="d-flex align-items-center justify-content-between">
                    <a href="../index.html" class="btn btn-sm btn-outline-secondary rounded-pill">
                        <i class="bi bi-globe me-1"></i> Public
                    </a>
                    <a href="../login.html" class="btn btn-sm btn-outline-danger rounded-pill" onclick="return window.handleLogout ? window.handleLogout(event) : true;" title="Logout">
                        <i class="bi bi-box-arrow-right"></i>
                    </a>
                </div>
            </div>`;
    }
}

// Highlight the current page in the navigation bar automatically if not explicitly set
function initActiveNav() {
    const currentPath = window.location.pathname.split('/').pop() || 'index.html';
    
    // Public nav links
    const navLinks = document.querySelectorAll('.navbar-nav .nav-link');
    navLinks.forEach(link => {
        const href = link.getAttribute('href');
        if (href && (href === currentPath || (currentPath === '' && href === 'index.html'))) {
            link.classList.add('active');
        }
    });

    // Dashboard sidebar links
    const sidebarLinks = document.querySelectorAll('.sidebar-nav .nav-item-custom');
    sidebarLinks.forEach(link => {
        const href = link.getAttribute('href');
        if (href && href.endsWith(currentPath)) {
            link.classList.add('active');
        }
    });
}

// Back to top smooth scroll button
function initBackToTop() {
    let btn = document.querySelector('.back-to-top');
    if (!btn) {
        btn = document.createElement('button');
        btn.className = 'back-to-top';
        btn.setAttribute('aria-label', 'Back to top');
        btn.innerHTML = '<i class="bi bi-chevron-up"></i>';
        document.body.appendChild(btn);
    }

    window.addEventListener('scroll', function () {
        if (window.scrollY > 300) {
            btn.classList.add('show');
        } else {
            btn.classList.remove('show');
        }
    });

    btn.addEventListener('click', function () {
        window.scrollTo({
            top: 0,
            behavior: 'smooth'
        });
    });
}

// Search box in navbar simulation
function initNavbarSearch() {
    const searchForms = document.querySelectorAll('.search-box');
    searchForms.forEach(form => {
        form.addEventListener('submit', function (e) {
            e.preventDefault();
            const input = form.querySelector('input');
            const query = input ? input.value.trim() : '';
            if (query) {
                // If on resources or addiction types, filter or jump; otherwise navigate with query
                if (window.location.pathname.includes('resources.html') || window.location.pathname.includes('addiction-types.html')) {
                    if (window.filterCards) {
                        window.filterCards(query);
                    }
                } else {
                    window.location.href = (window.location.pathname.includes('/admin/') || window.location.pathname.includes('/counselor/') || window.location.pathname.includes('/member/') || window.location.pathname.includes('/visitor/')) 
                        ? '../resources.html?search=' + encodeURIComponent(query) 
                        : 'resources.html?search=' + encodeURIComponent(query);
                }
            }
        });
    });
}

// Auto-update footer copyright year across all pages
function updateFooterYear() {
    const year = String(new Date().getFullYear());
    const elements = document.querySelectorAll('#footerYear, [data-footer-year], .footer-year');
    elements.forEach(function (el) {
        el.textContent = year;
    });
}
window.updateFooterYear = updateFooterYear;

// Update public navigation bars with authenticated user name, role badge, dashboard link & logout
function initPublicAuthNavbar() {
    if (window.location.protocol === 'file:') return;
    const pathLower = window.location.pathname.toLowerCase();
    if (pathLower.endsWith('/login.html') || pathLower.endsWith('/register.html')
        || pathLower.endsWith('/forgot-password.html') || pathLower.endsWith('/change-password.html')) {
        return;
    }
    const navActions = document.querySelector('.nav-actions');
    if (!navActions || document.querySelector('.user-profile-menu')) return;

    const getCtx = function () {
        if (typeof window.getContextPath === 'function') return window.getContextPath();
        const p = window.location.pathname;
        if (p.toLowerCase().startsWith('/restraint')) {
            const idx = p.indexOf('/', 1);
            return idx !== -1 ? p.substring(0, idx) : p;
        }
        return '';
    };

    const apiMeUrl = window.getApiUrl('/api/auth/me');
    fetch(apiMeUrl, {
        headers: { 'Accept': 'application/json' },
        credentials: 'include',
        cache: 'no-store'
    })
    .then(function (res) {
        return res.ok ? res.json() : null;
    })
    .then(function (data) {
        if (!data || !data.authenticated || !data.user) return;
        const user = data.user;
        const role = (user.role || '').toUpperCase();
        const dashMap = {
            'MEMBER': '/member/dashboard.html',
            'COUNSELOR': '/counselor/dashboard.html',
            'ADMIN': '/admin/dashboard.html',
            'VISITOR': '/visitor/awareness.html'
        };
        const dashHref = getCtx() + (dashMap[role] || '/index.html');

        navActions.textContent = '';

        const userBadge = document.createElement('span');
        userBadge.className = 'd-inline-flex align-items-center gap-2 small fw-semibold text-body me-1';
        const nameSpan = document.createElement('span');
        nameSpan.textContent = user.fullName || user.email || 'Account';
        const rolePill = document.createElement('span');
        rolePill.className = 'badge bg-primary text-uppercase';
        rolePill.style.fontSize = '0.68rem';
        rolePill.textContent = role || 'USER';
        userBadge.appendChild(nameSpan);
        userBadge.appendChild(rolePill);

        const dashLink = document.createElement('a');
        dashLink.href = dashHref;
        dashLink.className = 'btn btn-primary btn-sm px-3';
        dashLink.textContent = 'Dashboard';

        const logoutBtn = document.createElement('button');
        logoutBtn.type = 'button';
        logoutBtn.className = 'btn btn-outline-danger btn-sm px-3';
        logoutBtn.textContent = 'Logout';
        logoutBtn.addEventListener('click', function (e) {
            if (typeof window.handleLogout === 'function') {
                window.handleLogout(e);
            } else {
                fetch(window.getApiUrl('/api/auth/logout'), { method: 'POST', credentials: 'include', cache: 'no-store' })
                    .finally(function () {
                        window.location.replace(getCtx() + '/login.html?logout=1');
                    });
            }
        });

        navActions.appendChild(userBadge);
        navActions.appendChild(dashLink);
        navActions.appendChild(logoutBtn);
    })
    .catch(function () {
        // Leave default guest Login/Register buttons intact
    });
}

if (typeof window.escapeHtml !== 'function') {
    window.escapeHtml = function (str) {
        if (str === null || str === undefined) return '';
        return String(str).replace(/[&<>"']/g, function (m) {
            return ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[m];
        });
    };
}
