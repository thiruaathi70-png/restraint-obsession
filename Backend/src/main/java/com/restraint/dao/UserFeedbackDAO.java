package com.restraint.dao;

import com.restraint.config.DBConnection;
import com.restraint.model.UserFeedback;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class UserFeedbackDAO {

    private static final Logger LOGGER = Logger.getLogger(UserFeedbackDAO.class.getName());

    public int create(UserFeedback f) {
        String sql = "INSERT INTO user_feedback (user_id, subject, message, rating, status) "
                   + "VALUES (?, ?, ?, ?, 'NEW')";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            if (f.getUserId() != null) {
                ps.setInt(1, f.getUserId());
            } else {
                ps.setNull(1, Types.INTEGER);
            }
            ps.setString(2, f.getSubject());
            ps.setString(3, f.getMessage());
            if (f.getRating() != null) {
                ps.setInt(4, f.getRating());
            } else {
                ps.setNull(4, Types.TINYINT);
            }

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        int id = rs.getInt(1);
                        f.setFeedbackId(id);
                        return id;
                    }
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error creating user feedback", e);
        }
        return -1;
    }

    public List<UserFeedback> listAll(String statusFilter) {
        List<UserFeedback> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT f.*, u.full_name AS user_name, u.email AS user_email ")
                .append("FROM user_feedback f ")
                .append("LEFT JOIN users u ON f.user_id = u.user_id WHERE 1=1 ");

        List<Object> params = new ArrayList<>();
        if (statusFilter != null && !statusFilter.trim().isEmpty() && !"ALL".equalsIgnoreCase(statusFilter)) {
            sql.append("AND f.status = ? ");
            params.add(statusFilter.trim());
        }

        sql.append("ORDER BY f.created_at DESC");

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    UserFeedback f = new UserFeedback();
                    f.setFeedbackId(rs.getInt("feedback_id"));

                    int uid = rs.getInt("user_id");
                    if (!rs.wasNull()) {
                        f.setUserId(uid);
                    }
                    f.setSubject(rs.getString("subject"));
                    f.setMessage(rs.getString("message"));

                    int rating = rs.getInt("rating");
                    if (!rs.wasNull()) {
                        f.setRating(rating);
                    }
                    f.setStatus(rs.getString("status"));
                    f.setAdminResponse(rs.getString("admin_response"));

                    int revBy = rs.getInt("reviewed_by");
                    if (!rs.wasNull()) {
                        f.setReviewedBy(revBy);
                    }
                    f.setReviewedAt(rs.getTimestamp("reviewed_at"));
                    f.setCreatedAt(rs.getTimestamp("created_at"));
                    f.setUpdatedAt(rs.getTimestamp("updated_at"));
                    f.setUserName(rs.getString("user_name"));
                    f.setUserEmail(rs.getString("user_email"));
                    list.add(f);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing user feedback", e);
        }
        return list;
    }

    public boolean updateStatus(int feedbackId, String status, String adminResponse, int reviewedBy) {
        String sql = "UPDATE user_feedback SET status = ?, admin_response = ?, reviewed_by = ?, reviewed_at = NOW() "
                   + "WHERE feedback_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setString(2, adminResponse);
            ps.setInt(3, reviewedBy);
            ps.setInt(4, feedbackId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error updating feedback status: " + feedbackId, e);
            return false;
        }
    }

    public int countNewFeedback() {
        String sql = "SELECT COUNT(*) FROM user_feedback WHERE status = 'NEW'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error counting new feedback", e);
        }
        return 0;
    }
}
