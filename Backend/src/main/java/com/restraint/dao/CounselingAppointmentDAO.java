package com.restraint.dao;

import com.restraint.config.DBConnection;
import com.restraint.model.CounselingAppointment;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class CounselingAppointmentDAO {

    private static final Logger LOGGER = Logger.getLogger(CounselingAppointmentDAO.class.getName());

    public CounselingAppointment findById(int appointmentId) {
        String sql = "SELECT a.*, "
                   + "m.full_name AS member_name, m.email AS member_email, m.phone AS member_phone, "
                   + "c.full_name AS counselor_name, c.email AS counselor_email, "
                   + "cp.specialization AS counselor_specialization "
                   + "FROM counseling_appointments a "
                   + "JOIN users m ON a.member_id = m.user_id "
                   + "LEFT JOIN users c ON a.counselor_id = c.user_id "
                   + "LEFT JOIN counselor_profiles cp ON a.counselor_id = cp.user_id "
                   + "WHERE a.appointment_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, appointmentId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapAppointment(rs);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error finding appointment by id: " + appointmentId, e);
        }
        return null;
    }

    public int create(CounselingAppointment a) {
        String sql = "INSERT INTO counseling_appointments (member_id, counselor_id, appointment_date, "
                   + "appointment_time, counseling_type, reason, status) VALUES (?, ?, ?, ?, ?, ?, 'PENDING')";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, a.getMemberId());
            if (a.getCounselorId() != null) {
                ps.setInt(2, a.getCounselorId());
            } else {
                ps.setNull(2, Types.INTEGER);
            }
            ps.setDate(3, a.getAppointmentDate());
            ps.setTime(4, a.getAppointmentTime());
            ps.setString(5, a.getCounselingType() != null ? a.getCounselingType() : "ONLINE");
            ps.setString(6, a.getReason());

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        int id = rs.getInt(1);
                        a.setAppointmentId(id);
                        return id;
                    }
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error creating counseling appointment", e);
        }
        return -1;
    }

    public boolean isSlotTaken(int counselorId, Date date, Time time, Integer excludeAppointmentId) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM counseling_appointments ")
                .append("WHERE counselor_id = ? AND appointment_date = ? AND appointment_time = ? ")
                .append("AND status IN ('PENDING', 'APPROVED') ");
        if (excludeAppointmentId != null) {
            sql.append("AND appointment_id != ? ");
        }

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            ps.setInt(1, counselorId);
            ps.setDate(2, date);
            ps.setTime(3, time);
            if (excludeAppointmentId != null) {
                ps.setInt(4, excludeAppointmentId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error checking slot conflict", e);
        }
        return false;
    }

    public List<CounselingAppointment> listByMember(int memberId) {
        List<CounselingAppointment> list = new ArrayList<>();
        String sql = "SELECT a.*, "
                   + "m.full_name AS member_name, m.email AS member_email, m.phone AS member_phone, "
                   + "c.full_name AS counselor_name, c.email AS counselor_email, "
                   + "cp.specialization AS counselor_specialization "
                   + "FROM counseling_appointments a "
                   + "JOIN users m ON a.member_id = m.user_id "
                   + "LEFT JOIN users c ON a.counselor_id = c.user_id "
                   + "LEFT JOIN counselor_profiles cp ON a.counselor_id = cp.user_id "
                   + "WHERE a.member_id = ? "
                   + "ORDER BY a.appointment_date DESC, a.appointment_time DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapAppointment(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing member appointments: " + memberId, e);
        }
        return list;
    }

    public List<CounselingAppointment> listByCounselor(int counselorId, String statusFilter) {
        List<CounselingAppointment> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT a.*, ")
                .append("m.full_name AS member_name, m.email AS member_email, m.phone AS member_phone, ")
                .append("c.full_name AS counselor_name, c.email AS counselor_email, ")
                .append("cp.specialization AS counselor_specialization ")
                .append("FROM counseling_appointments a ")
                .append("JOIN users m ON a.member_id = m.user_id ")
                .append("LEFT JOIN users c ON a.counselor_id = c.user_id ")
                .append("LEFT JOIN counselor_profiles cp ON a.counselor_id = cp.user_id ")
                .append("WHERE a.counselor_id = ? ");

        List<Object> params = new ArrayList<>();
        params.add(counselorId);

        if (statusFilter != null && !statusFilter.trim().isEmpty() && !"ALL".equalsIgnoreCase(statusFilter)) {
            sql.append("AND a.status = ? ");
            params.add(statusFilter.trim());
        }

        sql.append("ORDER BY a.appointment_date DESC, a.appointment_time DESC");

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapAppointment(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing counselor appointments: " + counselorId, e);
        }
        return list;
    }

    public List<CounselingAppointment> listAll(String search, String statusFilter, int offset, int limit) {
        List<CounselingAppointment> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT a.*, ")
                .append("m.full_name AS member_name, m.email AS member_email, m.phone AS member_phone, ")
                .append("c.full_name AS counselor_name, c.email AS counselor_email, ")
                .append("cp.specialization AS counselor_specialization ")
                .append("FROM counseling_appointments a ")
                .append("JOIN users m ON a.member_id = m.user_id ")
                .append("LEFT JOIN users c ON a.counselor_id = c.user_id ")
                .append("LEFT JOIN counselor_profiles cp ON a.counselor_id = cp.user_id WHERE 1=1 ");

        List<Object> params = new ArrayList<>();

        if (search != null && !search.trim().isEmpty()) {
            sql.append("AND (m.full_name LIKE ? OR c.full_name LIKE ? OR a.reason LIKE ?) ");
            String term = "%" + search.trim() + "%";
            params.add(term);
            params.add(term);
            params.add(term);
        }
        if (statusFilter != null && !statusFilter.trim().isEmpty() && !"ALL".equalsIgnoreCase(statusFilter)) {
            sql.append("AND a.status = ? ");
            params.add(statusFilter.trim());
        }

        sql.append("ORDER BY a.appointment_date DESC, a.appointment_time DESC LIMIT ? OFFSET ?");
        params.add(limit > 0 ? limit : 20);
        params.add(offset >= 0 ? offset : 0);

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapAppointment(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing all appointments", e);
        }
        return list;
    }

    public boolean updateStatus(int appointmentId, String status) {
        String sql = "UPDATE counseling_appointments SET status = ? WHERE appointment_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, appointmentId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error updating appointment status: " + appointmentId, e);
            return false;
        }
    }

    public boolean updateMeetingLink(int appointmentId, String meetingLink) {
        String sql = "UPDATE counseling_appointments SET meeting_link = ? WHERE appointment_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, meetingLink);
            ps.setInt(2, appointmentId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error updating meeting link for appointment: " + appointmentId, e);
            return false;
        }
    }

    public boolean updateCounselorNotes(int appointmentId, String notes) {
        String sql = "UPDATE counseling_appointments SET counselor_notes = ? WHERE appointment_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, notes);
            ps.setInt(2, appointmentId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error updating counselor notes for appointment: " + appointmentId, e);
            return false;
        }
    }

    public int countPending() {
        return countByStatus("PENDING");
    }

    public int countTotalAppointments() {
        String sql = "SELECT COUNT(*) FROM counseling_appointments";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error counting total appointments", e);
        }
        return 0;
    }

    public int countTotalByMember(int memberId) {
        String sql = "SELECT COUNT(*) FROM counseling_appointments WHERE member_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error counting total member appointments", e);
        }
        return 0;
    }

    public int countUpcomingByMember(int memberId) {
        String sql = "SELECT COUNT(*) FROM counseling_appointments WHERE member_id = ? "
                   + "AND status IN ('APPROVED', 'CONFIRMED') AND appointment_date >= CURRENT_DATE()";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error counting member upcoming appointments", e);
        }
        return 0;
    }

    public int countCompletedByMember(int memberId) {
        String sql = "SELECT COUNT(*) FROM counseling_appointments WHERE member_id = ? AND status = 'COMPLETED'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error counting completed member appointments", e);
        }
        return 0;
    }

    public CounselingAppointment getNextUpcomingByMember(int memberId) {
        String sql = "SELECT a.*, "
                   + "m.full_name AS member_name, m.email AS member_email, m.phone AS member_phone, "
                   + "c.full_name AS counselor_name, c.email AS counselor_email, "
                   + "cp.specialization AS counselor_specialization "
                   + "FROM counseling_appointments a "
                   + "JOIN users m ON a.member_id = m.user_id "
                   + "LEFT JOIN users c ON a.counselor_id = c.user_id "
                   + "LEFT JOIN counselor_profiles cp ON a.counselor_id = cp.user_id "
                   + "WHERE a.member_id = ? AND a.status IN ('APPROVED', 'CONFIRMED', 'PENDING') "
                   + "AND (a.appointment_date > CURRENT_DATE() OR (a.appointment_date = CURRENT_DATE() AND a.appointment_time >= CURRENT_TIME())) "
                   + "ORDER BY a.appointment_date ASC, a.appointment_time ASC LIMIT 1";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapAppointment(rs);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error getting next upcoming appointment for member: " + memberId, e);
        }
        return null;
    }

    public int countPendingByMember(int memberId) {
        String sql = "SELECT COUNT(*) FROM counseling_appointments WHERE member_id = ? AND status = 'PENDING'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error counting member pending appointments", e);
        }
        return 0;
    }

    public int countUpcomingByCounselor(int counselorId) {
        String sql = "SELECT COUNT(*) FROM counseling_appointments WHERE counselor_id = ? "
                   + "AND status = 'APPROVED' AND appointment_date >= CURRENT_DATE()";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, counselorId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error counting counselor upcoming appointments", e);
        }
        return 0;
    }

    public int countPendingByCounselor(int counselorId) {
        String sql = "SELECT COUNT(*) FROM counseling_appointments WHERE counselor_id = ? AND status = 'PENDING'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, counselorId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error counting counselor pending appointments", e);
        }
        return 0;
    }

    public int countCompletedByCounselor(int counselorId) {
        String sql = "SELECT COUNT(*) FROM counseling_appointments WHERE counselor_id = ? AND status = 'COMPLETED'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, counselorId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error counting counselor completed appointments", e);
        }
        return 0;
    }

    private int countByStatus(String status) {
        String sql = "SELECT COUNT(*) FROM counseling_appointments WHERE status = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error counting appointments by status: " + status, e);
        }
        return 0;
    }

    private CounselingAppointment mapAppointment(ResultSet rs) throws SQLException {
        CounselingAppointment a = new CounselingAppointment();
        a.setAppointmentId(rs.getInt("appointment_id"));
        a.setMemberId(rs.getInt("member_id"));

        int counselorId = rs.getInt("counselor_id");
        if (!rs.wasNull()) {
            a.setCounselorId(counselorId);
        }
        a.setAppointmentDate(rs.getDate("appointment_date"));
        a.setAppointmentTime(rs.getTime("appointment_time"));
        a.setCounselingType(rs.getString("counseling_type"));
        a.setReason(rs.getString("reason"));
        a.setMeetingLink(rs.getString("meeting_link"));
        a.setCounselorNotes(rs.getString("counselor_notes"));
        a.setStatus(rs.getString("status"));
        a.setCreatedAt(rs.getTimestamp("created_at"));
        a.setUpdatedAt(rs.getTimestamp("updated_at"));

        try {
            a.setMemberName(rs.getString("member_name"));
            a.setMemberEmail(rs.getString("member_email"));
            a.setMemberPhone(rs.getString("member_phone"));
        } catch (SQLException ignored) {}

        try {
            a.setCounselorName(rs.getString("counselor_name"));
            a.setCounselorEmail(rs.getString("counselor_email"));
            a.setCounselorSpecialization(rs.getString("counselor_specialization"));
        } catch (SQLException ignored) {}

        return a;
    }
}
