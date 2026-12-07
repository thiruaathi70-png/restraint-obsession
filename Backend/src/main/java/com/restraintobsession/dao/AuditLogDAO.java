package com.restraintobsession.dao;

import com.restraintobsession.config.DBConfig;
import com.restraintobsession.model.AuditLog;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class AuditLogDAO {

    private static final Logger LOGGER = Logger.getLogger(AuditLogDAO.class.getName());

    public void log(Long actorUserId, String action, String entityType, Long entityId, String details, String ipAddress) {
        String sql = "INSERT INTO audit_logs (actor_user_id, action, entity_type, entity_id, details, ip_address) "
                   + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (actorUserId != null) {
                ps.setLong(1, actorUserId);
            } else {
                ps.setNull(1, Types.BIGINT);
            }
            ps.setString(2, action);
            ps.setString(3, entityType);
            if (entityId != null) {
                ps.setLong(4, entityId);
            } else {
                ps.setNull(4, Types.BIGINT);
            }
            ps.setString(5, details);
            ps.setString(6, ipAddress);

            ps.executeUpdate();
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Failed to record audit log: " + action, e);
        }
    }

    public List<AuditLog> listRecent(int limit) {
        List<AuditLog> list = new ArrayList<>();
        String sql = "SELECT * FROM audit_logs ORDER BY created_at DESC LIMIT ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    AuditLog l = new AuditLog();
                    l.setAuditId(rs.getLong("audit_id"));
                    l.setActorUserId(rs.getObject("actor_user_id") != null ? rs.getLong("actor_user_id") : null);
                    l.setAction(rs.getString("action"));
                    l.setEntityType(rs.getString("entity_type"));
                    l.setEntityId(rs.getObject("entity_id") != null ? rs.getLong("entity_id") : null);
                    l.setDetails(rs.getString("details"));
                    l.setIpAddress(rs.getString("ip_address"));
                    l.setCreatedAt(rs.getTimestamp("created_at"));
                    list.add(l);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing recent audit logs", e);
        }
        return list;
    }

    public List<AuditLog> listByUser(long userId, int limit) {
        List<AuditLog> list = new ArrayList<>();
        String sql = "SELECT * FROM audit_logs WHERE actor_user_id = ? ORDER BY created_at DESC LIMIT ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    AuditLog l = new AuditLog();
                    l.setAuditId(rs.getLong("audit_id"));
                    l.setActorUserId(rs.getLong("actor_user_id"));
                    l.setAction(rs.getString("action"));
                    l.setEntityType(rs.getString("entity_type"));
                    l.setEntityId(rs.getObject("entity_id") != null ? rs.getLong("entity_id") : null);
                    l.setDetails(rs.getString("details"));
                    l.setIpAddress(rs.getString("ip_address"));
                    l.setCreatedAt(rs.getTimestamp("created_at"));
                    list.add(l);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing user audit logs for user: " + userId, e);
        }
        return list;
    }

    public int countByUser(long userId) {
        String sql = "SELECT COUNT(*) FROM audit_logs WHERE actor_user_id = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error counting user audit logs: " + userId, e);
        }
        return 0;
    }
}
