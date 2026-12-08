package com.restraint.dao;

import com.restraint.dao;
import com.restraint.config.DBConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import com.restraint.model.User;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class UserDAO {

    private static final Logger LOGGER = Logger.getLogger(UserDAO.class.getName());

    public User findByEmail(String email) {
        String sql = "SELECT u.*, cp.verification_status AS counselor_approval_status "
                   + "FROM users u "
                   + "LEFT JOIN counselor_profiles cp ON u.user_id = cp.user_id "
                   + "WHERE u.email = ?";
        try (Connection conn = DBConnection.getConnection();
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

    public User findById(int userId) {
        String sql = "SELECT u.*, cp.verification_status AS counselor_approval_status "
                   + "FROM users u "
                   + "LEFT JOIN counselor_profiles cp ON u.user_id = cp.user_id "
                   + "WHERE u.user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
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

    public int create(User user, Connection externalConn) throws SQLException {
        String sql = "INSERT INTO users (full_name, email, phone, password, role, account_status) "
                   + "VALUES (?, ?, ?, ?, ?, ?)";
        boolean closeConn = false;
        Connection conn = externalConn;
        if (conn == null) {
            conn = DBConnection.getConnection();
            closeConn = true;
        }

        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, user.getFullName());
            ps.setString(2, user.getEmail().trim().toLowerCase());
            ps.setString(3, user.getPhone());
            ps.setString(4, user.getPasswordHash());
            ps.setString(5, user.getRole());
            ps.setString(6, user.getAccountStatus());

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        int generatedId = rs.getInt(1);
                        user.setUserId(generatedId);
                        return generatedId;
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

    public int create(User user) throws SQLException {
        return create(user, null);
    }

    public boolean updatePassword(int userId, String newPasswordHash) {
        String sql = "UPDATE users SET password = ?, must_change_password = 0, password_changed_at = NOW(), updated_at = NOW() WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newPasswordHash);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error updating password for user: " + userId, e);
            return false;
        }
    }

    public boolean updateProfile(int userId, String fullName, String phone) {
        String sql = "UPDATE users SET full_name = ?, phone = ? WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, fullName);
            ps.setString(2, phone);
            ps.setInt(3, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error updating user basic profile: " + userId, e);
            return false;
        }
    }

    public boolean updateStatus(int userId, String newStatus) {
        String sql = "UPDATE users SET account_status = ? WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newStatus);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error updating account status for user: " + userId, e);
            return false;
        }
    }

    public boolean isEmailExists(String email) {
        String sql = "SELECT COUNT(*) FROM users WHERE email = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email.trim().toLowerCase());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error checking email existence: " + email, e);
        }
        return false;
    }

    public boolean isEmailExistsExcept(String email, int excludeUserId) {
        String sql = "SELECT COUNT(*) FROM users WHERE email = ? AND user_id != ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email.trim().toLowerCase());
            ps.setInt(2, excludeUserId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error checking email existence: " + email, e);
        }
        return false;
    }

    public List<User> listUsers(String search, String roleFilter, String statusFilter, int offset, int limit) {
        List<User> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT u.*, cp.verification_status AS counselor_approval_status ")
                .append("FROM users u ")
                .append("LEFT JOIN counselor_profiles cp ON u.user_id = cp.user_id WHERE 1=1 ");

        List<Object> params = new ArrayList<>();

        if (search != null && !search.trim().isEmpty()) {
            sql.append("AND (u.full_name LIKE ? OR u.email LIKE ? OR u.phone LIKE ?) ");
            String term = "%" + search.trim() + "%";
            params.add(term);
            params.add(term);
            params.add(term);
        }
        if (roleFilter != null && !roleFilter.trim().isEmpty() && !"ALL".equalsIgnoreCase(roleFilter)) {
            sql.append("AND u.role = ? ");
            params.add(roleFilter.trim());
        }
        if (statusFilter != null && !statusFilter.trim().isEmpty() && !"ALL".equalsIgnoreCase(statusFilter)) {
            sql.append("AND u.account_status = ? ");
            params.add(statusFilter.trim());
        }

        sql.append("ORDER BY u.created_at DESC LIMIT ? OFFSET ?");
        params.add(limit > 0 ? limit : 20);
        params.add(offset >= 0 ? offset : 0);

        try (Connection conn = DBConnection.getConnection();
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
            LOGGER.log(Level.SEVERE, "Error listing users", e);
        }
        return list;
    }

    public int countUsers(String search, String roleFilter, String statusFilter) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM users u WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        if (search != null && !search.trim().isEmpty()) {
            sql.append("AND (u.full_name LIKE ? OR u.email LIKE ? OR u.phone LIKE ?) ");
            String term = "%" + search.trim() + "%";
            params.add(term);
            params.add(term);
            params.add(term);
        }
        if (roleFilter != null && !roleFilter.trim().isEmpty() && !"ALL".equalsIgnoreCase(roleFilter)) {
            sql.append("AND u.role = ? ");
            params.add(roleFilter.trim());
        }
        if (statusFilter != null && !statusFilter.trim().isEmpty() && !"ALL".equalsIgnoreCase(statusFilter)) {
            sql.append("AND u.account_status = ? ");
            params.add(statusFilter.trim());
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
            LOGGER.log(Level.SEVERE, "Error counting users", e);
        }
        return 0;
    }

    public int countTotalUsers() {
        return countUsers(null, null, null);
    }

    public int countActiveMembers() {
        return countUsers(null, "MEMBER", "ACTIVE");
    }

    public int countAdmins() {
        return countUsers(null, "ADMIN", null);
    }

    public boolean resetPasswordByAdmin(int userId, String targetRole, String passwordHash) {
        if (!"MEMBER".equalsIgnoreCase(targetRole) && !"COUNSELOR".equalsIgnoreCase(targetRole)) {
            LOGGER.warning("Unauthorized password reset attempt for forbidden role: " + targetRole + " on userId: " + userId);
            throw new SecurityException("Administrative password management is strictly forbidden for " + targetRole + " accounts.");
        }
        String sql = "UPDATE users SET password = ?, must_change_password = 1, updated_at = NOW() "
                   + "WHERE user_id = ? AND role IN ('MEMBER', 'COUNSELOR')";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, passwordHash);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error resetting password by admin for user: " + userId, e);
            return false;
        }
    }

    public boolean updatePasswordAndClearFlag(int userId, String passwordHash) {
        String sql = "UPDATE users SET password = ?, must_change_password = 0, password_changed_at = NOW(), updated_at = NOW() WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, passwordHash);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error updating password and clearing flag for user: " + userId, e);
            return false;
        }
    }

    private User mapUser(ResultSet rs) throws SQLException {
        User u = new User();
        u.setUserId(rs.getInt("user_id"));
        u.setFullName(rs.getString("full_name"));
        u.setEmail(rs.getString("email"));
        u.setPhone(rs.getString("phone"));
        String pass = null;
        try {
            pass = rs.getString("password");
        } catch (SQLException ex) {
            try { pass = rs.getString("password_hash"); } catch (SQLException ignored) {}
        }
        if (pass == null) {
            try { pass = rs.getString("password_hash"); } catch (SQLException ignored) {}
        }
        u.setPasswordHash(pass);
        u.setRole(rs.getString("role"));
        u.setAccountStatus(rs.getString("account_status"));
        try {
            u.setMustChangePassword(rs.getBoolean("must_change_password"));
        } catch (SQLException ignored) {}
        try {
            u.setPasswordChangedAt(rs.getTimestamp("password_changed_at"));
        } catch (SQLException ignored) {}
        u.setCreatedAt(rs.getTimestamp("created_at"));
        u.setUpdatedAt(rs.getTimestamp("updated_at"));

        try {
            u.setCounselorApprovalStatus(rs.getString("counselor_approval_status"));
        } catch (SQLException ignored) {}
        return u;
    }
}
