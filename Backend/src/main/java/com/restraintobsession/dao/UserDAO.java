package com.restraintobsession.dao;

import com.restraintobsession.config.DBConfig;
import com.restraintobsession.model.User;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class UserDAO {

    private static final Logger LOGGER = Logger.getLogger(UserDAO.class.getName());

    public User findByEmail(String email) {
        if (email == null) return null;
        String sql = "SELECT u.*, cp.verification_status, cp.qualification, cp.specialization, cp.professional_registration_number "
                   + "FROM users u "
                   + "LEFT JOIN counselor_profiles cp ON u.user_id = cp.user_id "
                   + "WHERE LOWER(u.email) = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email.trim().toLowerCase());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapUser(rs);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error finding user by email: " + email, e);
        }
        return null;
    }

    public User findById(long userId) {
        String sql = "SELECT u.*, cp.verification_status, cp.qualification, cp.specialization, cp.professional_registration_number "
                   + "FROM users u "
                   + "LEFT JOIN counselor_profiles cp ON u.user_id = cp.user_id "
                   + "WHERE u.user_id = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapUser(rs);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error finding user by id: " + userId, e);
        }
        return null;
    }

    public long create(User user, Connection externalConn) throws SQLException {
        String sql = "INSERT INTO users (full_name, email, phone, password, role, account_status, email_verified) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        boolean isLocalConn = (externalConn == null);
        Connection conn = isLocalConn ? DBConfig.getConnection() : externalConn;

        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, user.getFullName());
            ps.setString(2, user.getEmail().trim().toLowerCase());
            ps.setString(3, user.getPhone());
            ps.setString(4, user.getPasswordHash());
            ps.setString(5, user.getRole());
            ps.setString(6, user.getAccountStatus() != null ? user.getAccountStatus() : "ACTIVE");
            ps.setBoolean(7, user.isEmailVerified());

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        long generatedId = rs.getLong(1);
                        user.setUserId(generatedId);
                        return generatedId;
                    }
                }
            }
        } finally {
            if (isLocalConn && conn != null) {
                try { conn.close(); } catch (SQLException ignored) {}
            }
        }
        return -1;
    }

    public long createUser(String email, String password, String fullName, String role, String phone) throws SQLException {
        User u = new User();
        u.setEmail(email);
        u.setPasswordHash(password != null && password.startsWith("$2a$") ? password : org.mindrot.jbcrypt.BCrypt.hashpw(password, org.mindrot.jbcrypt.BCrypt.gensalt(12)));
        u.setFullName(fullName);
        u.setRole(role);
        u.setPhone(phone);
        u.setAccountStatus("ACTIVE");
        u.setEmailVerified(true);
        return create(u, null);
    }

    public boolean deleteUser(long userId) {
        String sql = "DELETE FROM users WHERE user_id = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error deleting user: " + userId, e);
            return false;
        }
    }

    public boolean setMustChangePassword(long userId, boolean flag) {
        String sql = "UPDATE users SET must_change_password = ? WHERE user_id = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, flag);
            ps.setLong(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error setting must_change_password for user: " + userId, e);
            return false;
        }
    }

    public boolean updateLastLogin(long userId) {
        String sql = "UPDATE users SET last_login = NOW() WHERE user_id = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error updating last login for user: " + userId, e);
            return false;
        }
    }

    public boolean updateAccountStatus(long userId, String status) {
        String sql = "UPDATE users SET account_status = ? WHERE user_id = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setLong(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error updating account status for user: " + userId, e);
            return false;
        }
    }

    public boolean updatePassword(long userId, String passwordHash) {
        String sql = "UPDATE users SET password = ?, must_change_password = 0, password_changed_at = NOW(), updated_at = NOW() WHERE user_id = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, passwordHash);
            ps.setLong(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error updating password for user: " + userId, e);
            return false;
        }
    }

    /**
     * Resets password by Admin with mandatory change flag on next login.
     * Strictly restricted to MEMBER and COUNSELOR roles; never allows VISITOR or ADMIN accounts.
     */
    public boolean resetPasswordByAdmin(long userId, String targetRole, String passwordHash) {
        if (!"MEMBER".equalsIgnoreCase(targetRole) && !"COUNSELOR".equalsIgnoreCase(targetRole)) {
            LOGGER.warning("Unauthorized password reset attempt for forbidden role: " + targetRole + " on userId: " + userId);
            throw new SecurityException("Administrative password management is strictly forbidden for " + targetRole + " accounts.");
        }
        String sql = "UPDATE users SET password = ?, must_change_password = 1, password_changed_at = NOW(), updated_at = NOW() "
                   + "WHERE user_id = ? AND role IN ('MEMBER', 'COUNSELOR')";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, passwordHash);
            ps.setLong(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error resetting password by admin for user: " + userId, e);
            return false;
        }
    }

    /**
     * Updates password and clears the must_change_password flag upon first login or user change.
     */
    public boolean updatePasswordAndClearFlag(long userId, String passwordHash) {
        String sql = "UPDATE users SET password = ?, must_change_password = 0, password_changed_at = NOW(), updated_at = NOW() WHERE user_id = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, passwordHash);
            ps.setLong(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error updating password and clearing flag for user: " + userId, e);
            return false;
        }
    }

    /**
     * Strictly retrieves MEMBER accounts only.
     */
    public List<User> listMembers(String search, String status) {
        List<User> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT * FROM users WHERE role = 'MEMBER' ");

        List<Object> params = new ArrayList<>();
        if (search != null && !search.trim().isEmpty()) {
            sql.append("AND (LOWER(full_name) LIKE ? OR LOWER(email) LIKE ? OR phone LIKE ?) ");
            String term = "%" + search.trim().toLowerCase() + "%";
            params.add(term);
            params.add(term);
            params.add(term);
        }
        if (status != null && !status.trim().isEmpty() && !"all".equalsIgnoreCase(status)) {
            sql.append("AND account_status = ? ");
            params.add(status.toUpperCase());
        }
        sql.append("ORDER BY created_at DESC");

        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapUser(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing member accounts", e);
        }
        return list;
    }

    /**
     * Strictly retrieves COUNSELOR accounts only.
     */
    public List<User> listCounselors(String search, String verificationStatus) {
        List<User> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
            "SELECT u.*, cp.verification_status, cp.qualification, cp.specialization, cp.professional_registration_number "
            + "FROM users u "
            + "LEFT JOIN counselor_profiles cp ON u.user_id = cp.user_id "
            + "WHERE u.role = 'COUNSELOR' "
        );

        List<Object> params = new ArrayList<>();
        if (search != null && !search.trim().isEmpty()) {
            sql.append("AND (LOWER(u.full_name) LIKE ? OR LOWER(u.email) LIKE ? OR cp.qualification LIKE ? OR cp.specialization LIKE ?) ");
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
        sql.append("ORDER BY u.created_at DESC");

        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapUser(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing counselor accounts", e);
        }
        return list;
    }

    public int countByRole(String role) {
        String sql = "SELECT COUNT(*) FROM users WHERE role = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, role);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error counting users by role: " + role, e);
        }
        return 0;
    }

    public int countPendingCounselors() {
        String sql = "SELECT COUNT(*) FROM counselor_profiles WHERE verification_status = 'PENDING'";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error counting pending counselors", e);
        }
        return 0;
    }

    public List<User> listRecentRegistrations(int limit) {
        List<User> list = new ArrayList<>();
        String sql = "SELECT * FROM users ORDER BY created_at DESC LIMIT ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit > 0 ? limit : 5);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapUser(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing recent registrations", e);
        }
        return list;
    }

    private User mapUser(ResultSet rs) throws SQLException {
        User u = new User();
        u.setUserId(rs.getLong("user_id"));
        u.setFullName(rs.getString("full_name"));
        u.setEmail(rs.getString("email"));
        u.setPhone(rs.getString("phone"));
        String passHash = null;
        try {
            passHash = rs.getString("password");
        } catch (SQLException ex) {
            try { passHash = rs.getString("password_hash"); } catch (SQLException ignored) {}
        }
        if (passHash == null) {
            try { passHash = rs.getString("password_hash"); } catch (SQLException ignored) {}
        }
        u.setPasswordHash(passHash);
        u.setRole(rs.getString("role"));
        u.setAccountStatus(rs.getString("account_status"));
        u.setEmailVerified(rs.getBoolean("email_verified"));
        try {
            u.setMustChangePassword(rs.getBoolean("must_change_password"));
        } catch (SQLException ignored) {}
        try {
            u.setPasswordChangedAt(rs.getTimestamp("password_changed_at"));
        } catch (SQLException ignored) {}
        u.setLastLogin(rs.getTimestamp("last_login"));
        u.setCreatedAt(rs.getTimestamp("created_at"));
        u.setUpdatedAt(rs.getTimestamp("updated_at"));

        try {
            u.setCounselorApprovalStatus(rs.getString("verification_status"));
            u.setQualification(rs.getString("qualification"));
            u.setSpecialization(rs.getString("specialization"));
            u.setRegistrationNumber(rs.getString("professional_registration_number"));
        } catch (SQLException ignored) {}

        return u;
    }
}
