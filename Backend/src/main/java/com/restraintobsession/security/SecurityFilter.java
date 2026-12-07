package com.restraintobsession.security;

import com.restraintobsession.util.JsonUtil;
import java.io.IOException;
import java.net.URLEncoder;
import java.util.HashMap;
import java.util.Map;
import javax.servlet.*;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

/**
 * Enterprise Centralized Security and Role-Based Authorization Filter.
 * Enforces server-side authentication and role restrictions across both JSP
 * and HTML/API portal routes.
 */
public class SecurityFilter implements Filter {

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {}

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;

        // Prevent history caching for all protected endpoints
        res.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        res.setHeader("Pragma", "no-cache");
        res.setDateHeader("Expires", 0);

        String uri = req.getRequestURI();
        String contextPath = req.getContextPath();
        String relativePath = uri.substring(contextPath.length()).toLowerCase();

        boolean isApi = relativePath.startsWith("/api/");

        // 0. Explicitly block any Admin Forgot Password / Password Recovery route at the backend level
        if (relativePath.startsWith("/admin/forgot-password")
                || relativePath.startsWith("/api/admin/forgot-password")
                || relativePath.startsWith("/api/admin/reset-password")) {
            if (isApi) {
                res.setStatus(HttpServletResponse.SC_FORBIDDEN);
                res.setContentType("application/json;charset=UTF-8");
                Map<String, Object> err = new HashMap<>();
                err.put("success", false);
                err.put("message", "Password recovery is strictly disabled for Admin accounts.");
                res.getWriter().write(JsonUtil.toJson(err));
            } else {
                res.sendError(HttpServletResponse.SC_FORBIDDEN, "Password recovery is strictly disabled for Admin accounts.");
            }
            return;
        }

        HttpSession session = req.getSession(false);
        Long userId = SessionUtil.getUserId(session);
        String userRole = SessionUtil.getUserRole(session);

        // 1. Authentication Check & Session Validity (invalidated if password was reset/changed or role/status changed)
        if (session != null && (!SessionUtil.isAuthenticated(session)
                || (userId != null && !SessionUtil.isSessionStillValid(session, userId)))) {
            SessionUtil.invalidateSession(req, res);
            session = null;
            userId = null;
            userRole = null;
        }
        if (session == null || userId == null || userRole == null) {
            if (isApi) {
                res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                res.setContentType("application/json;charset=UTF-8");
                Map<String, Object> err = new HashMap<>();
                err.put("success", false);
                err.put("message", "Authentication required. Please sign in to continue.");
                res.getWriter().write(JsonUtil.toJson(err));
            } else {
                String returnTarget = req.getRequestURI();
                String loginUrl = contextPath + "/login.html?msg=auth_required&return_url="
                        + URLEncoder.encode(returnTarget, "UTF-8");
                res.sendRedirect(loginUrl);
            }
            return;
        }

        userRole = userRole.toUpperCase();

        // 2. Mandatory Password Change Check
        // If a temporary password was issued (counselor approval or admin reset),
        // the user MUST change their password before accessing any other portal areas.
        Boolean mustChangePassword = (Boolean) session.getAttribute("mustChangePassword");
        if (Boolean.TRUE.equals(mustChangePassword)) {
            boolean isPasswordChangeRoute = relativePath.equals("/change-password.html")
                    || relativePath.equals("/change-password")
                    || relativePath.startsWith("/api/auth/change-password")
                    || relativePath.startsWith("/api/auth/me")
                    || relativePath.startsWith("/api/auth/logout");

            if (!isPasswordChangeRoute) {
                if (isApi) {
                    res.setStatus(HttpServletResponse.SC_FORBIDDEN);
                    res.setContentType("application/json;charset=UTF-8");
                    Map<String, Object> err = new HashMap<>();
                    err.put("success", false);
                    err.put("must_change_password", true);
                    err.put("message", "Mandatory password change required before accessing portal services.");
                    res.getWriter().write(JsonUtil.toJson(err));
                } else {
                    res.sendRedirect(contextPath + "/change-password.html");
                }
                return;
            }
        }

        // 3. Strict Role-Based Access Control (RBAC)
        // - ADMIN: Access only to Admin pages and APIs
        // - COUNSELOR: Access only to Counselor pages and APIs
        // - MEMBER: Access only to Member pages and APIs
        // - VISITOR: Public pages only
        boolean isAuthorized = false;
        String targetPortal = null;

        if (relativePath.equals("/admin") || relativePath.startsWith("/admin/") || relativePath.startsWith("/api/admin/")) {
            isAuthorized = SessionUtil.ROLE_ADMIN.equals(userRole);
            targetPortal = "Admin";
        } else if (relativePath.equals("/counselor") || relativePath.startsWith("/counselor/") || relativePath.startsWith("/api/counselor/")) {
            isAuthorized = SessionUtil.ROLE_COUNSELOR.equals(userRole);
            targetPortal = "Counselor";
        } else if (relativePath.equals("/member") || relativePath.startsWith("/member/") || relativePath.startsWith("/api/member/")) {
            isAuthorized = SessionUtil.ROLE_MEMBER.equals(userRole);
            targetPortal = "Member";
        } else {
            // Other protected resources (consultation-room.html, group-chat.html, notifications, etc.)
            isAuthorized = SessionUtil.ROLE_MEMBER.equals(userRole)
                    || SessionUtil.ROLE_COUNSELOR.equals(userRole)
                    || SessionUtil.ROLE_ADMIN.equals(userRole);
            targetPortal = "Portal";
        }

        if (!isAuthorized) {
            if (isApi) {
                res.setStatus(HttpServletResponse.SC_FORBIDDEN);
                res.setContentType("application/json;charset=UTF-8");
                Map<String, Object> err = new HashMap<>();
                err.put("success", false);
                err.put("message", "Access denied. Insufficient permissions for this portal.");
                res.getWriter().write(JsonUtil.toJson(err));
            } else {
                String roleLabel = formatRoleLabel(userRole);
                String denyMsg = "Access denied: You are signed in as " + roleLabel
                        + " and cannot access " + targetPortal + " pages.";
                session.setAttribute("ERROR_MSG", denyMsg);
                res.sendRedirect(SessionUtil.getPortalRedirectUrl(contextPath, userRole, denyMsg));
            }
            return;
        }

        // Redirect bare portal directory URLs to the role's dashboard
        if (relativePath.equals("/admin") || relativePath.equals("/admin/")) {
            res.sendRedirect(contextPath + "/admin/dashboard.html");
            return;
        }
        if (relativePath.equals("/counselor") || relativePath.equals("/counselor/")) {
            res.sendRedirect(contextPath + "/counselor/dashboard.html");
            return;
        }
        if (relativePath.equals("/member") || relativePath.equals("/member/")) {
            res.sendRedirect(contextPath + "/member/dashboard.html");
            return;
        }

        chain.doFilter(request, response);
    }

    private String formatRoleLabel(String role) {
        if (SessionUtil.ROLE_ADMIN.equals(role)) return "Admin";
        if (SessionUtil.ROLE_COUNSELOR.equals(role)) return "Counselor";
        if (SessionUtil.ROLE_MEMBER.equals(role)) return "Member";
        if (SessionUtil.ROLE_VISITOR.equals(role)) return "Visitor";
        return "User";
    }

    @Override
    public void destroy() {}
}
