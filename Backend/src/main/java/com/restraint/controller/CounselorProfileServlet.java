package com.restraint.controller;

import com.restraint.dao.CounselorProfileDAO;
import com.restraint.dao.UserDAO;
import com.restraint.model.CounselorProfile;
import com.restraint.model.User;
import com.restraint.util.PasswordUtil;
import com.restraint.util.ValidationUtil;
import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.Part;
import java.util.logging.Level;
import java.util.logging.Logger;

@WebServlet(name = "CounselorProfileServlet", urlPatterns = {
    "/counselor/profile",
    "/counselor/change-password"
})
@MultipartConfig(
    fileSizeThreshold = 1024 * 1024,
    maxFileSize = 5 * 1024 * 1024,
    maxRequestSize = 10 * 1024 * 1024
)
public class CounselorProfileServlet extends BaseServlet {

    private static final Logger LOGGER = Logger.getLogger(CounselorProfileServlet.class.getName());
    private CounselorProfileDAO counselorDAO = new CounselorProfileDAO();
    private UserDAO userDAO = new UserDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String path = request.getServletPath();
        User user = requireRole(request, response, "COUNSELOR");
        if (user == null) {
            return;
        }

        if ("/counselor/change-password".equals(path)) {
            forward(request, response, "/WEB-INF/views/counselor/change-password.jsp");
        } else {
            CounselorProfile cp = counselorDAO.findByUserId(user.getUserId());
            request.setAttribute("profile", cp);
            forward(request, response, "/WEB-INF/views/counselor/profile.jsp");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String path = request.getServletPath();
        User user = requireRole(request, response, "COUNSELOR");
        if (user == null) {
            return;
        }

        if ("/counselor/change-password".equals(path)) {
            handleChangePassword(request, response, user);
        } else {
            handleUpdateProfile(request, response, user);
        }
    }

    private void handleUpdateProfile(HttpServletRequest request, HttpServletResponse response, User user)
            throws ServletException, IOException {
        String fullName = request.getParameter("fullName");
        String phone = request.getParameter("phone");
        String qualification = request.getParameter("qualification");
        String specialization = request.getParameter("specialization");
        int experienceYears = ValidationUtil.parseInt(request.getParameter("experienceYears"), 0);
        String licenseNumber = request.getParameter("licenseNumber");
        String bio = request.getParameter("bio");

        if (ValidationUtil.isEmpty(fullName) || ValidationUtil.isEmpty(qualification)
                || ValidationUtil.isEmpty(specialization)) {
            request.setAttribute("error", "Full name, qualification, and specialization are required.");
            doGet(request, response);
            return;
        }

        userDAO.updateProfile(user.getUserId(), fullName.trim(), phone != null ? phone.trim() : null);
        user.setFullName(fullName.trim());
        user.setPhone(phone != null ? phone.trim() : null);
        com.restraintobsession.security.SessionUtil.setAuthenticatedUser(
            request.getSession(), user.getUserId(), user.getFullName(), user.getEmail(), user.getRole(), user
        );

        CounselorProfile cp = new CounselorProfile();
        cp.setUserId(user.getUserId());
        cp.setQualification(qualification.trim());
        cp.setSpecialization(specialization.trim());
        cp.setExperienceYears(Math.max(0, experienceYears));
        cp.setLicenseNumber(licenseNumber != null ? licenseNumber.trim() : null);
        cp.setBio(bio != null ? bio.trim() : null);

        // Check for profile image upload
        Part imagePart = null;
        try {
            imagePart = request.getPart("profileImage");
            if (imagePart == null) imagePart = request.getPart("image");
        } catch (Exception ignored) {}

        if (imagePart != null && imagePart.getSize() > 0) {
            com.restraintobsession.util.FileUploadUtil.ValidationResult vr = com.restraintobsession.util.FileUploadUtil.validateProfileImage(imagePart);
            if (vr.isValid()) {
                try {
                    String savedPath = com.restraintobsession.util.FileUploadUtil.saveProfileImage(imagePart, getServletContext(), "counselor", user.getUserId(), vr.getSanitizedExtension());
                    counselorDAO.updateProfileImage(user.getUserId(), savedPath);
                    cp.setProfileImage(savedPath);
                } catch (IOException e) {
                    LOGGER.log(Level.WARNING, "Failed to save counselor profile image", e);
                }
            } else {
                request.setAttribute("error", vr.getErrorMessage());
                doGet(request, response);
                return;
            }
        }

        counselorDAO.updateProfile(cp);

        logAudit(request, "UPDATE_PROFILE", "counselor_profiles", user.getUserId(), "Counselor updated profile");
        setSuccess(request, "Your profile has been updated successfully.");
        response.sendRedirect(request.getContextPath() + "/counselor/profile");
    }

    private void handleChangePassword(HttpServletRequest request, HttpServletResponse response, User user)
            throws ServletException, IOException {
        String currentPassword = request.getParameter("currentPassword");
        String newPassword = request.getParameter("newPassword");
        String confirmPassword = request.getParameter("confirmPassword");

        if (ValidationUtil.isEmpty(currentPassword) || ValidationUtil.isEmpty(newPassword)
                || ValidationUtil.isEmpty(confirmPassword)) {
            request.setAttribute("error", "All fields are required.");
            forward(request, response, "/WEB-INF/views/counselor/change-password.jsp");
            return;
        }

        User dbUser = userDAO.findById(user.getUserId());
        if (!PasswordUtil.checkPassword(currentPassword, dbUser.getPasswordHash())) {
            request.setAttribute("error", "Current password is incorrect.");
            forward(request, response, "/WEB-INF/views/counselor/change-password.jsp");
            return;
        }

        if (!newPassword.equals(confirmPassword)) {
            request.setAttribute("error", "New passwords do not match.");
            forward(request, response, "/WEB-INF/views/counselor/change-password.jsp");
            return;
        }

        if (!ValidationUtil.isValidPassword(newPassword)) {
            request.setAttribute("error", "Password must be at least 6 characters.");
            forward(request, response, "/WEB-INF/views/counselor/change-password.jsp");
            return;
        }

        String newHash = PasswordUtil.hashPassword(newPassword);
        userDAO.updatePassword(user.getUserId(), newHash);

        logAudit(request, "CHANGE_PASSWORD", "users", user.getUserId(), "Counselor changed password");
        setSuccess(request, "Password updated successfully.");
        response.sendRedirect(request.getContextPath() + "/counselor/profile");
    }
}
