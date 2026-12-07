package com.restraintobsession.dao;

import com.restraintobsession.config.DBConfig;
import java.sql.*;
import java.util.logging.Level;
import java.util.logging.Logger;

public class EmailOtpDAO {

    private static final Logger LOGGER = Logger.getLogger(EmailOtpDAO.class.getName());

    public static class OtpRecord {
        public long verificationId;
        public String email;
        public String purpose;
        public String targetRole;
        public String otpHash;
        public Timestamp expiresAt;
        public int attempts;
        public int maxAttempts;
        public Timestamp verifiedAt;
        public String verificationTokenHash;
        public Timestamp consumedAt;
        public int resendCount;
        public Timestamp lastSentAt;
    }

    public long saveNewOtp(String email, String purpose, String otpHash, int expiryMinutes) {
        return saveNewOtp(email, purpose, null, otpHash, expiryMinutes, DBConfig.getOtpMaxAttempts());
    }

    public long saveNewOtp(String email, String purpose, String targetRole, String otpHash, int expiryMinutes, int maxAttempts) {
        // Invalidate prior pending unverified OTPs for this email and purpose
        String invalidateSql = "UPDATE email_otp_verifications SET consumed_at = NOW() "
                             + "WHERE LOWER(email) = ? AND purpose = ? AND consumed_at IS NULL AND verified_at IS NULL";
        String insertSql = "INSERT INTO email_otp_verifications "
                         + "(email, purpose, target_role, otp_hash, expires_at, attempts, max_attempts, resend_count, last_sent_at) "
                         + "VALUES (?, ?, ?, ?, DATE_ADD(NOW(), INTERVAL ? MINUTE), 0, ?, 0, NOW())";

        Connection conn = null;
        try {
            conn = DBConfig.getConnection();
            conn.setAutoCommit(false);

            try (PreparedStatement psInv = conn.prepareStatement(invalidateSql)) {
                psInv.setString(1, email.trim().toLowerCase());
                psInv.setString(2, purpose.toUpperCase());
                psInv.executeUpdate();
            }

            long id = -1;
            try (PreparedStatement ps = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, email.trim().toLowerCase());
                ps.setString(2, purpose.toUpperCase());
                if (targetRole != null && !targetRole.trim().isEmpty()) {
                    ps.setString(3, targetRole.trim().toUpperCase());
                } else {
                    ps.setNull(3, Types.VARCHAR);
                }
                ps.setString(4, otpHash);
                ps.setInt(5, expiryMinutes > 0 ? expiryMinutes : 5);
                ps.setInt(6, maxAttempts > 0 ? maxAttempts : 5);

                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) id = rs.getLong(1);
                }
            }

            conn.commit();
            return id;
        } catch (SQLException e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ignored) {}
            }
            LOGGER.log(Level.SEVERE, "Error saving new OTP for " + email, e);
            return -1;
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); conn.close(); } catch (SQLException ignored) {}
            }
        }
    }

    public OtpRecord findActivePending(String email, String purpose) {
        return findActivePending(email, purpose, null);
    }

    public OtpRecord findActivePending(String email, String purpose, String targetRole) {
        StringBuilder sql = new StringBuilder(
            "SELECT * FROM email_otp_verifications "
            + "WHERE LOWER(email) = ? AND purpose = ? AND consumed_at IS NULL "
            + "AND expires_at > NOW() "
        );
        if (targetRole != null && !targetRole.trim().isEmpty()) {
            sql.append("AND UPPER(target_role) = ? ");
        }
        sql.append("ORDER BY created_at DESC LIMIT 1");

        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            ps.setString(1, email.trim().toLowerCase());
            ps.setString(2, purpose.toUpperCase());
            if (targetRole != null && !targetRole.trim().isEmpty()) {
                ps.setString(3, targetRole.trim().toUpperCase());
            }
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapOtpRecord(rs);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error retrieving active OTP for: " + email, e);
        }
        return null;
    }

    public OtpRecord findVerifiedUnconsumedByToken(String email, String purpose, String targetRole, String verificationTokenHash) {
        StringBuilder sql = new StringBuilder(
            "SELECT * FROM email_otp_verifications "
            + "WHERE LOWER(email) = ? AND purpose = ? "
            + "AND verification_token_hash = ? AND verified_at IS NOT NULL "
            + "AND consumed_at IS NULL AND expires_at > NOW() "
        );
        if (targetRole != null && !targetRole.trim().isEmpty()) {
            sql.append("AND UPPER(target_role) = ? ");
        }
        sql.append("ORDER BY created_at DESC LIMIT 1");

        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            ps.setString(1, email.trim().toLowerCase());
            ps.setString(2, purpose.toUpperCase());
            ps.setString(3, verificationTokenHash);
            if (targetRole != null && !targetRole.trim().isEmpty()) {
                ps.setString(4, targetRole.trim().toUpperCase());
            }
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapOtpRecord(rs);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error verifying OTP token for: " + email, e);
        }
        return null;
    }

    public int countRecentRequests(String email, String purpose, int windowMinutes) {
        String sql = "SELECT COUNT(*) FROM email_otp_verifications "
                   + "WHERE LOWER(email) = ? AND purpose = ? "
                   + "AND created_at >= DATE_SUB(NOW(), INTERVAL ? MINUTE)";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email.trim().toLowerCase());
            ps.setString(2, purpose.toUpperCase());
            ps.setInt(3, windowMinutes > 0 ? windowMinutes : 15);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error counting recent OTP requests for: " + email, e);
        }
        return 0;
    }

    public long getSecondsSinceLastSent(String email, String purpose) {
        String sql = "SELECT TIMESTAMPDIFF(SECOND, MAX(last_sent_at), NOW()) AS elapsed_sec "
                   + "FROM email_otp_verifications WHERE LOWER(email) = ? AND purpose = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email.trim().toLowerCase());
            ps.setString(2, purpose.toUpperCase());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Object val = rs.getObject("elapsed_sec");
                    return val != null ? ((Number) val).longValue() : Long.MAX_VALUE;
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error checking OTP cooldown for: " + email, e);
        }
        return Long.MAX_VALUE;
    }

    public int incrementAttemptAndConsumeIfExhausted(long verificationId) {
        String incSql = "UPDATE email_otp_verifications SET attempts = attempts + 1 WHERE verification_id = ?";
        String selSql = "SELECT attempts, max_attempts FROM email_otp_verifications WHERE verification_id = ?";
        String conSql = "UPDATE email_otp_verifications SET consumed_at = NOW() WHERE verification_id = ? AND attempts >= max_attempts";
        try (Connection conn = DBConfig.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(incSql)) {
                ps.setLong(1, verificationId);
                ps.executeUpdate();
            }
            int attempts = 0;
            int maxAttempts = 5;
            try (PreparedStatement psSel = conn.prepareStatement(selSql)) {
                psSel.setLong(1, verificationId);
                try (ResultSet rs = psSel.executeQuery()) {
                    if (rs.next()) {
                        attempts = rs.getInt("attempts");
                        maxAttempts = rs.getInt("max_attempts");
                    }
                }
            }
            if (attempts >= maxAttempts) {
                try (PreparedStatement psCon = conn.prepareStatement(conSql)) {
                    psCon.setLong(1, verificationId);
                    psCon.executeUpdate();
                }
            }
            return attempts;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error incrementing OTP attempt for verification: " + verificationId, e);
            return -1;
        }
    }

    public void invalidateAllForEmail(String email, String purpose) {
        String sql = "UPDATE email_otp_verifications SET consumed_at = NOW() "
                   + "WHERE LOWER(email) = ? AND purpose = ? AND consumed_at IS NULL";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email.trim().toLowerCase());
            ps.setString(2, purpose.toUpperCase());
            ps.executeUpdate();
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error invalidating OTPs for: " + email, e);
        }
    }

    private OtpRecord mapOtpRecord(ResultSet rs) throws SQLException {
        OtpRecord r = new OtpRecord();
        r.verificationId = rs.getLong("verification_id");
        r.email = rs.getString("email");
        r.purpose = rs.getString("purpose");
        try { r.targetRole = rs.getString("target_role"); } catch (SQLException ignored) {}
        r.otpHash = rs.getString("otp_hash");
        r.expiresAt = rs.getTimestamp("expires_at");
        r.attempts = rs.getInt("attempts");
        r.maxAttempts = rs.getInt("max_attempts");
        r.verifiedAt = rs.getTimestamp("verified_at");
        r.verificationTokenHash = rs.getString("verification_token_hash");
        r.consumedAt = rs.getTimestamp("consumed_at");
        r.resendCount = rs.getInt("resend_count");
        r.lastSentAt = rs.getTimestamp("last_sent_at");
        return r;
    }

    public void incrementAttempt(long verificationId) {
        String sql = "UPDATE email_otp_verifications SET attempts = attempts + 1 WHERE verification_id = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, verificationId);
            ps.executeUpdate();
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error incrementing attempts for verification: " + verificationId, e);
        }
    }

    public boolean markVerified(long verificationId, String verificationTokenHash) {
        String sql = "UPDATE email_otp_verifications "
                   + "SET verified_at = NOW(), verification_token_hash = ? "
                   + "WHERE verification_id = ? AND verified_at IS NULL "
                   + "AND consumed_at IS NULL AND expires_at > NOW() AND attempts < max_attempts";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, verificationTokenHash);
            ps.setLong(2, verificationId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error marking OTP verified: " + verificationId, e);
            return false;
        }
    }

    public boolean consume(long verificationId) {
        String sql = "UPDATE email_otp_verifications SET consumed_at = NOW() WHERE verification_id = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, verificationId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error consuming OTP: " + verificationId, e);
            return false;
        }
    }

    public boolean isEmailVerifiedAndUnconsumed(String email, String purpose) {
        String sql = "SELECT verification_id FROM email_otp_verifications "
                   + "WHERE LOWER(email) = ? AND purpose = ? AND verified_at IS NOT NULL "
                   + "AND consumed_at IS NULL AND expires_at > NOW() "
                   + "ORDER BY created_at DESC LIMIT 1";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email.trim().toLowerCase());
            ps.setString(2, purpose.toUpperCase());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error checking verification state for: " + email, e);
        }
        return false;
    }
}
