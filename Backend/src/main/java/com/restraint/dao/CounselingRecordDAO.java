package com.restraint.dao;

import com.restraint.config.DBConnection;
import com.restraint.model.CounselingRecord;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class CounselingRecordDAO {

    private static final Logger LOGGER = Logger.getLogger(CounselingRecordDAO.class.getName());

    public CounselingRecord findByAppointmentId(int appointmentId) {
        String sql = "SELECT cr.*, m.full_name AS member_name, c.full_name AS counselor_name, "
                   + "ca.appointment_date "
                   + "FROM counseling_records cr "
                   + "JOIN users m ON cr.member_id = m.user_id "
                   + "JOIN users c ON cr.counselor_id = c.user_id "
                   + "JOIN counseling_appointments ca ON cr.appointment_id = ca.appointment_id "
                   + "WHERE cr.appointment_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, appointmentId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRecord(rs);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error finding record by appointmentId: " + appointmentId, e);
        }
        return null;
    }

    public CounselingRecord findById(int recordId) {
        String sql = "SELECT cr.*, m.full_name AS member_name, c.full_name AS counselor_name, "
                   + "ca.appointment_date "
                   + "FROM counseling_records cr "
                   + "JOIN users m ON cr.member_id = m.user_id "
                   + "JOIN users c ON cr.counselor_id = c.user_id "
                   + "JOIN counseling_appointments ca ON cr.appointment_id = ca.appointment_id "
                   + "WHERE cr.record_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, recordId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRecord(rs);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error finding record by id: " + recordId, e);
        }
        return null;
    }

    public int create(CounselingRecord r) {
        String sql = "INSERT INTO counseling_records (appointment_id, member_id, counselor_id, "
                   + "session_summary, recommendations, follow_up_required, follow_up_date) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, r.getAppointmentId());
            ps.setInt(2, r.getMemberId());
            ps.setInt(3, r.getCounselorId());
            ps.setString(4, r.getSessionSummary());
            ps.setString(5, r.getRecommendations());
            ps.setBoolean(6, r.isFollowUpRequired());
            ps.setDate(7, r.getFollowUpDate());

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        int id = rs.getInt(1);
                        r.setRecordId(id);
                        return id;
                    }
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error creating counseling record", e);
        }
        return -1;
    }

    public boolean update(CounselingRecord r) {
        String sql = "UPDATE counseling_records SET session_summary = ?, recommendations = ?, "
                   + "follow_up_required = ?, follow_up_date = ? "
                   + "WHERE record_id = ? AND counselor_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, r.getSessionSummary());
            ps.setString(2, r.getRecommendations());
            ps.setBoolean(3, r.isFollowUpRequired());
            ps.setDate(4, r.getFollowUpDate());
            ps.setInt(5, r.getRecordId());
            ps.setInt(6, r.getCounselorId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error updating counseling record: " + r.getRecordId(), e);
            return false;
        }
    }

    public List<CounselingRecord> listByCounselor(int counselorId) {
        List<CounselingRecord> list = new ArrayList<>();
        String sql = "SELECT cr.*, m.full_name AS member_name, c.full_name AS counselor_name, "
                   + "ca.appointment_date "
                   + "FROM counseling_records cr "
                   + "JOIN users m ON cr.member_id = m.user_id "
                   + "JOIN users c ON cr.counselor_id = c.user_id "
                   + "JOIN counseling_appointments ca ON cr.appointment_id = ca.appointment_id "
                   + "WHERE cr.counselor_id = ? "
                   + "ORDER BY cr.created_at DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, counselorId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRecord(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing records for counselor: " + counselorId, e);
        }
        return list;
    }

    public List<CounselingRecord> listByMember(int memberId) {
        List<CounselingRecord> list = new ArrayList<>();
        String sql = "SELECT cr.*, m.full_name AS member_name, c.full_name AS counselor_name, "
                   + "ca.appointment_date "
                   + "FROM counseling_records cr "
                   + "JOIN users m ON cr.member_id = m.user_id "
                   + "JOIN users c ON cr.counselor_id = c.user_id "
                   + "JOIN counseling_appointments ca ON cr.appointment_id = ca.appointment_id "
                   + "WHERE cr.member_id = ? "
                   + "ORDER BY cr.created_at DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRecord(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing records for member: " + memberId, e);
        }
        return list;
    }

    private CounselingRecord mapRecord(ResultSet rs) throws SQLException {
        CounselingRecord r = new CounselingRecord();
        r.setRecordId(rs.getInt("record_id"));
        r.setAppointmentId(rs.getInt("appointment_id"));
        r.setMemberId(rs.getInt("member_id"));
        r.setCounselorId(rs.getInt("counselor_id"));
        r.setSessionSummary(rs.getString("session_summary"));
        r.setRecommendations(rs.getString("recommendations"));
        r.setFollowUpRequired(rs.getBoolean("follow_up_required"));
        r.setFollowUpDate(rs.getDate("follow_up_date"));
        r.setCreatedAt(rs.getTimestamp("created_at"));
        r.setUpdatedAt(rs.getTimestamp("updated_at"));

        try {
            r.setMemberName(rs.getString("member_name"));
            r.setCounselorName(rs.getString("counselor_name"));
            r.setAppointmentDate(rs.getDate("appointment_date"));
        } catch (SQLException ignored) {}

        return r;
    }
}
