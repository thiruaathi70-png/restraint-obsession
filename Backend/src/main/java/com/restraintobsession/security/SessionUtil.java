package com.restraintobsession.security;

import com.restraintobsession.dao.UserDAO;
import com.restraintobsession.model.User;
import java.io.Serializable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

/**
 * Centralized Canonical Session Management Utility for Restraint Obsession.
 * Ensures consistent session lifecycle, session fixation protection, and
 * synchronized attribute naming across all Servlets, JSPs, Filters, and WebSockets.
 */
public final class SessionUtil implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(SessionUtil.class.getName());

    // Canonical Standard Attribute Keys
    public static final String ATTR_USER_ID = "loggedInUserId";
    public static final String ATTR_USER_NAME = "loggedInUserName";
    public static final String ATTR_USER_EMAIL = "loggedInUserEmail";
    public static final String ATTR_USER_ROLE = "loggedInUserRole";
    public static final String ATTR_USER_OBJ = "loggedInUser";
    public static final String ATTR_SESSION_AUTH_TIME = "sessionAuthTime";

    // Unified Required Session Attribute Keys
    public static final String ATTR_KEY_USER_ID = "userId";
    public static final String ATTR_KEY_EMAIL = "email";
    public static final String ATTR_KEY_ROLE = "role";
    public static final String ATTR_KEY_AUTHENTICATED = "authenticated";
    public static final String ATTR_KEY_ACCOUNT_STATUS = "accountStatus";

    private static final ConcurrentHashMap<Long, Long> PASSWORD_INVALIDATION_WATERMARK = new ConcurrentHashMap<>();

    // Backward-Compatibility Attribute Keys
    public static final String LEGACY_USER_ID = "userId";
    public static final String LEGACY_USER_NAME = "userName";
    public static final String LEGACY_USER_EMAIL = "userEmail";
    public static final String LEGACY_USER_ROLE = "userRole";
    public static final String LEGACY_USER_OBJ = "LOGGED_IN_USER";

    // Canonical Constants
    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_COUNSELOR = "COUNSELOR";
    public static final String ROLE_MEMBER = "MEMBER";
    public static final String ROLE_VISITOR = "VISITOR";

    public static final int SESSION_TIMEOUT_SECONDS = 30 * 60; // 30 minutes

    private SessionUtil() {}

    /**
     * Regenerates the session ID to protect against session fixation attacks.
     * Clears and invalidates any existing session, creates a fresh session, and
     * rotates the session ID using Servlet 3.1 APIs if needed.
     */
    public static HttpSession regenerateSession(HttpServletRequest request) {
        HttpSession oldSession = request.getSession(false);
        String oldSessionId = null;
        if (oldSession != null) {
            try {
                oldSessionId = oldSession.getId();
                java.util.Enumeration<String> names = oldSession.getAttributeNames();
                while (names.hasMoreElements()) {
                    oldSession.removeAttribute(names.nextElement());
                }
                oldSession.invalidate();
            } catch (IllegalStateException ignored) {}
        }
        HttpSession newSession = request.getSession(true);
        if (oldSessionId != null && oldSessionId.equals(newSession.getId())) {
            try {
                request.changeSessionId();
            } catch (IllegalStateException ignored) {}
        }
        newSession.setMaxInactiveInterval(SESSION_TIMEOUT_SECONDS);
        return newSession;
    }

    /**
     * Stores canonical authenticated identity consistently in HttpSession.
     */
    public static void setAuthenticatedUser(HttpSession session,
                                            long userId,
                                            String fullName,
                                            String email,
                                            String role,
                                            Object userObj) {
        String status = "ACTIVE";
        if (userObj instanceof com.restraint.model.User) {
            String s = ((com.restraint.model.User) userObj).getAccountStatus();
            if (s != null && !s.trim().isEmpty()) status = s;
        } else if (userObj instanceof com.restraintobsession.model.User) {
            String s = ((com.restraintobsession.model.User) userObj).getAccountStatus();
            if (s != null && !s.trim().isEmpty()) status = s;
        }
        setAuthenticatedUser(session, userId, fullName, email, role, status, userObj);
    }

    /**
     * Stores canonical authenticated identity consistently in HttpSession.
     * Populates userId, email, role, authenticated, accountStatus, and synchronized
     * compatibility keys so all Servlets, JSPs, and Filters observe identical state.
     */
    public static void setAuthenticatedUser(HttpSession session,
                                            long userId,
                                            String fullName,
                                            String email,
                                            String role,
                                            String accountStatus,
                                            Object userObj) {
        if (session == null) return;

        String normRole = (role != null && !role.trim().isEmpty()) ? role.trim().toUpperCase() : ROLE_MEMBER;
        String normName = (fullName != null) ? fullName.trim() : "";
        String normEmail = (email != null) ? email.trim().toLowerCase() : "";
        String normStatus = (accountStatus != null && !accountStatus.trim().isEmpty())
                ? accountStatus.trim().toUpperCase() : "ACTIVE";

        // Required unified session attributes
        session.setAttribute(ATTR_KEY_USER_ID, userId);
        session.setAttribute(ATTR_KEY_EMAIL, normEmail);
        session.setAttribute(ATTR_KEY_ROLE, normRole);
        session.setAttribute(ATTR_KEY_AUTHENTICATED, Boolean.TRUE);
        session.setAttribute(ATTR_KEY_ACCOUNT_STATUS, normStatus);

        // Standard canonical attributes
        session.setAttribute(ATTR_USER_ID, userId);
        session.setAttribute(ATTR_USER_NAME, normName);
        session.setAttribute(ATTR_USER_EMAIL, normEmail);
        session.setAttribute(ATTR_USER_ROLE, normRole);
        session.setAttribute(ATTR_SESSION_AUTH_TIME, System.currentTimeMillis());

        // Legacy compatibility attributes
        session.setAttribute(LEGACY_USER_NAME, normName);
        session.setAttribute(LEGACY_USER_EMAIL, normEmail);
        session.setAttribute(LEGACY_USER_ROLE, normRole);

        // Store user object model
        if (userObj != null) {
            session.setAttribute(ATTR_USER_OBJ, userObj);
            session.setAttribute(LEGACY_USER_OBJ, userObj);
        } else {
            // Lazy bridge to legacy com.restraint.model.User if possible
            try {
                com.restraint.dao.UserDAO dao = new com.restraint.dao.UserDAO();
                com.restraint.model.User legacyUser = dao.findById((int) userId);
                if (legacyUser != null) {
                    session.setAttribute(ATTR_USER_OBJ, legacyUser);
                    session.setAttribute(LEGACY_USER_OBJ, legacyUser);
                }
            } catch (Exception ignored) {}
        }
    }

    /**
     * Safely retrieves the authenticated user ID as Long.
     * Returns null if unauthenticated.
     */
    public static Long getUserId(HttpSession session) {
        if (session == null) return null;

        Object raw = session.getAttribute(ATTR_USER_ID);
        if (raw == null) {
            raw = session.getAttribute(ATTR_KEY_USER_ID);
        }
        if (raw instanceof Number) {
            return ((Number) raw).longValue();
        }

        // Check user object model
        Object userObj = session.getAttribute(ATTR_USER_OBJ);
        if (userObj == null) {
            userObj = session.getAttribute(LEGACY_USER_OBJ);
        }
        if (userObj instanceof com.restraint.model.User) {
            return (long) ((com.restraint.model.User) userObj).getUserId();
        }
        if (userObj instanceof com.restraintobsession.model.User) {
            return ((com.restraintobsession.model.User) userObj).getUserId();
        }

        return null;
    }

    /**
     * Safely retrieves the authenticated user role in uppercase (e.g. "MEMBER", "COUNSELOR", "ADMIN").
     * Returns null if unauthenticated.
     */
    public static String getUserRole(HttpSession session) {
        if (session == null) return null;

        Object raw = session.getAttribute(ATTR_USER_ROLE);
        if (raw == null) {
            raw = session.getAttribute(ATTR_KEY_ROLE);
        }
        if (raw == null) {
            raw = session.getAttribute(LEGACY_USER_ROLE);
        }
        if (raw instanceof String) {
            String trimmed = ((String) raw).trim();
            return trimmed.isEmpty() ? null : trimmed.toUpperCase();
        }

        Object userObj = session.getAttribute(ATTR_USER_OBJ);
        if (userObj == null) {
            userObj = session.getAttribute(LEGACY_USER_OBJ);
        }
        if (userObj instanceof com.restraint.model.User) {
            String r = ((com.restraint.model.User) userObj).getRole();
            return (r != null && !r.trim().isEmpty()) ? r.trim().toUpperCase() : null;
        }
        if (userObj instanceof com.restraintobsession.model.User) {
            String r = ((com.restraintobsession.model.User) userObj).getRole();
            return (r != null && !r.trim().isEmpty()) ? r.trim().toUpperCase() : null;
        }

        return null;
    }

    /**
     * Safely retrieves the authenticated user full name.
     */
    public static String getUserName(HttpSession session) {
        if (session == null) return null;

        Object raw = session.getAttribute(ATTR_USER_NAME);
        if (raw == null) {
            raw = session.getAttribute(LEGACY_USER_NAME);
        }
        if (raw instanceof String) return (String) raw;

        Object userObj = session.getAttribute(ATTR_USER_OBJ);
        if (userObj == null) {
            userObj = session.getAttribute(LEGACY_USER_OBJ);
        }
        if (userObj instanceof com.restraint.model.User) {
            return ((com.restraint.model.User) userObj).getFullName();
        }
        if (userObj instanceof com.restraintobsession.model.User) {
            return ((com.restraintobsession.model.User) userObj).getFullName();
        }

        return null;
    }

    /**
     * Safely retrieves the authenticated user email.
     */
    public static String getUserEmail(HttpSession session) {
        if (session == null) return null;

        Object raw = session.getAttribute(ATTR_USER_EMAIL);
        if (raw == null) {
            raw = session.getAttribute(ATTR_KEY_EMAIL);
        }
        if (raw == null) {
            raw = session.getAttribute(LEGACY_USER_EMAIL);
        }
        if (raw instanceof String) return (String) raw;

        Object userObj = session.getAttribute(ATTR_USER_OBJ);
        if (userObj == null) {
            userObj = session.getAttribute(LEGACY_USER_OBJ);
        }
        if (userObj instanceof com.restraint.model.User) {
            return ((com.restraint.model.User) userObj).getEmail();
        }
        if (userObj instanceof com.restraintobsession.model.User) {
            return ((com.restraintobsession.model.User) userObj).getEmail();
        }

        return null;
    }

    /**
     * Safely retrieves the authenticated accountStatus in uppercase.
     */
    public static String getAccountStatus(HttpSession session) {
        if (session == null) return null;
        Object raw = session.getAttribute(ATTR_KEY_ACCOUNT_STATUS);
        if (raw instanceof String && !((String) raw).trim().isEmpty()) {
            return ((String) raw).trim().toUpperCase();
        }
        Object userObj = session.getAttribute(ATTR_USER_OBJ);
        if (userObj == null) {
            userObj = session.getAttribute(LEGACY_USER_OBJ);
        }
        if (userObj instanceof com.restraint.model.User) {
            String s = ((com.restraint.model.User) userObj).getAccountStatus();
            return (s != null) ? s.trim().toUpperCase() : null;
        }
        if (userObj instanceof com.restraintobsession.model.User) {
            String s = ((com.restraintobsession.model.User) userObj).getAccountStatus();
            return (s != null) ? s.trim().toUpperCase() : null;
        }
        return null;
    }

    /**
     * Checks if active session represents an authenticated user.
     */
    public static boolean isAuthenticated(HttpSession session) {
        if (session == null) return false;
        Object authFlag = session.getAttribute(ATTR_KEY_AUTHENTICATED);
        if (Boolean.FALSE.equals(authFlag)) {
            return false;
        }
        return getUserId(session) != null && getUserRole(session) != null;
    }

    /**
     * Checks if active session is an ADMIN.
     */
    public static boolean isAdmin(HttpSession session) {
        return ROLE_ADMIN.equals(getUserRole(session));
    }

    /**
     * Checks if active session is a COUNSELOR.
     */
    public static boolean isCounselor(HttpSession session) {
        return ROLE_COUNSELOR.equals(getUserRole(session));
    }

    /**
     * Checks if active session is a MEMBER.
     */
    public static boolean isMember(HttpSession session) {
        return ROLE_MEMBER.equals(getUserRole(session));
    }

    /**
     * Checks if active session is a VISITOR.
     */
    public static boolean isVisitor(HttpSession session) {
        return ROLE_VISITOR.equals(getUserRole(session));
    }

    /**
     * Returns the canonical dashboard/landing path (relative to contextPath) for a given role.
     */
    public static String getDashboardPathForRole(String role) {
        if (role == null) return "/login.html";
        switch (role.trim().toUpperCase()) {
            case ROLE_ADMIN:
                return "/admin/dashboard.html";
            case ROLE_COUNSELOR:
                return "/counselor/dashboard.html";
            case ROLE_MEMBER:
                return "/member/dashboard.html";
            case ROLE_VISITOR:
                return "/visitor/awareness.html";
            default:
                return "/login.html";
        }
    }

    /**
     * Builds a role-appropriate dashboard redirect URL with an optional message query parameter.
     */
    public static String getPortalRedirectUrl(String contextPath, String role, String message) {
        String base = (contextPath != null ? contextPath : "") + getDashboardPathForRole(role);
        if (message == null || message.trim().isEmpty()) {
            return base;
        }
        try {
            return base + "?auth_msg=" + java.net.URLEncoder.encode(message.trim(), "UTF-8");
        } catch (java.io.UnsupportedEncodingException e) {
            return base;
        }
    }

    public static void markPasswordChanged(long userId) {
        if (userId > 0) {
            PASSWORD_INVALIDATION_WATERMARK.put(userId, System.currentTimeMillis());
        }
    }

    /**
     * Refreshes the current active session's authentication timestamp after the logged-in
     * user changes their own password, keeping this session valid while prior sessions remain invalidated.
     */
    public static void refreshSessionAuthTime(HttpSession session) {
        if (session != null) {
            session.setAttribute(ATTR_SESSION_AUTH_TIME, System.currentTimeMillis() + 2000L);
            session.setAttribute("mustChangePassword", false);
        }
    }

    /**
     * Checks whether the authenticated session is still valid after any password reset/change,
     * role change, or account suspension/deactivation.
     */
    public static boolean isSessionStillValid(HttpSession session, long userId) {
        if (session == null || userId <= 0) return false;
        try {
            if (Boolean.FALSE.equals(session.getAttribute(ATTR_KEY_AUTHENTICATED))) {
                return false;
            }
            Object rawAuthTime = session.getAttribute(ATTR_SESSION_AUTH_TIME);
            Long sessionAuthTime = (rawAuthTime instanceof Number) ? ((Number) rawAuthTime).longValue() : null;

            Long watermark = PASSWORD_INVALIDATION_WATERMARK.get(userId);
            if (watermark != null && (sessionAuthTime == null || watermark > sessionAuthTime)) {
                return false;
            }

            String sessionRole = getUserRole(session);
            User user = new UserDAO().findById(userId);
            if (user == null || !"ACTIVE".equalsIgnoreCase(user.getAccountStatus())) {
                return false;
            }
            if (sessionRole != null && user.getRole() != null && !sessionRole.equalsIgnoreCase(user.getRole())) {
                return false;
            }
            if (user.getPasswordChangedAt() != null && sessionAuthTime != null
                    && user.getPasswordChangedAt().getTime() > (sessionAuthTime + 1000L)) {
                return false;
            }
            if ("COUNSELOR".equalsIgnoreCase(user.getRole())
                    && user.getCounselorApprovalStatus() != null
                    && !"APPROVED".equalsIgnoreCase(user.getCounselorApprovalStatus())) {
                return false;
            }
            session.setAttribute(ATTR_KEY_ACCOUNT_STATUS, user.getAccountStatus().toUpperCase());
            return true;
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Failed to validate active session state for userId=" + userId + " (fail-closed)", e);
            return false;
        }
    }

    /**
     * Completely invalidates the current browser session and expires the JSESSIONID cookie.
     * Does not touch unrelated sessions belonging to other browser profiles.
     */
    public static void invalidateSession(HttpServletRequest request, HttpServletResponse response) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            try {
                java.util.Enumeration<String> names = session.getAttributeNames();
                while (names.hasMoreElements()) {
                    session.removeAttribute(names.nextElement());
                }
                session.invalidate();
            } catch (IllegalStateException ignored) {}
        }

        if (response != null) {
            String ctx = request.getContextPath();
            String cookiePath = (ctx != null && !ctx.isEmpty()) ? ctx : "/";

            Cookie cookie = new Cookie("JSESSIONID", "");
            cookie.setPath(cookiePath);
            cookie.setMaxAge(0);
            cookie.setHttpOnly(true);
            response.addCookie(cookie);

            // Also clear for root path in case cookie was set on /
            if (!"/".equals(cookiePath)) {
                Cookie rootCookie = new Cookie("JSESSIONID", "");
                rootCookie.setPath("/");
                rootCookie.setMaxAge(0);
                rootCookie.setHttpOnly(true);
                response.addCookie(rootCookie);
            }

            response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
            response.setHeader("Pragma", "no-cache");
            response.setDateHeader("Expires", 0);
        }
    }
}
