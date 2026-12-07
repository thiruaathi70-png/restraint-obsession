package com.restraint.controller;

import com.restraint.dao.UserDAO;
import com.restraint.model.User;
import com.restraint.util.PasswordUtil;
import com.restraint.util.ValidationUtil;
import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "AdminProfileServlet", urlPatterns = {
    "/admin/profile",
    "/admin/change-password"
})
public class AdminProfileServlet extends BaseServlet {

    private UserDAO userDAO = new UserDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String path = request.getServletPath();
        User admin = requireRole(request, response, "ADMIN");
        if (admin == null) {
            return;
        }

        if ("/admin/change-password".equals(path)) {
            forward(request, response, "/WEB-INF/views/admin/change-password.jsp");
        } else {
            User current = userDAO.findById(admin.getUserId());
            request.setAttribute("adminUser", current);
            forward(request, response, "/WEB-INF/views/admin/profile.jsp");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String path = request.getServletPath();
        User admin = requireRole(request, response, "ADMIN");
        if (admin == null) {
            return;
        }

        if ("/admin/change-password".equals(path)) {
            String currentPassword = request.getParameter("currentPassword");
            String newPassword = request.getParameter("newPassword");
            String confirmPassword = request.getParameter("confirmPassword");

            if (ValidationUtil.isEmpty(currentPassword) || ValidationUtil.isEmpty(newPassword)
                    || ValidationUtil.isEmpty(confirmPassword)) {
                request.setAttribute("error", "All fields are required.");
                forward(request, response, "/WEB-INF/views/admin/change-password.jsp");
                return;
            }

            User dbUser = userDAO.findById(admin.getUserId());
            if (!PasswordUtil.checkPassword(currentPassword, dbUser.getPasswordHash())) {
                request.setAttribute("error", "Incorrect current password.");
                forward(request, response, "/WEB-INF/views/admin/change-password.jsp");
                return;
            }

            if (!newPassword.equals(confirmPassword)) {
                request.setAttribute("error", "New passwords do not match.");
                forward(request, response, "/WEB-INF/views/admin/change-password.jsp");
                return;
            }

            if (!ValidationUtil.isValidPassword(newPassword)) {
                request.setAttribute("error", "Password must be at least 6 characters.");
                forward(request, response, "/WEB-INF/views/admin/change-password.jsp");
                return;
            }

            String newHash = PasswordUtil.hashPassword(newPassword);
            userDAO.updatePassword(admin.getUserId(), newHash);

            logAudit(request, "CHANGE_PASSWORD", "users", admin.getUserId(), "Admin changed password");
            setSuccess(request, "Password changed successfully.");
            response.sendRedirect(request.getContextPath() + "/admin/profile");

        } else {
            String fullName = request.getParameter("fullName");
            String phone = request.getParameter("phone");

            if (ValidationUtil.isEmpty(fullName)) {
                request.setAttribute("error", "Full Name is required.");
                doGet(request, response);
                return;
            }

            userDAO.updateProfile(admin.getUserId(), fullName.trim(), phone != null ? phone.trim() : null);
            admin.setFullName(fullName.trim());
            admin.setPhone(phone != null ? phone.trim() : null);
            com.restraintobsession.security.SessionUtil.setAuthenticatedUser(
                request.getSession(), admin.getUserId(), admin.getFullName(), admin.getEmail(), admin.getRole(), admin
            );

            logAudit(request, "UPDATE_PROFILE", "users", admin.getUserId(), "Admin updated profile info");
            setSuccess(request, "Profile updated successfully.");
            response.sendRedirect(request.getContextPath() + "/admin/profile");
        }
    }
}
