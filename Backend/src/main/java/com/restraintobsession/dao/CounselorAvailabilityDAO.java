package com.restraintobsession.dao;

import com.restraintobsession.config.DBConfig;
import com.restraintobsession.model.CounselorAvailability;
import java.sql.*;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.logging.Level;
import java.util.logging.Logger;

public class CounselorAvailabilityDAO {

    private static final Logger LOGGER = Logger.getLogger(CounselorAvailabilityDAO.class.getName());

    public List<CounselorAvailability> listByCounselor(long counselorId) {
        List<CounselorAvailability> list = new ArrayList<>();
        String sql = "SELECT * FROM counselor_availability WHERE counselor_id = ? "
                   + "ORDER BY FIELD(day_of_week, 'MONDAY','TUESDAY','WEDNESDAY','THURSDAY','FRIDAY','SATURDAY','SUNDAY'), start_time ASC";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, counselorId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing counselor availability for user: " + counselorId, e);
        }
        return list;
    }

    public List<CounselorAvailability> listActiveByCounselorAndDay(long counselorId, String dayOfWeek, Connection externalConn) throws SQLException {
        List<CounselorAvailability> list = new ArrayList<>();
        String sql = "SELECT * FROM counselor_availability "
                   + "WHERE counselor_id = ? AND day_of_week = ? AND is_available = 1 "
                   + "ORDER BY start_time ASC";
        boolean isLocal = (externalConn == null);
        Connection conn = isLocal ? DBConfig.getConnection() : externalConn;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, counselorId);
            ps.setString(2, dayOfWeek.toUpperCase());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        } finally {
            if (isLocal && conn != null) {
                try { conn.close(); } catch (SQLException ignored) {}
            }
        }
        return list;
    }

    public Set<LocalTime> generateValidSlotTimes(List<CounselorAvailability> rules) {
        Set<LocalTime> slots = new TreeSet<>();
        if (rules == null) return slots;
        for (CounselorAvailability rule : rules) {
            if (!rule.isAvailable() || rule.getStartTime() == null || rule.getEndTime() == null) {
                continue;
            }
            LocalTime start = rule.getStartTime().toLocalTime();
            LocalTime end = rule.getEndTime().toLocalTime();
            int duration = rule.getSessionDurationMinutes() > 0 ? rule.getSessionDurationMinutes() : 60;
            if (duration < 15) duration = 15;

            LocalTime cursor = start;
            while (!cursor.plusMinutes(duration).isAfter(end)) {
                slots.add(cursor);
                LocalTime next = cursor.plusMinutes(duration);
                if (!next.isAfter(cursor)) {
                    break; // guard against midnight wrap
                }
                cursor = next;
            }
        }
        return slots;
    }

    public boolean hasAnyActiveAvailability(long counselorId) {
        String sql = "SELECT 1 FROM counselor_availability WHERE counselor_id = ? AND is_available = 1 LIMIT 1";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, counselorId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error checking active availability for counselor: " + counselorId, e);
            return false;
        }
    }

    public boolean existsForCounselorAndDay(long counselorId, String dayOfWeek) {
        String sql = "SELECT 1 FROM counselor_availability WHERE counselor_id = ? AND day_of_week = ? LIMIT 1";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, counselorId);
            ps.setString(2, dayOfWeek.toUpperCase());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error checking existing availability for counselor: " + counselorId, e);
            return false;
        }
    }

    public boolean saveWeeklySchedule(long counselorId, List<CounselorAvailability> days) {
        String deleteSql = "DELETE FROM counselor_availability WHERE counselor_id = ?";
        String insertSql = "INSERT INTO counselor_availability (counselor_id, day_of_week, start_time, end_time, session_duration_minutes, is_available) "
                         + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConfig.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement psDel = conn.prepareStatement(deleteSql)) {
                    psDel.setLong(1, counselorId);
                    psDel.executeUpdate();
                }
                if (days != null && !days.isEmpty()) {
                    try (PreparedStatement psIns = conn.prepareStatement(insertSql)) {
                        for (CounselorAvailability ca : days) {
                            psIns.setLong(1, counselorId);
                            psIns.setString(2, ca.getDayOfWeek().toUpperCase());
                            psIns.setTime(3, ca.getStartTime());
                            psIns.setTime(4, ca.getEndTime());
                            psIns.setInt(5, ca.getSessionDurationMinutes() > 0 ? ca.getSessionDurationMinutes() : 60);
                            psIns.setBoolean(6, ca.isAvailable());
                            psIns.addBatch();
                        }
                        psIns.executeBatch();
                    }
                }
                conn.commit();
                return true;
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error saving weekly schedule for counselor: " + counselorId, e);
            return false;
        }
    }

    public long create(CounselorAvailability ca) {
        String sql = "INSERT INTO counselor_availability (counselor_id, day_of_week, start_time, end_time, session_duration_minutes, is_available) "
                   + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, ca.getCounselorId());
            ps.setString(2, ca.getDayOfWeek().toUpperCase());
            ps.setTime(3, ca.getStartTime());
            ps.setTime(4, ca.getEndTime());
            ps.setInt(5, ca.getSessionDurationMinutes() > 0 ? ca.getSessionDurationMinutes() : 60);
            ps.setBoolean(6, ca.isAvailable());
            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        long id = rs.getLong(1);
                        ca.setAvailabilityId(id);
                        return id;
                    }
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error creating counselor availability", e);
        }
        return -1;
    }

    public boolean toggleAvailability(long availabilityId, long counselorId, boolean available) {
        String sql = "UPDATE counselor_availability SET is_available = ? WHERE availability_id = ? AND counselor_id = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, available);
            ps.setLong(2, availabilityId);
            ps.setLong(3, counselorId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error toggling counselor availability: " + availabilityId, e);
            return false;
        }
    }

    public boolean delete(long availabilityId, long counselorId) {
        String sql = "DELETE FROM counselor_availability WHERE availability_id = ? AND counselor_id = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, availabilityId);
            ps.setLong(2, counselorId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error deleting counselor availability: " + availabilityId, e);
            return false;
        }
    }

    public void seedDefaultAvailabilityIfEmpty(long counselorId, Connection externalConn) throws SQLException {
        String checkSql = "SELECT COUNT(*) FROM counselor_availability WHERE counselor_id = ?";
        try (PreparedStatement psCheck = externalConn.prepareStatement(checkSql)) {
            psCheck.setLong(1, counselorId);
            try (ResultSet rs = psCheck.executeQuery()) {
                if (rs.next() && rs.getInt(1) > 0) {
                    return;
                }
            }
        }
        String insertSql = "INSERT INTO counselor_availability (counselor_id, day_of_week, start_time, end_time, session_duration_minutes, is_available) "
                         + "VALUES (?, ?, ?, ?, 60, 1)";
        String[] days = {"MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY"};
        try (PreparedStatement psIns = externalConn.prepareStatement(insertSql)) {
            for (String d : days) {
                psIns.setLong(1, counselorId);
                psIns.setString(2, d);
                psIns.setTime(3, Time.valueOf("09:00:00"));
                psIns.setTime(4, Time.valueOf("18:00:00"));
                psIns.addBatch();
            }
            psIns.executeBatch();
        }
    }

    private CounselorAvailability mapRow(ResultSet rs) throws SQLException {
        CounselorAvailability ca = new CounselorAvailability();
        ca.setAvailabilityId(rs.getLong("availability_id"));
        ca.setCounselorId(rs.getLong("counselor_id"));
        ca.setDayOfWeek(rs.getString("day_of_week"));
        ca.setStartTime(rs.getTime("start_time"));
        ca.setEndTime(rs.getTime("end_time"));
        ca.setSessionDurationMinutes(rs.getInt("session_duration_minutes"));
        ca.setAvailable(rs.getBoolean("is_available"));
        ca.setCreatedAt(rs.getTimestamp("created_at"));
        ca.setUpdatedAt(rs.getTimestamp("updated_at"));
        return ca;
    }
}
