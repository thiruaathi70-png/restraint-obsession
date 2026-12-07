package com.restraint.controller;

import com.restraint.config.DBConnection;
import com.restraint.dao.MemberProfileDAO;
import com.restraint.dao.UserDAO;
import com.restraint.dao.UserNotificationDAO;
import com.restraint.model.MemberProfile;
import com.restraint.model.User;
import com.restraint.util.PasswordUtil;
import com.restraint.util.ValidationUtil;
import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "RegisterServlet", urlPatterns = {"/register"})
public class RegisterServlet extends BaseServlet {

    private static final Logger LOGGER = Logger.getLogger(RegisterServlet.class.getName());
    private UserDAO userDAO = new UserDAO();
    private MemberProfileDAO profileDAO = new MemberProfileDAO();
    private UserNotificationDAO notificationDAO = new UserNotificationDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (isLoggedIn(request)) {
            response.sendRedirect(request.getContextPath() + "/home");
            return;
        }
        forward(request, response, "/WEB-INF/views/auth/register.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String fullName = request.getParameter("fullName");
        String email = request.getParameter("email");
        String phone = request.getParameter("phone");
        String gender = request.getParameter("gender");
        String dob = request.getParameter("dob");
        String password = request.getParameter("password");
        String confirmPassword = request.getParameter("confirmPassword");
        String terms = request.getParameter("terms");

        // Validation
        if (ValidationUtil.isEmpty(fullName) || ValidationUtil.isEmpty(email)
                || ValidationUtil.isEmpty(password) || ValidationUtil.isEmpty(confirmPassword)) {
            request.setAttribute("error", "Please fill in all required fields.");
            repopulate(request, fullName, email, phone, gender, dob);
            forward(request, response, "/WEB-INF/views/auth/register.jsp");
            return;
        }

        // Gender Validation (ISSUE 3: Must be provided and match allowed options; never default to Male)
        if (ValidationUtil.isEmpty(gender)) {
            request.setAttribute("error", "Please select your gender.");
            repopulate(request, fullName, email, phone, gender, dob);
            forward(request, response, "/WEB-INF/views/auth/register.jsp");
            return;
        }
        if (!ValidationUtil.isValidGender(gender)) {
            request.setAttribute("error", "Invalid gender option selected. Please select Male, Female, Other, or Prefer not to say.");
            repopulate(request, fullName, email, phone, "", dob);
            forward(request, response, "/WEB-INF/views/auth/register.jsp");
            return;
        }

        // Date of Birth Validation (ISSUE 2: Minimum Age 18 Mandatory Check)
        ValidationUtil.AgeValidationResult ageResult = ValidationUtil.validateDob(dob);
        if (!ageResult.isValid()) {
            request.setAttribute("error", ageResult.getErrorMessage());
            repopulate(request, fullName, email, phone, gender, dob);
            forward(request, response, "/WEB-INF/views/auth/register.jsp");
            return;
        }

        if (!ValidationUtil.isValidEmail(email)) {
            request.setAttribute("error", "Please enter a valid email address.");
            repopulate(request, fullName, email, phone, gender, dob);
            forward(request, response, "/WEB-INF/views/auth/register.jsp");
            return;
        }

        if (phone != null && !phone.trim().isEmpty() && !ValidationUtil.isValidPhone(phone)) {
            request.setAttribute("error", "Please enter a valid phone number (10-12 digits).");
            repopulate(request, fullName, email, phone, gender, dob);
            forward(request, response, "/WEB-INF/views/auth/register.jsp");
            return;
        }

        if (!password.equals(confirmPassword)) {
            request.setAttribute("error", "Password and Confirm Password do not match.");
            repopulate(request, fullName, email, phone, gender, dob);
            forward(request, response, "/WEB-INF/views/auth/register.jsp");
            return;
        }

        if (!ValidationUtil.isValidPassword(password)) {
            request.setAttribute("error", "Password must be at least 6 characters long.");
            repopulate(request, fullName, email, phone, gender, dob);
            forward(request, response, "/WEB-INF/views/auth/register.jsp");
            return;
        }

        if (terms == null) {
            request.setAttribute("error", "You must acknowledge and accept the Terms & Privacy terms.");
            repopulate(request, fullName, email, phone, gender, dob);
            forward(request, response, "/WEB-INF/views/auth/register.jsp");
            return;
        }

        // Email uniqueness
        if (userDAO.isEmailExists(email)) {
            request.setAttribute("error", "An account with this email address already exists. Please login instead.");
            repopulate(request, fullName, email, phone, gender, dob);
            forward(request, response, "/WEB-INF/views/auth/register.jsp");
            return;
        }

        // Require email OTP verification before completing registration
        com.restraintobsession.dao.EmailOtpDAO otpDAO = new com.restraintobsession.dao.EmailOtpDAO();
        if (!otpDAO.isEmailVerifiedAndUnconsumed(email.trim().toLowerCase(), "REGISTRATION")) {
            request.setAttribute("error", "Email verification is mandatory before completing registration. Please verify your email with an OTP code first.");
            repopulate(request, fullName, email, phone, gender, dob);
            forward(request, response, "/WEB-INF/views/auth/register.jsp");
            return;
        }

        // Hash password with BCrypt
        String hashedPassword = PasswordUtil.hashPassword(password);

        // Transactional insertion: users + member_profiles
        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            User user = new User();
            user.setFullName(fullName.trim());
            user.setEmail(email.trim().toLowerCase());
            user.setPhone(phone != null && !phone.trim().isEmpty() ? phone.trim() : null);
            user.setPasswordHash(hashedPassword);
            user.setRole("MEMBER"); // Public registration forces MEMBER role
            user.setAccountStatus("ACTIVE");

            int userId = userDAO.create(user, conn);
            if (userId <= 0) {
                conn.rollback();
                request.setAttribute("error", "Could not complete registration. Please try again.");
                repopulate(request, fullName, email, phone, gender, dob);
                forward(request, response, "/WEB-INF/views/auth/register.jsp");
                return;
            }

            // Create initial member profile record with validated Gender and Date of Birth
            MemberProfile profile = new MemberProfile();
            profile.setUserId(userId);
            profile.setGender(gender.trim());
            profile.setDateOfBirth(java.sql.Date.valueOf(ageResult.getBirthDate()));
            profile.setState(null);
            profileDAO.createOrUpdate(profile);

            // Invalidate/consume the verified OTP record
            try {
                com.restraintobsession.dao.EmailOtpDAO.OtpRecord otpRec = otpDAO.findActivePending(email.trim().toLowerCase(), "REGISTRATION");
                if (otpRec != null) {
                    otpDAO.consume(otpRec.verificationId);
                }
            } catch (Exception ignored) {}

            conn.commit();

            // Welcome notification
            notificationDAO.create(userId, "Welcome to Restraint Obsession!",
                    "Your member account is active. You can browse awareness articles, explore support groups, and request counseling anytime.",
                    "SYSTEM", null);

            logAudit(request, "USER_REGISTER", "users", userId, "Member registered: " + email);

            setSuccess(request, "Registration successful! You can now log in to your account.");
            response.sendRedirect(request.getContextPath() + "/login?registered=1");

        } catch (SQLException e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ignored) {}
            }
            LOGGER.log(Level.SEVERE, "Registration transaction failed", e);
            request.setAttribute("error", "A database error occurred during registration. Please try again.");
            repopulate(request, fullName, email, phone, gender, dob);
            forward(request, response, "/WEB-INF/views/auth/register.jsp");
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); conn.close(); } catch (SQLException ignored) {}
            }
        }
    }

    private void repopulate(HttpServletRequest request, String name, String email, String phone, String gender, String dob) {
        request.setAttribute("fullName", name);
        request.setAttribute("email", email);
        request.setAttribute("phone", phone);
        request.setAttribute("gender", gender);
        request.setAttribute("dob", dob);
    }
    }

