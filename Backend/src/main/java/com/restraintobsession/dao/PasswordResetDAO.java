package com.restraintobsession.dao;

import com.restraintobsession.config.DBConfig;
import java.sql.*;
import java.util.logging.Level;
import java.util.logging.Logger;

public class PasswordResetDAO {

    private static final Logger LOGGER = Logger.getLogger(PasswordResetDAO.class.getName());

    public static class ResetTokenRecord {
        public long resetId;
        public long userId;
        public String tokenHash;
        public Timestamp expiresAt;
        public Timestamp usedAt;
        public Timestamp createdAt;
        public String role;
        public String email;
    }

    public boolean createResetToken(long userId, String tokenHash, int expiryMinutes) {
        // Invalidate prior unused tokens for this user
        String invalidateSql = "UPDATE password_reset_tokens SET used_at = NOW() WHERE user_id = ? AND used_at IS NULL";
        String insertSql = "INSERT INTO password_reset_tokens (user_id, token_hash, expires_at) "
                         + "VALUES (?, ?, DATE_ADD(NOW(), INTERVAL ? MINUTE))";

        Connection conn = null;
        try {
            conn = DBConfig.getConnection();
            conn.setAutoCommit(false);

            try (PreparedStatement psInv = conn.prepareStatement(invalidateSql)) {
                psInv.setLong(1, userId);
                psInv.executeUpdate();
            }

            try (PreparedStatement psIns = conn.prepareStatement(insertSql)) {
                psIns.setLong(1, userId);
                psIns.setString(2, tokenHash);
                psIns.setInt(3, expiryMinutes);
                psIns.executeUpdate();
            }

            conn.commit();
            return true;
        } catch (SQLException e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ignored) {}
            }
            LOGGER.log(Level.SEVERE, "Error creating password reset token for user: " + userId, e);
            return false;
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); conn.close(); } catch (SQLException ignored) {}
            }
        }
    }

    public ResetTokenRecord findValidToken(String tokenHash) {
        String sql = "SELECT prt.*, u.role, u.email FROM password_reset_tokens prt "
                   + "JOIN users u ON prt.user_id = u.user_id "
                   + "WHERE prt.token_hash = ? AND prt.used_at IS NULL AND prt.expires_at > NOW()";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tokenHash);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    ResetTokenRecord r = new ResetTokenRecord();
                    r.resetId = rs.getLong("reset_id");
                    r.userId = rs.getLong("user_id");
                    r.tokenHash = rs.getString("token_hash");
                    r.expiresAt = rs.getTimestamp("expires_at");
                    r.usedAt = rs.getTimestamp("used_at");
                    r.createdAt = rs.getTimestamp("created_at");
                    r.role = rs.getString("role");
                    r.email = rs.getString("email");
                    return r;
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error retrieving password reset token", e);
        }
        return null;
    }

    public boolean markUsed(long resetId) {
        String sql = "UPDATE password_reset_tokens SET used_at = NOW() WHERE reset_id = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, resetId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error marking token used: " + resetId, e);
            return false;
        }
    }
}
