package com.restraint.dao;

import com.restraint.config.DBConnection;
import com.restraint.model.SupportGroup;
import com.restraint.model.SupportGroupMember;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class SupportGroupDAO {

    private static final Logger LOGGER = Logger.getLogger(SupportGroupDAO.class.getName());

    public SupportGroup findById(int groupId, Integer currentUserId) {
        String sql = "SELECT sg.*, u.full_name AS creator_name, "
                   + "(SELECT COUNT(*) FROM support_group_members sgm WHERE sgm.group_id = sg.group_id AND sgm.membership_status = 'JOINED') AS current_member_count, "
                   + (currentUserId != null ? "(SELECT sgm.membership_status FROM support_group_members sgm WHERE sgm.group_id = sg.group_id AND sgm.user_id = ?) " : "NULL ")
                   + "AS user_membership_status "
                   + "FROM support_groups sg "
                   + "LEFT JOIN users u ON sg.created_by = u.user_id "
                   + "WHERE sg.group_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            int idx = 1;
            if (currentUserId != null) {
                ps.setInt(idx++, currentUserId);
            }
            ps.setInt(idx, groupId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapGroup(rs);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error finding support group by id: " + groupId, e);
        }
        return null;
    }

    public List<SupportGroup> listActive(String search, String category, Integer currentUserId) {
        List<SupportGroup> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT sg.*, u.full_name AS creator_name, ")
                .append("(SELECT COUNT(*) FROM support_group_members sgm WHERE sgm.group_id = sg.group_id AND sgm.membership_status = 'JOINED') AS current_member_count, ")
                .append(currentUserId != null ? "(SELECT sgm.membership_status FROM support_group_members sgm WHERE sgm.group_id = sg.group_id AND sgm.user_id = ?) " : "NULL ")
                .append("AS user_membership_status ")
                .append("FROM support_groups sg ")
                .append("LEFT JOIN users u ON sg.created_by = u.user_id ")
                .append("WHERE sg.status = 'ACTIVE' ");

        List<Object> params = new ArrayList<>();
        if (currentUserId != null) {
            params.add(currentUserId);
        }

        if (search != null && !search.trim().isEmpty()) {
            sql.append("AND (sg.group_name LIKE ? OR sg.description LIKE ?) ");
            String term = "%" + search.trim() + "%";
            params.add(term);
            params.add(term);
        }
        if (category != null && !category.trim().isEmpty() && !"ALL".equalsIgnoreCase(category)) {
            sql.append("AND sg.category = ? ");
            params.add(category.trim());
        }

        sql.append("ORDER BY sg.created_at DESC");

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapGroup(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing active support groups", e);
        }
        return list;
    }

    public List<SupportGroup> listAll(String search, String status) {
        List<SupportGroup> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT sg.*, u.full_name AS creator_name, ")
                .append("(SELECT COUNT(*) FROM support_group_members sgm WHERE sgm.group_id = sg.group_id AND sgm.membership_status = 'JOINED') AS current_member_count, ")
                .append("NULL AS user_membership_status ")
                .append("FROM support_groups sg ")
                .append("LEFT JOIN users u ON sg.created_by = u.user_id WHERE 1=1 ");

        List<Object> params = new ArrayList<>();

        if (search != null && !search.trim().isEmpty()) {
            sql.append("AND (sg.group_name LIKE ? OR sg.category LIKE ?) ");
            String term = "%" + search.trim() + "%";
            params.add(term);
            params.add(term);
        }
        if (status != null && !status.trim().isEmpty() && !"ALL".equalsIgnoreCase(status)) {
            sql.append("AND sg.status = ? ");
            params.add(status.trim());
        }

        sql.append("ORDER BY sg.created_at DESC");

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapGroup(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing all support groups", e);
        }
        return list;
    }

    public int create(SupportGroup g) {
        String sql = "INSERT INTO support_groups (group_name, category, description, created_by, "
                   + "meeting_type, meeting_details, max_members, status) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, g.getGroupName());
            ps.setString(2, g.getCategory());
            ps.setString(3, g.getDescription());
            if (g.getCreatedBy() != null) {
                ps.setInt(4, g.getCreatedBy());
            } else {
                ps.setNull(4, Types.INTEGER);
            }
            ps.setString(5, g.getMeetingType() != null ? g.getMeetingType() : "ONLINE");
            ps.setString(6, g.getMeetingDetails());
            ps.setInt(7, g.getMaxMembers() > 0 ? g.getMaxMembers() : 50);
            ps.setString(8, g.getStatus() != null ? g.getStatus() : "ACTIVE");

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        int id = rs.getInt(1);
                        g.setGroupId(id);
                        return id;
                    }
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error creating support group", e);
        }
        return -1;
    }

    public boolean update(SupportGroup g) {
        String sql = "UPDATE support_groups SET group_name = ?, category = ?, description = ?, "
                   + "meeting_type = ?, meeting_details = ?, max_members = ?, status = ? WHERE group_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, g.getGroupName());
            ps.setString(2, g.getCategory());
            ps.setString(3, g.getDescription());
            ps.setString(4, g.getMeetingType());
            ps.setString(5, g.getMeetingDetails());
            ps.setInt(6, g.getMaxMembers());
            ps.setString(7, g.getStatus());
            ps.setInt(8, g.getGroupId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error updating support group: " + g.getGroupId(), e);
            return false;
        }
    }

    public boolean updateStatus(int groupId, String status) {
        String sql = "UPDATE support_groups SET status = ? WHERE group_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, groupId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error updating group status: " + groupId, e);
            return false;
        }
    }

    public boolean joinGroup(int groupId, int userId) {
        // First check max capacity
        SupportGroup g = findById(groupId, userId);
        if (g == null || !g.isActive()) {
            return false;
        }
        if (g.isFull()) {
            return false;
        }

        String sql = "INSERT INTO support_group_members (group_id, user_id, membership_status, joined_at) "
                   + "VALUES (?, ?, 'JOINED', NOW()) "
                   + "ON DUPLICATE KEY UPDATE membership_status = 'JOINED', joined_at = NOW()";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, groupId);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error joining support group: " + groupId + " by user: " + userId, e);
            return false;
        }
    }

    public boolean leaveGroup(int groupId, int userId) {
        String sql = "UPDATE support_group_members SET membership_status = 'LEFT' "
                   + "WHERE group_id = ? AND user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, groupId);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error leaving support group: " + groupId + " by user: " + userId, e);
            return false;
        }
    }

    public List<SupportGroupMember> listGroupMembers(int groupId) {
        List<SupportGroupMember> list = new ArrayList<>();
        String sql = "SELECT sgm.*, u.full_name AS member_name, u.email AS member_email, sg.group_name "
                   + "FROM support_group_members sgm "
                   + "JOIN users u ON sgm.user_id = u.user_id "
                   + "JOIN support_groups sg ON sgm.group_id = sg.group_id "
                   + "WHERE sgm.group_id = ? AND sgm.membership_status = 'JOINED' "
                   + "ORDER BY sgm.joined_at ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, groupId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    SupportGroupMember m = new SupportGroupMember();
                    m.setMembershipId(rs.getInt("membership_id"));
                    m.setGroupId(rs.getInt("group_id"));
                    m.setUserId(rs.getInt("user_id"));
                    m.setJoinedAt(rs.getTimestamp("joined_at"));
                    m.setMembershipStatus(rs.getString("membership_status"));
                    m.setMemberName(rs.getString("member_name"));
                    m.setMemberEmail(rs.getString("member_email"));
                    m.setGroupName(rs.getString("group_name"));
                    list.add(m);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing group members for: " + groupId, e);
        }
        return list;
    }

    public int countActiveGroups() {
        String sql = "SELECT COUNT(*) FROM support_groups WHERE status = 'ACTIVE'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error counting active support groups", e);
        }
        return 0;
    }

    private SupportGroup mapGroup(ResultSet rs) throws SQLException {
        SupportGroup g = new SupportGroup();
        g.setGroupId(rs.getInt("group_id"));
        g.setGroupName(rs.getString("group_name"));
        g.setCategory(rs.getString("category"));
        g.setDescription(rs.getString("description"));

        int createdBy = rs.getInt("created_by");
        if (!rs.wasNull()) {
            g.setCreatedBy(createdBy);
        }
        g.setMeetingType(rs.getString("meeting_type"));
        g.setMeetingDetails(rs.getString("meeting_details"));
        g.setMaxMembers(rs.getInt("max_members"));
        g.setStatus(rs.getString("status"));
        g.setCreatedAt(rs.getTimestamp("created_at"));
        g.setUpdatedAt(rs.getTimestamp("updated_at"));

        try {
            g.setCurrentMemberCount(rs.getInt("current_member_count"));
        } catch (SQLException ignored) {}
        try {
            g.setCreatorName(rs.getString("creator_name"));
        } catch (SQLException ignored) {}
        try {
            g.setUserMembershipStatus(rs.getString("user_membership_status"));
        } catch (SQLException ignored) {}

        return g;
    }
}
