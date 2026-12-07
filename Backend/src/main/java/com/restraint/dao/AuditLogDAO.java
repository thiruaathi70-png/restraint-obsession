package com.restraint.dao;

import com.restraint.config.DBConnection;
import com.restraint.model.AuditLog;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class AuditLogDAO {

    private static final Logger LOGGER = Logger.getLogger(AuditLogDAO.class.getName());

    public void log(Integer userId, String action, String entityType, Integer entityId, String details, String ipAddress) {
        String sql = "INSERT INTO audit_logs (user_id, action, entity_type, entity_id, details, ip_address) "
                   + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (userId != null) {
                ps.setInt(1, userId);
            } else {
                ps.setNull(1, Types.INTEGER);
            }
            ps.setString(2, action);
            ps.setString(3, entityType);
            if (entityId != null) {
                ps.setInt(4, entityId);
            } else {
                ps.setNull(4, Types.INTEGER);
            }
            ps.setString(5, details);
            ps.setString(6, ipAddress);
            ps.executeUpdate();
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "Error writing audit log: " + action, e);
        }
    }

    public List<AuditLog> listRecent(int limit) {
        List<AuditLog> list = new ArrayList<>();
        String sql = "SELECT al.*, u.full_name AS user_name, u.role AS user_role "
                   + "FROM audit_logs al "
                   + "LEFT JOIN users u ON al.user_id = u.user_id "
                   + "ORDER BY al.created_at DESC LIMIT ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit > 0 ? limit : 50);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    AuditLog log = new AuditLog();
                    log.setLogId(rs.getLong("log_id"));

                    int uid = rs.getInt("user_id");
                    if (!rs.wasNull()) {
                        log.setUserId(uid);
                    }
                    log.setAction(rs.getString("action"));
                    log.setEntityType(rs.getString("entity_type"));

                    int eid = rs.getInt("entity_id");
                    if (!rs.wasNull()) {
                        log.setEntityId(eid);
                    }
                    log.setDetails(rs.getString("details"));
                    log.setIpAddress(rs.getString("ip_address"));
                    log.setCreatedAt(rs.getTimestamp("created_at"));
                    log.setUserName(rs.getString("user_name"));
                    log.setUserRole(rs.getString("user_role"));
                    list.add(log);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing recent audit logs", e);
        }
        return list;
    }
}
