package com.restraint.dao;

import com.restraint.config.DBConnection;
import com.restraint.model.CounselorProfile;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class CounselorProfileDAO {

    private static final Logger LOGGER = Logger.getLogger(CounselorProfileDAO.class.getName());

    public CounselorProfile findByUserId(int userId) {
        String sql = "SELECT cp.*, u.full_name, u.email, u.phone, u.account_status "
                   + "FROM counselor_profiles cp "
                   + "JOIN users u ON cp.user_id = u.user_id "
                   + "WHERE cp.user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapProfile(rs);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error finding counselor profile by userId: " + userId, e);
        }
        return null;
    }

    public CounselorProfile findById(int counselorId) {
        String sql = "SELECT cp.*, u.full_name, u.email, u.phone, u.account_status "
                   + "FROM counselor_profiles cp "
                   + "JOIN users u ON cp.user_id = u.user_id "
                   + "WHERE cp.counselor_profile_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, counselorId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapProfile(rs);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error finding counselor profile by counselorId: " + counselorId, e);
        }
        return null;
    }

    public int create(CounselorProfile profile, Connection externalConn) throws SQLException {
        String sql = "INSERT INTO counselor_profiles (user_id, qualification, specialization, experience_years, "
                   + "professional_registration_number, bio, verification_status, document_path) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        boolean closeConn = false;
        Connection conn = externalConn;
        if (conn == null) {
            conn = DBConnection.getConnection();
            closeConn = true;
        }

        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, profile.getUserId());
            ps.setString(2, profile.getQualification());
            ps.setString(3, profile.getSpecialization());
            ps.setInt(4, profile.getExperienceYears());
            ps.setString(5, profile.getLicenseNumber());
            ps.setString(6, profile.getBio());
            ps.setString(7, profile.getApprovalStatus() != null ? profile.getApprovalStatus() : "PENDING");
            ps.setString(8, profile.getDocumentPath());

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        int id = rs.getInt(1);
                        profile.setCounselorId(id);
                        return id;
                    }
                }
            }
        } finally {
            if (closeConn && conn != null) {
                conn.close();
            }
        }
        return -1;
    }

    public boolean updateProfileImage(int userId, String imagePath) {
        String sql = "UPDATE counselor_profiles SET profile_image = ?, updated_at = NOW() WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, imagePath);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error updating counselor profile image for user: " + userId, e);
            return false;
        }
    }

    public boolean updateDocumentPath(int userId, String documentPath) {
        String sql = "UPDATE counselor_profiles SET document_path = ?, updated_at = NOW() WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, documentPath);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error updating counselor document path for user: " + userId, e);
            return false;
        }
    }

    public boolean updateProfile(CounselorProfile profile) {
        String sql = "UPDATE counselor_profiles SET qualification = ?, specialization = ?, "
                   + "experience_years = ?, professional_registration_number = ?, bio = ? WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, profile.getQualification());
            ps.setString(2, profile.getSpecialization());
            ps.setInt(3, profile.getExperienceYears());
            ps.setString(4, profile.getLicenseNumber());
            ps.setString(5, profile.getBio());
            ps.setInt(6, profile.getUserId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error updating counselor profile: " + profile.getUserId(), e);
            return false;
        }
    }

    public boolean updateApprovalStatus(int userId, String status, int adminUserId, String rejectionReason) {
        String sql = "UPDATE counselor_profiles SET verification_status = ?, reviewed_by = ?, "
                   + "reviewed_at = NOW(), review_notes = ? WHERE user_id = ? AND verification_status = 'PENDING'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, adminUserId);
            ps.setString(3, rejectionReason);
            ps.setInt(4, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error updating counselor approval for userId: " + userId, e);
            return false;
        }
    }

    public boolean updateEmailDeliveryStatus(int userId, String status, String errorMessage) {
        String sql = "UPDATE counselor_profiles SET email_delivery_status = ?, email_last_error = ?, email_last_attempt_at = NOW() WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            if (errorMessage != null && !errorMessage.trim().isEmpty()) {
                ps.setString(2, errorMessage.trim());
            } else {
                ps.setNull(2, Types.VARCHAR);
            }
            ps.setInt(3, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error updating counselor email delivery status for userId: " + userId, e);
            return false;
        }
    }

    public List<CounselorProfile> listApprovedCounselors() {
        List<CounselorProfile> list = new ArrayList<>();
        String sql = "SELECT cp.*, u.full_name, u.email, u.phone, u.account_status "
                   + "FROM counselor_profiles cp "
                   + "JOIN users u ON cp.user_id = u.user_id "
                   + "WHERE cp.verification_status = 'APPROVED' AND u.account_status = 'ACTIVE' "
                   + "ORDER BY u.full_name ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapProfile(rs));
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing approved counselors", e);
        }
        return list;
    }

    public List<CounselorProfile> listCounselors(String search, String approvalStatus, int offset, int limit) {
        List<CounselorProfile> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT cp.*, u.full_name, u.email, u.phone, u.account_status ")
                .append("FROM counselor_profiles cp ")
                .append("JOIN users u ON cp.user_id = u.user_id WHERE 1=1 ");

        List<Object> params = new ArrayList<>();

        if (search != null && !search.trim().isEmpty()) {
            sql.append("AND (u.full_name LIKE ? OR u.email LIKE ? OR cp.specialization LIKE ? OR cp.qualification LIKE ?) ");
            String term = "%" + search.trim() + "%";
            params.add(term);
            params.add(term);
            params.add(term);
            params.add(term);
        }
        if (approvalStatus != null && !approvalStatus.trim().isEmpty() && !"ALL".equalsIgnoreCase(approvalStatus)) {
            sql.append("AND cp.verification_status = ? ");
            params.add(approvalStatus.trim());
        }

        sql.append("ORDER BY cp.created_at DESC LIMIT ? OFFSET ?");
        params.add(limit > 0 ? limit : 20);
        params.add(offset >= 0 ? offset : 0);

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapProfile(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing counselors", e);
        }
        return list;
    }

    public int countCounselors(String search, String approvalStatus) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) ")
                .append("FROM counselor_profiles cp ")
                .append("JOIN users u ON cp.user_id = u.user_id WHERE 1=1 ");

        List<Object> params = new ArrayList<>();

        if (search != null && !search.trim().isEmpty()) {
            sql.append("AND (u.full_name LIKE ? OR u.email LIKE ? OR cp.specialization LIKE ? OR cp.qualification LIKE ?) ");
            String term = "%" + search.trim() + "%";
            params.add(term);
            params.add(term);
            params.add(term);
            params.add(term);
        }
        if (approvalStatus != null && !approvalStatus.trim().isEmpty() && !"ALL".equalsIgnoreCase(approvalStatus)) {
            sql.append("AND cp.verification_status = ? ");
            params.add(approvalStatus.trim());
        }

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error counting counselors", e);
        }
        return 0;
    }

    public int countPendingCounselors() {
        return countCounselors(null, "PENDING");
    }

    public int countApprovedCounselors() {
        return countCounselors(null, "APPROVED");
    }

    private CounselorProfile mapProfile(ResultSet rs) throws SQLException {
        CounselorProfile cp = new CounselorProfile();
        int cid = 0;
        try { cid = rs.getInt("counselor_profile_id"); } catch (SQLException e) {
            try { cid = rs.getInt("counselor_id"); } catch (SQLException ignored) {}
        }
        cp.setCounselorId(cid);
        cp.setUserId(rs.getInt("user_id"));
        cp.setQualification(rs.getString("qualification"));
        cp.setSpecialization(rs.getString("specialization"));
        cp.setExperienceYears(rs.getInt("experience_years"));

        String lic = null;
        try { lic = rs.getString("professional_registration_number"); } catch (SQLException e) {
            try { lic = rs.getString("license_number"); } catch (SQLException ignored) {}
        }
        if (lic == null) {
            try { lic = rs.getString("license_number"); } catch (SQLException ignored) {}
        }
        cp.setLicenseNumber(lic);
        cp.setBio(rs.getString("bio"));

        String status = null;
        try { status = rs.getString("verification_status"); } catch (SQLException e) {
            try { status = rs.getString("approval_status"); } catch (SQLException ignored) {}
        }
        if (status == null) {
            try { status = rs.getString("approval_status"); } catch (SQLException ignored) {}
        }
        cp.setApprovalStatus(status);

        int approvedBy = 0;
        try { approvedBy = rs.getInt("reviewed_by"); } catch (SQLException e) {
            try { approvedBy = rs.getInt("approved_by"); } catch (SQLException ignored) {}
        }
        if (!rs.wasNull()) {
            cp.setApprovedBy(approvedBy);
        }
        try { cp.setApprovedAt(rs.getTimestamp("reviewed_at")); } catch (SQLException e) {
            try { cp.setApprovedAt(rs.getTimestamp("approved_at")); } catch (SQLException ignored) {}
        }
        try { cp.setRejectionReason(rs.getString("review_notes")); } catch (SQLException e) {
            try { cp.setRejectionReason(rs.getString("rejection_reason")); } catch (SQLException ignored) {}
        }
        try { cp.setDocumentPath(rs.getString("document_path")); } catch (SQLException ignored) {}
        try { cp.setProfileImage(rs.getString("profile_image")); } catch (SQLException ignored) {}
        try { cp.setEmailDeliveryStatus(rs.getString("email_delivery_status")); } catch (SQLException ignored) {}
        try { cp.setEmailLastError(rs.getString("email_last_error")); } catch (SQLException ignored) {}
        try { cp.setEmailLastAttemptAt(rs.getTimestamp("email_last_attempt_at")); } catch (SQLException ignored) {}
        cp.setCreatedAt(rs.getTimestamp("created_at"));
        cp.setUpdatedAt(rs.getTimestamp("updated_at"));

        cp.setFullName(rs.getString("full_name"));
        cp.setEmail(rs.getString("email"));
        cp.setPhone(rs.getString("phone"));
        cp.setAccountStatus(rs.getString("account_status"));
        return cp;
    }
}
