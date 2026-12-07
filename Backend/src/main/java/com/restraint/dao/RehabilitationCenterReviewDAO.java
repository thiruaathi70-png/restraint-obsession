package com.restraint.dao;

import com.restraint.config.DBConnection;
import com.restraint.model.RehabilitationCenterReview;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class RehabilitationCenterReviewDAO {

    private static final Logger LOGGER = Logger.getLogger(RehabilitationCenterReviewDAO.class.getName());

    public RehabilitationCenterReview findByCenterAndUser(int centerId, int userId) {
        String sql = "SELECT r.*, u.full_name AS user_name, rc.center_name "
                   + "FROM rehabilitation_center_reviews r "
                   + "JOIN users u ON r.user_id = u.user_id "
                   + "JOIN rehabilitation_centers rc ON r.center_id = rc.center_id "
                   + "WHERE r.center_id = ? AND r.user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, centerId);
            ps.setInt(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapReview(rs);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error finding review for center: " + centerId + " and user: " + userId, e);
        }
        return null;
    }

    public boolean createOrUpdateReview(RehabilitationCenterReview r) {
        String sql = "INSERT INTO rehabilitation_center_reviews (center_id, user_id, rating, review_text, status) "
                   + "VALUES (?, ?, ?, ?, 'PENDING') "
                   + "ON DUPLICATE KEY UPDATE rating = VALUES(rating), review_text = VALUES(review_text), "
                   + "status = 'PENDING', reviewed_by = NULL, reviewed_at = NULL";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, r.getCenterId());
            ps.setInt(2, r.getUserId());
            ps.setInt(3, Math.max(1, Math.min(5, r.getRating())));
            ps.setString(4, r.getReviewText());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error creating or updating rehab review", e);
            return false;
        }
    }

    public List<RehabilitationCenterReview> listPublishedByCenter(int centerId) {
        List<RehabilitationCenterReview> list = new ArrayList<>();
        String sql = "SELECT r.*, u.full_name AS user_name, rc.center_name "
                   + "FROM rehabilitation_center_reviews r "
                   + "JOIN users u ON r.user_id = u.user_id "
                   + "JOIN rehabilitation_centers rc ON r.center_id = rc.center_id "
                   + "WHERE r.center_id = ? AND r.status = 'PUBLISHED' "
                   + "ORDER BY r.created_at DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, centerId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapReview(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing published reviews for center: " + centerId, e);
        }
        return list;
    }

    public List<RehabilitationCenterReview> listAll(String statusFilter, int offset, int limit) {
        List<RehabilitationCenterReview> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT r.*, u.full_name AS user_name, rc.center_name ")
                .append("FROM rehabilitation_center_reviews r ")
                .append("JOIN users u ON r.user_id = u.user_id ")
                .append("JOIN rehabilitation_centers rc ON r.center_id = rc.center_id WHERE 1=1 ");

        List<Object> params = new ArrayList<>();

        if (statusFilter != null && !statusFilter.trim().isEmpty() && !"ALL".equalsIgnoreCase(statusFilter)) {
            sql.append("AND r.status = ? ");
            params.add(statusFilter.trim());
        }

        sql.append("ORDER BY r.created_at DESC LIMIT ? OFFSET ?");
        params.add(limit > 0 ? limit : 20);
        params.add(offset >= 0 ? offset : 0);

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapReview(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing reviews", e);
        }
        return list;
    }

    public boolean updateStatus(int reviewId, String status, int reviewedBy) {
        String sql = "UPDATE rehabilitation_center_reviews SET status = ?, reviewed_by = ?, reviewed_at = NOW() "
                   + "WHERE review_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, reviewedBy);
            ps.setInt(3, reviewId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error updating review status: " + reviewId, e);
            return false;
        }
    }

    public int countPendingReviews() {
        String sql = "SELECT COUNT(*) FROM rehabilitation_center_reviews WHERE status = 'PENDING'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error counting pending reviews", e);
        }
        return 0;
    }

    private RehabilitationCenterReview mapReview(ResultSet rs) throws SQLException {
        RehabilitationCenterReview r = new RehabilitationCenterReview();
        r.setReviewId(rs.getInt("review_id"));
        r.setCenterId(rs.getInt("center_id"));
        r.setUserId(rs.getInt("user_id"));
        r.setRating(rs.getInt("rating"));
        r.setReviewText(rs.getString("review_text"));
        r.setStatus(rs.getString("status"));

        int reviewedBy = rs.getInt("reviewed_by");
        if (!rs.wasNull()) {
            r.setReviewedBy(reviewedBy);
        }
        r.setReviewedAt(rs.getTimestamp("reviewed_at"));
        r.setCreatedAt(rs.getTimestamp("created_at"));
        r.setUpdatedAt(rs.getTimestamp("updated_at"));

        try {
            r.setUserName(rs.getString("user_name"));
        } catch (SQLException ignored) {}
        try {
            r.setCenterName(rs.getString("center_name"));
        } catch (SQLException ignored) {}

        return r;
    }
}
