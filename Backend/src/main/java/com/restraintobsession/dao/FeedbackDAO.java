package com.restraintobsession.dao;

import com.restraintobsession.config.DBConfig;
import com.restraintobsession.model.Feedback;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class FeedbackDAO {

    private static final Logger LOGGER = Logger.getLogger(FeedbackDAO.class.getName());

    public long create(Feedback fb) {
        String sql = "INSERT INTO feedback (user_id, name, email, subject, message, rating, status) "
                   + "VALUES (?, ?, ?, ?, ?, ?, 'NEW')";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            if (fb.getUserId() != null) {
                ps.setLong(1, fb.getUserId());
            } else {
                ps.setNull(1, Types.BIGINT);
            }
            ps.setString(2, fb.getName());
            ps.setString(3, fb.getEmail());
            ps.setString(4, fb.getSubject());
            ps.setString(5, fb.getMessage());
            if (fb.getRating() != null) {
                ps.setInt(6, fb.getRating());
            } else {
                ps.setNull(6, Types.TINYINT);
            }

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        long genId = rs.getLong(1);
                        fb.setFeedbackId(genId);
                        return genId;
                    }
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error inserting feedback", e);
        }
        return -1;
    }

    public List<Feedback> listAll(String statusFilter) {
        try {
            return listAllOrThrow(statusFilter);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing feedback", e);
            return new ArrayList<>();
        }
    }

    public List<Feedback> listAllOrThrow(String statusFilter) throws SQLException {
        List<Feedback> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT * FROM feedback WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        if (statusFilter != null && !statusFilter.trim().isEmpty() && !"all".equalsIgnoreCase(statusFilter)) {
            sql.append("AND status = ? ");
            params.add(statusFilter.toUpperCase());
        }
        sql.append("ORDER BY created_at DESC");

        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Feedback fb = new Feedback();
                    fb.setFeedbackId(rs.getLong("feedback_id"));
                    fb.setUserId(rs.getObject("user_id") != null ? rs.getLong("user_id") : null);
                    fb.setName(rs.getString("name"));
                    fb.setEmail(rs.getString("email"));
                    fb.setSubject(rs.getString("subject"));
                    fb.setMessage(rs.getString("message"));
                    fb.setRating(rs.getObject("rating") != null ? rs.getInt("rating") : null);
                    fb.setStatus(rs.getString("status"));
                    fb.setCreatedAt(rs.getTimestamp("created_at"));
                    list.add(fb);
                }
            }
        }
        return list;
    }

    public boolean updateStatus(long feedbackId, String status) {
        String sql = "UPDATE feedback SET status = ? WHERE feedback_id = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.toUpperCase());
            ps.setLong(2, feedbackId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error updating feedback status: " + feedbackId, e);
            return false;
        }
    }
}
