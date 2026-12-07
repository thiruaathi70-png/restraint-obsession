package com.restraint.controller;

import com.restraint.config.DBConnection;
import com.restraint.dao.CounselorProfileDAO;
import com.restraint.dao.UserDAO;
import com.restraint.dao.UserNotificationDAO;
import com.restraint.model.CounselorProfile;
import com.restraint.model.User;
import com.restraint.util.PasswordUtil;
import com.restraint.util.ValidationUtil;
import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.Part;
import com.restraintobsession.util.FileUploadUtil;

@WebServlet(name = "CounselorRegisterServlet", urlPatterns = {"/register-counselor"})
@MultipartConfig(
    fileSizeThreshold = 1024 * 1024,
    maxFileSize = 10 * 1024 * 1024,
    maxRequestSize = 20 * 1024 * 1024
)
public class CounselorRegisterServlet extends BaseServlet {

    private static final Logger LOGGER = Logger.getLogger(CounselorRegisterServlet.class.getName());
    private UserDAO userDAO = new UserDAO();
    private CounselorProfileDAO counselorDAO = new CounselorProfileDAO();
    private UserNotificationDAO notificationDAO = new UserNotificationDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (isLoggedIn(request)) {
            response.sendRedirect(request.getContextPath() + "/home");
            return;
        }
        forward(request, response, "/WEB-INF/views/auth/register-counselor.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String fullName = request.getParameter("fullName");
        String email = request.getParameter("email");
        String phone = request.getParameter("phone");
        String password = request.getParameter("password");
        String confirmPassword = request.getParameter("confirmPassword");
        String qualification = request.getParameter("qualification");
        String specialization = request.getParameter("specialization");
        int experienceYears = ValidationUtil.parseInt(request.getParameter("experienceYears"), 0);
        String licenseNumber = request.getParameter("licenseNumber");
        String bio = request.getParameter("bio");

        // Validation
        if (ValidationUtil.isEmpty(fullName) || ValidationUtil.isEmpty(email)
                || ValidationUtil.isEmpty(password) || ValidationUtil.isEmpty(confirmPassword)
                || ValidationUtil.isEmpty(qualification) || ValidationUtil.isEmpty(specialization)) {
            request.setAttribute("error", "Please fill in all mandatory fields.");
            repopulate(request, fullName, email, phone, qualification, specialization, experienceYears, licenseNumber, bio);
            forward(request, response, "/WEB-INF/views/auth/register-counselor.jsp");
            return;
        }

        if (!ValidationUtil.isValidEmail(email)) {
            request.setAttribute("error", "Please enter a valid email address.");
            repopulate(request, fullName, email, phone, qualification, specialization, experienceYears, licenseNumber, bio);
            forward(request, response, "/WEB-INF/views/auth/register-counselor.jsp");
            return;
        }

        if (!password.equals(confirmPassword)) {
            request.setAttribute("error", "Password and Confirm Password do not match.");
            repopulate(request, fullName, email, phone, qualification, specialization, experienceYears, licenseNumber, bio);
            forward(request, response, "/WEB-INF/views/auth/register-counselor.jsp");
            return;
        }

        if (!ValidationUtil.isValidPassword(password)) {
            request.setAttribute("error", "Password must be at least 6 characters long.");
            repopulate(request, fullName, email, phone, qualification, specialization, experienceYears, licenseNumber, bio);
            forward(request, response, "/WEB-INF/views/auth/register-counselor.jsp");
            return;
        }

        if (userDAO.isEmailExists(email)) {
            request.setAttribute("error", "An account with this email address already exists. Please login instead.");
            repopulate(request, fullName, email, phone, qualification, specialization, experienceYears, licenseNumber, bio);
            forward(request, response, "/WEB-INF/views/auth/register-counselor.jsp");
            return;
        }

        // Validate uploaded application document
        Part documentPart = null;
        try {
            documentPart = request.getPart("document");
        } catch (Exception ignored) {}

        if (documentPart == null || documentPart.getSize() <= 0) {
            request.setAttribute("error", "Uploading your professional accreditation document (PDF, JPG, or PNG) is mandatory.");
            repopulate(request, fullName, email, phone, qualification, specialization, experienceYears, licenseNumber, bio);
            forward(request, response, "/WEB-INF/views/auth/register-counselor.jsp");
            return;
        }

        FileUploadUtil.ValidationResult vr = FileUploadUtil.validateDocument(documentPart);
        if (!vr.isValid()) {
            request.setAttribute("error", vr.getErrorMessage());
            repopulate(request, fullName, email, phone, qualification, specialization, experienceYears, licenseNumber, bio);
            forward(request, response, "/WEB-INF/views/auth/register-counselor.jsp");
            return;
        }

        String hashedPassword = PasswordUtil.hashPassword(password);

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            User user = new User();
            user.setFullName(fullName.trim());
            user.setEmail(email.trim().toLowerCase());
            user.setPhone(phone != null && !phone.trim().isEmpty() ? phone.trim() : null);
            user.setPasswordHash(hashedPassword);
            user.setRole("COUNSELOR");
            user.setAccountStatus("PENDING"); // Counselor accounts stay PENDING/inactive until Admin approval

            int userId = userDAO.create(user, conn);
            if (userId <= 0) {
                conn.rollback();
                request.setAttribute("error", "Registration could not be completed. Please try again.");
                repopulate(request, fullName, email, phone, qualification, specialization, experienceYears, licenseNumber, bio);
                forward(request, response, "/WEB-INF/views/auth/register-counselor.jsp");
                return;
            }

            CounselorProfile cp = new CounselorProfile();
            cp.setUserId(userId);
            cp.setQualification(qualification.trim());
            cp.setSpecialization(specialization.trim());
            cp.setExperienceYears(Math.max(0, experienceYears));
            cp.setLicenseNumber(licenseNumber != null ? licenseNumber.trim() : null);
            cp.setBio(bio != null ? bio.trim() : null);
            cp.setApprovalStatus("PENDING");

            try {
                String docPath = FileUploadUtil.saveDocument(documentPart, getServletContext(), userId, vr.getSanitizedExtension());
                cp.setDocumentPath(docPath);
            } catch (IOException ioe) {
                conn.rollback();
                request.setAttribute("error", "Failed to save application document: " + ioe.getMessage());
                repopulate(request, fullName, email, phone, qualification, specialization, experienceYears, licenseNumber, bio);
                forward(request, response, "/WEB-INF/views/auth/register-counselor.jsp");
                return;
            }

            counselorDAO.create(cp, conn);

            conn.commit();

            notificationDAO.create(userId, "Counselor Application Submitted",
                    "Thank you for registering as a counselor. Your application is under review by our administration team.",
                    "COUNSELOR_APPROVAL", userId);

            logAudit(request, "COUNSELOR_APPLY", "counselor_profiles", userId, "Counselor registered and pending approval: " + email);

            setSuccess(request, "Application submitted successfully! Your account will be reviewed by an administrator before full dashboard access is granted.");
            response.sendRedirect(request.getContextPath() + "/login?counselor_registered=1");

        } catch (SQLException e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ignored) {}
            }
            LOGGER.log(Level.SEVERE, "Counselor registration transaction failed", e);
            request.setAttribute("error", "Database error occurred. Please try again.");
            repopulate(request, fullName, email, phone, qualification, specialization, experienceYears, licenseNumber, bio);
            forward(request, response, "/WEB-INF/views/auth/register-counselor.jsp");
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); conn.close(); } catch (SQLException ignored) {}
            }
        }
    }

    private void repopulate(HttpServletRequest request, String name, String email, String phone,
            String qualification, String spec, int exp, String license, String bio) {
        request.setAttribute("fullName", name);
        request.setAttribute("email", email);
        request.setAttribute("phone", phone);
        request.setAttribute("qualification", qualification);
        request.setAttribute("specialization", spec);
        request.setAttribute("experienceYears", exp);
        request.setAttribute("licenseNumber", license);
        request.setAttribute("bio", bio);
    }
}
