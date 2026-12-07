package com.restraint.controller;

import com.restraint.dao.AuditLogDAO;
import com.restraint.model.User;
import com.restraint.util.CsrfUtil;
import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

public abstract class BaseServlet extends HttpServlet {

    protected AuditLogDAO auditLogDAO = new AuditLogDAO();

    protected User getCurrentUser(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            Long userId = com.restraintobsession.security.SessionUtil.getUserId(session);
            if (userId == null) return null;
            if (!com.restraintobsession.security.SessionUtil.isSessionStillValid(session, userId)) {
                com.restraintobsession.security.SessionUtil.invalidateSession(request, null);
                return null;
            }

            Object userObj = session.getAttribute(com.restraintobsession.security.SessionUtil.ATTR_USER_OBJ);
            if (userObj instanceof User) {
                return (User) userObj;
            }
            userObj = session.getAttribute(com.restraintobsession.security.SessionUtil.LEGACY_USER_OBJ);
            if (userObj instanceof User) {
                return (User) userObj;
            }

            User u = new com.restraint.dao.UserDAO().findById(userId.intValue());
            if (u != null) {
                com.restraintobsession.security.SessionUtil.setAuthenticatedUser(
                    session, u.getUserId(), u.getFullName(), u.getEmail(), u.getRole(), u
                );
                return u;
            }
        }
        return null;
    }

    protected boolean isLoggedIn(HttpServletRequest request) {
        return getCurrentUser(request) != null;
    }

    /**
     * Validates active session and account status. Redirects to login if unauthenticated or blocked.
     */
    protected User requireUser(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        response.setHeader("Pragma", "no-cache");
        response.setDateHeader("Expires", 0);

        User user = getCurrentUser(request);
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login?msg=auth_required");
            return null;
        }

        if (user.isBlocked()) {
            HttpSession session = request.getSession(false);
            if (session != null) {
                session.invalidate();
            }
            response.sendRedirect(request.getContextPath() + "/login?error=blocked");
            return null;
        }

        return user;
    }

    /**
     * Validates active session AND strictly enforces role-based authorization.
     * Prevents Member from accessing Counselor pages.
     * Prevents Counselor from accessing Admin pages.
     */
    protected User requireRole(HttpServletRequest request, HttpServletResponse response, String expectedRole)
            throws IOException {
        User user = requireUser(request, response);
        if (user == null) {
            return null;
        }

        String actualRole = user.getRole() != null ? user.getRole().trim().toUpperCase() : "MEMBER";
        String targetRole = expectedRole != null ? expectedRole.trim().toUpperCase() : "";

        if (!targetRole.equals(actualRole)) {
            String msg = "Access denied: You are signed in as " + actualRole + " and cannot access " + targetRole + " pages.";
            setError(request, msg);
            response.sendRedirect(com.restraintobsession.security.SessionUtil.getPortalRedirectUrl(
                    request.getContextPath(), actualRole, msg));
            return null;
        }

        return user;
    }

    protected void forward(HttpServletRequest request, HttpServletResponse response, String jspPath)
            throws ServletException, IOException {
        request.getRequestDispatcher(jspPath).forward(request, response);
    }

    protected void setSuccess(HttpServletRequest request, String msg) {
        request.getSession().setAttribute("SUCCESS_MSG", msg);
    }

    protected void setError(HttpServletRequest request, String msg) {
        request.getSession().setAttribute("ERROR_MSG", msg);
    }

    protected boolean checkCsrf(HttpServletRequest request) {
        return CsrfUtil.isValidToken(request);
    }

    protected void logAudit(HttpServletRequest request, String action, String entityType, Integer entityId, String details) {
        User u = getCurrentUser(request);
        Integer userId = (u != null) ? u.getUserId() : null;
        String ip = request.getRemoteAddr();
        auditLogDAO.log(userId, action, entityType, entityId, details, ip);
    }
}
