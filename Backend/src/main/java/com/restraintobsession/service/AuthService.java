package com.restraintobsession.service;

import com.restraintobsession.config.DBConfig;
import com.restraintobsession.dao.*;
import com.restraintobsession.model.*;
import com.restraintobsession.security.*;
import com.restraintobsession.util.*;
import java.sql.Connection;
import java.sql.Date;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

public class AuthService {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@([A-Za-z0-9.-]+\\.[A-Za-z]{2,})$");

    private final UserDAO userDAO = new UserDAO();
    private final EmailOtpDAO emailOtpDAO = new EmailOtpDAO();
    private final MemberProfileDAO memberProfileDAO = new MemberProfileDAO();
    private final CounselorProfileDAO counselorProfileDAO = new CounselorProfileDAO();
    private final PasswordResetDAO passwordResetDAO = new PasswordResetDAO();
    private final AuditLogDAO auditLogDAO = new AuditLogDAO();

    public static class AuthResult {
        public boolean success;
        public String message;
        public String error;
        public Map<String, Object> data = new HashMap<>();

        public boolean isSuccess() {
            return success;
        }

        public static AuthResult ok(String message) {
            AuthResult r = new AuthResult();
            r.success = true;
            r.message = message;
            return r;
        }

        public static AuthResult fail(String error) {
            AuthResult r = new AuthResult();
            r.success = false;
            r.error = error;
            return r;
        }

        public AuthResult with(String key, Object val) {
            this.data.put(key, val);
            return this;
        }
    }

    public AuthResult sendRegistrationOtp(String email, String ipAddress) {
        if (email == null || !EMAIL_PATTERN.matcher(email.trim()).matches()) {
            return AuthResult.fail("Please provide a valid email address.");
        }
        String cleanEmail = email.trim().toLowerCase();

        // Check if account already exists
        User existing = userDAO.findByEmail(cleanEmail);
        if (existing != null) {
            return AuthResult.fail("An account with this email address already exists. Please log in instead.");
        }

        // Generate 6-digit OTP
        String otp = TokenUtil.generateNumericOtp();
        String otpHash = TokenUtil.sha256Hex(otp);

        long id = emailOtpDAO.saveNewOtp(cleanEmail, "REGISTRATION", otpHash, 5);
        if (id <= 0) {
            return AuthResult.fail("Unable to initiate verification request. Please try again later.");
        }

        boolean dispatched = EmailService.sendOtpEmail(cleanEmail, otp, "Account Registration");
        if (!dispatched) {
            return AuthResult.fail("Unable to dispatch verification code to " + cleanEmail + ". Please verify email or network connection.");
        }

        auditLogDAO.log(null, "OTP_DISPATCHED", "email_otp_verifications", id, "Registration OTP sent to: " + cleanEmail, ipAddress);

        return AuthResult.ok("A 6-digit verification code has been dispatched to your email address.")
                .with("expires_in_seconds", 300)
                .with("resend_in_seconds", 60);
    }

    public AuthResult verifyOtp(String email, String enteredOtp, String purpose) {
        if (email == null || !EMAIL_PATTERN.matcher(email.trim()).matches()) {
            return AuthResult.fail("Invalid email address.");
        }
        if (enteredOtp == null || !enteredOtp.trim().matches("^\\d{6}$")) {
            return AuthResult.fail("Please enter the complete 6-digit verification code.");
        }

        String cleanEmail = email.trim().toLowerCase();
        String cleanPurpose = (purpose != null ? purpose : "REGISTRATION").toUpperCase();

        EmailOtpDAO.OtpRecord record = emailOtpDAO.findActivePending(cleanEmail, cleanPurpose);
        if (record == null) {
            return AuthResult.fail("No pending verification found. Please request a new code.");
        }

        if (record.attempts >= record.maxAttempts) {
            emailOtpDAO.consume(record.verificationId);
            return AuthResult.fail("Maximum verification attempts exceeded. Please request a new code.");
        }

        // Verify SHA-256 match
        String enteredHash = TokenUtil.sha256Hex(enteredOtp.trim());
        if (!enteredHash.equalsIgnoreCase(record.otpHash)) {
            int newAttempts = emailOtpDAO.incrementAttemptAndConsumeIfExhausted(record.verificationId);
            int remaining = Math.max(0, record.maxAttempts - newAttempts);
            if (remaining <= 0) {
                return AuthResult.fail("Maximum verification attempts exceeded. Please request a new code.");
            }
            return AuthResult.fail("Incorrect verification code. Attempts remaining: " + remaining);
        }

        // Generate a one-time token and persist only its hash. Registration must present
        // the matching token; the verified OTP record alone is not sufficient.
        String verificationToken = TokenUtil.generateSecureToken();
        String verificationTokenHash = TokenUtil.sha256Hex(verificationToken);

        boolean ok = emailOtpDAO.markVerified(record.verificationId, verificationTokenHash);
        if (!ok) {
            return AuthResult.fail("Verification expired or could not be recorded. Please request a new code.");
        }

        return AuthResult.ok("Email verified successfully.")
                .with("verification_token", verificationToken);
    }

    public AuthResult registerUser(String fullName, String email, String phone, String gender,
                                   String dobStr, String role, String primaryInterest,
                                   String licenseNo, String password, String confirmPassword,
                                   String verificationToken, String ipAddress) {
        return registerUser(fullName, email, phone, gender, dobStr, role, primaryInterest,
                licenseNo, password, confirmPassword, verificationToken, ipAddress, null, null,
                null, null, null, null, null, false);
    }

    public AuthResult registerUser(String fullName, String email, String phone, String gender,
                                   String dobStr, String role, String primaryInterest,
                                   String licenseNo, String password, String confirmPassword,
                                   String verificationToken, String ipAddress,
                                   javax.servlet.http.Part documentPart,
                                   javax.servlet.ServletContext servletContext) {
        return registerUser(fullName, email, phone, gender, dobStr, role, primaryInterest,
                licenseNo, password, confirmPassword, verificationToken, ipAddress, documentPart, servletContext,
                null, null, null, null, null, false);
    }

    public AuthResult registerUser(String fullName, String email, String phone, String gender,
                                   String dobStr, String role, String primaryInterest,
                                   String licenseNo, String password, String confirmPassword,
                                   String verificationToken, String ipAddress,
                                   javax.servlet.http.Part documentPart,
                                   javax.servlet.ServletContext servletContext,
                                   String state, String district, String city, String area, String pincode,
                                   boolean requireLocation) {
        return registerUser(fullName, email, phone, gender, dobStr, role, primaryInterest,
                licenseNo, password, confirmPassword, verificationToken, ipAddress,
                documentPart, servletContext, state, district, city, area, pincode,
                requireLocation, null, null, 0, null);
    }

    public AuthResult registerUser(String fullName, String email, String phone, String gender,
                                   String dobStr, String role, String primaryInterest,
                                   String licenseNo, String password, String confirmPassword,
                                   String verificationToken, String ipAddress,
                                   javax.servlet.http.Part documentPart,
                                   javax.servlet.ServletContext servletContext,
                                   String state, String district, String city, String area, String pincode,
                                   boolean requireLocation,
                                   String qualification, String specialization, int experienceYears, String bio) {
        if (fullName == null || fullName.trim().length() < 2) {
            return AuthResult.fail("Full name must be at least 2 characters.");
        }
        if (email == null || !EMAIL_PATTERN.matcher(email.trim()).matches()) {
            return AuthResult.fail("Invalid email address.");
        }
        String strengthErr = validatePasswordStrength(password);
        if (strengthErr != null) {
            return AuthResult.fail(strengthErr);
        }
        if (!password.equals(confirmPassword)) {
            return AuthResult.fail("Passwords do not match.");
        }

        String cleanEmail = email.trim().toLowerCase();
        if (role == null || role.trim().isEmpty()) {
            return AuthResult.fail("Please select a registration role.");
        }
        String targetRole = role.trim().toUpperCase();

        // Public administrator registration is strictly forbidden
        if ("ADMIN".equalsIgnoreCase(targetRole)) {
            return AuthResult.fail("Administrative account registration is not permitted.");
        }
        if (!"MEMBER".equals(targetRole) && !"COUNSELOR".equals(targetRole)) {
            return AuthResult.fail("Invalid registration role selected.");
        }

        // Gender Validation (ISSUE 3: Must be provided and match allowed options; never default to Male or fallback)
        if (gender == null || gender.trim().isEmpty()) {
            return AuthResult.fail("Please select your gender.");
        }
        if (!com.restraint.util.ValidationUtil.isValidGender(gender)) {
            return AuthResult.fail("Invalid gender option selected. Please choose Male, Female, Other, or Prefer not to say.");
        }

        // Role-specific Date of Birth Validation (Member >= 18, Counselor >= 25)
        com.restraint.util.ValidationUtil.AgeValidationResult ageResult =
                com.restraint.util.ValidationUtil.validateDobForRole(dobStr, targetRole, java.time.LocalDate.now());
        if (!ageResult.isValid()) {
            return AuthResult.fail(ageResult.getErrorMessage());
        }

        String cleanState = trimToNull(state);
        String cleanDistrict = trimToNull(district);
        String cleanCity = trimToNull(city);
        String cleanArea = trimToNull(area);
        String cleanPincode = trimToNull(pincode);

        if ("MEMBER".equals(targetRole) && requireLocation) {
            if (cleanState == null) {
                return AuthResult.fail("Please select your state.");
            }
            if (cleanDistrict == null) {
                return AuthResult.fail("Please select your district.");
            }
            if (cleanCity == null) {
                return AuthResult.fail("Please enter your city or town.");
            }
            if (cleanArea == null) {
                return AuthResult.fail("Please enter your area or locality.");
            }
        }
        if (cleanPincode != null && !cleanPincode.matches("^\\d{6}$")) {
            return AuthResult.fail("PIN code must be a valid 6-digit number.");
        }

        // Verify email OTP state in DB
        EmailOtpDAO.OtpRecord otpRecord = emailOtpDAO.findActivePending(cleanEmail, "REGISTRATION");
        if (otpRecord == null || otpRecord.verifiedAt == null) {
            return AuthResult.fail("Email verification is mandatory before completing registration.");
        }
        if (verificationToken == null || verificationToken.trim().isEmpty()
                || otpRecord.verificationTokenHash == null
                || !otpRecord.verificationTokenHash.equalsIgnoreCase(
                        TokenUtil.sha256Hex(verificationToken.trim()))) {
            return AuthResult.fail("Email verification session is invalid. Please verify your email again.");
        }

        // Check duplicate email
        if (userDAO.findByEmail(cleanEmail) != null) {
            return AuthResult.fail("An account with this email address already exists.");
        }

        // Counselor Document & Professional Details Validation
        FileUploadUtil.ValidationResult docValidation = null;
        String cleanQualification = trimToNull(qualification);
        String cleanSpecialization = trimToNull(specialization);
        String cleanLicense = trimToNull(licenseNo);
        String cleanBio = trimToNull(bio);
        int cleanExpYears = Math.max(0, experienceYears);

        if ("COUNSELOR".equals(targetRole)) {
            if (requireLocation) {
                if (cleanQualification == null) {
                    return AuthResult.fail("Please enter your educational/academic qualification.");
                }
                if (cleanSpecialization == null) {
                    return AuthResult.fail("Please enter your clinical specialization.");
                }
                if (cleanLicense == null) {
                    return AuthResult.fail("Please provide your professional registration or license number.");
                }
            }
            if (documentPart == null || documentPart.getSize() <= 0) {
                return AuthResult.fail("Application document upload is mandatory for counselor registration (PDF, JPG, or PNG up to 5 MB).");
            }
            docValidation = FileUploadUtil.validateDocument(documentPart);
            if (!docValidation.isValid()) {
                return AuthResult.fail(docValidation.getErrorMessage());
            }
        }

        String passwordHash = PasswordUtil.hashPassword(password);
        Date dob = Date.valueOf(ageResult.getBirthDate());

        Connection conn = null;
        try {
            conn = DBConfig.getConnection();
            conn.setAutoCommit(false);

            User user = new User();
            user.setFullName(fullName.trim());
            user.setEmail(cleanEmail);
            user.setPhone(phone != null ? phone.trim() : null);
            user.setPasswordHash(passwordHash);
            user.setRole(targetRole);
            user.setEmailVerified(true);

            // Counselor accounts are created with PENDING status until administrative approval
            if ("COUNSELOR".equals(targetRole)) {
                user.setAccountStatus("PENDING");
            } else {
                user.setAccountStatus("ACTIVE");
            }

            long userId = userDAO.create(user, conn);
            if (userId <= 0) {
                conn.rollback();
                return AuthResult.fail("Registration failed during user record creation.");
            }

            if ("MEMBER".equals(targetRole)) {
                MemberProfile mp = new MemberProfile();
                mp.setUserId(userId);
                mp.setGender(gender.trim());
                mp.setDateOfBirth(dob);
                mp.setState(cleanState);
                mp.setDistrict(cleanDistrict);
                mp.setCity(cleanCity);
                mp.setArea(cleanArea);
                mp.setPincode(cleanPincode);

                StringBuilder addrSb = new StringBuilder();
                if (cleanArea != null) addrSb.append(cleanArea);
                if (cleanCity != null) {
                    if (addrSb.length() > 0) addrSb.append(", ");
                    addrSb.append(cleanCity);
                }
                if (cleanDistrict != null && (cleanCity == null || !cleanDistrict.equalsIgnoreCase(cleanCity))) {
                    if (addrSb.length() > 0) addrSb.append(", ");
                    addrSb.append(cleanDistrict).append(" District");
                }
                if (cleanState != null) {
                    if (addrSb.length() > 0) addrSb.append(", ");
                    addrSb.append(cleanState);
                }
                if (cleanPincode != null) {
                    if (addrSb.length() > 0) addrSb.append(" - ");
                    addrSb.append(cleanPincode);
                }
                mp.setAddress(addrSb.length() > 0 ? addrSb.toString() : null);
                memberProfileDAO.create(mp, conn);
            } else if ("COUNSELOR".equals(targetRole)) {
                CounselorProfile cp = new CounselorProfile();
                cp.setUserId(userId);
                cp.setProfessionalRegistrationNumber(cleanLicense != null ? cleanLicense : "");
                cp.setQualification(cleanQualification != null ? cleanQualification
                        : (primaryInterest != null && !primaryInterest.trim().isEmpty() ? primaryInterest.trim() : "Clinical Counselor"));
                cp.setSpecialization(cleanSpecialization != null ? cleanSpecialization : "General Addiction Recovery");
                cp.setExperienceYears(cleanExpYears);
                cp.setBio(cleanBio);
                cp.setVerificationStatus("PENDING");

                if (documentPart != null && docValidation != null && docValidation.isValid()) {
                    try {
                        String docPath = FileUploadUtil.saveDocument(documentPart, servletContext, userId, docValidation.getSanitizedExtension());
                        cp.setDocumentPath(docPath);
                    } catch (java.io.IOException ioe) {
                        conn.rollback();
                        return AuthResult.fail("Failed to store uploaded application document: " + ioe.getMessage());
                    }
                }
                counselorProfileDAO.create(cp, conn);
            }

            // Consume OTP verification so it cannot be reused
            emailOtpDAO.consume(otpRecord.verificationId);

            conn.commit();

            auditLogDAO.log(userId, "REGISTRATION_SUCCESS", "users", userId, "Registered role: " + targetRole, ipAddress);

            String message = "COUNSELOR".equals(targetRole)
                    ? "Your counselor application has been submitted successfully. Access will be activated upon administrative verification."
                    : "Registration completed successfully! Welcome to Restraint Obsession.";

            return AuthResult.ok(message)
                    .with("user_id", userId)
                    .with("role", targetRole)
                    .with("redirect_url", "COUNSELOR".equals(targetRole) ? "login.html" : "member/dashboard.html");

        } catch (SQLException e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ignored) {}
            }
            return AuthResult.fail("Database error during registration: " + e.getMessage());
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); conn.close(); } catch (SQLException ignored) {}
            }
        }
    }

    public AuthResult login(String email, String password, String ipAddress) {
        if (email == null || email.trim().isEmpty() || password == null || password.trim().isEmpty()) {
            return AuthResult.fail("Please provide both email and password.");
        }

        String cleanEmail = email.trim().toLowerCase();
        User user = userDAO.findByEmail(cleanEmail);

        if (user == null || !PasswordUtil.checkPassword(password, user.getPasswordHash())) {
            auditLogDAO.log(null, "LOGIN_FAILED", "users", null, "Failed login attempt for: " + cleanEmail, ipAddress);
            return AuthResult.fail("Invalid email address or password.");
        }

        // Check account status
        String status = user.getAccountStatus() != null ? user.getAccountStatus().toUpperCase() : "ACTIVE";
        if ("SUSPENDED".equals(status)) {
            return AuthResult.fail("Your account has been suspended. Please contact platform administration.");
        }
        if ("INACTIVE".equals(status)) {
            return AuthResult.fail("Your account is currently inactive. Please contact support.");
        }

        // Counselor approval restrictions
        if ("COUNSELOR".equalsIgnoreCase(user.getRole())) {
            String counselorStatus = user.getCounselorApprovalStatus();
            if ("PENDING".equalsIgnoreCase(status) || "PENDING".equalsIgnoreCase(counselorStatus)) {
                return AuthResult.fail("Your counselor application is currently under administrative verification. You will be notified once approved.");
            }
            if ("REJECTED".equalsIgnoreCase(counselorStatus)) {
                return AuthResult.fail("Your counselor application was not approved by administration. Please contact support.");
            }
        }

        userDAO.updateLastLogin(user.getUserId());
        auditLogDAO.log(user.getUserId(), "LOGIN_SUCCESS", "users", user.getUserId(), "Role: " + user.getRole(), ipAddress);

        String userRole = user.getRole() != null ? user.getRole().trim().toUpperCase() : "MEMBER";
        String redirectUrl;
        if (user.isMustChangePassword()) {
            redirectUrl = "change-password.html";
        } else if ("ADMIN".equals(userRole)) {
            redirectUrl = "admin/dashboard.html";
        } else if ("COUNSELOR".equals(userRole)) {
            redirectUrl = "counselor/dashboard.html";
        } else if ("VISITOR".equals(userRole)) {
            redirectUrl = "visitor/awareness.html";
        } else {
            redirectUrl = "member/dashboard.html";
        }

        Map<String, Object> userData = new HashMap<>();
        userData.put("id", user.getUserId());
        userData.put("userId", user.getUserId());
        userData.put("name", user.getFullName());
        userData.put("email", user.getEmail());
        userData.put("role", userRole.toLowerCase());
        userData.put("accountStatus", status);
        userData.put("must_change_password", user.isMustChangePassword());
        if ("MEMBER".equalsIgnoreCase(user.getRole())) {
            MemberProfile mp = memberProfileDAO.getByUserId(user.getUserId());
            if (mp != null) {
                userData.put("state", mp.getState() != null ? mp.getState() : "");
                userData.put("district", mp.getDistrict() != null ? mp.getDistrict() : "");
                userData.put("city", mp.getCity() != null ? mp.getCity() : "");
                userData.put("area", mp.getArea() != null ? mp.getArea() : "");
                userData.put("pincode", mp.getPincode() != null ? mp.getPincode() : "");
            }
        }

        return AuthResult.ok("Authentication successful.")
                .with("user", userData)
                .with("must_change_password", user.isMustChangePassword())
                .with("redirect_url", redirectUrl);
    }

    /**
     * Initiates a role-verified OTP password recovery flow for MEMBER or COUNSELOR accounts ONLY.
     * ADMIN recovery is strictly forbidden at both role-selection and account-verification levels.
     */
    public AuthResult initiateForgotPasswordOtp(String email, String requestedRole, String ipAddress) {
        String cleanRole = requestedRole != null ? requestedRole.trim().toUpperCase() : "";
        if ("ADMIN".equals(cleanRole)) {
            auditLogDAO.log(null, "ADMIN_FORGOT_PASSWORD_BLOCKED", "users", null,
                    "Blocked direct Admin forgot-password attempt", ipAddress);
            return AuthResult.fail("Password recovery is not permitted for Admin accounts.")
                    .with("http_status", 403);
        }
        if (!"MEMBER".equals(cleanRole) && !"COUNSELOR".equals(cleanRole)) {
            return AuthResult.fail("Please select a valid account type (Member or Counselor).")
                    .with("http_status", 400);
        }
        if (email == null || !EMAIL_PATTERN.matcher(email.trim()).matches()) {
            return AuthResult.fail("Please enter a valid registered email address.")
                    .with("http_status", 400);
        }

        String cleanEmail = email.trim().toLowerCase();

        // Rate limit OTP requests per email in configured window
        int windowMinutes = DBConfig.getOtpRateLimitWindowMinutes();
        int maxRequests = DBConfig.getOtpRateLimitMaxRequests();
        int recentCount = emailOtpDAO.countRecentRequests(cleanEmail, "PASSWORD_RESET", windowMinutes);
        if (recentCount >= maxRequests) {
            auditLogDAO.log(null, "PASSWORD_RESET_OTP_RATE_LIMITED", "email_otp_verifications", null,
                    "Rate limit exceeded for email=" + cleanEmail + ", role=" + cleanRole, ipAddress);
            return AuthResult.fail("Too many OTP requests. Please wait a few minutes before requesting another code.")
                    .with("http_status", 429);
        }

        String roleDisplay = "COUNSELOR".equals(cleanRole) ? "Counselor" : "Member";
        String genericResponse = "If an eligible " + roleDisplay
                + " account is registered with that email address, a confidential recovery OTP has been sent.";

        User user = userDAO.findByEmail(cleanEmail);
        if (user == null) {
            return AuthResult.ok(genericResponse).with("otp_issued", false);
        }

        // Strict Admin exclusion even if called through Member/Counselor workflow
        if ("ADMIN".equalsIgnoreCase(user.getRole())) {
            auditLogDAO.log(user.getUserId(), "ADMIN_RESET_ATTEMPT_BLOCKED", "users", user.getUserId(),
                    "Blocked Member/Counselor forgot-password request targeting ADMIN account", ipAddress);
            return AuthResult.ok(genericResponse).with("otp_issued", false);
        }

        // Strict role match (never allow Member -> Counselor recovery or vice versa)
        if (!cleanRole.equalsIgnoreCase(user.getRole())) {
            auditLogDAO.log(user.getUserId(), "FORGOT_PASSWORD_ROLE_MISMATCH", "users", user.getUserId(),
                    "Requested role=" + cleanRole + " did not match account role=" + user.getRole(), ipAddress);
            return AuthResult.ok(genericResponse).with("otp_issued", false);
        }

        // Account must be active; Counselor must also be APPROVED
        if (!"ACTIVE".equalsIgnoreCase(user.getAccountStatus())) {
            auditLogDAO.log(user.getUserId(), "FORGOT_PASSWORD_INACTIVE_BLOCKED", "users", user.getUserId(),
                    "Blocked recovery for non-ACTIVE account status=" + user.getAccountStatus(), ipAddress);
            return AuthResult.ok(genericResponse).with("otp_issued", false);
        }
        if ("COUNSELOR".equalsIgnoreCase(user.getRole())
                && !"APPROVED".equalsIgnoreCase(user.getCounselorApprovalStatus())) {
            auditLogDAO.log(user.getUserId(), "FORGOT_PASSWORD_UNAPPROVED_COUNSELOR", "users", user.getUserId(),
                    "Blocked recovery for counselor approval status=" + user.getCounselorApprovalStatus(), ipAddress);
            return AuthResult.ok(genericResponse).with("otp_issued", false);
        }

        int expiryMinutes = DBConfig.getOtpExpiryMinutes();
        int maxAttempts = DBConfig.getOtpMaxAttempts();
        String otp = TokenUtil.generateNumericOtp();
        String otpHash = TokenUtil.sha256Hex(otp);

        long verificationId = emailOtpDAO.saveNewOtp(cleanEmail, "PASSWORD_RESET", cleanRole, otpHash, expiryMinutes, maxAttempts);
        if (verificationId <= 0) {
            return AuthResult.fail("Unable to generate recovery OTP at this time. Please try again.")
                    .with("http_status", 500);
        }

        EmailService.EmailDispatchResult dispatch = EmailService.sendPasswordResetOtpEmail(
                cleanEmail, user.getFullName(), roleDisplay, otp, expiryMinutes);
        if (!dispatch.sent) {
            emailOtpDAO.consume(verificationId);
            auditLogDAO.log(user.getUserId(), "PASSWORD_RESET_OTP_EMAIL_FAILED", "email_otp_verifications", verificationId,
                    "SMTP delivery failed (" + dispatch.errorMessage + ")", ipAddress);
            return AuthResult.fail("We could not send the recovery OTP email right now due to mail delivery error. Please try again later.")
                    .with("http_status", 502)
                    .with("email_delivery_status", dispatch.deliveryStatus);
        }

        auditLogDAO.log(user.getUserId(), "PASSWORD_RESET_OTP_SENT", "email_otp_verifications", verificationId,
                "Password reset OTP issued for role=" + cleanRole, ipAddress);

        return AuthResult.ok(genericResponse)
                .with("otp_issued", true)
                .with("expires_in_seconds", expiryMinutes * 60)
                .with("max_attempts", maxAttempts);
    }

    /**
     * Verifies the password-recovery OTP for a Member or Counselor and returns a short-lived one-time reset token.
     */
    public AuthResult verifyForgotPasswordOtp(String email, String requestedRole, String enteredOtp, String ipAddress) {
        String cleanRole = requestedRole != null ? requestedRole.trim().toUpperCase() : "";
        if ("ADMIN".equals(cleanRole)) {
            auditLogDAO.log(null, "ADMIN_FORGOT_PASSWORD_BLOCKED", "users", null,
                    "Blocked Admin OTP verification attempt", ipAddress);
            return AuthResult.fail("Password recovery is not permitted for Admin accounts.")
                    .with("http_status", 403);
        }
        if (!"MEMBER".equals(cleanRole) && !"COUNSELOR".equals(cleanRole)) {
            return AuthResult.fail("Please select Member or Counselor account type.")
                    .with("http_status", 400);
        }
        if (email == null || !EMAIL_PATTERN.matcher(email.trim()).matches()) {
            return AuthResult.fail("Please enter a valid email address.")
                    .with("http_status", 400);
        }
        if (enteredOtp == null || !enteredOtp.trim().matches("^\\d{6}$")) {
            return AuthResult.fail("Please enter the valid 6-digit OTP.")
                    .with("http_status", 400);
        }

        String cleanEmail = email.trim().toLowerCase();
        User user = userDAO.findByEmail(cleanEmail);
        if (user != null && "ADMIN".equalsIgnoreCase(user.getRole())) {
            auditLogDAO.log(user.getUserId(), "ADMIN_RESET_ATTEMPT_BLOCKED", "users", user.getUserId(),
                    "Blocked Admin OTP verify via recovery flow", ipAddress);
            return AuthResult.fail("Password recovery is not permitted for Admin accounts.")
                    .with("http_status", 403);
        }

        if (user == null || !cleanRole.equalsIgnoreCase(user.getRole())
                || !"ACTIVE".equalsIgnoreCase(user.getAccountStatus())
                || ("COUNSELOR".equalsIgnoreCase(cleanRole)
                    && !"APPROVED".equalsIgnoreCase(user.getCounselorApprovalStatus()))) {
            return AuthResult.fail("Invalid or expired OTP. Please check your details and try again.")
                    .with("http_status", 400);
        }

        EmailOtpDAO.OtpRecord record = emailOtpDAO.findActivePending(cleanEmail, "PASSWORD_RESET", cleanRole);
        if (record == null) {
            return AuthResult.fail("OTP has expired or was not found. Please request a new OTP.")
                    .with("http_status", 400);
        }
        if (record.verifiedAt != null) {
            return AuthResult.fail("This OTP has already been verified. Please request a new OTP.")
                    .with("http_status", 400);
        }
        if (record.attempts >= record.maxAttempts) {
            emailOtpDAO.consume(record.verificationId);
            return AuthResult.fail("Maximum OTP verification attempts exceeded. Please request a new OTP.")
                    .with("http_status", 429);
        }

        String enteredHash = TokenUtil.sha256Hex(enteredOtp.trim());
        if (!enteredHash.equalsIgnoreCase(record.otpHash)) {
            int newAttempts = emailOtpDAO.incrementAttemptAndConsumeIfExhausted(record.verificationId);
            int remaining = Math.max(0, record.maxAttempts - newAttempts);
            auditLogDAO.log(user.getUserId(), "PASSWORD_RESET_OTP_INVALID", "email_otp_verifications",
                    record.verificationId, "Incorrect OTP attempt #" + newAttempts, ipAddress);
            if (remaining <= 0) {
                return AuthResult.fail("Maximum OTP verification attempts exceeded. Please request a new OTP.")
                        .with("http_status", 429);
            }
            return AuthResult.fail("Invalid OTP. Remaining attempts: " + remaining)
                    .with("http_status", 400)
                    .with("attempts_remaining", remaining);
        }

        String resetSessionToken = TokenUtil.generateSecureToken();
        String resetSessionTokenHash = TokenUtil.sha256Hex(resetSessionToken);
        if (!emailOtpDAO.markVerified(record.verificationId, resetSessionTokenHash)) {
            return AuthResult.fail("OTP has expired or could not be verified. Please request a new OTP.")
                    .with("http_status", 400);
        }

        auditLogDAO.log(user.getUserId(), "PASSWORD_RESET_OTP_VERIFIED", "email_otp_verifications",
                record.verificationId, "OTP verified for role=" + cleanRole, ipAddress);

        return AuthResult.ok("OTP verified successfully. You may now set your new password.")
                .with("reset_token", resetSessionToken)
                .with("role", cleanRole.toLowerCase());
    }

    /**
     * Completes password reset after OTP verification, enforces strength & role rules,
     * invalidates OTPs & existing active sessions, and sends a confirmation email.
     */
    public AuthResult completeForgotPasswordReset(String email, String requestedRole, String verificationToken,
                                                  String newPassword, String confirmPassword,
                                                  String ipAddress, String appBaseUrl) {
        String cleanRole = requestedRole != null ? requestedRole.trim().toUpperCase() : "";
        if ("ADMIN".equals(cleanRole)) {
            auditLogDAO.log(null, "ADMIN_FORGOT_PASSWORD_BLOCKED", "users", null,
                    "Blocked Admin password reset completion attempt", ipAddress);
            return AuthResult.fail("Password recovery is not permitted for Admin accounts.")
                    .with("http_status", 403);
        }
        if (!"MEMBER".equals(cleanRole) && !"COUNSELOR".equals(cleanRole)) {
            return AuthResult.fail("Please select Member or Counselor account type.")
                    .with("http_status", 400);
        }
        if (email == null || !EMAIL_PATTERN.matcher(email.trim()).matches()) {
            return AuthResult.fail("Invalid email address.").with("http_status", 400);
        }
        if (verificationToken == null || verificationToken.trim().isEmpty()) {
            return AuthResult.fail("OTP verification session is missing or expired. Please verify your OTP again.")
                    .with("http_status", 400);
        }

        String strengthErr = validatePasswordStrength(newPassword);
        if (strengthErr != null) {
            return AuthResult.fail(strengthErr).with("http_status", 400);
        }
        if (!newPassword.equals(confirmPassword)) {
            return AuthResult.fail("New password and confirm password do not match.")
                    .with("http_status", 400);
        }

        String cleanEmail = email.trim().toLowerCase();
        User user = userDAO.findByEmail(cleanEmail);
        if (user != null && "ADMIN".equalsIgnoreCase(user.getRole())) {
            auditLogDAO.log(user.getUserId(), "ADMIN_RESET_ATTEMPT_BLOCKED", "users", user.getUserId(),
                    "Blocked Admin password update via recovery workflow", ipAddress);
            emailOtpDAO.invalidateAllForEmail(cleanEmail, "PASSWORD_RESET");
            return AuthResult.fail("Password recovery is not permitted for Admin accounts.")
                    .with("http_status", 403);
        }

        if (user == null || !cleanRole.equalsIgnoreCase(user.getRole())
                || !"ACTIVE".equalsIgnoreCase(user.getAccountStatus())
                || ("COUNSELOR".equalsIgnoreCase(cleanRole)
                    && !"APPROVED".equalsIgnoreCase(user.getCounselorApprovalStatus()))) {
            return AuthResult.fail("Account is not eligible for password reset.")
                    .with("http_status", 403);
        }

        String tokenHash = TokenUtil.sha256Hex(verificationToken.trim());
        EmailOtpDAO.OtpRecord record = emailOtpDAO.findVerifiedUnconsumedByToken(cleanEmail, "PASSWORD_RESET", cleanRole, tokenHash);
        if (record == null) {
            return AuthResult.fail("Your OTP verification has expired or has already been used. Please request a new OTP.")
                    .with("http_status", 400);
        }

        String newHash = PasswordUtil.hashPassword(newPassword);
        if (!userDAO.updatePassword(user.getUserId(), newHash)) {
            return AuthResult.fail("Could not update password. Please try again.")
                    .with("http_status", 500);
        }

        // Prevent OTP reuse and invalidate all prior OTPs & active login sessions
        emailOtpDAO.consume(record.verificationId);
        emailOtpDAO.invalidateAllForEmail(cleanEmail, "PASSWORD_RESET");
        SessionUtil.markPasswordChanged(user.getUserId());

        String roleDisplay = "COUNSELOR".equals(cleanRole) ? "Counselor" : "Member";
        EmailService.EmailDispatchResult confEmail = EmailService.sendPasswordChangedConfirmationEmail(
                cleanEmail, user.getFullName(), roleDisplay, appBaseUrl);

        auditLogDAO.log(user.getUserId(), "PASSWORD_RESET_SUCCESS", "users", user.getUserId(),
                "OTP-verified password reset completed for role=" + cleanRole + ", confirmEmailStatus=" + confEmail.deliveryStatus,
                ipAddress);

        return AuthResult.ok("Your password has been reset successfully. All active sessions have been signed out for security.")
                .with("redirect_url", "login.html")
                .with("confirmation_email_sent", confEmail.sent)
                .with("confirmation_email_status", confEmail.deliveryStatus);
    }

    public AuthResult forgotPassword(String email, String appBaseUrl, String ipAddress) {
        if (email == null || !EMAIL_PATTERN.matcher(email.trim()).matches()) {
            return AuthResult.ok("If an eligible account exists for this email, password reset instructions have been dispatched.");
        }
        String cleanEmail = email.trim().toLowerCase();

        User user = userDAO.findByEmail(cleanEmail);

        // Security rule: Generic response prevents email enumeration
        if (user == null) {
            return AuthResult.ok("If an eligible account exists for this email, password reset instructions have been dispatched.");
        }

        // Security rule: Administrator recovery is strictly disabled via public forgot-password
        if ("ADMIN".equalsIgnoreCase(user.getRole())) {
            auditLogDAO.log(user.getUserId(), "ADMIN_RESET_ATTEMPT_BLOCKED", "users", user.getUserId(), "Public reset attempted for admin: " + cleanEmail, ipAddress);
            return AuthResult.ok("If an eligible account exists for this email, password reset instructions have been dispatched.");
        }

        // Also ensure unapproved/inactive counselors cannot reset
        if (!"ACTIVE".equalsIgnoreCase(user.getAccountStatus())
                || ("COUNSELOR".equalsIgnoreCase(user.getRole())
                    && !"APPROVED".equalsIgnoreCase(user.getCounselorApprovalStatus()))) {
            return AuthResult.ok("If an eligible account exists for this email, password reset instructions have been dispatched.");
        }

        return initiateForgotPasswordOtp(cleanEmail, user.getRole(), ipAddress);
    }

    public AuthResult resetPassword(String rawToken, String newPassword, String confirmPassword, String ipAddress) {
        if (rawToken == null || rawToken.trim().isEmpty()) {
            return AuthResult.fail("Invalid or missing password reset token.");
        }
        String strengthErr = validatePasswordStrength(newPassword);
        if (strengthErr != null) {
            return AuthResult.fail(strengthErr);
        }
        if (!newPassword.equals(confirmPassword)) {
            return AuthResult.fail("Passwords do not match.");
        }

        String tokenHash = TokenUtil.sha256Hex(rawToken.trim());
        PasswordResetDAO.ResetTokenRecord record = passwordResetDAO.findValidToken(tokenHash);

        if (record == null) {
            return AuthResult.fail("This password reset link is invalid or has expired. Please request a new one.");
        }

        // Ensure user is not an administrator
        if ("ADMIN".equalsIgnoreCase(record.role)) {
            return AuthResult.fail("Password reset is not permitted for administrative accounts.")
                    .with("http_status", 403);
        }

        String newHash = PasswordUtil.hashPassword(newPassword);
        boolean updated = userDAO.updatePassword(record.userId, newHash);
        if (!updated) {
            return AuthResult.fail("Could not update password. Please try again.");
        }

        passwordResetDAO.markUsed(record.resetId);
        SessionUtil.markPasswordChanged(record.userId);
        auditLogDAO.log(record.userId, "PASSWORD_RESET_SUCCESS", "users", record.userId, "Password reset completed", ipAddress);

        return AuthResult.ok("Your password has been reset successfully. You may now log in with your new credentials.")
                .with("redirect_url", "login.html");
    }

    /**
     * Changes password for an authenticated user and clears the must_change_password flag.
     */
    public boolean changePassword(long userId, String currentPassword, String newPassword) {
        AuthResult res = changePassword(userId, currentPassword, newPassword, newPassword, "127.0.0.1");
        return res.isSuccess();
    }

    public AuthResult changePassword(long userId, String currentPassword, String newPassword,
                                     String confirmPassword, String ipAddress) {
        if (currentPassword == null || currentPassword.trim().isEmpty()) {
            return AuthResult.fail("Please provide your current password.");
        }
        String strengthErr = validatePasswordStrength(newPassword);
        if (strengthErr != null) {
            return AuthResult.fail(strengthErr);
        }
        if (!newPassword.equals(confirmPassword)) {
            return AuthResult.fail("New password and confirmation do not match.");
        }

        User user = userDAO.findById(userId);
        if (user == null) {
            return AuthResult.fail("Account record not found.");
        }

        if (!PasswordUtil.checkPassword(currentPassword, user.getPasswordHash())) {
            auditLogDAO.log(userId, "PASSWORD_CHANGE_FAILED", "users", userId, "Incorrect current password", ipAddress);
            return AuthResult.fail("Current password does not match.");
        }

        String newHash = PasswordUtil.hashPassword(newPassword);
        boolean updated = userDAO.updatePasswordAndClearFlag(userId, newHash);
        if (!updated) {
            return AuthResult.fail("Unable to update password. Please try again.");
        }

        SessionUtil.markPasswordChanged(userId);
        EmailService.sendPasswordChangedConfirmationEmail(user.getEmail(), user.getFullName(), user.getRole(), null);
        auditLogDAO.log(userId, "PASSWORD_CHANGED", "users", userId, "Password changed and temporary flag cleared", ipAddress);

        String redirectUrl = "COUNSELOR".equalsIgnoreCase(user.getRole())
                ? "counselor/dashboard.html"
                : "ADMIN".equalsIgnoreCase(user.getRole())
                ? "admin/dashboard.html"
                : "member/dashboard.html";

        return AuthResult.ok("Password updated successfully.")
                .with("redirect_url", redirectUrl);
    }

    public static String validatePasswordStrength(String password) {
        if (password == null || password.length() < 8) {
            return "Password must be at least 8 characters long.";
        }
        boolean hasUpper = false, hasLower = false, hasDigit = false, hasSpecial = false;
        for (int i = 0; i < password.length(); i++) {
            char c = password.charAt(i);
            if (Character.isUpperCase(c)) hasUpper = true;
            else if (Character.isLowerCase(c)) hasLower = true;
            else if (Character.isDigit(c)) hasDigit = true;
            else hasSpecial = true;
        }
        if (!hasUpper || !hasLower || !hasDigit || !hasSpecial) {
            return "Password must include at least 1 uppercase letter, 1 lowercase letter, 1 number, and 1 special character.";
        }
        return null;
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String t = value.trim();
        return t.isEmpty() ? null : t;
    }
}
