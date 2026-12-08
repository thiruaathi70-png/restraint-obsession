/**
 * RESTRAINT OBSESSION - CLIENT AUTHENTICATION GUARD
 * Verifies active authenticated session and role authorization for dashboard portals.
 * Redirects unauthenticated visitors to login.html.
 * Redirects unauthorized role attempts to the user's correct dashboard.
 */

window.RO_CONFIG = window.RO_CONFIG || {
    RENDER_BACKEND_URL: 'https://restraint-obsession.onrender.com',
    API_BASE_URL: ''
};

window.getContextPath = function () {
    const path = window.location.pathname;
    const lower = path.toLowerCase();
    if (lower.startsWith('/restraint')) {
        const nextSlash = path.indexOf('/', 1);
        return nextSlash !== -1 ? path.substring(0, nextSlash) : path;
    }
    return '';
};

window.getApiUrl = function (endpoint) {
    const clean = endpoint.startsWith('/') ? endpoint : '/' + endpoint;
    const configuredBase = (window.RO_CONFIG && window.RO_CONFIG.API_BASE_URL)
        ? window.RO_CONFIG.API_BASE_URL.replace(/\/+$/, '')
        : '';
    if (configuredBase) {
        return configuredBase + clean;
    }
    const base = window.getContextPath();
    return base + clean;
};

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

window.handleLogout = function (event) {
    if (event && typeof event.preventDefault === 'function') {
        event.preventDefault();
    }
    const ctx = window.getContextPath();
    window.currentUser = null;
    try {
        const authKeys = ['currentUser', 'user', 'authToken', 'userRole', 'userId', 'loggedInUser'];
        authKeys.forEach(function (k) {
            sessionStorage.removeItem(k);
            localStorage.removeItem(k);
        });
    } catch (e) {
        // Ignore storage restrictions
    }
    fetch(window.getApiUrl('/api/auth/logout'), {
        method: 'POST',
        credentials: 'include',
        cache: 'no-store'
    }).finally(function () {
        window.location.replace(ctx + '/login.html?logout=1');
    });
    return false;
};

(function () {
    if (window.location.protocol === 'file:') {
        return;
    }

    const currentPath = window.location.pathname.toLowerCase();
    const isLoginPage = currentPath.endsWith('/login.html') || currentPath.endsWith('/login');
    const isLogoutAction = window.location.search.includes('logout');

    let requiredRole = null;
    if (currentPath.includes('/admin/')) {
        requiredRole = 'admin';
    } else if (currentPath.includes('/counselor/')) {
        requiredRole = 'counselor';
    } else if (currentPath.includes('/member/')) {
        requiredRole = 'member';
    }

    const isSharedAuthPage = currentPath.endsWith('/change-password.html')
        || currentPath.endsWith('/consultation-room.html')
        || currentPath.endsWith('/group-chat.html');

    // Public pages other than login.html and shared authenticated pages don't require portal guard
    if (!requiredRole && !isLoginPage && !isSharedAuthPage) {
        return;
    }

    const roleDashboardMap = {
        'member': '/member/dashboard.html',
        'counselor': '/counselor/dashboard.html',
        'admin': '/admin/dashboard.html',
        'visitor': '/visitor/awareness.html'
    };

    function showAuthRedirectBanner() {
        try {
            const params = new URLSearchParams(window.location.search);
            const authMsg = params.get('auth_msg');
            if (!authMsg) return;

            const renderBanner = function () {
                if (document.getElementById('roAuthRedirectAlert')) return;
                const alertEl = document.createElement('div');
                alertEl.id = 'roAuthRedirectAlert';
                alertEl.className = 'alert alert-warning alert-dismissible fade show d-flex align-items-center gap-2 shadow-sm mb-3';
                alertEl.setAttribute('role', 'alert');

                const icon = document.createElement('i');
                icon.className = 'bi bi-shield-exclamation fs-5';
                const textSpan = document.createElement('span');
                textSpan.textContent = authMsg;
                const closeBtn = document.createElement('button');
                closeBtn.type = 'button';
                closeBtn.className = 'btn-close';
                closeBtn.setAttribute('data-bs-dismiss', 'alert');
                closeBtn.setAttribute('aria-label', 'Close');

                alertEl.appendChild(icon);
                alertEl.appendChild(textSpan);
                alertEl.appendChild(closeBtn);

                const container = document.querySelector('.dashboard-page-body')
                    || document.querySelector('main .container-fluid')
                    || document.querySelector('main')
                    || document.body;
                if (container) {
                    container.insertBefore(alertEl, container.firstChild);
                }
            };

            if (document.readyState === 'loading') {
                document.addEventListener('DOMContentLoaded', renderBanner);
            } else {
                renderBanner();
            }

            params.delete('auth_msg');
            const qs = params.toString();
            const cleanUrl = window.location.pathname + (qs ? '?' + qs : '') + window.location.hash;
            window.history.replaceState({}, document.title, cleanUrl);
        } catch (e) {
            // Ignore URL parsing issues
        }
    }

    showAuthRedirectBanner();

    const apiUrl = window.getApiUrl('/api/auth/me');

    fetch(apiUrl, {
        headers: { 'Accept': 'application/json' },
        credentials: 'include',
        cache: 'no-store'
    })
    .then(res => {
        if (!res.ok) {
            throw new Error('Unauthenticated');
        }
        return res.json();
    })
    .then(data => {
        const ctx = window.getContextPath();

        // If on login.html and user is already authenticated (and not explicitly logging out)
        if (isLoginPage) {
            if (data.authenticated && data.user && !isLogoutAction) {
                const role = (data.user.role || '').toLowerCase();
                const relTarget = roleDashboardMap[role] || '/login.html';
                window.location.replace(ctx + relTarget);
            }
            return;
        }

        // On protected portals / shared authenticated pages
        if (!data.authenticated || !data.user) {
            throw new Error('Unauthenticated');
        }

        const userRole = (data.user.role || '').toLowerCase();
        window.currentUser = data.user;

        // Mandatory password change enforcement: if user has a temporary password,
        // force them to change it on change-password.html before accessing other portals
        if (data.user.mustChangePassword && !currentPath.endsWith('/change-password.html')) {
            window.location.replace(ctx + '/change-password.html');
            return;
        }

        // Strict Role Authorization Check: no cross-role access (Admin cannot open Member/Counselor portals)
        if (requiredRole && userRole !== requiredRole) {
            console.warn(`Role mismatch: portal requires ${requiredRole}, active session is ${userRole}. Redirecting to authorized dashboard.`);
            const relTarget = roleDashboardMap[userRole];
            const msg = encodeURIComponent('Access denied: redirected to your authorized ' + userRole.toUpperCase() + ' dashboard.');
            const targetUrl = relTarget
                ? (ctx + relTarget + '?auth_msg=' + msg)
                : (ctx + '/login.html?msg=auth_required');
            window.location.replace(targetUrl);
            return;
        }

        if (isSharedAuthPage && userRole === 'visitor') {
            window.location.replace(ctx + '/visitor/awareness.html?auth_msg=' + encodeURIComponent('Please register or log in as a Member to access this feature.'));
            return;
        }

        // Dynamically populate user headers across all portal templates
        function applyUserHeader() {
            const user = data.user;
            if (!user) return;

            let initials = 'U';
            if (user.fullName) {
                const parts = user.fullName.trim().split(/\s+/);
                if (parts.length >= 2) {
                    initials = (parts[0][0] + parts[parts.length - 1][0]).toUpperCase();
                } else if (parts[0].length >= 2) {
                    initials = parts[0].substring(0, 2).toUpperCase();
                } else {
                    initials = parts[0].substring(0, 1).toUpperCase();
                }
            }

            document.querySelectorAll('.user-avatar').forEach(avatar => {
                const photo = user.profilePhoto || user.profileImage;
                if (photo) {
                    const fullImg = photo.startsWith('http') || photo.startsWith('/') ? photo : (ctx + '/' + photo);
                    avatar.innerHTML = `<img src="${fullImg}" alt="Avatar" class="rounded-circle w-100 h-100" style="object-fit:cover;">`;
                } else {
                    avatar.textContent = initials;
                }
            });

            const roleLabel = (user.role || '').toUpperCase();

            document.querySelectorAll('.user-profile-menu').forEach(menu => {
                const nameEl = menu.querySelector('small.fw-bold, span.fw-bold, .user-name');
                if (nameEl && user.fullName) {
                    nameEl.textContent = user.fullName;
                }
                const emailEl = menu.querySelector('small.text-muted, .user-email');
                if (emailEl && user.email) {
                    emailEl.textContent = user.email;
                }
                if (roleLabel) {
                    let badge = menu.querySelector('.user-role-badge');
                    if (!badge) {
                        badge = document.createElement('span');
                        badge.className = 'badge bg-primary-subtle text-primary border border-primary-subtle text-uppercase user-role-badge ms-2';
                        badge.style.fontSize = '0.65rem';
                        badge.style.letterSpacing = '0.03em';
                        const infoBox = (nameEl && nameEl.parentElement) ? nameEl.parentElement : menu;
                        infoBox.appendChild(badge);
                    }
                    badge.textContent = roleLabel;
                }
            });

            document.querySelectorAll('a[href*="login.html"]').forEach(link => {
                const text = link.textContent.toLowerCase();
                if (text.includes('sign out') || text.includes('logout') || link.querySelector('.bi-box-arrow-right')) {
                    link.addEventListener('click', function (e) {
                        window.handleLogout(e);
                    });
                }
            });

            window.dispatchEvent(new CustomEvent('user-authenticated', { detail: user }));
        }

        if (document.readyState === 'loading') {
            document.addEventListener('DOMContentLoaded', applyUserHeader);
        } else {
            applyUserHeader();
        }
    })
    .catch(() => {
        if (!isLoginPage && (requiredRole || isSharedAuthPage)) {
            const ctx = window.getContextPath();
            window.location.replace(`${ctx}/login.html?msg=auth_required&return_url=${encodeURIComponent(window.location.pathname)}`);
        }
    });
})();
