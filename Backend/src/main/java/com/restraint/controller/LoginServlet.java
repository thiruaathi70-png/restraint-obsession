package com.restraint.controller;

import com.restraint.dao.CounselorProfileDAO;
import com.restraint.dao.UserDAO;
import com.restraint.model.CounselorProfile;
import com.restraint.model.User;
import com.restraint.util.PasswordUtil;
import com.restraint.util.ValidationUtil;
import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

@WebServlet(name = "LoginServlet", urlPatterns = {"/login"})
public class LoginServlet extends BaseServlet {

    private UserDAO userDAO = new UserDAO();
    private CounselorProfileDAO counselorDAO = new CounselorProfileDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User currentUser = getCurrentUser(request);
        if (currentUser != null) {
            redirectDashboard(currentUser, request, response);
            return;
        }

        String msg = request.getParameter("msg");
        if ("auth_required".equals(msg)) {
            request.setAttribute("error", "Please log in to access this page.");
        }

        String err = request.getParameter("error");
        if ("blocked".equals(err)) {
            request.setAttribute("error", "Your account has been blocked. Please contact the administrator.");
        }

        forward(request, response, "/WEB-INF/views/auth/login.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String email = request.getParameter("email");
        String password = request.getParameter("password");

        if (ValidationUtil.isEmpty(email) || ValidationUtil.isEmpty(password)) {
            request.setAttribute("error", "Please enter both email and password.");
            request.setAttribute("email", email);
            forward(request, response, "/WEB-INF/views/auth/login.jsp");
            return;
        }

        User user = userDAO.findByEmail(email.trim().toLowerCase());

        if (user == null || !PasswordUtil.checkPassword(password, user.getPasswordHash())) {
            logAudit(request, "LOGIN_FAILED", "users", null, "Failed login attempt for: " + email);
            request.setAttribute("error", "Invalid email or password.");
            request.setAttribute("email", email);
            forward(request, response, "/WEB-INF/views/auth/login.jsp");
            return;
        }

        // Account status checks
        if (user.isBlocked() || "SUSPENDED".equalsIgnoreCase(user.getAccountStatus())) {
            logAudit(request, "LOGIN_BLOCKED", "users", user.getUserId(), "Suspended/blocked user attempted login: " + email);
            request.setAttribute("error", "Your account has been suspended or blocked. Please contact support.");
            forward(request, response, "/WEB-INF/views/auth/login.jsp");
            return;
        }
        if ("INACTIVE".equalsIgnoreCase(user.getAccountStatus())) {
            request.setAttribute("error", "Your account is currently inactive. Please contact platform administration.");
            forward(request, response, "/WEB-INF/views/auth/login.jsp");
            return;
        }
        if (user.isCounselor()) {
            CounselorProfile cp = counselorDAO.findByUserId(user.getUserId());
            if ("PENDING".equalsIgnoreCase(user.getAccountStatus()) || (cp != null && cp.isPending())) {
                request.setAttribute("error", "Your counselor application is pending administrative review. You will be notified by email once approved.");
                forward(request, response, "/WEB-INF/views/auth/login.jsp");
                return;
            }
            if (cp != null && cp.isRejected()) {
                request.setAttribute("error", "Your counselor application was not approved. Please contact support for assistance.");
                forward(request, response, "/WEB-INF/views/auth/login.jsp");
                return;
            }
        }

        // Regenerate session to protect against session fixation
        HttpSession newSession = com.restraintobsession.security.SessionUtil.regenerateSession(request);
        com.restraintobsession.security.SessionUtil.setAuthenticatedUser(
            newSession,
            user.getUserId(),
            user.getFullName(),
            user.getEmail(),
            user.getRole(),
            user.getAccountStatus(),
            user
        );
        newSession.setAttribute("mustChangePassword", user.isMustChangePassword());

        logAudit(request, "LOGIN_SUCCESS", "users", user.getUserId(), "User logged in with role: " + user.getRole());

        if (user.isMustChangePassword()) {
            response.sendRedirect(request.getContextPath() + "/change-password.html");
            return;
        }

        redirectDashboard(user, request, response);
    }

    private void redirectDashboard(User user, HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        String ctx = request.getContextPath();
        if (user.isAdmin()) {
            response.sendRedirect(ctx + "/admin/dashboard");
        } else if (user.isCounselor()) {
            CounselorProfile cp = counselorDAO.findByUserId(user.getUserId());
            if (cp != null && cp.isApproved()) {
                response.sendRedirect(ctx + "/counselor/dashboard");
            } else if (cp != null && cp.isRejected()) {
                response.sendRedirect(ctx + "/counselor-pending?status=rejected");
            } else {
                response.sendRedirect(ctx + "/counselor-pending");
            }
        } else if ("VISITOR".equalsIgnoreCase(user.getRole())) {
            response.sendRedirect(ctx + "/home");
        } else {
            response.sendRedirect(ctx + "/member/dashboard");
        }
    }
}
