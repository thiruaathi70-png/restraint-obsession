package com.restraintobsession.service;

import com.restraintobsession.config.DBConfig;
import com.restraintobsession.dao.*;
import com.restraintobsession.model.*;
import com.restraintobsession.security.PasswordUtil;
import com.restraintobsession.security.TokenUtil;
import com.restraintobsession.util.AppTimeUtil;
import com.restraintobsession.util.EmailService;
import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.logging.Level;
import java.util.logging.Logger;

public class AdminService {

    public static class CounselorReviewResult {
        public boolean success;
        public String message;
        public String decision;
        public String temporaryPassword;
        public boolean emailDispatched;
        public String emailDeliveryStatus;
        public String emailError;
        public boolean duplicateBlocked;

        public static CounselorReviewResult ok(String msg, String decision, String tempPassword, boolean emailSent) {
            return ok(msg, decision, tempPassword, emailSent, emailSent ? "SENT" : "FAILED", null);
        }

        public static CounselorReviewResult ok(String msg, String decision, String tempPassword, boolean emailSent,
                                               String deliveryStatus, String emailError) {
            CounselorReviewResult r = new CounselorReviewResult();
            r.success = true;
            r.message = msg;
            r.decision = decision;
            r.temporaryPassword = tempPassword;
            r.emailDispatched = emailSent;
            r.emailDeliveryStatus = deliveryStatus;
            r.emailError = emailError;
            return r;
        }

        public static CounselorReviewResult fail(String msg) {
            return fail(msg, false);
        }

        public static CounselorReviewResult fail(String msg, boolean duplicateBlocked) {
            CounselorReviewResult r = new CounselorReviewResult();
            r.success = false;
            r.message = msg;
            r.duplicateBlocked = duplicateBlocked;
            return r;
        }
    }

    public static class PasswordResetResult {
        public boolean success;
        public String message;
        public String temporaryPassword;
        public boolean emailDispatched;

        public static PasswordResetResult ok(String msg, String tempPassword, boolean emailSent) {
            PasswordResetResult r = new PasswordResetResult();
            r.success = true;
            r.message = msg;
            r.temporaryPassword = tempPassword;
            r.emailDispatched = emailSent;
            return r;
        }

        public static PasswordResetResult fail(String msg) {
            PasswordResetResult r = new PasswordResetResult();
            r.success = false;
            r.message = msg;
            return r;
        }
    }

    private final UserDAO userDAO = new UserDAO();
    private final MemberProfileDAO memberProfileDAO = new MemberProfileDAO();
    private final CounselorProfileDAO counselorProfileDAO = new CounselorProfileDAO();
    private final CounselorRequestDAO counselorRequestDAO = new CounselorRequestDAO();
    private final RehabilitationCenterDAO rehabCenterDAO = new RehabilitationCenterDAO();
    private final CounselingRequestDAO counselingRequestDAO = new CounselingRequestDAO();
    private final DiscussionDAO discussionDAO = new DiscussionDAO();
    private final AuditLogDAO auditLogDAO = new AuditLogDAO();

    private static final Logger LOGGER = Logger.getLogger(AdminService.class.getName());

    public Map<String, Object> getDashboardStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("total_members", userDAO.countByRole("MEMBER"));
        stats.put("total_counselors", userDAO.countByRole("COUNSELOR"));
        stats.put("approved_counselors", queryInt("SELECT COUNT(*) FROM counselor_profiles WHERE verification_status = 'APPROVED'"));
        stats.put("pending_counselors", userDAO.countPendingCounselors());
        stats.put("rejected_counselors", queryInt("SELECT COUNT(*) FROM counselor_profiles WHERE verification_status = 'REJECTED'"));

        stats.put("total_groups", queryInt("SELECT COUNT(*) FROM `groups`"));
        stats.put("active_groups", queryInt("SELECT COUNT(*) FROM `groups` WHERE group_status = 'ACTIVE'"));
        stats.put("total_group_memberships", queryInt("SELECT COUNT(*) FROM group_members gm INNER JOIN `groups` g ON gm.group_id = g.group_id WHERE gm.membership_status = 'ACTIVE'"));

        stats.put("total_rehab_centers", queryInt("SELECT COUNT(*) FROM rehabilitation_centers"));
        stats.put("active_rehab_centers", rehabCenterDAO.countActive());

        stats.put("total_counseling_requests", queryInt("SELECT COUNT(*) FROM counseling_requests"));
        stats.put("pending_counseling_requests", counselingRequestDAO.countPendingRequests());
        stats.put("accepted_counseling_requests", queryInt("SELECT COUNT(*) FROM counseling_requests WHERE status = 'ACCEPTED'"));
        stats.put("completed_counseling_requests", queryInt("SELECT COUNT(*) FROM counseling_requests WHERE status = 'COMPLETED'"));
        stats.put("rejected_counseling_requests", queryInt("SELECT COUNT(*) FROM counseling_requests WHERE status = 'REJECTED'"));

        stats.put("total_articles", queryInt("SELECT COUNT(*) FROM awareness_articles"));
        stats.put("published_articles", queryInt("SELECT COUNT(*) FROM awareness_articles WHERE status = 'PUBLISHED'"));

        stats.put("total_discussions", queryInt("SELECT COUNT(*) FROM discussions"));
        stats.put("active_discussions", discussionDAO.countActiveDiscussions());

        stats.put("total_success_stories", queryInt("SELECT COUNT(*) FROM success_stories"));
        stats.put("approved_success_stories", queryInt("SELECT COUNT(*) FROM success_stories WHERE status = 'APPROVED'"));
        stats.put("pending_success_stories", queryInt("SELECT COUNT(*) FROM success_stories WHERE status = 'PENDING'"));

        stats.put("total_feedback", queryInt("SELECT COUNT(*) FROM feedback"));
        stats.put("new_feedback", queryInt("SELECT COUNT(*) FROM feedback WHERE status = 'NEW'"));

        stats.put("recent_audit_logs", auditLogDAO.listRecent(5));
        stats.put("recent_users", userDAO.listRecentRegistrations(5));
        stats.put("pending_counselors_list", counselorProfileDAO.listPending(5));
        stats.put("monthly_sessions", counselingRequestDAO.getMonthlyStats(6));
        stats.put("monthly_member_registrations", queryMonthlyRegistrations("MEMBER", null, null));
        stats.put("monthly_counselor_registrations", queryMonthlyRegistrations("COUNSELOR", null, null));
        return stats;
    }

    public Map<String, Object> getReportsData(String startDate, String endDate) {
        Map<String, Object> report = new LinkedHashMap<>();
        String cleanStart = isValidIsoDate(startDate) ? startDate.trim() : null;
        String cleanEnd = isValidIsoDate(endDate) ? endDate.trim() : null;

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalMembers", queryCountWithDateFilter("SELECT COUNT(*) FROM users WHERE role = 'MEMBER'", "created_at", cleanStart, cleanEnd));
        summary.put("totalCounselors", queryCountWithDateFilter("SELECT COUNT(*) FROM users WHERE role = 'COUNSELOR'", "created_at", cleanStart, cleanEnd));
        summary.put("approvedCounselors", queryCountWithDateFilter("SELECT COUNT(*) FROM counselor_profiles WHERE verification_status = 'APPROVED'", "created_at", cleanStart, cleanEnd));
        summary.put("pendingCounselors", queryCountWithDateFilter("SELECT COUNT(*) FROM counselor_profiles WHERE verification_status = 'PENDING'", "created_at", cleanStart, cleanEnd));
        summary.put("rejectedCounselors", queryCountWithDateFilter("SELECT COUNT(*) FROM counselor_profiles WHERE verification_status = 'REJECTED'", "created_at", cleanStart, cleanEnd));
        summary.put("totalGroups", queryCountWithDateFilter("SELECT COUNT(*) FROM `groups` WHERE 1=1", "created_at", cleanStart, cleanEnd));
        summary.put("totalGroupMemberships", queryCountWithDateFilter("SELECT COUNT(*) FROM group_members gm INNER JOIN `groups` g ON gm.group_id = g.group_id WHERE gm.membership_status = 'ACTIVE'", "gm.joined_at", cleanStart, cleanEnd));
        summary.put("totalRehabCenters", queryCountWithDateFilter("SELECT COUNT(*) FROM rehabilitation_centers WHERE 1=1", "created_at", cleanStart, cleanEnd));
        summary.put("activeRehabCenters", queryCountWithDateFilter("SELECT COUNT(*) FROM rehabilitation_centers WHERE status = 'ACTIVE'", "created_at", cleanStart, cleanEnd));
        summary.put("totalRequests", queryCountWithDateFilter("SELECT COUNT(*) FROM counseling_requests WHERE 1=1", "created_at", cleanStart, cleanEnd));
        summary.put("pendingRequests", queryCountWithDateFilter("SELECT COUNT(*) FROM counseling_requests WHERE status = 'PENDING'", "created_at", cleanStart, cleanEnd));
        summary.put("acceptedRequests", queryCountWithDateFilter("SELECT COUNT(*) FROM counseling_requests WHERE status = 'ACCEPTED'", "created_at", cleanStart, cleanEnd));
        summary.put("completedRequests", queryCountWithDateFilter("SELECT COUNT(*) FROM counseling_requests WHERE status = 'COMPLETED'", "created_at", cleanStart, cleanEnd));
        summary.put("rejectedRequests", queryCountWithDateFilter("SELECT COUNT(*) FROM counseling_requests WHERE status = 'REJECTED'", "created_at", cleanStart, cleanEnd));
        summary.put("cancelledRequests", queryCountWithDateFilter("SELECT COUNT(*) FROM counseling_requests WHERE status = 'CANCELLED'", "created_at", cleanStart, cleanEnd));
        summary.put("totalArticles", queryCountWithDateFilter("SELECT COUNT(*) FROM awareness_articles WHERE 1=1", "created_at", cleanStart, cleanEnd));
        summary.put("publishedArticles", queryCountWithDateFilter("SELECT COUNT(*) FROM awareness_articles WHERE status = 'PUBLISHED'", "created_at", cleanStart, cleanEnd));
        summary.put("totalDiscussions", queryCountWithDateFilter("SELECT COUNT(*) FROM discussions WHERE 1=1", "created_at", cleanStart, cleanEnd));
        summary.put("approvedStories", queryCountWithDateFilter("SELECT COUNT(*) FROM success_stories WHERE status = 'APPROVED'", "created_at", cleanStart, cleanEnd));
        summary.put("totalFeedback", queryCountWithDateFilter("SELECT COUNT(*) FROM feedback WHERE 1=1", "created_at", cleanStart, cleanEnd));
        summary.put("totalAssignments", queryCountWithDateFilter("SELECT COUNT(*) FROM member_counselor_assignments WHERE 1=1", "assigned_at", cleanStart, cleanEnd));
        summary.put("activeAssignments", queryCountWithDateFilter("SELECT COUNT(*) FROM member_counselor_assignments WHERE status = 'ACTIVE'", "assigned_at", cleanStart, cleanEnd));
        report.put("summary", summary);

        report.put("monthlyMembers", queryMonthlyRegistrations("MEMBER", cleanStart, cleanEnd));
        report.put("monthlyCounselors", queryMonthlyRegistrations("COUNSELOR", cleanStart, cleanEnd));
        report.put("monthlyConsultations", queryMonthlyConsultations(cleanStart, cleanEnd));
        report.put("consultationStatus", queryGroupedCounts("SELECT status AS label, COUNT(*) AS total FROM counseling_requests WHERE 1=1", "created_at", cleanStart, cleanEnd, "status"));
        report.put("counselorApprovals", queryGroupedCounts("SELECT verification_status AS label, COUNT(*) AS total FROM counselor_profiles WHERE 1=1", "created_at", cleanStart, cleanEnd, "verification_status"));
        report.put("groupStats", queryGroupMembershipStats(cleanStart, cleanEnd));
        report.put("rehabDistribution", queryRehabDistribution(cleanStart, cleanEnd));

        // 9 Detailed Report Sections (non-sensitive fields only)
        report.put("memberRegistrations", queryMemberRegistrationsReport(cleanStart, cleanEnd));
        report.put("counselorRegistrations", queryCounselorRegistrationsReport(cleanStart, cleanEnd));
        report.put("counselorApprovalsReport", queryCounselorApprovalsReport(cleanStart, cleanEnd));
        report.put("consultationRequestsReport", queryConsultationRequestsReport(cleanStart, cleanEnd, null));
        report.put("completedPendingConsultationsReport", queryConsultationRequestsReport(cleanStart, cleanEnd, Arrays.asList("COMPLETED", "PENDING", "ACCEPTED")));
        report.put("groupMembershipReport", queryGroupMembershipStats(cleanStart, cleanEnd));
        report.put("rehabCentersReport", queryRehabCentersReport(cleanStart, cleanEnd));
        report.put("articlesReport", queryArticlesReport(cleanStart, cleanEnd));
        report.put("memberCounselorAssignmentsReport", queryMemberCounselorAssignmentsReport(cleanStart, cleanEnd));

        report.put("startDate", cleanStart);
        report.put("endDate", cleanEnd);
        report.put("timezone", AppTimeUtil.getAppZoneId().getId());
        report.put("generatedAt", AppTimeUtil.nowDateTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) + " IST");
        return report;
    }

    /**
     * Users page: displays MEMBER accounts only.
     */
    public List<User> listMembersOnly(String search, String status) {
        return userDAO.listMembers(search, status);
    }

    public MemberProfile getMemberDetails(long userId) {
        return memberProfileDAO.getByUserId(userId);
    }

    public boolean updateMemberStatus(long adminUserId, long memberUserId, String status, String ipAddress) {
        String normalized = status != null ? status.trim().toUpperCase() : "";
        if (!"ACTIVE".equals(normalized) && !"INACTIVE".equals(normalized) && !"SUSPENDED".equals(normalized)) {
            return false;
        }
        User user = userDAO.findById(memberUserId);
        if (user == null || !"MEMBER".equalsIgnoreCase(user.getRole())) {
            return false;
        }
        boolean ok = userDAO.updateAccountStatus(memberUserId, normalized);
        if (ok) {
            auditLogDAO.log(adminUserId, "UPDATE_MEMBER_STATUS", "users", memberUserId, "Status changed to: " + normalized, ipAddress);
        }
        return ok;
    }

    /**
     * Updates a COUNSELOR account's active status (ACTIVE / INACTIVE / SUSPENDED).
     * If deactivated or suspended, redistributes assigned active members across remaining active counselors.
     */
    public CounselorAssignmentDAO.AssignmentBatchResult updateCounselorStatus(long adminUserId, long counselorUserId, String status, String ipAddress) {
        String normalized = status != null ? status.trim().toUpperCase() : "";
        CounselorAssignmentDAO.AssignmentBatchResult res = new CounselorAssignmentDAO.AssignmentBatchResult();
        if (!"ACTIVE".equals(normalized) && !"INACTIVE".equals(normalized) && !"SUSPENDED".equals(normalized)) {
            res.success = false;
            res.message = "Invalid status. Allowed: ACTIVE, INACTIVE, SUSPENDED.";
            return res;
        }
        User user = userDAO.findById(counselorUserId);
        if (user == null || !"COUNSELOR".equalsIgnoreCase(user.getRole())) {
            res.success = false;
            res.message = "Counselor account not found.";
            return res;
        }
        boolean ok = userDAO.updateAccountStatus(counselorUserId, normalized);
        if (!ok) {
            res.success = false;
            res.message = "Failed to update counselor status.";
            return res;
        }
        auditLogDAO.log(adminUserId, "UPDATE_COUNSELOR_STATUS", "users", counselorUserId,
                "Counselor status changed to: " + normalized, ipAddress);

        if (!"ACTIVE".equals(normalized)) {
            com.restraintobsession.security.SessionUtil.markPasswordChanged(counselorUserId);
            CounselorAssignmentDAO.AssignmentBatchResult reassignRes =
                    new CounselorAssignmentService().handleCounselorBecameInactive(
                            adminUserId, counselorUserId, "Counselor marked " + normalized, ipAddress);
            reassignRes.success = true;
            reassignRes.message = "Counselor status updated to " + normalized + ". " + reassignRes.message;
            return reassignRes;
        }

        res.success = true;
        res.message = "Counselor status updated to ACTIVE.";
        return res;
    }

    /**
     * Counselors page: displays COUNSELOR accounts only.
     */
    public List<User> listCounselorsOnly(String search, String status) {
        return userDAO.listCounselors(search, status);
    }

    public List<CounselorProfile> listCounselorsDetailed(String search, String status) {
        return counselorProfileDAO.listCounselorsForAdmin(search, status);
    }

    public CounselorProfile getCounselorDetails(long counselorUserId) {
        return counselorProfileDAO.getByUserId(counselorUserId);
    }

    public CounselorReviewResult reviewCounselorDetailed(long adminUserId, long counselorUserId, String decision,
                                                          String notes, String ipAddress, String appBaseUrl) {
        User user = userDAO.findById(counselorUserId);
        if (user == null || !"COUNSELOR".equalsIgnoreCase(user.getRole())) {
            return CounselorReviewResult.fail("Counselor account not found or invalid role.");
        }

        String cleanDecision = decision != null ? decision.trim().toUpperCase() : "";
        if (!"APPROVED".equals(cleanDecision) && !"REJECTED".equals(cleanDecision)) {
            return CounselorReviewResult.fail("Invalid decision. Allowed values are APPROVED or REJECTED.");
        }

        String cleanNotes = (notes != null && !notes.trim().isEmpty()) ? notes.trim() : null;
        String resolvedUrl = DBConfig.resolveAppBaseUrl(appBaseUrl);

        if ("APPROVED".equals(cleanDecision)) {
            String tempPassword = TokenUtil.generateTemporaryPassword();
            String passwordHash = PasswordUtil.hashPassword(tempPassword);

            CounselorProfileDAO.ReviewTxResult tx = counselorProfileDAO.reviewCounselorAtomic(
                    counselorUserId, cleanDecision, adminUserId, cleanNotes, passwordHash);
            if (!tx.success) {
                if ("ALREADY_REVIEWED".equals(tx.code)) {
                    return CounselorReviewResult.fail(
                            "This application has already been " + tx.existingStatus + ". Duplicate review actions are blocked.", true);
                }
                return CounselorReviewResult.fail("Database transaction failed while approving counselor application.");
            }

            EmailService.EmailDispatchResult dispatch = EmailService.sendCounselorApprovalEmailWithResult(
                    user.getEmail(), user.getFullName(), tempPassword, resolvedUrl);
            counselorProfileDAO.updateEmailDeliveryStatus(counselorUserId, dispatch.deliveryStatus, dispatch.errorMessage);

            auditLogDAO.log(adminUserId, "COUNSELOR_APPROVED", "counselor_profiles", counselorUserId,
                    "Admin approved counselor: " + user.getEmail() + " | Email Status: " + dispatch.deliveryStatus, ipAddress);

            String msg;
            if (dispatch.mock) {
                msg = "Counselor application approved and account activated. Congratulations email simulated in mock mode (MOCK_SENT).";
            } else if (dispatch.sent) {
                msg = "Counselor application approved, account activated, and congratulatory email sent to " + user.getEmail() + ".";
            } else {
                msg = "Counselor application approved and account activated, BUT email delivery failed ("
                        + (dispatch.errorMessage != null ? dispatch.errorMessage : "SMTP error")
                        + "). Please check SMTP configuration and use Retry Email.";
            }
            return CounselorReviewResult.ok(msg, cleanDecision, tempPassword, dispatch.sent, dispatch.deliveryStatus, dispatch.errorMessage);

        } else { // REJECTED
            CounselorProfileDAO.ReviewTxResult tx = counselorProfileDAO.reviewCounselorAtomic(
                    counselorUserId, cleanDecision, adminUserId, cleanNotes, null);
            if (!tx.success) {
                if ("ALREADY_REVIEWED".equals(tx.code)) {
                    return CounselorReviewResult.fail(
                            "This application has already been " + tx.existingStatus + ". Duplicate review actions are blocked.", true);
                }
                return CounselorReviewResult.fail("Database transaction failed while rejecting counselor application.");
            }

            EmailService.EmailDispatchResult dispatch = EmailService.sendCounselorRejectionEmailWithResult(
                    user.getEmail(), user.getFullName(), cleanNotes);
            counselorProfileDAO.updateEmailDeliveryStatus(counselorUserId, dispatch.deliveryStatus, dispatch.errorMessage);

            auditLogDAO.log(adminUserId, "COUNSELOR_REJECTED", "counselor_profiles", counselorUserId,
                    "Admin rejected counselor: " + user.getEmail() + " | Reason provided: " + (cleanNotes != null)
                            + " | Email Status: " + dispatch.deliveryStatus, ipAddress);

            String msg;
            if (dispatch.mock) {
                msg = "Counselor application rejected and account kept inactive. Rejection email simulated in mock mode (MOCK_SENT).";
            } else if (dispatch.sent) {
                msg = "Counselor application rejected, account kept inactive, and notification email sent to " + user.getEmail() + ".";
            } else {
                msg = "Counselor application rejected and account kept inactive, BUT rejection email delivery failed ("
                        + (dispatch.errorMessage != null ? dispatch.errorMessage : "SMTP error")
                        + "). Use Retry Email after verifying SMTP configuration.";
            }
            return CounselorReviewResult.ok(msg, cleanDecision, null, dispatch.sent, dispatch.deliveryStatus, dispatch.errorMessage);
        }
    }

    /**
     * Retries sending the approval or rejection email for a reviewed counselor application.
     * For APPROVED counselors who still have must_change_password = 1, regenerates a fresh
     * temporary password and stores only its BCrypt hash before resending.
     */
    public CounselorReviewResult retryCounselorDecisionEmail(long adminUserId, long counselorUserId,
                                                               String ipAddress, String appBaseUrl) {
        User user = userDAO.findById(counselorUserId);
        CounselorProfile cp = counselorProfileDAO.getByUserId(counselorUserId);
        if (user == null || cp == null || !"COUNSELOR".equalsIgnoreCase(user.getRole())) {
            return CounselorReviewResult.fail("Counselor application not found.");
        }

        String status = cp.getVerificationStatus() != null ? cp.getVerificationStatus().toUpperCase() : "PENDING";
        if ("PENDING".equals(status)) {
            return CounselorReviewResult.fail("Application is still PENDING. Accept or Reject it before sending a decision email.");
        }

        String resolvedUrl = DBConfig.resolveAppBaseUrl(appBaseUrl);
        EmailService.EmailDispatchResult dispatch;
        String newTempPassword = null;

        if ("APPROVED".equals(status)) {
            if (user.isMustChangePassword()) {
                newTempPassword = TokenUtil.generateTemporaryPassword();
                String passwordHash = PasswordUtil.hashPassword(newTempPassword);
                if (!counselorProfileDAO.resetTemporaryPasswordForRetry(counselorUserId, passwordHash)) {
                    return CounselorReviewResult.fail("Unable to prepare temporary credentials for approval email retry.");
                }
            }
            dispatch = EmailService.sendCounselorApprovalEmailWithResult(
                    user.getEmail(), user.getFullName(), newTempPassword, resolvedUrl);
        } else {
            dispatch = EmailService.sendCounselorRejectionEmailWithResult(
                    user.getEmail(), user.getFullName(), cp.getReviewNotes());
        }

        counselorProfileDAO.updateEmailDeliveryStatus(counselorUserId, dispatch.deliveryStatus, dispatch.errorMessage);
        auditLogDAO.log(adminUserId, "COUNSELOR_EMAIL_RETRY", "counselor_profiles", counselorUserId,
                "Retried " + status + " decision email for " + user.getEmail() + " | Status: " + dispatch.deliveryStatus, ipAddress);

        String msg = dispatch.sent
                ? (dispatch.mock
                    ? "Decision email simulated in mock mode (MOCK_SENT)."
                    : "Decision email sent successfully to " + user.getEmail() + ".")
                : "Email retry failed: " + (dispatch.errorMessage != null ? dispatch.errorMessage : "SMTP error");

        CounselorReviewResult res = CounselorReviewResult.ok(msg, status, newTempPassword, dispatch.sent, dispatch.deliveryStatus, dispatch.errorMessage);
        if (!dispatch.sent) {
            res.success = false;
        }
        return res;
    }

    public boolean reviewCounselor(long adminUserId, long counselorUserId, String decision, String notes, String ipAddress) {
        CounselorReviewResult r = reviewCounselorDetailed(adminUserId, counselorUserId, decision, notes, ipAddress, null);
        return r.success;
    }

    /**
     * Resets password for a MEMBER or COUNSELOR account.
     * VISITOR RESTRICTION - VERY IMPORTANT:
     * Strictly validates that the target user is a MEMBER or COUNSELOR.
     * Attempts to reset VISITOR or ADMIN accounts are strictly rejected.
     */
    public PasswordResetResult adminResetPassword(long adminUserId, long targetUserId, String ipAddress, String appBaseUrl) {
        User target = userDAO.findById(targetUserId);
        if (target == null) {
            return PasswordResetResult.fail("Target user account not found.");
        }

        String role = target.getRole() != null ? target.getRole().toUpperCase() : "";

        // STRICT ENFORCEMENT: Only MEMBER and COUNSELOR can have passwords managed by Admin.
        // VISITOR accounts and other ADMIN accounts must NEVER be managed.
        if (!"MEMBER".equals(role) && !"COUNSELOR".equals(role)) {
            auditLogDAO.log(adminUserId, "FORBIDDEN_PASSWORD_RESET_ATTEMPT", "users", targetUserId,
                    "Admin attempted password reset on forbidden role: " + role, ipAddress);
            throw new SecurityException("Administrative password management is strictly forbidden for " + role + " accounts.");
        }

        // Generate cryptographically secure temporary password
        String tempPassword = TokenUtil.generateTemporaryPassword();
        String passwordHash = PasswordUtil.hashPassword(tempPassword);

        // Update database: set password and must_change_password = 1
        boolean updated = userDAO.resetPasswordByAdmin(targetUserId, role, passwordHash);
        if (!updated) {
            return PasswordResetResult.fail("Database error occurred while resetting password.");
        }
        com.restraintobsession.security.SessionUtil.markPasswordChanged(targetUserId);

        // Dispatch email notification to user
        boolean emailSent = EmailService.sendAdminPasswordResetNotification(
                target.getEmail(), target.getFullName(), role, tempPassword, appBaseUrl);

        // Log audit event (NEVER log the temporary password)
        auditLogDAO.log(adminUserId, "ADMIN_PASSWORD_RESET", "users", targetUserId,
                "Admin reset password for " + role + ": " + target.getEmail() + " | Email Sent: " + emailSent, ipAddress);

        String msg = role + " password reset successfully. Temporary credentials "
                + (emailSent ? "emailed to user." : "generated (email delivery pending/mocked).");

        return PasswordResetResult.ok(msg, tempPassword, emailSent);
    }

    public List<CounselorRequest> listCounselorRequests(String status) {
        return counselorRequestDAO.listAll(status);
    }

    public boolean reviewCounselorRequest(long adminUserId, long requestId, String decision, String reason, String ipAddress) {
        String normalized = decision != null ? decision.trim().toUpperCase() : "";
        if (!"APPROVED".equals(normalized) && !"REJECTED".equals(normalized)) {
            return false;
        }
        boolean ok = counselorRequestDAO.review(requestId, normalized, adminUserId, reason);
        if (ok) {
            auditLogDAO.log(adminUserId, "COUNSELOR_REQUEST_REVIEW", "counselor_requests", requestId,
                    "Decision: " + normalized + " | Reason: " + reason, ipAddress);
        }
        return ok;
    }

    private boolean isValidIsoDate(String val) {
        if (val == null || !val.trim().matches("^\\d{4}-\\d{2}-\\d{2}$")) return false;
        try {
            LocalDate.parse(val.trim());
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private void appendDateRange(StringBuilder sql, List<Object> params, String colName, String startDate, String endDate) {
        if (startDate != null) {
            sql.append(" AND ").append(colName).append(" >= ?");
            params.add(startDate + " 00:00:00");
        }
        if (endDate != null) {
            String nextDay = LocalDate.parse(endDate).plusDays(1).toString();
            sql.append(" AND ").append(colName).append(" < ?");
            params.add(nextDay + " 00:00:00");
        }
    }

    private int queryInt(String sql) {
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "Error executing count query: " + sql, e);
        }
        return 0;
    }

    private int queryCountWithDateFilter(String baseSql, String colName, String startDate, String endDate) {
        StringBuilder sql = new StringBuilder(baseSql);
        List<Object> params = new ArrayList<>();
        appendDateRange(sql, params, colName, startDate, endDate);
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "Error executing filtered count query", e);
        }
        return 0;
    }

    private List<Map<String, Object>> queryMonthlyRegistrations(String role, String startDate, String endDate) {
        List<Map<String, Object>> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
            "SELECT DATE_FORMAT(created_at, '%b %Y') AS month_label, "
          + "DATE_FORMAT(created_at, '%Y-%m') AS month_key, COUNT(*) AS total_count "
          + "FROM users WHERE role = ? ");
        List<Object> params = new ArrayList<>();
        params.add(role);
        appendDateRange(sql, params, "created_at", startDate, endDate);
        sql.append(" GROUP BY month_key, month_label ORDER BY month_key ASC");

        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("label", rs.getString("month_label"));
                    row.put("monthKey", rs.getString("month_key"));
                    row.put("count", rs.getInt("total_count"));
                    list.add(row);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "Error querying monthly registrations for role " + role, e);
        }
        return list;
    }

    private List<Map<String, Object>> queryMonthlyConsultations(String startDate, String endDate) {
        List<Map<String, Object>> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
            "SELECT DATE_FORMAT(created_at, '%b %Y') AS month_label, "
          + "DATE_FORMAT(created_at, '%Y-%m') AS month_key, COUNT(*) AS total_count "
          + "FROM counseling_requests WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        appendDateRange(sql, params, "created_at", startDate, endDate);
        sql.append(" GROUP BY month_key, month_label ORDER BY month_key ASC");

        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("label", rs.getString("month_label"));
                    row.put("monthKey", rs.getString("month_key"));
                    row.put("count", rs.getInt("total_count"));
                    list.add(row);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "Error querying monthly consultations", e);
        }
        return list;
    }

    private List<Map<String, Object>> queryGroupedCounts(String baseSql, String dateCol, String startDate, String endDate, String groupCol) {
        List<Map<String, Object>> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder(baseSql);
        List<Object> params = new ArrayList<>();
        appendDateRange(sql, params, dateCol, startDate, endDate);
        sql.append(" GROUP BY ").append(groupCol).append(" ORDER BY total DESC");

        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("label", rs.getString("label"));
                    row.put("count", rs.getInt("total"));
                    list.add(row);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "Error querying grouped counts", e);
        }
        return list;
    }

    private List<Map<String, Object>> queryGroupMembershipStats(String startDate, String endDate) {
        List<Map<String, Object>> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
            "SELECT g.group_id, g.group_name, g.category, g.visibility, g.group_status, g.created_at, "
          + "u_c.full_name AS counselor_name, "
          + "(SELECT COUNT(*) FROM group_members gm WHERE gm.group_id = g.group_id AND gm.membership_status = 'ACTIVE') AS member_count, "
          + "(SELECT COUNT(*) FROM group_join_requests jr WHERE jr.group_id = g.group_id AND jr.request_status = 'PENDING') AS pending_requests "
          + "FROM `groups` g "
          + "LEFT JOIN users u_c ON g.assigned_counselor_id = u_c.user_id "
          + "WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        appendDateRange(sql, params, "g.created_at", startDate, endDate);
        sql.append(" ORDER BY member_count DESC, g.group_name ASC");
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("groupId", rs.getLong("group_id"));
                    row.put("groupName", rs.getString("group_name"));
                    row.put("category", rs.getString("category"));
                    row.put("visibility", rs.getString("visibility"));
                    row.put("counselorName", rs.getString("counselor_name"));
                    row.put("groupStatus", rs.getString("group_status"));
                    row.put("memberCount", rs.getInt("member_count"));
                    row.put("pendingRequests", rs.getInt("pending_requests"));
                    row.put("createdAt", rs.getTimestamp("created_at"));
                    list.add(row);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "Error querying group membership stats", e);
        }
        return list;
    }

    private List<Map<String, Object>> queryRehabDistribution(String startDate, String endDate) {
        List<Map<String, Object>> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
            "SELECT COALESCE(NULLIF(TRIM(district), ''), NULLIF(TRIM(city), ''), 'Unspecified') AS location_label, "
          + "COUNT(*) AS total_centers, "
          + "SUM(CASE WHEN status = 'ACTIVE' THEN 1 ELSE 0 END) AS active_centers "
          + "FROM rehabilitation_centers WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        appendDateRange(sql, params, "created_at", startDate, endDate);
        sql.append(" GROUP BY location_label ORDER BY total_centers DESC, location_label ASC");
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("location", rs.getString("location_label"));
                    row.put("totalCenters", rs.getInt("total_centers"));
                    row.put("activeCenters", rs.getInt("active_centers"));
                    list.add(row);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "Error querying rehab center distribution", e);
        }
        return list;
    }

    private List<Map<String, Object>> queryMemberRegistrationsReport(String startDate, String endDate) {
        List<Map<String, Object>> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
            "SELECT u.user_id, u.full_name, u.email, u.phone, u.account_status, u.email_verified, u.created_at, "
          + "mp.city, mp.district "
          + "FROM users u LEFT JOIN member_profiles mp ON u.user_id = mp.user_id "
          + "WHERE u.role = 'MEMBER' ");
        List<Object> params = new ArrayList<>();
        appendDateRange(sql, params, "u.created_at", startDate, endDate);
        sql.append(" ORDER BY u.created_at DESC LIMIT 500");
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> r = new LinkedHashMap<>();
                    r.put("userId", rs.getLong("user_id"));
                    r.put("fullName", rs.getString("full_name"));
                    r.put("email", rs.getString("email"));
                    r.put("phone", rs.getString("phone"));
                    r.put("city", rs.getString("city"));
                    r.put("district", rs.getString("district"));
                    r.put("accountStatus", rs.getString("account_status"));
                    r.put("emailVerified", rs.getBoolean("email_verified"));
                    r.put("createdAt", rs.getTimestamp("created_at"));
                    list.add(r);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "Error querying member registrations report", e);
        }
        return list;
    }

    private List<Map<String, Object>> queryCounselorRegistrationsReport(String startDate, String endDate) {
        List<Map<String, Object>> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
            "SELECT u.user_id, u.full_name, u.email, u.account_status, u.created_at, "
          + "cp.specialization, cp.qualification, cp.experience_years, cp.verification_status "
          + "FROM users u LEFT JOIN counselor_profiles cp ON u.user_id = cp.user_id "
          + "WHERE u.role = 'COUNSELOR' ");
        List<Object> params = new ArrayList<>();
        appendDateRange(sql, params, "u.created_at", startDate, endDate);
        sql.append(" ORDER BY u.created_at DESC LIMIT 500");
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> r = new LinkedHashMap<>();
                    r.put("userId", rs.getLong("user_id"));
                    r.put("fullName", rs.getString("full_name"));
                    r.put("email", rs.getString("email"));
                    r.put("specialization", rs.getString("specialization"));
                    r.put("qualification", rs.getString("qualification"));
                    r.put("experienceYears", rs.getInt("experience_years"));
                    r.put("accountStatus", rs.getString("account_status"));
                    r.put("verificationStatus", rs.getString("verification_status"));
                    r.put("createdAt", rs.getTimestamp("created_at"));
                    list.add(r);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "Error querying counselor registrations report", e);
        }
        return list;
    }

    private List<Map<String, Object>> queryCounselorApprovalsReport(String startDate, String endDate) {
        List<Map<String, Object>> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
            "SELECT cp.user_id, u.full_name, u.email, cp.specialization, cp.verification_status, "
          + "rev.full_name AS reviewed_by_name, cp.reviewed_at, cp.review_notes, cp.created_at "
          + "FROM counselor_profiles cp "
          + "JOIN users u ON cp.user_id = u.user_id "
          + "LEFT JOIN users rev ON cp.reviewed_by = rev.user_id "
          + "WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        appendDateRange(sql, params, "cp.created_at", startDate, endDate);
        sql.append(" ORDER BY COALESCE(cp.reviewed_at, cp.created_at) DESC LIMIT 500");
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> r = new LinkedHashMap<>();
                    r.put("userId", rs.getLong("user_id"));
                    r.put("fullName", rs.getString("full_name"));
                    r.put("email", rs.getString("email"));
                    r.put("specialization", rs.getString("specialization"));
                    r.put("verificationStatus", rs.getString("verification_status"));
                    r.put("reviewedByName", rs.getString("reviewed_by_name"));
                    r.put("reviewedAt", rs.getTimestamp("reviewed_at"));
                    r.put("reviewNotes", rs.getString("review_notes"));
                    r.put("createdAt", rs.getTimestamp("created_at"));
                    list.add(r);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "Error querying counselor approvals report", e);
        }
        return list;
    }

    private List<Map<String, Object>> queryConsultationRequestsReport(String startDate, String endDate, List<String> statuses) {
        List<Map<String, Object>> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
            "SELECT cr.counseling_request_id, m.full_name AS member_name, c.full_name AS counselor_name, "
          + "cr.consultation_type, cr.subject, cr.preferred_date, cr.status, cr.session_status, "
          + "cr.accepted_at, cr.session_ended_at, cr.created_at "
          + "FROM counseling_requests cr "
          + "JOIN users m ON cr.member_id = m.user_id "
          + "LEFT JOIN users c ON cr.counselor_id = c.user_id "
          + "WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        if (statuses != null && !statuses.isEmpty()) {
            sql.append(" AND cr.status IN (");
            for (int i = 0; i < statuses.size(); i++) {
                if (i > 0) sql.append(",");
                sql.append("?");
                params.add(statuses.get(i));
            }
            sql.append(")");
        }
        appendDateRange(sql, params, "cr.created_at", startDate, endDate);
        sql.append(" ORDER BY cr.created_at DESC LIMIT 500");
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> r = new LinkedHashMap<>();
                    r.put("requestId", rs.getLong("counseling_request_id"));
                    r.put("memberName", rs.getString("member_name"));
                    r.put("counselorName", rs.getString("counselor_name"));
                    r.put("consultationType", rs.getString("consultation_type"));
                    r.put("subject", rs.getString("subject"));
                    r.put("preferredDate", rs.getTimestamp("preferred_date"));
                    r.put("status", rs.getString("status"));
                    r.put("sessionStatus", rs.getString("session_status"));
                    r.put("acceptedAt", rs.getTimestamp("accepted_at"));
                    r.put("sessionEndedAt", rs.getTimestamp("session_ended_at"));
                    r.put("createdAt", rs.getTimestamp("created_at"));
                    list.add(r);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "Error querying consultation requests report", e);
        }
        return list;
    }

    private List<Map<String, Object>> queryRehabCentersReport(String startDate, String endDate) {
        List<Map<String, Object>> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
            "SELECT center_id, center_name, category, city, district, state, contact_number, status, created_at "
          + "FROM rehabilitation_centers WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        appendDateRange(sql, params, "created_at", startDate, endDate);
        sql.append(" ORDER BY center_name ASC LIMIT 500");
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> r = new LinkedHashMap<>();
                    r.put("centerId", rs.getLong("center_id"));
                    r.put("centerName", rs.getString("center_name"));
                    r.put("category", rs.getString("category"));
                    r.put("city", rs.getString("city"));
                    r.put("district", rs.getString("district"));
                    r.put("state", rs.getString("state"));
                    r.put("contactNumber", rs.getString("contact_number"));
                    r.put("status", rs.getString("status"));
                    r.put("createdAt", rs.getTimestamp("created_at"));
                    list.add(r);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "Error querying rehab centers report", e);
        }
        return list;
    }

    private List<Map<String, Object>> queryArticlesReport(String startDate, String endDate) {
        List<Map<String, Object>> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
            "SELECT a.article_id, a.title, a.category, COALESCE(u.full_name, 'Admin') AS author_name, "
          + "a.reading_time, a.status, a.published_at, a.created_at "
          + "FROM awareness_articles a LEFT JOIN users u ON a.author_id = u.user_id WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        appendDateRange(sql, params, "a.created_at", startDate, endDate);
        sql.append(" ORDER BY a.created_at DESC LIMIT 500");
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> r = new LinkedHashMap<>();
                    r.put("articleId", rs.getInt("article_id"));
                    r.put("title", rs.getString("title"));
                    r.put("category", rs.getString("category"));
                    r.put("authorName", rs.getString("author_name"));
                    r.put("readingTime", rs.getString("reading_time"));
                    r.put("status", rs.getString("status"));
                    r.put("publishedAt", rs.getTimestamp("published_at"));
                    r.put("createdAt", rs.getTimestamp("created_at"));
                    list.add(r);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "Error querying articles report", e);
        }
        return list;
    }

    private List<Map<String, Object>> queryMemberCounselorAssignmentsReport(String startDate, String endDate) {
        List<Map<String, Object>> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
            "SELECT mca.assignment_id, m.full_name AS member_name, c.full_name AS counselor_name, "
          + "mca.assignment_type, mca.status, mca.assigned_at, mca.ended_at "
          + "FROM member_counselor_assignments mca "
          + "JOIN users m ON mca.member_id = m.user_id "
          + "JOIN users c ON mca.counselor_id = c.user_id "
          + "WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        appendDateRange(sql, params, "mca.assigned_at", startDate, endDate);
        sql.append(" ORDER BY mca.assigned_at DESC LIMIT 500");
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> r = new LinkedHashMap<>();
                    r.put("assignmentId", rs.getLong("assignment_id"));
                    r.put("memberName", rs.getString("member_name"));
                    r.put("counselorName", rs.getString("counselor_name"));
                    r.put("assignmentType", rs.getString("assignment_type"));
                    r.put("status", rs.getString("status"));
                    r.put("assignedAt", rs.getTimestamp("assigned_at"));
                    r.put("endedAt", rs.getTimestamp("ended_at"));
                    list.add(r);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "Error querying member-counselor assignments report", e);
        }
        return list;
    }
}
