package com.restraintobsession.dao;

import com.restraintobsession.config.DBConfig;
import com.restraintobsession.model.Notification;
import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

public class NotificationDAO {

    private static final Logger LOGGER = Logger.getLogger(NotificationDAO.class.getName());

    public long create(Notification n) {
        String sql = "INSERT INTO notifications (user_id, title, message, notification_type, related_id, related_group_id, related_request_id, action_url, is_read, created_at) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, n.getUserId());
            ps.setString(2, n.getTitle());
            ps.setString(3, n.getMessage());
            ps.setString(4, n.getNotificationType());
            if (n.getRelatedId() != null) ps.setLong(5, n.getRelatedId()); else ps.setNull(5, Types.BIGINT);
            if (n.getRelatedGroupId() != null) ps.setLong(6, n.getRelatedGroupId()); else ps.setNull(6, Types.BIGINT);
            if (n.getRelatedRequestId() != null) ps.setLong(7, n.getRelatedRequestId()); else ps.setNull(7, Types.BIGINT);
            ps.setString(8, n.getActionUrl());
            ps.setBoolean(9, n.isRead());
            ps.setTimestamp(10, n.getCreatedAt() != null ? n.getCreatedAt() : new Timestamp(System.currentTimeMillis()));

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        long id = rs.getLong(1);
                        n.setNotificationId(id);
                        return id;
                    }
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error creating notification for user: " + n.getUserId(), e);
        }
        return -1;
    }

    public long createNotification(long userId, String title, String message, String type, Long relatedGroupId, Long relatedRequestId, String actionUrl) {
        Notification n = new Notification();
        n.setUserId(userId);
        n.setTitle(title);
        n.setMessage(message);
        n.setNotificationType(type);
        n.setRelatedId(relatedGroupId != null ? relatedGroupId : relatedRequestId);
        n.setRelatedGroupId(relatedGroupId);
        n.setRelatedRequestId(relatedRequestId);
        n.setActionUrl(actionUrl);
        n.setRead(false);
        n.setCreatedAt(new Timestamp(System.currentTimeMillis()));
        return create(n);
    }

    public List<Notification> listByUser(long userId, int limit) {
        return listByUser(userId, limit, "ALL");
    }

    public List<Notification> listByUser(long userId, int limit, String filter) {
        try {
            return listByUserOrThrow(userId, limit, filter);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing notifications for user: " + userId, e);
            return new ArrayList<>();
        }
    }

    public List<Notification> listByUserOrThrow(long userId, int limit, String filter) throws SQLException {
        List<Notification> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT * FROM notifications WHERE user_id = ? ");
        if ("UNREAD".equalsIgnoreCase(filter)) {
            sql.append("AND is_read = 0 ");
        } else if ("READ".equalsIgnoreCase(filter)) {
            sql.append("AND is_read = 1 ");
        }
        sql.append("ORDER BY created_at DESC LIMIT ?");

        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            ps.setLong(1, userId);
            ps.setInt(2, limit > 0 ? limit : 50);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Notification n = new Notification();
                    n.setNotificationId(rs.getLong("notification_id"));
                    n.setUserId(rs.getLong("user_id"));
                    n.setTitle(rs.getString("title"));
                    n.setMessage(rs.getString("message"));
                    n.setNotificationType(rs.getString("notification_type"));
                    try { n.setRelatedId(rs.getObject("related_id") != null ? rs.getLong("related_id") : null); } catch (SQLException ignored) {}
                    try { n.setRelatedGroupId(rs.getObject("related_group_id") != null ? rs.getLong("related_group_id") : null); } catch (SQLException ignored) {}
                    try { n.setRelatedRequestId(rs.getObject("related_request_id") != null ? rs.getLong("related_request_id") : null); } catch (SQLException ignored) {}
                    try { n.setActionUrl(rs.getString("action_url")); } catch (SQLException ignored) {}
                    n.setRead(rs.getBoolean("is_read"));
                    n.setCreatedAt(rs.getTimestamp("created_at"));
                    list.add(n);
                }
            }
        }
        return list;
    }

    public int countUnread(long userId) {
        try {
            return countUnreadOrThrow(userId);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error counting unread notifications for user: " + userId, e);
            return 0;
        }
    }

    public int countUnreadOrThrow(long userId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM notifications WHERE user_id = ? AND is_read = 0";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        return 0;
    }

    public boolean markAllAsRead(long userId) {
        String sql = "UPDATE notifications SET is_read = 1 WHERE user_id = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            return ps.executeUpdate() >= 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error marking notifications as read for user: " + userId, e);
            return false;
        }
    }

    public boolean markAsRead(long notificationId, long userId) {
        String sql = "UPDATE notifications SET is_read = 1 WHERE notification_id = ? AND user_id = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, notificationId);
            ps.setLong(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error marking notification as read: " + notificationId, e);
            return false;
        }
    }

    public boolean deleteNotification(long notificationId, long userId) {
        String sql = "DELETE FROM notifications WHERE notification_id = ? AND user_id = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, notificationId);
            ps.setLong(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error deleting notification: " + notificationId, e);
            return false;
        }
    }

    /**
     * Broadcasts a real notification record in MySQL to every ACTIVE user matching the audience
     * ('ALL', 'MEMBER', 'COUNSELOR') inside a single transaction.
     */
    public int broadcastToAudience(String audience, String title, String message, String category, String actionUrl) {
        String upperAud = audience != null ? audience.trim().toUpperCase() : "ALL";
        String typeTag = "BROADCAST_" + ("MEMBER".equals(upperAud) || "COUNSELOR".equals(upperAud) ? upperAud : "ALL");
        String userSql = ("MEMBER".equals(upperAud) || "COUNSELOR".equals(upperAud))
            ? "SELECT user_id FROM users WHERE account_status = 'ACTIVE' AND role = ?"
            : "SELECT user_id FROM users WHERE account_status = 'ACTIVE' AND role IN ('MEMBER', 'COUNSELOR')";
        String insertSql = "INSERT INTO notifications (user_id, title, message, notification_type, action_url, is_read, created_at) "
                         + "VALUES (?, ?, ?, ?, ?, 0, NOW())";

        Connection conn = null;
        try {
            conn = DBConfig.getConnection();
            conn.setAutoCommit(false);

            List<Long> recipients = new ArrayList<>();
            try (PreparedStatement psUsers = conn.prepareStatement(userSql)) {
                if ("MEMBER".equals(upperAud) || "COUNSELOR".equals(upperAud)) {
                    psUsers.setString(1, upperAud);
                }
                try (ResultSet rs = psUsers.executeQuery()) {
                    while (rs.next()) {
                        recipients.add(rs.getLong("user_id"));
                    }
                }
            }

            if (recipients.isEmpty()) {
                conn.rollback();
                return 0;
            }

            try (PreparedStatement psIns = conn.prepareStatement(insertSql)) {
                for (Long uid : recipients) {
                    psIns.setLong(1, uid);
                    psIns.setString(2, title);
                    psIns.setString(3, message);
                    psIns.setString(4, typeTag);
                    psIns.setString(5, actionUrl != null && !actionUrl.trim().isEmpty() ? actionUrl.trim() : "notifications.html");
                    psIns.addBatch();
                }
                psIns.executeBatch();
            }

            conn.commit();
            return recipients.size();
        } catch (SQLException e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ignored) {}
            }
            LOGGER.log(Level.SEVERE, "Error broadcasting notification to audience: " + upperAud, e);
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

    /**
     * Lists distinct sent admin broadcasts directly from MySQL `notifications`.
     */
    public List<Map<String, Object>> listBroadcastHistory(int limit) {
        List<Map<String, Object>> list = new ArrayList<>();
        String sql = "SELECT title, message, notification_type, COUNT(*) AS recipient_count, "
                   + "SUM(CASE WHEN is_read = 1 THEN 1 ELSE 0 END) AS read_count, "
                   + "MAX(created_at) AS sent_at "
                   + "FROM notifications "
                   + "WHERE notification_type LIKE 'BROADCAST_%' OR notification_type IN ('SYSTEM_ALERT', 'ADMIN_BROADCAST') "
                   + "GROUP BY title, message, notification_type "
                   + "ORDER BY sent_at DESC LIMIT ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit > 0 ? limit : 20);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> row = new HashMap<>();
                    row.put("title", rs.getString("title"));
                    row.put("message", rs.getString("message"));
                    row.put("notificationType", rs.getString("notification_type"));
                    row.put("recipientCount", rs.getInt("recipient_count"));
                    row.put("readCount", rs.getInt("read_count"));
                    row.put("sentAt", rs.getTimestamp("sent_at"));
                    list.add(row);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing broadcast history", e);
        }
        return list;
    }
}
