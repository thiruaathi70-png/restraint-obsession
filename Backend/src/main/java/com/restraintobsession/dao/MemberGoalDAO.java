package com.restraintobsession.dao;

import com.restraintobsession.config.DBConfig;
import com.restraintobsession.model.MemberGoal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class MemberGoalDAO {

    private static final Logger LOGGER = Logger.getLogger(MemberGoalDAO.class.getName());

    public List<MemberGoal> listByMemberId(long memberId) {
        List<MemberGoal> goals = new ArrayList<>();
        String sql = "SELECT * FROM member_goals WHERE member_id = ? ORDER BY created_at DESC";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    goals.add(mapGoal(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing goals for member: " + memberId, e);
        }
        return goals;
    }

    public MemberGoal getByIdAndMemberId(long goalId, long memberId) {
        String sql = "SELECT * FROM member_goals WHERE goal_id = ? AND member_id = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, goalId);
            ps.setLong(2, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapGoal(rs);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error getting goal " + goalId + " for member " + memberId, e);
        }
        return null;
    }

    public long create(MemberGoal goal) {
        String sql = "INSERT INTO member_goals (member_id, goal_title, description, target_date, status, progress_percentage) "
                   + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, goal.getMemberId());
            ps.setString(2, goal.getGoalTitle());
            ps.setString(3, goal.getDescription());
            ps.setDate(4, goal.getTargetDate());
            ps.setString(5, goal.getStatus() != null ? goal.getStatus() : "NOT_STARTED");
            ps.setInt(6, goal.getProgressPercentage());

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        long generatedId = rs.getLong(1);
                        goal.setGoalId(generatedId);
                        return generatedId;
                    }
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error creating goal for member: " + goal.getMemberId(), e);
        }
        return -1;
    }

    public boolean update(MemberGoal goal) {
        String sql = "UPDATE member_goals SET goal_title = ?, description = ?, target_date = ?, status = ?, progress_percentage = ? "
                   + "WHERE goal_id = ? AND member_id = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, goal.getGoalTitle());
            ps.setString(2, goal.getDescription());
            ps.setDate(3, goal.getTargetDate());
            ps.setString(4, goal.getStatus());
            ps.setInt(5, goal.getProgressPercentage());
            ps.setLong(6, goal.getGoalId());
            ps.setLong(7, goal.getMemberId()); // Strict member isolation

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error updating goal " + goal.getGoalId() + " for member " + goal.getMemberId(), e);
            return false;
        }
    }

    public boolean delete(long goalId, long memberId) {
        String sql = "DELETE FROM member_goals WHERE goal_id = ? AND member_id = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, goalId);
            ps.setLong(2, memberId); // Strict member isolation
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error deleting goal " + goalId + " for member " + memberId, e);
            return false;
        }
    }

    private MemberGoal mapGoal(ResultSet rs) throws SQLException {
        MemberGoal g = new MemberGoal();
        g.setGoalId(rs.getLong("goal_id"));
        g.setMemberId(rs.getLong("member_id"));
        g.setGoalTitle(rs.getString("goal_title"));
        g.setDescription(rs.getString("description"));
        g.setTargetDate(rs.getDate("target_date"));
        g.setStatus(rs.getString("status"));
        g.setProgressPercentage(rs.getInt("progress_percentage"));
        g.setCreatedAt(rs.getTimestamp("created_at"));
        g.setUpdatedAt(rs.getTimestamp("updated_at"));
        return g;
    }
}
