package com.restraint.dao;

import com.restraint.config.DBConnection;
import com.restraint.model.ContactMessage;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class ContactMessageDAO {

    private static final Logger LOGGER = Logger.getLogger(ContactMessageDAO.class.getName());

    public int create(ContactMessage m) {
        String sql = "INSERT INTO contact_messages (full_name, email, phone, subject, message, status) "
                   + "VALUES (?, ?, ?, ?, ?, 'NEW')";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, m.getFullName());
            ps.setString(2, m.getEmail());
            ps.setString(3, m.getPhone());
            ps.setString(4, m.getSubject());
            ps.setString(5, m.getMessage());

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        int id = rs.getInt(1);
                        m.setMessageId(id);
                        return id;
                    }
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error creating contact message", e);
        }
        return -1;
    }

    public ContactMessage findById(int messageId) {
        String sql = "SELECT cm.*, u.full_name AS replied_by_name "
                   + "FROM contact_messages cm "
                   + "LEFT JOIN users u ON cm.replied_by = u.user_id "
                   + "WHERE cm.message_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, messageId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapMessage(rs);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error finding contact message by id: " + messageId, e);
        }
        return null;
    }

    public List<ContactMessage> listAll(String statusFilter) {
        List<ContactMessage> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT cm.*, u.full_name AS replied_by_name ")
                .append("FROM contact_messages cm ")
                .append("LEFT JOIN users u ON cm.replied_by = u.user_id WHERE 1=1 ");

        List<Object> params = new ArrayList<>();
        if (statusFilter != null && !statusFilter.trim().isEmpty() && !"ALL".equalsIgnoreCase(statusFilter)) {
            sql.append("AND cm.status = ? ");
            params.add(statusFilter.trim());
        }

        sql.append("ORDER BY cm.created_at DESC");

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapMessage(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing contact messages", e);
        }
        return list;
    }

    public boolean reply(int messageId, String replyText, int repliedBy) {
        String sql = "UPDATE contact_messages SET admin_reply = ?, replied_by = ?, replied_at = NOW(), status = 'REPLIED' "
                   + "WHERE message_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, replyText);
            ps.setInt(2, repliedBy);
            ps.setInt(3, messageId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error replying to contact message: " + messageId, e);
            return false;
        }
    }

    public boolean updateStatus(int messageId, String status) {
        String sql = "UPDATE contact_messages SET status = ? WHERE message_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, messageId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error updating contact message status: " + messageId, e);
            return false;
        }
    }

    public int countNew() {
        String sql = "SELECT COUNT(*) FROM contact_messages WHERE status = 'NEW'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error counting new contact messages", e);
        }
        return 0;
    }

    private ContactMessage mapMessage(ResultSet rs) throws SQLException {
        ContactMessage m = new ContactMessage();
        m.setMessageId(rs.getInt("message_id"));
        m.setFullName(rs.getString("full_name"));
        m.setEmail(rs.getString("email"));
        m.setPhone(rs.getString("phone"));
        m.setSubject(rs.getString("subject"));
        m.setMessage(rs.getString("message"));
        m.setStatus(rs.getString("status"));
        m.setAdminReply(rs.getString("admin_reply"));

        int repliedBy = rs.getInt("replied_by");
        if (!rs.wasNull()) {
            m.setRepliedBy(repliedBy);
        }
        m.setRepliedAt(rs.getTimestamp("replied_at"));
        m.setCreatedAt(rs.getTimestamp("created_at"));

        try {
            m.setRepliedByName(rs.getString("replied_by_name"));
        } catch (SQLException ignored) {}

        return m;
    }
}
