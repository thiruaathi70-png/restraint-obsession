package com.restraintobsession.dao;

import com.restraintobsession.config.DBConfig;
import com.restraintobsession.model.SuccessStory;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * DAO for moderated Member/Admin recovery Success Stories backed by `success_stories`.
 */
public class SuccessStoryDAO {

    private static final Logger LOGGER = Logger.getLogger(SuccessStoryDAO.class.getName());

    private static final String BASE_SELECT =
        "SELECT s.*, m.full_name AS moderator_name "
      + "FROM success_stories s "
      + "LEFT JOIN users m ON s.moderated_by = m.user_id ";

    public SuccessStory findById(long storyId) {
        String sql = BASE_SELECT + "WHERE s.story_id = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, storyId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapRow(rs);
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error finding success story id: " + storyId, e);
        }
        return null;
    }

    public List<SuccessStory> listStories(String statusFilter, String search, Long userIdFilter, int limit, int offset) {
        try {
            return listStoriesOrThrow(statusFilter, search, userIdFilter, limit, offset);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing success stories", e);
            return new ArrayList<>();
        }
    }

    public List<SuccessStory> listStoriesOrThrow(String statusFilter, String search, Long userIdFilter, int limit, int offset) throws SQLException {
        List<SuccessStory> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder(BASE_SELECT + "WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        if (statusFilter != null && !statusFilter.trim().isEmpty() && !"ALL".equalsIgnoreCase(statusFilter)) {
            sql.append("AND s.status = ? ");
            params.add(statusFilter.trim().toUpperCase());
        }
        if (userIdFilter != null) {
            sql.append("AND s.user_id = ? ");
            params.add(userIdFilter);
        }
        if (search != null && !search.trim().isEmpty()) {
            sql.append("AND (LOWER(s.title) LIKE ? OR LOWER(s.author_display_name) LIKE ? OR LOWER(s.addiction_focus) LIKE ? OR LOWER(s.story_content) LIKE ?) ");
            String term = "%" + search.trim().toLowerCase() + "%";
            params.add(term);
            params.add(term);
            params.add(term);
            params.add(term);
        }
        sql.append("ORDER BY s.created_at DESC, s.story_id DESC ");
        if (limit > 0) {
            sql.append("LIMIT ? OFFSET ?");
            params.add(limit);
            params.add(Math.max(0, offset));
        }

        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        }
        return list;
    }

    public int countByStatus(String statusFilter) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM success_stories WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        if (statusFilter != null && !statusFilter.trim().isEmpty() && !"ALL".equalsIgnoreCase(statusFilter)) {
            sql.append("AND status = ? ");
            params.add(statusFilter.trim().toUpperCase());
        }
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error counting success stories", e);
        }
        return 0;
    }

    public long create(SuccessStory s) {
        String sql = "INSERT INTO success_stories (user_id, author_display_name, addiction_focus, recovery_milestone, "
                   + "title, story_summary, story_content, status, moderated_by, moderated_at) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        String normalized = normalizeStatus(s.getStatus(), "PENDING");
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            if (s.getUserId() != null) ps.setLong(1, s.getUserId());
            else ps.setNull(1, Types.BIGINT);
            ps.setString(2, s.getAuthorDisplayName());
            ps.setString(3, s.getAddictionFocus());
            ps.setString(4, s.getRecoveryMilestone());
            ps.setString(5, s.getTitle());
            ps.setString(6, s.getStorySummary());
            ps.setString(7, s.getStoryContent());
            ps.setString(8, normalized);
            if ("APPROVED".equals(normalized) && s.getModeratedBy() != null) {
                ps.setLong(9, s.getModeratedBy());
                ps.setTimestamp(10, new Timestamp(System.currentTimeMillis()));
            } else {
                ps.setNull(9, Types.BIGINT);
                ps.setNull(10, Types.TIMESTAMP);
            }
            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        long id = rs.getLong(1);
                        s.setStoryId(id);
                        return id;
                    }
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error creating success story", e);
        }
        return -1;
    }

    /**
     * Atomically updates story moderation status and creates a member notification when submitted by a user.
     */
    public boolean moderate(long storyId, String decision, long moderatorId, String notes) {
        String normalized = normalizeStatus(decision, null);
        if (normalized == null || "PENDING".equals(normalized)) {
            return false;
        }
        Connection conn = null;
        try {
            conn = DBConfig.getConnection();
            conn.setAutoCommit(false);

            Long authorUserId = null;
            String storyTitle = null;
            try (PreparedStatement psFetch = conn.prepareStatement("SELECT user_id, title FROM success_stories WHERE story_id = ?")) {
                psFetch.setLong(1, storyId);
                try (ResultSet rs = psFetch.executeQuery()) {
                    if (!rs.next()) {
                        conn.rollback();
                        return false;
                    }
                    authorUserId = rs.getObject("user_id") != null ? rs.getLong("user_id") : null;
                    storyTitle = rs.getString("title");
                }
            }

            try (PreparedStatement psUpd = conn.prepareStatement(
                "UPDATE success_stories SET status = ?, moderated_by = ?, moderated_at = NOW(), moderation_notes = ? WHERE story_id = ?")) {
                psUpd.setString(1, normalized);
                psUpd.setLong(2, moderatorId);
                psUpd.setString(3, notes);
                psUpd.setLong(4, storyId);
                if (psUpd.executeUpdate() <= 0) {
                    conn.rollback();
                    return false;
                }
            }

            if (authorUserId != null) {
                String notifSql = "INSERT INTO notifications (user_id, title, message, notification_type, related_id, action_url, is_read, created_at) "
                                + "VALUES (?, ?, ?, ?, ?, ?, 0, NOW())";
                String notifTitle = "APPROVED".equals(normalized) ? "Success Story Approved" : "Success Story Review Update";
                String notifMsg = "APPROVED".equals(normalized)
                    ? "Your recovery story \"" + storyTitle + "\" has been approved by Admin and published."
                    : "Your recovery story \"" + storyTitle + "\" was not approved"
                      + (notes != null && !notes.trim().isEmpty() ? ": " + notes.trim() : ".");
                try (PreparedStatement psNotif = conn.prepareStatement(notifSql)) {
                    psNotif.setLong(1, authorUserId);
                    psNotif.setString(2, notifTitle);
                    psNotif.setString(3, notifMsg);
                    psNotif.setString(4, "STORY_" + normalized);
                    psNotif.setLong(5, storyId);
                    psNotif.setString(6, "../success-stories.html");
                    psNotif.executeUpdate();
                }
            }

            conn.commit();
            return true;
        } catch (SQLException e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ignored) {}
            }
            LOGGER.log(Level.SEVERE, "Error moderating success story id: " + storyId, e);
            return false;
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException ignored) {}
            }
        }
    }

    public boolean delete(long storyId) {
        String sql = "DELETE FROM success_stories WHERE story_id = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, storyId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error deleting success story id: " + storyId, e);
            return false;
        }
    }

    private String normalizeStatus(String status, String fallback) {
        if (status == null || status.trim().isEmpty()) return fallback;
        String upper = status.trim().toUpperCase();
        if ("PENDING".equals(upper) || "APPROVED".equals(upper) || "REJECTED".equals(upper)) {
            return upper;
        }
        return fallback;
    }

    private SuccessStory mapRow(ResultSet rs) throws SQLException {
        SuccessStory s = new SuccessStory();
        s.setStoryId(rs.getLong("story_id"));
        s.setUserId(rs.getObject("user_id") != null ? rs.getLong("user_id") : null);
        s.setAuthorDisplayName(rs.getString("author_display_name"));
        s.setAddictionFocus(rs.getString("addiction_focus"));
        s.setRecoveryMilestone(rs.getString("recovery_milestone"));
        s.setTitle(rs.getString("title"));
        s.setStorySummary(rs.getString("story_summary"));
        s.setStoryContent(rs.getString("story_content"));
        s.setStatus(rs.getString("status"));
        s.setModeratedBy(rs.getObject("moderated_by") != null ? rs.getLong("moderated_by") : null);
        try { s.setModeratorName(rs.getString("moderator_name")); } catch (SQLException ignored) {}
        s.setModeratedAt(rs.getTimestamp("moderated_at"));
        s.setModerationNotes(rs.getString("moderation_notes"));
        s.setCreatedAt(rs.getTimestamp("created_at"));
        s.setUpdatedAt(rs.getTimestamp("updated_at"));
        return s;
    }
}
