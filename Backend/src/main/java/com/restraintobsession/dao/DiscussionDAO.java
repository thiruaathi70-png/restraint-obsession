package com.restraintobsession.dao;

import com.restraintobsession.config.DBConfig;
import com.restraintobsession.model.Discussion;
import com.restraintobsession.model.DiscussionComment;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class DiscussionDAO {

    private static final Logger LOGGER = Logger.getLogger(DiscussionDAO.class.getName());

    public List<Discussion> listDiscussions(String statusFilter, String search) {
        return listDiscussionsScoped(statusFilter, null, search, null, "ADMIN", false);
    }

    public List<Discussion> listDiscussionsScoped(
            String statusFilter,
            String categoryFilter,
            String search,
            Long currentUserId,
            String currentRole,
            boolean assignedOnly) {
        try {
            return listDiscussionsScopedOrThrow(statusFilter, categoryFilter, search, currentUserId, currentRole, assignedOnly);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing discussions", e);
            return new ArrayList<>();
        }
    }

    public List<Discussion> listDiscussionsScopedOrThrow(
            String statusFilter,
            String categoryFilter,
            String search,
            Long currentUserId,
            String currentRole,
            boolean assignedOnly) throws SQLException {
        List<Discussion> list = new ArrayList<>();
        boolean isAdmin = "ADMIN".equalsIgnoreCase(currentRole);
        boolean isCounselor = "COUNSELOR".equalsIgnoreCase(currentRole);

        StringBuilder sql = new StringBuilder(
            "SELECT d.*, u.full_name AS author_name, u.role AS author_role, "
          + "uc.full_name AS assigned_counselor_name, "
          + "ua.full_name AS answered_by_name, "
          + "(SELECT COUNT(*) FROM discussion_comments dc WHERE dc.discussion_id = d.discussion_id AND dc.status = 'ACTIVE') AS replies_count "
          + "FROM discussions d "
          + "JOIN users u ON d.user_id = u.user_id "
          + "LEFT JOIN users uc ON d.assigned_counselor_id = uc.user_id "
          + "LEFT JOIN users ua ON d.answered_by = ua.user_id "
          + "WHERE 1=1 "
        );

        List<Object> params = new ArrayList<>();

        if (!isAdmin) {
            sql.append("AND d.status <> 'HIDDEN' ");
            long uid = currentUserId != null ? currentUserId : -1L;
            if (isCounselor) {
                if (assignedOnly) {
                    sql.append("AND (d.assigned_counselor_id = ? OR EXISTS ("
                             + " SELECT 1 FROM member_counselor_assignments mca "
                             + " WHERE mca.member_id = d.user_id AND mca.counselor_id = ? AND mca.status = 'ACTIVE'"
                             + ")) ");
                    params.add(uid);
                    params.add(uid);
                } else {
                    sql.append("AND (d.visibility_scope = 'PUBLIC' OR d.assigned_counselor_id = ? OR EXISTS ("
                             + " SELECT 1 FROM member_counselor_assignments mca "
                             + " WHERE mca.member_id = d.user_id AND mca.counselor_id = ? AND mca.status = 'ACTIVE'"
                             + ")) ");
                    params.add(uid);
                    params.add(uid);
                }
            } else {
                // MEMBER or non-admin: public questions OR own questions OR (if mine filter requested)
                sql.append("AND (d.visibility_scope = 'PUBLIC' OR d.user_id = ?) ");
                params.add(uid);
                if (assignedOnly) {
                    sql.append("AND d.user_id = ? ");
                    params.add(uid);
                }
            }
        }

        if (statusFilter != null && !statusFilter.trim().isEmpty() && !"all".equalsIgnoreCase(statusFilter)) {
            String upper = statusFilter.trim().toUpperCase();
            if ("ACTIVE".equals(upper)) {
                sql.append("AND d.status IN ('OPEN', 'ANSWERED', 'ACTIVE') ");
            } else {
                sql.append("AND d.status = ? ");
                params.add(upper);
            }
        }

        if (categoryFilter != null && !categoryFilter.trim().isEmpty() && !"all".equalsIgnoreCase(categoryFilter)) {
            sql.append("AND LOWER(d.category) = ? ");
            params.add(categoryFilter.trim().toLowerCase());
        }

        if (search != null && !search.trim().isEmpty()) {
            sql.append("AND (LOWER(d.title) LIKE ? OR LOWER(d.content) LIKE ? OR LOWER(u.full_name) LIKE ? OR LOWER(COALESCE(d.category,'')) LIKE ?) ");
            String t = "%" + search.trim().toLowerCase() + "%";
            params.add(t);
            params.add(t);
            params.add(t);
            params.add(t);
        }

        sql.append("ORDER BY FIELD(d.status, 'OPEN', 'ACTIVE', 'ANSWERED', 'CLOSED', 'HIDDEN'), d.created_at DESC");

        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapDiscussion(rs));
                }
            }
        }
        return list;
    }

    public Discussion getDiscussionById(long discussionId) {
        String sql = "SELECT d.*, u.full_name AS author_name, u.role AS author_role, "
                   + "uc.full_name AS assigned_counselor_name, "
                   + "ua.full_name AS answered_by_name, "
                   + "(SELECT COUNT(*) FROM discussion_comments dc WHERE dc.discussion_id = d.discussion_id AND dc.status = 'ACTIVE') AS replies_count "
                   + "FROM discussions d "
                   + "JOIN users u ON d.user_id = u.user_id "
                   + "LEFT JOIN users uc ON d.assigned_counselor_id = uc.user_id "
                   + "LEFT JOIN users ua ON d.answered_by = ua.user_id "
                   + "WHERE d.discussion_id = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, discussionId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapDiscussion(rs);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error getting discussion by id: " + discussionId, e);
        }
        return null;
    }

    /**
     * Enforces visibility access:
     * - ADMIN sees all.
     * - HIDDEN is hidden from non-admins.
     * - PRIVATE is visible only to author, question's assigned counselor, or member's active assigned counselor.
     */
    public boolean canUserAccessDiscussion(Discussion d, long userId, String role) {
        if (d == null) return false;
        if ("ADMIN".equalsIgnoreCase(role)) return true;
        if ("HIDDEN".equalsIgnoreCase(d.getStatus())) return false;
        if ("PUBLIC".equalsIgnoreCase(d.getVisibilityScope()) || d.getVisibilityScope() == null) return true;
        if (d.getUserId() == userId) return true;
        if ("COUNSELOR".equalsIgnoreCase(role)) {
            if (d.getAssignedCounselorId() != null && d.getAssignedCounselorId() == userId) {
                return true;
            }
            return new CounselorAssignmentDAO().isMemberAssignedToCounselor(d.getUserId(), userId);
        }
        return false;
    }

    public long createDiscussion(Discussion d) {
        String sql = "INSERT INTO discussions (user_id, title, category, content, status, visibility_scope, assigned_counselor_id) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, d.getUserId());
            ps.setString(2, d.getTitle());
            ps.setString(3, d.getCategory() != null && !d.getCategory().trim().isEmpty() ? d.getCategory().trim() : "General Recovery");
            ps.setString(4, d.getContent());
            ps.setString(5, d.getStatus() != null ? d.getStatus().toUpperCase() : "OPEN");
            ps.setString(6, d.getVisibilityScope() != null ? d.getVisibilityScope().toUpperCase() : "PUBLIC");
            if (d.getAssignedCounselorId() != null && d.getAssignedCounselorId() > 0) {
                ps.setLong(7, d.getAssignedCounselorId());
            } else {
                ps.setNull(7, Types.BIGINT);
            }

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        long genId = rs.getLong(1);
                        d.setDiscussionId(genId);
                        return genId;
                    }
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error creating discussion", e);
        }
        return -1;
    }

    public boolean updateDiscussionByOwner(long discussionId, long ownerUserId, String title, String content, String category, String visibilityScope) {
        String sql = "UPDATE discussions "
                   + "SET title = ?, content = ?, category = ?, visibility_scope = ?, updated_at = NOW() "
                   + "WHERE discussion_id = ? AND user_id = ? AND status IN ('OPEN', 'ACTIVE')";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, title.trim());
            ps.setString(2, content.trim());
            ps.setString(3, category != null && !category.trim().isEmpty() ? category.trim() : "General Recovery");
            ps.setString(4, "PRIVATE".equalsIgnoreCase(visibilityScope) ? "PRIVATE" : "PUBLIC");
            ps.setLong(5, discussionId);
            ps.setLong(6, ownerUserId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error updating discussion by owner: " + discussionId, e);
            return false;
        }
    }

    public boolean deleteDiscussion(long discussionId, long actorUserId, String actorRole) {
        String sql = "ADMIN".equalsIgnoreCase(actorRole)
                ? "DELETE FROM discussions WHERE discussion_id = ?"
                : "DELETE FROM discussions WHERE discussion_id = ? AND user_id = ? AND status IN ('OPEN', 'ACTIVE')";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, discussionId);
            if (!"ADMIN".equalsIgnoreCase(actorRole)) {
                ps.setLong(2, actorUserId);
            }
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error deleting discussion: " + discussionId, e);
            return false;
        }
    }

    public boolean updateStatus(long discussionId, String status, Long moderatorUserId) {
        String normalized = status != null ? status.trim().toUpperCase() : "";
        if (!"OPEN".equals(normalized) && !"ANSWERED".equals(normalized)
                && !"CLOSED".equals(normalized) && !"HIDDEN".equals(normalized) && !"ACTIVE".equals(normalized)) {
            return false;
        }
        String sql = "UPDATE discussions SET status = ?, moderated_by = ?, moderated_at = NOW() WHERE discussion_id = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, normalized);
            if (moderatorUserId != null) {
                ps.setLong(2, moderatorUserId);
            } else {
                ps.setNull(2, Types.BIGINT);
            }
            ps.setLong(3, discussionId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error updating discussion status: " + discussionId, e);
            return false;
        }
    }

    public List<DiscussionComment> listComments(long discussionId) {
        return listComments(discussionId, false);
    }

    public List<DiscussionComment> listComments(long discussionId, boolean includeHidden) {
        List<DiscussionComment> comments = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
            "SELECT dc.*, u.full_name AS author_name, u.role AS author_role "
          + "FROM discussion_comments dc "
          + "JOIN users u ON dc.user_id = u.user_id "
          + "WHERE dc.discussion_id = ? "
        );
        if (!includeHidden) {
            sql.append("AND dc.status = 'ACTIVE' ");
        }
        sql.append("ORDER BY dc.is_official_answer DESC, dc.created_at ASC");

        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            ps.setLong(1, discussionId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    DiscussionComment c = new DiscussionComment();
                    c.setCommentId(rs.getLong("comment_id"));
                    c.setDiscussionId(rs.getLong("discussion_id"));
                    c.setUserId(rs.getLong("user_id"));
                    c.setAuthorName(rs.getString("author_name"));
                    c.setAuthorRole(rs.getString("author_role"));
                    c.setCommentText(rs.getString("comment_text"));
                    c.setStatus(rs.getString("status"));
                    try { c.setOfficialAnswer(rs.getBoolean("is_official_answer")); } catch (SQLException ignored) {}
                    c.setCreatedAt(rs.getTimestamp("created_at"));
                    c.setUpdatedAt(rs.getTimestamp("updated_at"));
                    comments.add(c);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing comments for discussion: " + discussionId, e);
        }
        return comments;
    }

    public long addComment(DiscussionComment c) {
        boolean isOfficial = c.isOfficialAnswer()
                || "COUNSELOR".equalsIgnoreCase(c.getAuthorRole())
                || "ADMIN".equalsIgnoreCase(c.getAuthorRole());
        Connection conn = null;
        try {
            conn = DBConfig.getConnection();
            conn.setAutoCommit(false);

            String sql = "INSERT INTO discussion_comments (discussion_id, user_id, comment_text, status, is_official_answer) "
                       + "VALUES (?, ?, ?, ?, ?)";
            long genId = -1;
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setLong(1, c.getDiscussionId());
                ps.setLong(2, c.getUserId());
                ps.setString(3, c.getCommentText());
                ps.setString(4, c.getStatus() != null ? c.getStatus() : "ACTIVE");
                ps.setBoolean(5, isOfficial);
                int affected = ps.executeUpdate();
                if (affected > 0) {
                    try (ResultSet rs = ps.getGeneratedKeys()) {
                        if (rs.next()) {
                            genId = rs.getLong(1);
                            c.setCommentId(genId);
                        }
                    }
                }
            }

            if (genId > 0 && isOfficial) {
                String markAnsweredSql = "UPDATE discussions "
                                       + "SET status = CASE WHEN status IN ('OPEN', 'ACTIVE') THEN 'ANSWERED' ELSE status END, "
                                       + "    answered_by = COALESCE(answered_by, ?), "
                                       + "    answered_at = COALESCE(answered_at, NOW()) "
                                       + "WHERE discussion_id = ?";
                try (PreparedStatement upd = conn.prepareStatement(markAnsweredSql)) {
                    upd.setLong(1, c.getUserId());
                    upd.setLong(2, c.getDiscussionId());
                    upd.executeUpdate();
                }
            }

            conn.commit();
            return genId;
        } catch (SQLException e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ignored) {}
            }
            LOGGER.log(Level.SEVERE, "Error adding comment to discussion: " + c.getDiscussionId(), e);
            return -1;
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException ignored) {}
            }
        }
    }

    public boolean updateCommentByOwner(long discussionId, long commentId, long ownerUserId, String newText) {
        String sql = "UPDATE discussion_comments dc "
                   + "JOIN discussions d ON dc.discussion_id = d.discussion_id "
                   + "SET dc.comment_text = ?, dc.updated_at = NOW() "
                   + "WHERE dc.comment_id = ? AND dc.discussion_id = ? AND dc.user_id = ? "
                   + "  AND d.status NOT IN ('CLOSED', 'HIDDEN')";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newText.trim());
            ps.setLong(2, commentId);
            ps.setLong(3, discussionId);
            ps.setLong(4, ownerUserId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error updating comment: " + commentId, e);
            return false;
        }
    }

    public int countActiveDiscussions() {
        String sql = "SELECT COUNT(*) FROM discussions WHERE status IN ('OPEN', 'ANSWERED', 'ACTIVE')";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error counting active discussions", e);
        }
        return 0;
    }

    public List<DiscussionComment> listCommentsByUser(long userId, int limit) {
        List<DiscussionComment> list = new ArrayList<>();
        String sql = "SELECT dc.*, u.full_name AS user_name, u.role AS author_role, d.title AS discussion_title "
                   + "FROM discussion_comments dc "
                   + "JOIN users u ON dc.user_id = u.user_id "
                   + "JOIN discussions d ON dc.discussion_id = d.discussion_id "
                   + "WHERE dc.user_id = ? "
                   + "ORDER BY dc.created_at DESC LIMIT ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    DiscussionComment c = new DiscussionComment();
                    c.setCommentId(rs.getLong("comment_id"));
                    c.setDiscussionId(rs.getLong("discussion_id"));
                    c.setUserId(rs.getLong("user_id"));
                    c.setCommentText(rs.getString("comment_text"));
                    c.setStatus(rs.getString("status"));
                    c.setCreatedAt(rs.getTimestamp("created_at"));
                    c.setUpdatedAt(rs.getTimestamp("updated_at"));
                    c.setAuthorName(rs.getString("user_name"));
                    c.setAuthorRole(rs.getString("author_role"));
                    list.add(c);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing comments for user: " + userId, e);
        }
        return list;
    }

    private Discussion mapDiscussion(ResultSet rs) throws SQLException {
        Discussion d = new Discussion();
        d.setDiscussionId(rs.getLong("discussion_id"));
        d.setUserId(rs.getLong("user_id"));
        d.setAuthorName(rs.getString("author_name"));
        try { d.setAuthorRole(rs.getString("author_role")); } catch (SQLException ignored) {}
        d.setTitle(rs.getString("title"));
        try { d.setCategory(rs.getString("category")); } catch (SQLException ignored) {}
        d.setContent(rs.getString("content"));
        d.setStatus(rs.getString("status"));
        try { d.setVisibilityScope(rs.getString("visibility_scope")); } catch (SQLException ignored) {}
        try { d.setAssignedCounselorId(rs.getObject("assigned_counselor_id") != null ? rs.getLong("assigned_counselor_id") : null); } catch (SQLException ignored) {}
        try { d.setAssignedCounselorName(rs.getString("assigned_counselor_name")); } catch (SQLException ignored) {}
        d.setModeratedBy(rs.getObject("moderated_by") != null ? rs.getLong("moderated_by") : null);
        d.setModeratedAt(rs.getTimestamp("moderated_at"));
        try { d.setAnsweredBy(rs.getObject("answered_by") != null ? rs.getLong("answered_by") : null); } catch (SQLException ignored) {}
        try { d.setAnsweredByName(rs.getString("answered_by_name")); } catch (SQLException ignored) {}
        try { d.setAnsweredAt(rs.getTimestamp("answered_at")); } catch (SQLException ignored) {}
        d.setCreatedAt(rs.getTimestamp("created_at"));
        d.setUpdatedAt(rs.getTimestamp("updated_at"));
        d.setRepliesCount(rs.getInt("replies_count"));
        return d;
    }
}
