package com.restraintobsession.dao;

import com.restraintobsession.config.DBConfig;
import com.restraintobsession.model.CounselorProfile;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class CounselorProfileDAO {

    private static final Logger LOGGER = Logger.getLogger(CounselorProfileDAO.class.getName());

    public CounselorProfile findByUserId(long userId) {
        return getByUserId(userId);
    }

    public boolean createProfile(long userId, String specialization, String qualification, int experienceYears, String registrationNumber, String bio) {
        CounselorProfile cp = new CounselorProfile();
        cp.setUserId(userId);
        cp.setSpecialization(specialization);
        cp.setQualification(qualification);
        cp.setExperienceYears(experienceYears);
        cp.setProfessionalRegistrationNumber(registrationNumber);
        cp.setBio(bio);
        try {
            return create(cp, null);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error creating counselor profile for user: " + userId, e);
            return false;
        }
    }

    public static class ReviewTxResult {
        public final boolean success;
        public final String code; // SUCCESS, ALREADY_REVIEWED, NOT_FOUND, ERROR
        public final String existingStatus;

        public ReviewTxResult(boolean success, String code, String existingStatus) {
            this.success = success;
            this.code = code;
            this.existingStatus = existingStatus;
        }
    }

    public CounselorProfile getByUserId(long userId) {
        String sql = "SELECT cp.*, u.full_name, u.email, u.phone, u.account_status, rev.full_name AS reviewer_name "
                   + "FROM counselor_profiles cp "
                   + "JOIN users u ON cp.user_id = u.user_id "
                   + "LEFT JOIN users rev ON cp.reviewed_by = rev.user_id "
                   + "WHERE cp.user_id = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapFullProfile(rs);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error getting counselor profile for user: " + userId, e);
        }
        return null;
    }

    public List<CounselorProfile> listCounselorsForAdmin(String search, String verificationStatus) {
        List<CounselorProfile> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
            "SELECT cp.*, u.full_name, u.email, u.phone, u.account_status, rev.full_name AS reviewer_name "
            + "FROM users u "
            + "JOIN counselor_profiles cp ON u.user_id = cp.user_id "
            + "LEFT JOIN users rev ON cp.reviewed_by = rev.user_id "
            + "WHERE u.role = 'COUNSELOR' "
        );
        List<Object> params = new ArrayList<>();
        if (search != null && !search.trim().isEmpty()) {
            sql.append("AND (LOWER(u.full_name) LIKE ? OR LOWER(u.email) LIKE ? OR LOWER(cp.qualification) LIKE ? OR LOWER(cp.specialization) LIKE ?) ");
            String term = "%" + search.trim().toLowerCase() + "%";
            params.add(term);
            params.add(term);
            params.add(term);
            params.add(term);
        }
        if (verificationStatus != null && !verificationStatus.trim().isEmpty() && !"all".equalsIgnoreCase(verificationStatus)) {
            sql.append("AND cp.verification_status = ? ");
            params.add(verificationStatus.toUpperCase());
        }
        sql.append("ORDER BY FIELD(cp.verification_status, 'PENDING', 'APPROVED', 'REJECTED'), cp.created_at DESC");

        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapFullProfile(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing counselors for admin", e);
        }
        return list;
    }

    private CounselorProfile mapFullProfile(ResultSet rs) throws SQLException {
        CounselorProfile cp = new CounselorProfile();
        cp.setCounselorProfileId(rs.getLong("counselor_profile_id"));
        cp.setUserId(rs.getLong("user_id"));
        cp.setQualification(rs.getString("qualification"));
        cp.setSpecialization(rs.getString("specialization"));
        cp.setProfessionalRegistrationNumber(rs.getString("professional_registration_number"));
        cp.setExperienceYears(rs.getInt("experience_years"));
        cp.setBio(rs.getString("bio"));
        cp.setDocumentPath(rs.getString("document_path"));
        try { cp.setProfileImage(rs.getString("profile_image")); } catch (SQLException ignored) {}
        cp.setVerificationStatus(rs.getString("verification_status"));
        cp.setReviewedBy(rs.getObject("reviewed_by") != null ? rs.getLong("reviewed_by") : null);
        cp.setReviewedAt(rs.getTimestamp("reviewed_at"));
        cp.setReviewNotes(rs.getString("review_notes"));
        try { cp.setEmailDeliveryStatus(rs.getString("email_delivery_status")); } catch (SQLException ignored) {}
        try { cp.setEmailLastError(rs.getString("email_last_error")); } catch (SQLException ignored) {}
        try { cp.setEmailLastAttemptAt(rs.getTimestamp("email_last_attempt_at")); } catch (SQLException ignored) {}
        cp.setCreatedAt(rs.getTimestamp("created_at"));
        cp.setUpdatedAt(rs.getTimestamp("updated_at"));
        cp.setFullName(rs.getString("full_name"));
        cp.setEmail(rs.getString("email"));
        cp.setPhone(rs.getString("phone"));
        try { cp.setAccountStatus(rs.getString("account_status")); } catch (SQLException ignored) {}
        try { cp.setReviewerName(rs.getString("reviewer_name")); } catch (SQLException ignored) {}
        return cp;
    }

    public List<CounselorProfile> listApprovedCounselors() {
        List<CounselorProfile> list = new ArrayList<>();
        String sql = "SELECT cp.*, u.full_name, u.email, u.phone "
                   + "FROM users u "
                   + "JOIN counselor_profiles cp ON u.user_id = cp.user_id "
                   + "WHERE u.role = 'COUNSELOR' AND u.account_status = 'ACTIVE' AND cp.verification_status = 'APPROVED' "
                   + "ORDER BY u.full_name ASC";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                CounselorProfile cp = new CounselorProfile();
                cp.setCounselorProfileId(rs.getLong("counselor_profile_id"));
                cp.setUserId(rs.getLong("user_id"));
                cp.setQualification(rs.getString("qualification"));
                cp.setSpecialization(rs.getString("specialization"));
                cp.setProfessionalRegistrationNumber(rs.getString("professional_registration_number"));
                cp.setExperienceYears(rs.getInt("experience_years"));
                cp.setBio(rs.getString("bio"));
                try { cp.setDocumentPath(rs.getString("document_path")); } catch (SQLException ignored) {}
                try { cp.setProfileImage(rs.getString("profile_image")); } catch (SQLException ignored) {}
                cp.setVerificationStatus(rs.getString("verification_status"));
                cp.setCreatedAt(rs.getTimestamp("created_at"));
                cp.setFullName(rs.getString("full_name"));
                cp.setEmail(rs.getString("email"));
                cp.setPhone(rs.getString("phone"));
                list.add(cp);
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing approved counselors", e);
        }
        return list;
    }

    public List<CounselorProfile> listAvailableCounselors() {
        List<CounselorProfile> list = new ArrayList<>();
        String sql = "SELECT cp.*, u.full_name, u.email, u.phone "
                   + "FROM users u "
                   + "JOIN counselor_profiles cp ON u.user_id = cp.user_id "
                   + "WHERE u.role = 'COUNSELOR' AND u.account_status = 'ACTIVE' AND cp.verification_status = 'APPROVED' "
                   + "AND EXISTS (SELECT 1 FROM counselor_availability ca WHERE ca.counselor_id = u.user_id AND ca.is_available = 1) "
                   + "ORDER BY u.full_name ASC";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                CounselorProfile cp = new CounselorProfile();
                cp.setCounselorProfileId(rs.getLong("counselor_profile_id"));
                cp.setUserId(rs.getLong("user_id"));
                cp.setQualification(rs.getString("qualification"));
                cp.setSpecialization(rs.getString("specialization"));
                cp.setProfessionalRegistrationNumber(rs.getString("professional_registration_number"));
                cp.setExperienceYears(rs.getInt("experience_years"));
                cp.setBio(rs.getString("bio"));
                try { cp.setDocumentPath(rs.getString("document_path")); } catch (SQLException ignored) {}
                try { cp.setProfileImage(rs.getString("profile_image")); } catch (SQLException ignored) {}
                cp.setVerificationStatus(rs.getString("verification_status"));
                cp.setCreatedAt(rs.getTimestamp("created_at"));
                cp.setFullName(rs.getString("full_name"));
                cp.setEmail(rs.getString("email"));
                cp.setPhone(rs.getString("phone"));
                list.add(cp);
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing available counselors", e);
        }
        return list;
    }

    public List<CounselorProfile> listPending(int limit) {
        List<CounselorProfile> list = new ArrayList<>();
        String sql = "SELECT cp.*, u.full_name, u.email, u.phone "
                   + "FROM counselor_profiles cp "
                   + "JOIN users u ON cp.user_id = u.user_id "
                   + "WHERE cp.verification_status = 'PENDING' "
                   + "ORDER BY cp.created_at ASC LIMIT ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit > 0 ? limit : 5);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    CounselorProfile cp = new CounselorProfile();
                    cp.setCounselorProfileId(rs.getLong("counselor_profile_id"));
                    cp.setUserId(rs.getLong("user_id"));
                    cp.setQualification(rs.getString("qualification"));
                    cp.setSpecialization(rs.getString("specialization"));
                    cp.setProfessionalRegistrationNumber(rs.getString("professional_registration_number"));
                    cp.setExperienceYears(rs.getInt("experience_years"));
                    cp.setBio(rs.getString("bio"));
                    cp.setVerificationStatus(rs.getString("verification_status"));
                    cp.setCreatedAt(rs.getTimestamp("created_at"));
                    cp.setFullName(rs.getString("full_name"));
                    cp.setEmail(rs.getString("email"));
                    cp.setPhone(rs.getString("phone"));
                    list.add(cp);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing pending counselors", e);
        }
        return list;
    }

    public boolean create(CounselorProfile profile, Connection externalConn) throws SQLException {
        String sql = "INSERT INTO counselor_profiles (user_id, qualification, specialization, professional_registration_number, experience_years, bio, document_path, verification_status) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        boolean isLocalConn = (externalConn == null);
        Connection conn = isLocalConn ? DBConfig.getConnection() : externalConn;

        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, profile.getUserId());
            ps.setString(2, profile.getQualification());
            ps.setString(3, profile.getSpecialization());
            ps.setString(4, profile.getProfessionalRegistrationNumber());
            ps.setInt(5, profile.getExperienceYears());
            ps.setString(6, profile.getBio());
            ps.setString(7, profile.getDocumentPath());
            ps.setString(8, profile.getVerificationStatus() != null ? profile.getVerificationStatus() : "PENDING");

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) profile.setCounselorProfileId(rs.getLong(1));
                }
                return true;
            }
        } finally {
            if (isLocalConn && conn != null) {
                try { conn.close(); } catch (SQLException ignored) {}
            }
        }
        return false;
    }

    public boolean updateProfileImage(long userId, String imagePath) {
        String sql = "UPDATE counselor_profiles SET profile_image = ?, updated_at = NOW() WHERE user_id = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, imagePath);
            ps.setLong(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error updating counselor profile image for user: " + userId, e);
            return false;
        }
    }

    public boolean updateDocumentPath(long userId, String documentPath) {
        String sql = "UPDATE counselor_profiles SET document_path = ?, updated_at = NOW() WHERE user_id = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, documentPath);
            ps.setLong(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error updating counselor document path for user: " + userId, e);
            return false;
        }
    }

    /**
     * Executes administrative review decision (APPROVED or REJECTED) in a transaction.
     */
    public boolean reviewCounselor(long counselorUserId, String decision, long adminUserId, String reviewNotes) {
        return reviewCounselor(counselorUserId, decision, adminUserId, reviewNotes, null);
    }

    public boolean reviewCounselor(long counselorUserId, String decision, long adminUserId, String reviewNotes, String newPasswordHash) {
        return reviewCounselorAtomic(counselorUserId, decision, adminUserId, reviewNotes, newPasswordHash).success;
    }

    /**
     * Atomically transitions a PENDING counselor application to APPROVED or REJECTED using
     * row-level locking (FOR UPDATE) so duplicate approval/rejection actions are prevented.
     */
    public ReviewTxResult reviewCounselorAtomic(long counselorUserId, String decision, long adminUserId, String reviewNotes, String newPasswordHash) {
        String lockSql = "SELECT cp.verification_status FROM counselor_profiles cp "
                       + "JOIN users u ON cp.user_id = u.user_id "
                       + "WHERE cp.user_id = ? AND u.role = 'COUNSELOR' FOR UPDATE";
        String updateProfileSql = "UPDATE counselor_profiles SET verification_status = ?, reviewed_by = ?, "
                                + "reviewed_at = NOW(), review_notes = ? WHERE user_id = ? AND verification_status = 'PENDING'";
        String updateUserSql = (newPasswordHash != null && !newPasswordHash.isEmpty())
                ? "UPDATE users SET account_status = ?, password = ?, must_change_password = 1, password_changed_at = NOW() WHERE user_id = ?"
                : "UPDATE users SET account_status = ? WHERE user_id = ?";
        String insertReviewSql = "INSERT INTO counselor_reviews (counselor_id, admin_id, decision, review_notes) "
                               + "VALUES (?, ?, ?, ?)";
        String notifySql = "INSERT INTO notifications (user_id, title, message, notification_type) VALUES (?, ?, ?, ?)";

        String accountStatus = "APPROVED".equalsIgnoreCase(decision) ? "ACTIVE" : "INACTIVE";

        Connection conn = null;
        try {
            conn = DBConfig.getConnection();
            conn.setAutoCommit(false);

            String currentStatus = null;
            try (PreparedStatement psLock = conn.prepareStatement(lockSql)) {
                psLock.setLong(1, counselorUserId);
                try (ResultSet rs = psLock.executeQuery()) {
                    if (rs.next()) {
                        currentStatus = rs.getString("verification_status");
                    }
                }
            }

            if (currentStatus == null) {
                conn.rollback();
                return new ReviewTxResult(false, "NOT_FOUND", null);
            }
            if (!"PENDING".equalsIgnoreCase(currentStatus)) {
                conn.rollback();
                return new ReviewTxResult(false, "ALREADY_REVIEWED", currentStatus);
            }

            try (PreparedStatement ps1 = conn.prepareStatement(updateProfileSql)) {
                ps1.setString(1, decision.toUpperCase());
                ps1.setLong(2, adminUserId);
                ps1.setString(3, reviewNotes);
                ps1.setLong(4, counselorUserId);
                int updated = ps1.executeUpdate();
                if (updated == 0) {
                    conn.rollback();
                    return new ReviewTxResult(false, "ALREADY_REVIEWED", currentStatus);
                }
            }

            try (PreparedStatement ps2 = conn.prepareStatement(updateUserSql)) {
                ps2.setString(1, accountStatus);
                if (newPasswordHash != null && !newPasswordHash.isEmpty()) {
                    ps2.setString(2, newPasswordHash);
                    ps2.setLong(3, counselorUserId);
                } else {
                    ps2.setLong(2, counselorUserId);
                }
                ps2.executeUpdate();
            }

            try (PreparedStatement ps3 = conn.prepareStatement(insertReviewSql)) {
                ps3.setLong(1, counselorUserId);
                ps3.setLong(2, adminUserId);
                ps3.setString(3, decision.toUpperCase());
                ps3.setString(4, reviewNotes);
                ps3.executeUpdate();
            }

            try (PreparedStatement ps4 = conn.prepareStatement(notifySql)) {
                ps4.setLong(1, counselorUserId);
                ps4.setString(2, "Application Decision: " + decision.toUpperCase());
                String msg = "APPROVED".equalsIgnoreCase(decision)
                        ? "Congratulations! Your counselor credentials have been verified by administration. Your portal access is now active."
                        : "Your counselor application has been reviewed and marked as " + decision.toUpperCase()
                          + ((reviewNotes != null && !reviewNotes.trim().isEmpty()) ? ". Reason: " + reviewNotes.trim() : ".");
                ps4.setString(3, msg);
                ps4.setString(4, "SYSTEM");
                ps4.executeUpdate();
            }

            if ("APPROVED".equalsIgnoreCase(decision)) {
                new CounselorAvailabilityDAO().seedDefaultAvailabilityIfEmpty(counselorUserId, conn);
            }

            conn.commit();
            return new ReviewTxResult(true, "SUCCESS", decision.toUpperCase());
        } catch (SQLException e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ignored) {}
            }
            LOGGER.log(Level.SEVERE, "Error reviewing counselor: " + counselorUserId, e);
            return new ReviewTxResult(false, "ERROR", null);
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); conn.close(); } catch (SQLException ignored) {}
            }
        }
    }

    public boolean updateEmailDeliveryStatus(long counselorUserId, String status, String errorMessage) {
        String sql = "UPDATE counselor_profiles SET email_delivery_status = ?, email_last_error = ?, email_last_attempt_at = NOW() WHERE user_id = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            if (errorMessage != null && !errorMessage.trim().isEmpty()) {
                ps.setString(2, errorMessage.trim());
            } else {
                ps.setNull(2, Types.VARCHAR);
            }
            ps.setLong(3, counselorUserId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error updating email delivery status for counselor userId=" + counselorUserId, e);
            return false;
        }
    }

    public boolean resetTemporaryPasswordForRetry(long counselorUserId, String newPasswordHash) {
        String sql = "UPDATE users SET password = ?, must_change_password = 1, password_changed_at = NOW() "
                   + "WHERE user_id = ? AND role = 'COUNSELOR' AND account_status = 'ACTIVE'";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newPasswordHash);
            ps.setLong(2, counselorUserId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error updating temporary password on retry for counselor userId=" + counselorUserId, e);
            return false;
        }
    }
}
