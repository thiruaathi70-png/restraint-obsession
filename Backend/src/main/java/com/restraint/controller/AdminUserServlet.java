package com.restraint.controller;

import com.restraint.dao.UserDAO;
import com.restraint.model.User;
import com.restraint.util.ValidationUtil;
import java.io.IOException;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "AdminUserServlet", urlPatterns = {
    "/admin/users",
    "/admin/user-status"
})
public class AdminUserServlet extends BaseServlet {

    private UserDAO userDAO = new UserDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User admin = requireRole(request, response, "ADMIN");
        if (admin == null) {
            return;
        }
        String search = request.getParameter("q");
        String role = request.getParameter("role");
        String status = request.getParameter("status");
        int page = ValidationUtil.parseInt(request.getParameter("page"), 1);
        int pageSize = 15;
        int offset = (page - 1) * pageSize;

        List<User> users = userDAO.listUsers(search, role, status, offset, pageSize);
        int total = userDAO.countUsers(search, role, status);
        int totalPages = (int) Math.ceil((double) total / pageSize);

        request.setAttribute("users", users);
        request.setAttribute("searchQuery", search);
        request.setAttribute("selectedRole", role);
        request.setAttribute("selectedStatus", status);
        request.setAttribute("currentPage", page);
        request.setAttribute("totalPages", totalPages);
        request.setAttribute("totalUsers", total);

        forward(request, response, "/WEB-INF/views/admin/users.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User currentUser = requireRole(request, response, "ADMIN");
        if (currentUser == null) {
            return;
        }
        int targetUserId = ValidationUtil.parseInt(request.getParameter("userId"), 0);
        String action = request.getParameter("action"); // BLOCK or UNBLOCK

        if (targetUserId <= 0) {
            response.sendRedirect(request.getContextPath() + "/admin/users");
            return;
        }

        // Prevent blocking self
        if (targetUserId == currentUser.getUserId()) {
            setError(request, "Security violation: You cannot block your own active administrator account.");
            response.sendRedirect(request.getContextPath() + "/admin/users");
            return;
        }

        User targetUser = userDAO.findById(targetUserId);
        if (targetUser == null) {
            setError(request, "User not found.");
            response.sendRedirect(request.getContextPath() + "/admin/users");
            return;
        }

        if ("BLOCK".equalsIgnoreCase(action)) {
            // If target is an admin, ensure it's not the last one
            if (targetUser.isAdmin() && userDAO.countAdmins() <= 1) {
                setError(request, "Cannot block the only active administrator in the system.");
                response.sendRedirect(request.getContextPath() + "/admin/users");
                return;
            }
            userDAO.updateStatus(targetUserId, "BLOCKED");
            logAudit(request, "BLOCK_USER", "users", targetUserId, "Admin blocked user: " + targetUser.getEmail());
            setSuccess(request, "User " + targetUser.getFullName() + " has been blocked.");

        } else if ("UNBLOCK".equalsIgnoreCase(action)) {
            userDAO.updateStatus(targetUserId, "ACTIVE");
            logAudit(request, "UNBLOCK_USER", "users", targetUserId, "Admin unblocked user: " + targetUser.getEmail());
            setSuccess(request, "User " + targetUser.getFullName() + " has been unblocked and set to active.");

        } else if ("RESET_PASSWORD".equalsIgnoreCase(action)) {
            // STRICT VISITOR RESTRICTION ENFORCEMENT
            String roleStr = targetUser.getRole() != null ? targetUser.getRole() : "";
            if ("VISITOR".equalsIgnoreCase(roleStr)) {
                logAudit(request, "UNAUTHORIZED_VISITOR_PASSWORD_RESET_ATTEMPT", "users", targetUserId, 
                        "BLOCKED: Attempt to manage Visitor password by admin " + currentUser.getEmail());
                response.sendError(HttpServletResponse.SC_FORBIDDEN, 
                        "Access Denied: Administrator is strictly prohibited from managing Visitor passwords.");
                return;
            }

            if ("ADMIN".equalsIgnoreCase(roleStr)) {
                setError(request, "Security restriction: Cannot reset an Administrator password via standard user management.");
                response.sendRedirect(request.getContextPath() + "/admin/users");
                return;
            }

            // Generate secure temporary password & hash
            String tempPassword = com.restraintobsession.security.TokenUtil.generateTemporaryPassword();
            String passwordHash = org.mindrot.jbcrypt.BCrypt.hashpw(tempPassword, org.mindrot.jbcrypt.BCrypt.gensalt(12));

            boolean updated = userDAO.resetPasswordByAdmin(targetUserId, roleStr, passwordHash);
            if (updated) {
                String appUrl = request.getScheme() + "://" + request.getServerName() + ":" + request.getServerPort() + request.getContextPath();
                boolean emailSent = com.restraintobsession.util.EmailService.getInstance()
                        .sendAdminPasswordResetNotification(targetUser.getEmail(), targetUser.getFullName(), tempPassword, appUrl);

                logAudit(request, "ADMIN_PASSWORD_RESET", "users", targetUserId, 
                        "Admin reset password for " + roleStr + " #" + targetUserId + " (" + targetUser.getEmail() + ")");
                
                setSuccess(request, "Password reset for " + targetUser.getFullName() + ". Temporary password: " 
                        + tempPassword + (emailSent ? " (Dispatched to user email)" : " (Email delivery failed - please convey safely)"));
            } else {
                setError(request, "Unable to reset password for user #" + targetUserId);
            }
        }

        response.sendRedirect(request.getContextPath() + "/admin/users");
    }
}
