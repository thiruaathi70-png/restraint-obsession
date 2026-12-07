package com.restraint.dao;

import com.restraint.config.DBConnection;
import com.restraint.model.AppointmentComment;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class AppointmentCommentDAO {

    private static final Logger LOGGER = Logger.getLogger(AppointmentCommentDAO.class.getName());

    public int create(AppointmentComment c) {
        String sql = "INSERT INTO appointment_comments (appointment_id, sender_id, comment_text) VALUES (?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, c.getAppointmentId());
            ps.setInt(2, c.getSenderId());
            ps.setString(3, c.getCommentText());

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        int id = rs.getInt(1);
                        c.setCommentId(id);
                        return id;
                    }
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error creating appointment comment", e);
        }
        return -1;
    }

    public List<AppointmentComment> listByAppointment(int appointmentId) {
        List<AppointmentComment> list = new ArrayList<>();
        String sql = "SELECT ac.*, u.full_name AS sender_name, u.role AS sender_role "
                   + "FROM appointment_comments ac "
                   + "JOIN users u ON ac.sender_id = u.user_id "
                   + "WHERE ac.appointment_id = ? "
                   + "ORDER BY ac.created_at ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, appointmentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    AppointmentComment c = new AppointmentComment();
                    c.setCommentId(rs.getInt("comment_id"));
                    c.setAppointmentId(rs.getInt("appointment_id"));
                    c.setSenderId(rs.getInt("sender_id"));
                    c.setCommentText(rs.getString("comment_text"));
                    c.setCreatedAt(rs.getTimestamp("created_at"));
                    c.setSenderName(rs.getString("sender_name"));
                    c.setSenderRole(rs.getString("sender_role"));
                    list.add(c);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing comments for appointment: " + appointmentId, e);
        }
        return list;
    }

    public List<AppointmentComment> listByUser(int userId, int limit) {
        List<AppointmentComment> list = new ArrayList<>();
        String sql = "SELECT ac.*, u.full_name AS sender_name, u.role AS sender_role, "
                   + "a.reason AS appointment_reason "
                   + "FROM appointment_comments ac "
                   + "JOIN users u ON ac.sender_id = u.user_id "
                   + "LEFT JOIN counseling_appointments a ON ac.appointment_id = a.appointment_id "
                   + "WHERE ac.sender_id = ? "
                   + "ORDER BY ac.created_at DESC LIMIT ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    AppointmentComment c = new AppointmentComment();
                    c.setCommentId(rs.getInt("comment_id"));
                    c.setAppointmentId(rs.getInt("appointment_id"));
                    c.setSenderId(rs.getInt("sender_id"));
                    c.setCommentText(rs.getString("comment_text"));
                    c.setCreatedAt(rs.getTimestamp("created_at"));
                    c.setSenderName(rs.getString("sender_name"));
                    c.setSenderRole(rs.getString("sender_role"));
                    list.add(c);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing comments by user: " + userId, e);
        }
        return list;
    }

    public int countByUser(int userId) {
        String sql = "SELECT COUNT(*) FROM appointment_comments WHERE sender_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error counting comments by user: " + userId, e);
        }
        return 0;
    }
}
