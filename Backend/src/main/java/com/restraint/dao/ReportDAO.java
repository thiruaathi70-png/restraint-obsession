package com.restraint.dao;

import com.restraint.config.DBConnection;
import java.sql.*;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

public class ReportDAO {

    private static final Logger LOGGER = Logger.getLogger(ReportDAO.class.getName());

    public Map<String, Integer> getUserCountsByRole() {
        Map<String, Integer> map = new LinkedHashMap<>();
        String sql = "SELECT role, COUNT(*) AS cnt FROM users GROUP BY role";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getString("role"), rs.getInt("cnt"));
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error getting user counts by role", e);
        }
        return map;
    }

    public Map<String, Integer> getCounselorApprovalSummary() {
        Map<String, Integer> map = new LinkedHashMap<>();
        String sql = "SELECT verification_status, COUNT(*) AS cnt FROM counselor_profiles GROUP BY verification_status";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getString("verification_status"), rs.getInt("cnt"));
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error getting counselor approval summary", e);
        }
        return map;
    }

    public Map<String, Integer> getAppointmentStatusSummary() {
        Map<String, Integer> map = new LinkedHashMap<>();
        String sql = "SELECT status, COUNT(*) AS cnt FROM counseling_appointments GROUP BY status";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getString("status"), rs.getInt("cnt"));
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error getting appointment status summary", e);
        }
        return map;
    }

    public Map<String, Integer> getAppointmentsByMonth() {
        Map<String, Integer> map = new LinkedHashMap<>();
        String sql = "SELECT DATE_FORMAT(appointment_date, '%b %Y') AS month_label, COUNT(*) AS cnt "
                   + "FROM counseling_appointments "
                   + "GROUP BY DATE_FORMAT(appointment_date, '%Y-%m'), month_label "
                   + "ORDER BY DATE_FORMAT(appointment_date, '%Y-%m') DESC LIMIT 6";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getString("month_label"), rs.getInt("cnt"));
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error getting appointments by month", e);
        }
        return map;
    }

    public Map<String, Integer> getFeedbackStatusSummary() {
        Map<String, Integer> map = new LinkedHashMap<>();
        String sql = "SELECT status, COUNT(*) AS cnt FROM feedback GROUP BY status";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getString("status"), rs.getInt("cnt"));
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error getting feedback status summary", e);
        }
        return map;
    }

    public int getPublishedArticlesCount() {
        String sql = "SELECT COUNT(*) FROM awareness_articles WHERE status = 'PUBLISHED'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error getting published articles count", e);
        }
        return 0;
    }

    public int getTotalSupportGroupMemberships() {
        String sql = "SELECT COUNT(*) FROM group_members WHERE membership_status = 'ACTIVE'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error getting support group memberships count", e);
        }
        return 0;
    }
}
