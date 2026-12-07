package com.restraint.dao;

import com.restraint.config.DBConnection;
import com.restraint.model.CounselorAvailability;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class CounselorAvailabilityDAO {

    private static final Logger LOGGER = Logger.getLogger(CounselorAvailabilityDAO.class.getName());

    public List<CounselorAvailability> listByCounselor(int counselorId) {
        List<CounselorAvailability> list = new ArrayList<>();
        String sql = "SELECT * FROM counselor_availability WHERE counselor_id = ? "
                   + "ORDER BY FIELD(day_of_week, 'MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'), start_time ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, counselorId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    CounselorAvailability ca = new CounselorAvailability();
                    ca.setAvailabilityId(rs.getInt("availability_id"));
                    ca.setCounselorId(rs.getInt("counselor_id"));
                    ca.setDayOfWeek(rs.getString("day_of_week"));
                    ca.setStartTime(rs.getTime("start_time"));
                    ca.setEndTime(rs.getTime("end_time"));
                    ca.setSessionDurationMinutes(rs.getInt("session_duration_minutes"));
                    ca.setAvailable(rs.getBoolean("is_available"));
                    ca.setCreatedAt(rs.getTimestamp("created_at"));
                    ca.setUpdatedAt(rs.getTimestamp("updated_at"));
                    list.add(ca);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing availability for counselor: " + counselorId, e);
        }
        return list;
    }

    public boolean create(CounselorAvailability ca) {
        String sql = "INSERT INTO counselor_availability (counselor_id, day_of_week, start_time, end_time, "
                   + "session_duration_minutes, is_available) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, ca.getCounselorId());
            ps.setString(2, ca.getDayOfWeek());
            ps.setTime(3, ca.getStartTime());
            ps.setTime(4, ca.getEndTime());
            ps.setInt(5, ca.getSessionDurationMinutes() > 0 ? ca.getSessionDurationMinutes() : 30);
            ps.setBoolean(6, ca.isAvailable());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error creating counselor availability", e);
            return false;
        }
    }

    public boolean delete(int availabilityId, int counselorId) {
        String sql = "DELETE FROM counselor_availability WHERE availability_id = ? AND counselor_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, availabilityId);
            ps.setInt(2, counselorId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error deleting counselor availability: " + availabilityId, e);
            return false;
        }
    }
}
