package com.restraintobsession.util;

import com.restraintobsession.config.DBConfig;
import java.time.Year;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.mail.Authenticator;
import javax.mail.Message;
import javax.mail.PasswordAuthentication;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;

/**
 * Robust Email Delivery Service for Email OTP and Password Reset.
 * Supports standard SMTP (Gmail, SES, SendGrid) and development logging mode.
 */
public class EmailService {

    private static final Logger LOGGER = Logger.getLogger(EmailService.class.getName());
    private static final EmailService INSTANCE = new EmailService();

    /**
     * Structured outcome for SMTP delivery so callers never claim an email was sent on failure.
     */
    public static class EmailDispatchResult {
        public final boolean sent;
        public final boolean mock;
        public final String deliveryStatus; // SENT, MOCK_SENT, FAILED
        public final String errorMessage;

        public EmailDispatchResult(boolean sent, boolean mock, String deliveryStatus, String errorMessage) {
            this.sent = sent;
            this.mock = mock;
            this.deliveryStatus = deliveryStatus;
            this.errorMessage = errorMessage;
        }
    }

    public static EmailService getInstance() {
        return INSTANCE;
    }

    private static int currentYear() {
        return Year.now().getValue();
    }

    /**
     * Dispatches a 6-digit OTP email.
     * @return true if accepted for delivery or successfully processed in mock mode.
     */
    public static boolean sendOtpEmail(String recipientEmail, String otpCode, String purpose) {
        String subject = "Restraint Obsession - Email Verification Code";
        String body = "<div style=\"font-family: Arial, sans-serif; max-width: 550px; margin: auto; padding: 25px; border: 1px solid #e2e8f0; border-radius: 8px; background-color: #ffffff;\">"
                + "<div style=\"text-align: center; margin-bottom: 20px;\">"
                + "<h2 style=\"color: #16a34a; margin: 0;\">Restraint Obsession</h2>"
                + "<p style=\"color: #64748b; font-size: 14px; margin-top: 4px;\">Together Towards a Healthier Tomorrow</p>"
                + "</div>"
                + "<div style=\"background-color: #f8fafc; padding: 20px; border-radius: 6px; text-align: center; margin-bottom: 20px;\">"
                + "<p style=\"font-size: 15px; color: #334155; margin-bottom: 12px;\">Your confidential verification code for <strong>" + purpose + "</strong> is:</p>"
                + "<div style=\"font-size: 32px; font-weight: bold; letter-spacing: 6px; color: #16a34a; padding: 10px; background: #ffffff; border: 1px dashed #16a34a; display: inline-block; border-radius: 6px;\">"
                + otpCode
                + "</div>"
                + "<p style=\"font-size: 13px; color: #94a3b8; margin-top: 12px;\">This code is valid for " + DBConfig.getOtpExpiryMinutes() + " minutes. Never share this code with anyone.</p>"
                + "</div>"
                + "<p style=\"font-size: 13px; color: #64748b; line-height: 1.5;\">If you did not initiate this request, please disregard this notice or contact support immediately.</p>"
                + "<hr style=\"border: none; border-top: 1px solid #e2e8f0; margin: 20px 0;\">"
                + "<p style=\"font-size: 11px; color: #94a3b8; text-align: center;\">&copy; " + currentYear() + " Restraint Obsession. All rights reserved.</p>"
                + "</div>";

        return sendEmail(recipientEmail, subject, body, "Verification OTP generated for purpose=" + purpose);
    }

    /**
     * Dispatches a confidential time-limited OTP for Member or Counselor password recovery.
     * OTP value is NEVER written to application logs.
     */
    public static EmailDispatchResult sendPasswordResetOtpEmail(String recipientEmail, String recipientName,
                                                              String roleLabel, String otpCode, int expiryMinutes) {
        String safeName = (recipientName != null && !recipientName.trim().isEmpty()) ? escapeHtml(recipientName.trim()) : "User";
        String safeRole = (roleLabel != null && !roleLabel.trim().isEmpty()) ? escapeHtml(roleLabel.trim()) : "Account";
        int mins = expiryMinutes > 0 ? expiryMinutes : DBConfig.getOtpExpiryMinutes();
        String subject = "Restraint Obsession - Password Recovery Verification Code";
        String body = "<div style=\"font-family: Arial, sans-serif; max-width: 560px; margin: auto; padding: 25px; border: 1px solid #e2e8f0; border-radius: 8px; background-color: #ffffff;\">"
                + "<div style=\"text-align: center; margin-bottom: 20px;\">"
                + "<h2 style=\"color: #16a34a; margin: 0;\">Restraint Obsession</h2>"
                + "<p style=\"color: #64748b; font-size: 14px; margin-top: 4px;\">" + safeRole + " Password Recovery</p>"
                + "</div>"
                + "<p style=\"font-size: 14px; color: #334155;\">Hello " + safeName + ",</p>"
                + "<p style=\"font-size: 14px; color: #334155; line-height: 1.5;\">We received a request to reset the password for your <strong>" + safeRole + "</strong> account. Enter the confidential One-Time Password (OTP) below to verify your identity:</p>"
                + "<div style=\"background-color: #f8fafc; padding: 20px; border-radius: 6px; text-align: center; margin: 20px 0;\">"
                + "<div style=\"font-size: 32px; font-weight: bold; letter-spacing: 6px; color: #16a34a; padding: 10px 18px; background: #ffffff; border: 1px dashed #16a34a; display: inline-block; border-radius: 6px;\">"
                + escapeHtml(otpCode)
                + "</div>"
                + "<p style=\"font-size: 13px; color: #64748b; margin-top: 12px;\">This OTP expires in <strong>" + mins + " minute" + (mins == 1 ? "" : "s") + "</strong> and can only be used once.</p>"
                + "</div>"
                + "<p style=\"font-size: 13px; color: #64748b; line-height: 1.5;\">If you did not request a password reset, you may safely ignore this message. Your existing password remains unchanged.</p>"
                + "<hr style=\"border: none; border-top: 1px solid #e2e8f0; margin: 20px 0;\">"
                + "<p style=\"font-size: 11px; color: #94a3b8; text-align: center;\">&copy; " + currentYear() + " Restraint Obsession. All rights reserved.</p>"
                + "</div>";

        return sendEmailWithResult(recipientEmail, subject, body, "Password reset OTP email dispatched (OTP omitted from logs)");
    }

    /**
     * Dispatches a confirmation email after a password has been successfully reset or changed.
     */
    public static EmailDispatchResult sendPasswordChangedConfirmationEmail(String recipientEmail, String recipientName,
                                                                           String roleLabel, String appBaseUrl) {
        String safeName = (recipientName != null && !recipientName.trim().isEmpty()) ? escapeHtml(recipientName.trim()) : "User";
        String safeRole = (roleLabel != null && !roleLabel.trim().isEmpty()) ? escapeHtml(roleLabel.trim()) : "Account";
        String loginUrl = DBConfig.resolveAppBaseUrl(appBaseUrl) + "/login.html";
        String subject = "Restraint Obsession - Password Changed Successfully";
        String body = "<div style=\"font-family: Arial, sans-serif; max-width: 560px; margin: auto; padding: 25px; border: 1px solid #e2e8f0; border-radius: 8px; background-color: #ffffff;\">"
                + "<div style=\"text-align: center; margin-bottom: 20px;\">"
                + "<h2 style=\"color: #16a34a; margin: 0;\">Restraint Obsession</h2>"
                + "<p style=\"color: #64748b; font-size: 14px; margin-top: 4px;\">Security Confirmation</p>"
                + "</div>"
                + "<p style=\"font-size: 14px; color: #334155;\">Hello " + safeName + ",</p>"
                + "<p style=\"font-size: 14px; color: #334155; line-height: 1.6;\">Your <strong>" + safeRole + "</strong> account password on Restraint Obsession has been successfully updated, and all previous active sessions have been signed out for your protection.</p>"
                + "<div style=\"text-align: center; margin: 24px 0;\">"
                + "<a href=\"" + escapeHtml(loginUrl) + "\" style=\"background-color: #16a34a; color: #ffffff; padding: 12px 26px; text-decoration: none; border-radius: 25px; font-weight: bold; font-size: 14px; display: inline-block;\">Sign In to Portal</a>"
                + "</div>"
                + "<p style=\"font-size: 13px; color: #64748b; line-height: 1.5;\">If you did not make this change, please contact support immediately.</p>"
                + "<hr style=\"border: none; border-top: 1px solid #e2e8f0; margin: 20px 0;\">"
                + "<p style=\"font-size: 11px; color: #94a3b8; text-align: center;\">&copy; " + currentYear() + " Restraint Obsession. All rights reserved.</p>"
                + "</div>";

        return sendEmailWithResult(recipientEmail, subject, body, "Password change confirmation sent");
    }

    /**
     * Dispatches password reset instructions with reset token/link.
     */
    public static boolean sendPasswordResetEmail(String recipientEmail, String resetToken, String appBaseUrl) {
        String resetLink = appBaseUrl + "/forgot-password.html?token=" + resetToken;
        String subject = "Restraint Obsession - Password Reset Request";
        String body = "<div style=\"font-family: Arial, sans-serif; max-width: 550px; margin: auto; padding: 25px; border: 1px solid #e2e8f0; border-radius: 8px; background-color: #ffffff;\">"
                + "<div style=\"text-align: center; margin-bottom: 20px;\">"
                + "<h2 style=\"color: #16a34a; margin: 0;\">Restraint Obsession</h2>"
                + "<p style=\"color: #64748b; font-size: 14px;\">Account Recovery</p>"
                + "</div>"
                + "<p style=\"font-size: 14px; color: #334155;\">We received a request to reset your password. Click the button below to choose a new password:</p>"
                + "<div style=\"text-align: center; margin: 25px 0;\">"
                + "<a href=\"" + resetLink + "\" style=\"background-color: #16a34a; color: #ffffff; padding: 12px 25px; text-decoration: none; border-radius: 25px; font-weight: bold; font-size: 15px; display: inline-block;\">Reset Password</a>"
                + "</div>"
                + "<p style=\"font-size: 13px; color: #64748b;\">Or copy and paste this link into your browser:</p>"
                + "<p style=\"font-size: 12px; color: #16a34a; word-break: break-all;\">" + resetLink + "</p>"
                + "<p style=\"font-size: 13px; color: #94a3b8;\">This link will expire in 15 minutes. If you did not request this, you can safely ignore this email.</p>"
                + "</div>";

        return sendEmail(recipientEmail, subject, body, "Password reset link (development only): " + resetLink);
    }

    /**
     * Dispatches counselor application approval notification with temporary credentials.
     * Temporary password is NEVER logged to server logs.
     */
    public static boolean sendCounselorApprovalEmail(String recipientEmail, String counselorName,
                                                     String tempPassword, String appBaseUrl) {
        return sendCounselorApprovalEmailWithResult(recipientEmail, counselorName, tempPassword, appBaseUrl).sent;
    }

    /**
     * Dispatches counselor application approval notification and returns detailed SMTP delivery status.
     * Temporary password is NEVER logged to server logs.
     */
    public static EmailDispatchResult sendCounselorApprovalEmailWithResult(String recipientEmail, String counselorName,
                                                                           String tempPassword, String appBaseUrl) {
        String resolvedBaseUrl = DBConfig.resolveAppBaseUrl(appBaseUrl);
        String loginUrl = resolvedBaseUrl + "/login.html";
        String subject = "Congratulations! Your Counselor Application Has Been Approved \u2013 Restraint Obsession";

        String credentialsSection;
        if (tempPassword != null && !tempPassword.isEmpty()) {
            credentialsSection = "<p style=\"font-size: 14px; color: #334155; line-height: 1.6;\">Your counselor account is now active. Please use the login details below to sign in, and change your temporary password immediately at first login:</p>"
                    + "<div style=\"background-color: #f8fafc; border: 1px dashed #cbd5e1; padding: 18px; border-radius: 6px; text-align: center; margin: 20px 0;\">"
                    + "<p style=\"font-size: 12px; color: #64748b; margin: 0 0 8px 0; text-transform: uppercase; font-weight: bold;\">Registered Login Email</p>"
                    + "<p style=\"font-size: 15px; font-weight: bold; color: #0f172a; margin: 0 0 16px 0;\">" + escapeHtml(recipientEmail) + "</p>"
                    + "<p style=\"font-size: 12px; color: #64748b; margin: 0 0 8px 0; text-transform: uppercase; font-weight: bold;\">Temporary Password</p>"
                    + "<div style=\"font-size: 22px; font-weight: bold; letter-spacing: 2px; color: #16a34a; padding: 10px 18px; background: #ffffff; border: 1px solid #bbf7d0; display: inline-block; border-radius: 6px; font-family: monospace;\">"
                    + escapeHtml(tempPassword)
                    + "</div>"
                    + "</div>"
                    + "<div style=\"background: #fffbeb; border-left: 4px solid #f59e0b; padding: 12px; margin-bottom: 20px; border-radius: 4px;\">"
                    + "<p style=\"font-size: 13px; color: #b45309; margin: 0; line-height: 1.5;\"><strong>First-Login Password Change Required:</strong> For account security, you will be required to set a private new password immediately after signing in with this temporary password.</p>"
                    + "</div>";
        } else {
            credentialsSection = "<p style=\"font-size: 14px; color: #334155; line-height: 1.6;\">Your counselor account is active. You may sign in with your registered email (<strong>" + escapeHtml(recipientEmail) + "</strong>) and password via the portal link below.</p>";
        }

        String body = "<div style=\"font-family: Arial, sans-serif; max-width: 600px; margin: auto; padding: 25px; border: 1px solid #e2e8f0; border-radius: 8px; background-color: #ffffff;\">"
                + "<div style=\"text-align: center; margin-bottom: 20px;\">"
                + "<h2 style=\"color: #16a34a; margin: 0;\">Restraint Obsession</h2>"
                + "<p style=\"color: #64748b; font-size: 14px; margin-top: 4px;\">Addiction Awareness &amp; Recovery Support System</p>"
                + "</div>"
                + "<div style=\"background: #f0fdf4; border-left: 4px solid #16a34a; padding: 15px; margin-bottom: 20px; border-radius: 4px;\">"
                + "<h3 style=\"color: #166534; margin: 0 0 6px 0; font-size: 18px;\">Congratulations, " + escapeHtml(counselorName) + "!</h3>"
                + "<p style=\"margin: 0; color: #15803d; font-size: 14px;\">We are pleased to confirm that your Counselor application has been reviewed and <strong>APPROVED</strong>.</p>"
                + "</div>"
                + credentialsSection
                + "<div style=\"text-align: center; margin: 25px 0;\">"
                + "<a href=\"" + escapeHtml(loginUrl) + "\" style=\"background-color: #16a34a; color: #ffffff; padding: 12px 28px; text-decoration: none; border-radius: 25px; font-weight: bold; font-size: 15px; display: inline-block;\">Log In to Counselor Portal</a>"
                + "</div>"
                + "<p style=\"font-size: 12px; color: #64748b; text-align: center;\">Portal URL: <a href=\"" + escapeHtml(loginUrl) + "\" style=\"color: #16a34a;\">" + escapeHtml(loginUrl) + "</a></p>"
                + "<hr style=\"border: none; border-top: 1px solid #e2e8f0; margin: 20px 0;\">"
                + "<p style=\"font-size: 11px; color: #94a3b8; text-align: center;\">&copy; " + currentYear() + " Restraint Obsession. Confidential practitioner communication.</p>"
                + "</div>";

        return sendEmailWithResult(recipientEmail, subject, body, "Counselor approval notification processed (credentials omitted from logs)");
    }

    /**
     * Dispatches counselor application rejection notice.
     */
    public static boolean sendCounselorRejectionEmail(String recipientEmail, String counselorName, String rejectionReason) {
        return sendCounselorRejectionEmailWithResult(recipientEmail, counselorName, rejectionReason).sent;
    }

    /**
     * Dispatches counselor application rejection notice and returns detailed delivery status.
     * Includes rejection reason block ONLY when a non-empty reason is provided by Admin.
     */
    public static EmailDispatchResult sendCounselorRejectionEmailWithResult(String recipientEmail, String counselorName, String rejectionReason) {
        String subject = "Counselor Application Update \u2013 Restraint Obsession";
        String trimmedReason = (rejectionReason != null) ? rejectionReason.trim() : "";
        String reasonBlock = "";
        if (!trimmedReason.isEmpty()) {
            reasonBlock = "<div style=\"background-color: #fef2f2; border-left: 4px solid #ef4444; padding: 15px; border-radius: 4px; margin: 20px 0;\">"
                    + "<p style=\"font-size: 13px; font-weight: bold; color: #991b1b; margin: 0 0 6px 0;\">Reason Provided:</p>"
                    + "<p style=\"font-size: 13px; color: #7f1d1d; margin: 0; line-height: 1.5;\">" + escapeHtml(trimmedReason) + "</p>"
                    + "</div>";
        }

        String body = "<div style=\"font-family: Arial, sans-serif; max-width: 600px; margin: auto; padding: 25px; border: 1px solid #e2e8f0; border-radius: 8px; background-color: #ffffff;\">"
                + "<div style=\"text-align: center; margin-bottom: 20px;\">"
                + "<h2 style=\"color: #16a34a; margin: 0;\">Restraint Obsession</h2>"
                + "<p style=\"color: #64748b; font-size: 14px; margin-top: 4px;\">Addiction Awareness &amp; Recovery Support System</p>"
                + "</div>"
                + "<h3 style=\"color: #334155;\">Dear " + escapeHtml(counselorName) + ",</h3>"
                + "<p style=\"font-size: 14px; color: #475569; line-height: 1.6;\">Thank you for taking the time to submit your counselor application with Restraint Obsession.</p>"
                + "<p style=\"font-size: 14px; color: #475569; line-height: 1.6;\">We are sorry to inform you that following careful review, your counselor application was <strong>not approved</strong> at this time, and your counselor account has not been activated.</p>"
                + reasonBlock
                + "<p style=\"font-size: 14px; color: #475569; line-height: 1.6;\">We sincerely appreciate your interest in supporting our recovery community and wish you every success in your professional endeavors.</p>"
                + "<p style=\"font-size: 14px; color: #334155; margin-top: 18px;\">Warm regards,<br><strong>Restraint Obsession Administration Team</strong></p>"
                + "<hr style=\"border: none; border-top: 1px solid #e2e8f0; margin: 20px 0;\">"
                + "<p style=\"font-size: 11px; color: #94a3b8; text-align: center;\">&copy; " + currentYear() + " Restraint Obsession. All rights reserved.</p>"
                + "</div>";

        return sendEmailWithResult(recipientEmail, subject, body, "Counselor rejection notice processed");
    }

    /**
     * Dispatches password reset notification with temporary credentials (issued by Admin) with default role.
     */
    public static boolean sendAdminPasswordResetNotification(String recipientEmail, String userName,
                                                            String tempPassword, String appBaseUrl) {
        return sendAdminPasswordResetNotification(recipientEmail, userName, "Account", tempPassword, appBaseUrl);
    }

    /**
     * Dispatches password reset notification with temporary credentials (issued by Admin).
     */
    public static boolean sendAdminPasswordResetNotification(String recipientEmail, String userName,
                                                            String role, String tempPassword, String appBaseUrl) {
        String loginUrl = (appBaseUrl != null ? appBaseUrl : "") + "/login.html";
        String subject = "Restraint Obsession - Password Reset by Administrator";
        String body = "<div style=\"font-family: Arial, sans-serif; max-width: 580px; margin: auto; padding: 25px; border: 1px solid #e2e8f0; border-radius: 8px; background-color: #ffffff;\">"
                + "<div style=\"text-align: center; margin-bottom: 20px;\">"
                + "<h2 style=\"color: #16a34a; margin: 0;\">Restraint Obsession</h2>"
                + "<p style=\"color: #64748b; font-size: 14px; margin-top: 4px;\">Account Security Notice</p>"
                + "</div>"
                + "<h3 style=\"color: #0f172a;\">Hello " + escapeHtml(userName) + ",</h3>"
                + "<p style=\"font-size: 14px; color: #334155; line-height: 1.6;\">An authorized administrator has reset your account password for your <strong>" + escapeHtml(role) + "</strong> account.</p>"
                + "<div style=\"background-color: #f8fafc; border: 1px dashed #cbd5e1; padding: 18px; border-radius: 6px; text-align: center; margin: 20px 0;\">"
                + "<p style=\"font-size: 12px; color: #64748b; margin: 0 0 6px 0; text-transform: uppercase; font-weight: bold;\">Your New Temporary Password</p>"
                + "<div style=\"font-size: 22px; font-weight: bold; letter-spacing: 2px; color: #16a34a; padding: 10px 18px; background: #ffffff; border: 1px solid #bbf7d0; display: inline-block; border-radius: 6px; font-family: monospace;\">"
                + escapeHtml(tempPassword)
                + "</div>"
                + "</div>"
                + "<div style=\"background: #fffbeb; border-left: 4px solid #f59e0b; padding: 12px; margin-bottom: 20px; border-radius: 4px;\">"
                + "<p style=\"font-size: 13px; color: #b45309; margin: 0;\"><strong>Action Required:</strong> You will be prompted to choose a new, private password immediately upon your next login.</p>"
                + "</div>"
                + "<div style=\"text-align: center; margin: 25px 0;\">"
                + "<a href=\"" + loginUrl + "\" style=\"background-color: #16a34a; color: #ffffff; padding: 12px 28px; text-decoration: none; border-radius: 25px; font-weight: bold; font-size: 15px; display: inline-block;\">Sign In to Your Account</a>"
                + "</div>"
                + "<hr style=\"border: none; border-top: 1px solid #e2e8f0; margin: 20px 0;\">"
                + "<p style=\"font-size: 11px; color: #94a3b8; text-align: center;\">&copy; " + currentYear() + " Restraint Obsession. All rights reserved.</p>"
                + "</div>";

        return sendEmail(recipientEmail, subject, body, "Admin password reset email dispatched (credentials omitted from logs)");
    }

    private static String escapeHtml(String str) {
        if (str == null) return "";
        return str.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private static boolean sendEmail(String toEmail, String subject, String htmlContent) {
        return sendEmailWithResult(toEmail, subject, htmlContent, null).sent;
    }

    private static boolean sendEmail(String toEmail, String subject, String htmlContent, String developmentDetails) {
        return sendEmailWithResult(toEmail, subject, htmlContent, developmentDetails).sent;
    }

    private static EmailDispatchResult sendEmailWithResult(String toEmail, String subject, String htmlContent, String developmentDetails) {
        String host = DBConfig.getSmtpHost();
        String port = DBConfig.getSmtpPort();
        final String user = DBConfig.getSmtpUsername();
        final String pass = DBConfig.getSmtpPassword();
        String from = DBConfig.getSmtpFrom();

        // Mock mode is an explicit development-only setting. Never silently claim that a
        // real email was sent when SMTP is unconfigured.
        if (DBConfig.isSmtpMock()) {
            if (developmentDetails != null) {
                LOGGER.info("[EMAIL SERVICE DEV-MODE] " + developmentDetails + " | Recipient: " + toEmail);
            } else {
                LOGGER.info("[EMAIL SERVICE DEV-MODE] Email simulated for: " + toEmail
                        + " | Subject: " + subject);
            }
            return new EmailDispatchResult(true, true, "MOCK_SENT", null);
        }

        if (host == null || host.trim().isEmpty()
                || (DBConfig.isSmtpAuth() && (user == null || user.trim().isEmpty()
                || pass == null || pass.trim().isEmpty()))) {
            String err = "SMTP credentials or host are not configured.";
            LOGGER.severe("SMTP is not configured. Email was not sent to " + toEmail);
            return new EmailDispatchResult(false, false, "FAILED", err);
        }

        try {
            Properties props = new Properties();
            props.put("mail.smtp.host", host);
            props.put("mail.smtp.port", port);
            props.put("mail.smtp.auth", String.valueOf(DBConfig.isSmtpAuth()));
            props.put("mail.smtp.starttls.enable", String.valueOf(DBConfig.isSmtpStarttls()));
            props.put("mail.smtp.connectiontimeout", "8000");
            props.put("mail.smtp.timeout", "8000");
            props.put("mail.smtp.writetimeout", "8000");

            Session session;
            if (DBConfig.isSmtpAuth()) {
                session = Session.getInstance(props, new Authenticator() {
                    @Override
                    protected PasswordAuthentication getPasswordAuthentication() {
                        return new PasswordAuthentication(user, pass);
                    }
                });
            } else {
                session = Session.getInstance(props);
            }

            Message message = new MimeMessage(session);
            message.setFrom(new InternetAddress(from, "Restraint Obsession Support"));
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(toEmail));
            message.setSubject(subject);
            message.setContent(htmlContent, "text/html; charset=UTF-8");

            Transport.send(message);
            LOGGER.info("Email delivered successfully to " + toEmail);
            return new EmailDispatchResult(true, false, "SENT", null);
        } catch (Exception e) {
            String errMsg = e.getClass().getSimpleName() + (e.getMessage() != null ? ": " + e.getMessage() : "");
            if (errMsg.length() > 300) {
                errMsg = errMsg.substring(0, 300);
            }
            LOGGER.log(Level.SEVERE, "Failed to send email to " + toEmail + " (" + e.getClass().getSimpleName() + ")");
            return new EmailDispatchResult(false, false, "FAILED", errMsg);
        }
    }
}
