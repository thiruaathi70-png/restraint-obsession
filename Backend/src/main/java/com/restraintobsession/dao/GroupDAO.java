package com.restraintobsession.dao;

import com.restraintobsession.config.DBConfig;
import com.restraintobsession.model.Group;
import com.restraintobsession.model.GroupJoinRequest;
import com.restraintobsession.model.GroupMember;
import com.restraintobsession.model.GroupMessage;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

public class GroupDAO {

    private static final Logger LOGGER = Logger.getLogger(GroupDAO.class.getName());
    private final NotificationDAO notificationDAO = new NotificationDAO();

    // =========================================================================
    // GROUP CRUD
    // =========================================================================

    public long createGroup(Group g) {
        String sql = "INSERT INTO `groups` (group_name, group_description, group_image, category, created_by, "
                   + "assigned_counselor_id, visibility, join_approval_required, group_status) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, g.getGroupName());
            ps.setString(2, g.getGroupDescription());
            ps.setString(3, g.getGroupImage());
            ps.setString(4, g.getCategory() != null ? g.getCategory() : "General Recovery");
            ps.setLong(5, g.getCreatedBy());
            if (g.getAssignedCounselorId() != null && g.getAssignedCounselorId() > 0) {
                ps.setLong(6, g.getAssignedCounselorId());
            } else {
                ps.setNull(6, Types.BIGINT);
            }
            ps.setString(7, g.getVisibility() != null ? g.getVisibility() : "PUBLIC");
            ps.setBoolean(8, g.isJoinApprovalRequired());
            ps.setString(9, g.getGroupStatus() != null ? g.getGroupStatus() : "ACTIVE");

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        long groupId = rs.getLong(1);
                        g.setGroupId(groupId);

                        // Automatically add Admin creator as ADMIN in group_members
                        addOrUpdateMember(conn, groupId, g.getCreatedBy(), "ADMIN", "ACTIVE");

                        // If counselor is assigned, add counselor to group_members and send notification
                        if (g.getAssignedCounselorId() != null && g.getAssignedCounselorId() > 0) {
                            addOrUpdateMember(conn, groupId, g.getAssignedCounselorId(), "COUNSELOR", "ACTIVE");
                            notificationDAO.createNotification(
                                g.getAssignedCounselorId(),
                                "New Group Assignment",
                                "Admin assigned you as moderator to the support group \"" + g.getGroupName() + "\".",
                                "GROUP_ASSIGNED",
                                groupId,
                                null,
                                "support-groups.html"
                            );
                        }

                        return groupId;
                    }
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error creating group: " + g.getGroupName(), e);
        }
        return -1;
    }

    public boolean updateGroup(Group g) {
        String sql = "UPDATE `groups` SET group_name = ?, group_description = ?, group_image = ?, category = ?, "
                   + "assigned_counselor_id = ?, visibility = ?, join_approval_required = ?, group_status = ? "
                   + "WHERE group_id = ?";
        try (Connection conn = DBConfig.getConnection()) {
            Long oldCounselorId = null;
            String selectOld = "SELECT assigned_counselor_id FROM `groups` WHERE group_id = ?";
            try (PreparedStatement psOld = conn.prepareStatement(selectOld)) {
                psOld.setLong(1, g.getGroupId());
                try (ResultSet rsOld = psOld.executeQuery()) {
                    if (rsOld.next() && rsOld.getObject(1) != null) {
                        oldCounselorId = rsOld.getLong(1);
                    }
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, g.getGroupName());
                ps.setString(2, g.getGroupDescription());
                ps.setString(3, g.getGroupImage());
                ps.setString(4, g.getCategory());
                if (g.getAssignedCounselorId() != null && g.getAssignedCounselorId() > 0) {
                    ps.setLong(5, g.getAssignedCounselorId());
                } else {
                    ps.setNull(5, Types.BIGINT);
                }
                ps.setString(6, g.getVisibility());
                ps.setBoolean(7, g.isJoinApprovalRequired());
                ps.setString(8, g.getGroupStatus());
                ps.setLong(9, g.getGroupId());

                boolean ok = ps.executeUpdate() > 0;
                if (ok && oldCounselorId != null && !oldCounselorId.equals(g.getAssignedCounselorId())) {
                    String removeOldSql = "UPDATE group_members SET membership_status = 'REMOVED' "
                                        + "WHERE group_id = ? AND user_id = ? AND member_role = 'COUNSELOR'";
                    try (PreparedStatement psRem = conn.prepareStatement(removeOldSql)) {
                        psRem.setLong(1, g.getGroupId());
                        psRem.setLong(2, oldCounselorId);
                        psRem.executeUpdate();
                    }
                }
                if (ok && g.getAssignedCounselorId() != null && !g.getAssignedCounselorId().equals(oldCounselorId)) {
                    addOrUpdateMember(conn, g.getGroupId(), g.getAssignedCounselorId(), "COUNSELOR", "ACTIVE");
                    notificationDAO.createNotification(
                        g.getAssignedCounselorId(),
                        "New Group Assignment",
                        "Admin assigned you as moderator to the support group \"" + g.getGroupName() + "\".",
                        "GROUP_ASSIGNED",
                        g.getGroupId(),
                        null,
                        "support-groups.html"
                    );
                }
                return ok;
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error updating group: " + g.getGroupId(), e);
            return false;
        }
    }

    public boolean archiveOrDeleteGroup(long groupId, boolean permanent) {
        if (!permanent) {
            String sql = "UPDATE `groups` SET group_status = 'ARCHIVED' WHERE group_id = ?";
            try (Connection conn = DBConfig.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, groupId);
                return ps.executeUpdate() > 0;
            } catch (SQLException e) {
                LOGGER.log(Level.SEVERE, "Error archiving group: " + groupId, e);
                return false;
            }
        }
        try (Connection conn = DBConfig.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement("UPDATE notifications SET related_group_id = NULL WHERE related_group_id = ?")) {
                    ps.setLong(1, groupId);
                    ps.executeUpdate();
                }
                for (String childSql : new String[]{
                        "DELETE FROM group_messages WHERE group_id = ?",
                        "DELETE FROM group_join_requests WHERE group_id = ?",
                        "DELETE FROM group_members WHERE group_id = ?"}) {
                    try (PreparedStatement ps = conn.prepareStatement(childSql)) {
                        ps.setLong(1, groupId);
                        ps.executeUpdate();
                    }
                }
                int rows;
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM `groups` WHERE group_id = ?")) {
                    ps.setLong(1, groupId);
                    rows = ps.executeUpdate();
                }
                conn.commit();
                return rows > 0;
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error permanently deleting group: " + groupId, e);
            return false;
        }
    }

    public Group getGroupById(long groupId, Long currentUserId) {
        String sql = "SELECT g.*, "
                   + "u_creator.full_name AS creator_name, "
                   + "u_counselor.full_name AS counselor_name, "
                   + "(SELECT COUNT(*) FROM group_members gm WHERE gm.group_id = g.group_id AND gm.membership_status = 'ACTIVE') AS total_members, "
                   + "(SELECT gm.membership_status FROM group_members gm WHERE gm.group_id = g.group_id AND gm.user_id = ?) AS user_membership_status, "
                   + "(SELECT gm.member_role FROM group_members gm WHERE gm.group_id = g.group_id AND gm.user_id = ?) AS user_role, "
                   + "(SELECT gjr.request_status FROM group_join_requests gjr WHERE gjr.group_id = g.group_id AND gjr.user_id = ? ORDER BY gjr.requested_at DESC, gjr.request_id DESC LIMIT 1) AS pending_request "
                   + "FROM `groups` g "
                   + "LEFT JOIN users u_creator ON g.created_by = u_creator.user_id "
                   + "LEFT JOIN users u_counselor ON g.assigned_counselor_id = u_counselor.user_id "
                   + "WHERE g.group_id = ?";

        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            long uid = currentUserId != null ? currentUserId : -1L;
            ps.setLong(1, uid);
            ps.setLong(2, uid);
            ps.setLong(3, uid);
            ps.setLong(4, groupId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapGroup(rs);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error fetching group by ID: " + groupId, e);
        }
        return null;
    }

    public static class JoinRequestOutcome {
        public boolean success;
        public String code;
        public String message;
    }

    public boolean isAssignedCounselor(long groupId, long counselorId) {
        String sql = "SELECT 1 FROM `groups` WHERE group_id = ? AND assigned_counselor_id = ? LIMIT 1";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, groupId);
            ps.setLong(2, counselorId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error checking assigned counselor for group " + groupId, e);
            return false;
        }
    }

    public Long getRequestGroupId(long requestId) {
        String sql = "SELECT group_id FROM group_join_requests WHERE request_id = ? LIMIT 1";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, requestId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getLong(1);
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error resolving request groupId " + requestId, e);
        }
        return null;
    }

    // =========================================================================
    // GROUP LISTINGS (FOR ALL THREE ROLES)
    // =========================================================================

    public List<Group> listGroups(String search, String category, String status, Long currentUserId) {
        try {
            return listGroupsOrThrow(search, category, status, currentUserId);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing groups", e);
            return new ArrayList<>();
        }
    }

    public List<Group> listGroupsOrThrow(String search, String category, String status, Long currentUserId) throws SQLException {
        List<Group> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT g.*, ")
            .append("u_creator.full_name AS creator_name, ")
            .append("u_counselor.full_name AS counselor_name, ")
            .append("(SELECT COUNT(*) FROM group_members gm WHERE gm.group_id = g.group_id AND gm.membership_status = 'ACTIVE') AS total_members, ")
            .append("(SELECT gm.membership_status FROM group_members gm WHERE gm.group_id = g.group_id AND gm.user_id = ?) AS user_membership_status, ")
            .append("(SELECT gm.member_role FROM group_members gm WHERE gm.group_id = g.group_id AND gm.user_id = ?) AS user_role, ")
            .append("(SELECT gjr.request_status FROM group_join_requests gjr WHERE gjr.group_id = g.group_id AND gjr.user_id = ? ORDER BY gjr.requested_at DESC, gjr.request_id DESC LIMIT 1) AS pending_request ")
            .append("FROM `groups` g ")
            .append("LEFT JOIN users u_creator ON g.created_by = u_creator.user_id ")
            .append("LEFT JOIN users u_counselor ON g.assigned_counselor_id = u_counselor.user_id ")
            .append("WHERE 1=1 ");

        List<Object> params = new ArrayList<>();
        long uid = currentUserId != null ? currentUserId : -1L;
        params.add(uid);
        params.add(uid);
        params.add(uid);

        if (status != null && !status.trim().isEmpty() && !"ALL".equalsIgnoreCase(status)) {
            sql.append("AND g.group_status = ? ");
            params.add(status.trim().toUpperCase());
        }

        if (category != null && !category.trim().isEmpty() && !"ALL".equalsIgnoreCase(category)) {
            sql.append("AND g.category = ? ");
            params.add(category.trim());
        }

        if (search != null && !search.trim().isEmpty()) {
            sql.append("AND (g.group_name LIKE ? OR g.group_description LIKE ? OR g.category LIKE ?) ");
            String term = "%" + search.trim() + "%";
            params.add(term);
            params.add(term);
            params.add(term);
        }

        sql.append("ORDER BY g.created_at DESC");

        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapGroup(rs));
                }
            }
        }
        return list;
    }

    public List<Group> listCounselorAssignedGroups(long counselorId) {
        try {
            return listCounselorAssignedGroupsOrThrow(counselorId);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing counselor assigned groups for counselor: " + counselorId, e);
            return new ArrayList<>();
        }
    }

    public List<Group> listCounselorAssignedGroupsOrThrow(long counselorId) throws SQLException {
        List<Group> list = new ArrayList<>();
        String sql = "SELECT g.*, "
                   + "u_creator.full_name AS creator_name, "
                   + "u_counselor.full_name AS counselor_name, "
                   + "(SELECT COUNT(*) FROM group_members gm WHERE gm.group_id = g.group_id AND gm.membership_status = 'ACTIVE') AS total_members, "
                   + "'ACTIVE' AS user_membership_status, "
                   + "'COUNSELOR' AS user_role, "
                   + "NULL AS pending_request "
                   + "FROM `groups` g "
                   + "LEFT JOIN users u_creator ON g.created_by = u_creator.user_id "
                   + "LEFT JOIN users u_counselor ON g.assigned_counselor_id = u_counselor.user_id "
                   + "WHERE g.assigned_counselor_id = ? AND g.group_status <> 'ARCHIVED' "
                   + "ORDER BY g.created_at DESC";

        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, counselorId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapGroup(rs));
                }
            }
        }
        return list;
    }

    public List<Group> listUserJoinedGroups(long userId) {
        try {
            return listUserJoinedGroupsOrThrow(userId);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing joined groups for user: " + userId, e);
            return new ArrayList<>();
        }
    }

    public List<Group> listUserJoinedGroupsOrThrow(long userId) throws SQLException {
        List<Group> list = new ArrayList<>();
        String sql = "SELECT g.*, "
                   + "u_creator.full_name AS creator_name, "
                   + "u_counselor.full_name AS counselor_name, "
                   + "(SELECT COUNT(*) FROM group_members gm2 WHERE gm2.group_id = g.group_id AND gm2.membership_status = 'ACTIVE') AS total_members, "
                   + "gm.membership_status AS user_membership_status, "
                   + "gm.member_role AS user_role, "
                   + "NULL AS pending_request, "
                   + "(SELECT msg.message_content FROM group_messages msg WHERE msg.group_id = g.group_id ORDER BY msg.created_at DESC LIMIT 1) AS last_message, "
                   + "(SELECT msg.created_at FROM group_messages msg WHERE msg.group_id = g.group_id ORDER BY msg.created_at DESC LIMIT 1) AS last_message_time "
                   + "FROM group_members gm "
                   + "JOIN `groups` g ON gm.group_id = g.group_id "
                   + "LEFT JOIN users u_creator ON g.created_by = u_creator.user_id "
                   + "LEFT JOIN users u_counselor ON g.assigned_counselor_id = u_counselor.user_id "
                   + "WHERE gm.user_id = ? AND gm.membership_status = 'ACTIVE' "
                   + "ORDER BY COALESCE(last_message_time, g.created_at) DESC";

        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Group g = mapGroup(rs);
                    g.setLastMessage(rs.getString("last_message"));
                    g.setLastMessageTime(rs.getTimestamp("last_message_time"));
                    list.add(g);
                }
            }
        }
        return list;
    }

    // =========================================================================
    // MEMBERSHIP OPERATIONS
    // =========================================================================

    public boolean isUserAuthorizedForGroup(long groupId, long userId, String userRole) {
        if ("ADMIN".equalsIgnoreCase(userRole)) {
            return true; // Admin has oversight access across groups
        }
        String sql = "SELECT gm.membership_status, gm.member_role FROM group_members gm WHERE gm.group_id = ? AND gm.user_id = ? AND gm.membership_status = 'ACTIVE'";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, groupId);
            ps.setLong(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return true;
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error verifying authorization for group: " + groupId + ", user: " + userId, e);
        }

        // Counselor check if assigned
        String sqlCounselor = "SELECT assigned_counselor_id FROM `groups` WHERE group_id = ? AND assigned_counselor_id = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sqlCounselor)) {
            ps.setLong(1, groupId);
            ps.setLong(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return true;
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error verifying counselor assignment", e);
        }
        return false;
    }

    public boolean joinGroup(long groupId, long userId, String memberRole) {
        try (Connection conn = DBConfig.getConnection()) {
            boolean joined = addOrUpdateMember(conn, groupId, userId, memberRole != null ? memberRole : "MEMBER", "ACTIVE");
            if (joined) {
                Group g = getGroupById(groupId, null);
                if (g != null && g.getAssignedCounselorId() != null && g.getAssignedCounselorId() > 0 && g.getAssignedCounselorId() != userId) {
                    notificationDAO.createNotification(
                            g.getAssignedCounselorId(),
                            "Member Joined Support Group",
                            "A member joined your assigned support group \"" + g.getGroupName() + "\".",
                            "GROUP_MEMBER_JOINED",
                            groupId, null, "support-groups.html");
                }
            }
            return joined;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error joining group: " + groupId + ", user: " + userId, e);
            return false;
        }
    }

    public boolean leaveGroup(long groupId, long userId) {
        String sql = "UPDATE group_members SET membership_status = 'LEFT' WHERE group_id = ? AND user_id = ? AND membership_status = 'ACTIVE'";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, groupId);
            ps.setLong(2, userId);
            boolean left = ps.executeUpdate() > 0;
            if (left) {
                Group g = getGroupById(groupId, null);
                if (g != null && g.getAssignedCounselorId() != null && g.getAssignedCounselorId() > 0 && g.getAssignedCounselorId() != userId) {
                    notificationDAO.createNotification(
                            g.getAssignedCounselorId(),
                            "Member Left Support Group",
                            "A member has left your assigned support group \"" + g.getGroupName() + "\".",
                            "GROUP_MEMBER_LEFT",
                            groupId, null, "support-groups.html");
                }
            }
            return left;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error leaving group: " + groupId + ", user: " + userId, e);
            return false;
        }
    }

    public boolean removeMember(long groupId, long userId) {
        String sql = "UPDATE group_members SET membership_status = 'REMOVED' WHERE group_id = ? AND user_id = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, groupId);
            ps.setLong(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error removing member from group: " + groupId + ", user: " + userId, e);
            return false;
        }
    }

    public List<GroupMember> listGroupMembers(long groupId) {
        List<GroupMember> list = new ArrayList<>();
        String sql = "SELECT gm.*, u.full_name, u.email, u.role AS system_role "
                   + "FROM group_members gm "
                   + "JOIN users u ON gm.user_id = u.user_id "
                   + "WHERE gm.group_id = ? AND gm.membership_status = 'ACTIVE' "
                   + "ORDER BY FIELD(gm.member_role, 'ADMIN', 'COUNSELOR', 'MEMBER'), gm.joined_at ASC";

        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, groupId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    GroupMember m = new GroupMember();
                    m.setMembershipId(rs.getLong("membership_id"));
                    m.setGroupId(rs.getLong("group_id"));
                    m.setUserId(rs.getLong("user_id"));
                    m.setFullName(rs.getString("full_name"));
                    m.setEmail(rs.getString("email"));
                    m.setRole(rs.getString("system_role"));
                    m.setMemberRole(rs.getString("member_role"));
                    m.setMembershipStatus(rs.getString("membership_status"));
                    m.setJoinedAt(rs.getTimestamp("joined_at"));
                    list.add(m);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing members for group: " + groupId, e);
        }
        return list;
    }

    private boolean addOrUpdateMember(Connection conn, long groupId, long userId, String memberRole, String status) throws SQLException {
        String upsert = "INSERT INTO group_members (group_id, user_id, member_role, membership_status, joined_at) "
                      + "VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP) "
                      + "ON DUPLICATE KEY UPDATE member_role = VALUES(member_role), membership_status = VALUES(membership_status), joined_at = CURRENT_TIMESTAMP";
        try (PreparedStatement ps = conn.prepareStatement(upsert)) {
            ps.setLong(1, groupId);
            ps.setLong(2, userId);
            ps.setString(3, memberRole != null ? memberRole : "MEMBER");
            ps.setString(4, status != null ? status : "ACTIVE");
            return ps.executeUpdate() > 0;
        }
    }

    // =========================================================================
    // GROUP JOIN REQUESTS
    // =========================================================================

    public boolean submitJoinRequest(long groupId, long userId) {
        return submitJoinRequestWithStatus(groupId, userId).success;
    }

    public JoinRequestOutcome submitJoinRequestWithStatus(long groupId, long userId) {
        JoinRequestOutcome outcome = new JoinRequestOutcome();
        Group g = getGroupById(groupId, null);
        if (g == null) {
            outcome.success = false;
            outcome.code = "NOT_FOUND";
            outcome.message = "Support group not found.";
            return outcome;
        }
        if (!"ACTIVE".equalsIgnoreCase(g.getGroupStatus())) {
            outcome.success = false;
            outcome.code = "GROUP_INACTIVE";
            outcome.message = "This support group is inactive or archived.";
            return outcome;
        }

        try (Connection conn = DBConfig.getConnection()) {
            // Prevent duplicate active membership
            String memSql = "SELECT membership_status FROM group_members WHERE group_id = ? AND user_id = ? LIMIT 1";
            try (PreparedStatement ps = conn.prepareStatement(memSql)) {
                ps.setLong(1, groupId);
                ps.setLong(2, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next() && "ACTIVE".equalsIgnoreCase(rs.getString("membership_status"))) {
                        outcome.success = false;
                        outcome.code = "ALREADY_MEMBER";
                        outcome.message = "You are already an active member of this group.";
                        return outcome;
                    }
                }
            }

            // Prevent duplicate pending request
            String reqSql = "SELECT request_status FROM group_join_requests WHERE group_id = ? AND user_id = ? LIMIT 1";
            try (PreparedStatement ps = conn.prepareStatement(reqSql)) {
                ps.setLong(1, groupId);
                ps.setLong(2, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next() && "PENDING".equalsIgnoreCase(rs.getString("request_status"))) {
                        outcome.success = false;
                        outcome.code = "ALREADY_PENDING";
                        outcome.message = "You already have a pending join request for this group.";
                        return outcome;
                    }
                }
            }

            String sql = "INSERT INTO group_join_requests (group_id, user_id, request_status, requested_at, reviewed_by, reviewed_at) "
                       + "VALUES (?, ?, 'PENDING', CURRENT_TIMESTAMP, NULL, NULL) "
                       + "ON DUPLICATE KEY UPDATE request_status = 'PENDING', requested_at = CURRENT_TIMESTAMP, reviewed_by = NULL, reviewed_at = NULL";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, groupId);
                ps.setLong(2, userId);
                boolean ok = ps.executeUpdate() > 0;
                if (ok) {
                    String gName = g.getGroupName();
                    if (g.getAssignedCounselorId() != null && g.getAssignedCounselorId() > 0) {
                        notificationDAO.createNotification(
                            g.getAssignedCounselorId(),
                            "New Group Join Request",
                            "A member requested to join your assigned group \"" + gName + "\".",
                            "GROUP_JOIN_REQUEST",
                            groupId,
                            null,
                            "support-groups.html"
                        );
                    }
                    notifyAdmins(conn, "New Group Join Request",
                            "A member requested to join support group \"" + gName + "\".",
                            "GROUP_JOIN_REQUEST", groupId, "support-groups.html");
                    outcome.success = true;
                    outcome.code = "REQUEST_PENDING";
                    outcome.message = "Join request submitted. Awaiting approval.";
                } else {
                    outcome.success = false;
                    outcome.code = "ERROR";
                    outcome.message = "Failed to submit join request.";
                }
                return outcome;
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error submitting join request for group: " + groupId + ", user: " + userId, e);
            outcome.success = false;
            outcome.code = "ERROR";
            outcome.message = "Database error while submitting join request.";
            return outcome;
        }
    }

    private void notifyAdmins(Connection conn, String title, String message, String type, Long groupId, String actionUrl) {
        String sql = "SELECT user_id FROM users WHERE role = 'ADMIN' AND account_status = 'ACTIVE'";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                notificationDAO.createNotification(rs.getLong(1), title, message, type, groupId, null, actionUrl);
            }
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "Failed notifying admins for group " + groupId, e);
        }
    }

    public List<GroupJoinRequest> listGroupJoinRequests(long groupId, String status) {
        List<GroupJoinRequest> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT gjr.*, u.full_name AS user_name, u.email AS user_email, g.group_name, ")
            .append("u_rev.full_name AS reviewer_name ")
            .append("FROM group_join_requests gjr ")
            .append("JOIN users u ON gjr.user_id = u.user_id ")
            .append("JOIN `groups` g ON gjr.group_id = g.group_id ")
            .append("LEFT JOIN users u_rev ON gjr.reviewed_by = u_rev.user_id ")
            .append("WHERE 1=1 ");

        List<Object> params = new ArrayList<>();
        if (groupId > 0) {
            sql.append("AND gjr.group_id = ? ");
            params.add(groupId);
        }
        if (status != null && !status.trim().isEmpty() && !"ALL".equalsIgnoreCase(status)) {
            sql.append("AND gjr.request_status = ? ");
            params.add(status.trim().toUpperCase());
        }

        sql.append("ORDER BY gjr.requested_at DESC, gjr.request_id DESC");

        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapJoinRequest(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing group join requests", e);
        }
        return list;
    }

    public List<GroupJoinRequest> listCounselorAssignedRequests(long counselorId) {
        List<GroupJoinRequest> list = new ArrayList<>();
        String sql = "SELECT gjr.*, u.full_name AS user_name, u.email AS user_email, g.group_name, "
                   + "u_rev.full_name AS reviewer_name "
                   + "FROM group_join_requests gjr "
                   + "JOIN `groups` g ON gjr.group_id = g.group_id "
                   + "JOIN users u ON gjr.user_id = u.user_id "
                   + "LEFT JOIN users u_rev ON gjr.reviewed_by = u_rev.user_id "
                   + "WHERE g.assigned_counselor_id = ? AND gjr.request_status = 'PENDING' "
                   + "ORDER BY gjr.requested_at DESC, gjr.request_id DESC";

        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, counselorId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapJoinRequest(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing counselor assigned requests: " + counselorId, e);
        }
        return list;
    }

    public boolean reviewJoinRequest(long requestId, String status, long reviewerUserId) {
        String selectSql = "SELECT group_id, user_id, request_status FROM group_join_requests WHERE request_id = ? FOR UPDATE";
        long groupId = 0;
        long memberUserId = 0;
        Connection conn = null;

        try {
            conn = DBConfig.getConnection();
            conn.setAutoCommit(false);

            try (PreparedStatement psSelect = conn.prepareStatement(selectSql)) {
                psSelect.setLong(1, requestId);
                try (ResultSet rs = psSelect.executeQuery()) {
                    if (rs.next()) {
                        groupId = rs.getLong("group_id");
                        memberUserId = rs.getLong("user_id");
                    }
                }
            }

            if (groupId <= 0 || memberUserId <= 0) {
                conn.rollback();
                return false;
            }

            String updateSql = "UPDATE group_join_requests SET request_status = ?, reviewed_by = ?, reviewed_at = CURRENT_TIMESTAMP WHERE request_id = ?";
            boolean ok;
            try (PreparedStatement psUpdate = conn.prepareStatement(updateSql)) {
                psUpdate.setString(1, status);
                psUpdate.setLong(2, reviewerUserId);
                psUpdate.setLong(3, requestId);
                ok = psUpdate.executeUpdate() > 0;
            }

            if (ok && "APPROVED".equalsIgnoreCase(status)) {
                addOrUpdateMember(conn, groupId, memberUserId, "MEMBER", "ACTIVE");
            }

            conn.commit();

            // Notify requesting member + counselor
            Group g = getGroupById(groupId, null);
            String gName = (g != null) ? g.getGroupName() : "Support Group";
            String title = "APPROVED".equalsIgnoreCase(status) ? "Group Membership Approved" : "Group Request Declined";
            String msg = "APPROVED".equalsIgnoreCase(status)
                ? "Your request to join the support group \"" + gName + "\" has been approved! You can now participate in conversations."
                : "Your request to join the support group \"" + gName + "\" was declined.";

            notificationDAO.createNotification(
                memberUserId,
                title,
                msg,
                "APPROVED".equalsIgnoreCase(status) ? "GROUP_JOIN_APPROVED" : "GROUP_JOIN_REJECTED",
                groupId,
                requestId,
                "APPROVED".equalsIgnoreCase(status) ? "../group-chat.html?groupId=" + groupId : "support-groups.html"
            );

            if ("APPROVED".equalsIgnoreCase(status) && g != null && g.getAssignedCounselorId() != null
                    && g.getAssignedCounselorId() > 0 && g.getAssignedCounselorId() != reviewerUserId) {
                notificationDAO.createNotification(
                    g.getAssignedCounselorId(),
                    "New Group Member Joined",
                    "A member request for \"" + gName + "\" was approved.",
                    "GROUP_MEMBER_JOINED",
                    groupId,
                    requestId,
                    "support-groups.html"
                );
            }

            return ok;
        } catch (SQLException e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ignored) {}
            }
            LOGGER.log(Level.SEVERE, "Error reviewing join request: " + requestId, e);
            return false;
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException ignored) {}
            }
        }
    }

    public void notifyGroupMessageParticipants(long groupId, long senderId, String senderName, String contentPreview) {
        Group g = getGroupById(groupId, null);
        if (g == null) return;
        String safePreview = contentPreview != null && contentPreview.length() > 80
                ? contentPreview.substring(0, 77) + "..."
                : (contentPreview != null ? contentPreview : "");
        Set<Long> recipients = new HashSet<>();
        if (g.getAssignedCounselorId() != null && g.getAssignedCounselorId() > 0) {
            recipients.add(g.getAssignedCounselorId());
        }
        String memSql = "SELECT gm.user_id FROM group_members gm JOIN users u ON gm.user_id = u.user_id "
                      + "WHERE gm.group_id = ? AND gm.membership_status = 'ACTIVE' AND u.account_status = 'ACTIVE'";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(memSql)) {
            ps.setLong(1, groupId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) recipients.add(rs.getLong(1));
            }
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "Error resolving group message recipients for group " + groupId, e);
        }
        recipients.remove(senderId);
        for (Long uid : recipients) {
            notificationDAO.createNotification(
                uid,
                "New Message in " + g.getGroupName(),
                (senderName != null ? senderName : "Member") + ": " + safePreview,
                "NEW_GROUP_MESSAGE",
                groupId,
                null,
                "../group-chat.html?groupId=" + groupId
            );
        }
    }

    // =========================================================================
    // GROUP MESSAGES
    // =========================================================================

    public long saveMessage(GroupMessage msg) {
        String sql = "INSERT INTO group_messages (group_id, sender_id, message_content, message_type, created_at) "
                   + "VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP)";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, msg.getGroupId());
            ps.setLong(2, msg.getSenderId());
            ps.setString(3, msg.getMessageContent());
            ps.setString(4, msg.getMessageType() != null ? msg.getMessageType() : "TEXT");

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        long msgId = rs.getLong(1);
                        msg.setMessageId(msgId);
                        msg.setCreatedAt(new Timestamp(System.currentTimeMillis()));
                        msg.setFormattedTime(formatTimestamp(msg.getCreatedAt()));
                        return msgId;
                    }
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error saving group message", e);
        }
        return -1;
    }

    public List<GroupMessage> listMessages(long groupId, int limit, Long beforeMessageId) {
        List<GroupMessage> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT gm.*, u.full_name AS sender_name, u.role AS sender_role, ")
            .append("(SELECT gmem.member_role FROM group_members gmem WHERE gmem.group_id = gm.group_id AND gmem.user_id = gm.sender_id LIMIT 1) AS group_sender_role ")
            .append("FROM group_messages gm ")
            .append("JOIN users u ON gm.sender_id = u.user_id ")
            .append("WHERE gm.group_id = ? ");

        List<Object> params = new ArrayList<>();
        params.add(groupId);

        if (beforeMessageId != null && beforeMessageId > 0) {
            sql.append("AND gm.message_id < ? ");
            params.add(beforeMessageId);
        }

        sql.append("ORDER BY gm.created_at DESC, gm.message_id DESC LIMIT ?");
        params.add(limit > 0 ? limit : 50);

        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    GroupMessage m = new GroupMessage();
                    m.setMessageId(rs.getLong("message_id"));
                    m.setGroupId(rs.getLong("group_id"));
                    m.setSenderId(rs.getLong("sender_id"));
                    m.setSenderName(rs.getString("sender_name"));
                    String grpRole = rs.getString("group_sender_role");
                    String sysRole = rs.getString("sender_role");
                    m.setSenderRole(grpRole != null ? grpRole : (sysRole != null ? sysRole : "MEMBER"));
                    m.setMessageContent(rs.getString("message_content"));
                    m.setMessageType(rs.getString("message_type"));
                    m.setCreatedAt(rs.getTimestamp("created_at"));
                    m.setFormattedTime(formatTimestamp(m.getCreatedAt()));
                    list.add(m);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing messages for group: " + groupId, e);
        }

        // Reverse to return in chronological order (oldest -> newest)
        Collections.reverse(list);
        return list;
    }

    // =========================================================================
    // HELPERS & MAPPERS
    // =========================================================================

    private Group mapGroup(ResultSet rs) throws SQLException {
        Group g = new Group();
        g.setGroupId(rs.getLong("group_id"));
        g.setGroupName(rs.getString("group_name"));
        g.setGroupDescription(rs.getString("group_description"));
        g.setGroupImage(rs.getString("group_image"));
        g.setCategory(rs.getString("category"));
        g.setCreatedBy(rs.getLong("created_by"));
        try { g.setCreatorName(rs.getString("creator_name")); } catch (SQLException ignored) {}
        g.setAssignedCounselorId(rs.getObject("assigned_counselor_id") != null ? rs.getLong("assigned_counselor_id") : null);
        try { g.setCounselorName(rs.getString("counselor_name")); } catch (SQLException ignored) {}
        g.setVisibility(rs.getString("visibility"));
        g.setJoinApprovalRequired(rs.getBoolean("join_approval_required"));
        g.setGroupStatus(rs.getString("group_status"));
        g.setCreatedAt(rs.getTimestamp("created_at"));
        g.setUpdatedAt(rs.getTimestamp("updated_at"));

        try { g.setTotalMembers(rs.getInt("total_members")); } catch (SQLException ignored) {}
        try {
            String latestReq = rs.getString("pending_request");
            String memStatus = rs.getString("user_membership_status");
            if ("ACTIVE".equalsIgnoreCase(memStatus)) {
                g.setUserMembershipStatus("ACTIVE");
            } else if ("PENDING".equalsIgnoreCase(latestReq)) {
                g.setUserMembershipStatus("REQUEST_PENDING");
            } else if ("LEFT".equalsIgnoreCase(memStatus) || "REMOVED".equalsIgnoreCase(memStatus)) {
                g.setUserMembershipStatus(memStatus.toUpperCase());
            } else if ("REJECTED".equalsIgnoreCase(latestReq)) {
                g.setUserMembershipStatus("REJECTED");
            } else {
                g.setUserMembershipStatus(memStatus);
            }
        } catch (SQLException ignored) {}
        try { g.setUserRole(rs.getString("user_role")); } catch (SQLException ignored) {}

        return g;
    }

    private GroupJoinRequest mapJoinRequest(ResultSet rs) throws SQLException {
        GroupJoinRequest r = new GroupJoinRequest();
        r.setRequestId(rs.getLong("request_id"));
        r.setGroupId(rs.getLong("group_id"));
        try { r.setGroupName(rs.getString("group_name")); } catch (SQLException ignored) {}
        r.setUserId(rs.getLong("user_id"));
        try { r.setUserName(rs.getString("user_name")); } catch (SQLException ignored) {}
        try { r.setUserEmail(rs.getString("user_email")); } catch (SQLException ignored) {}
        r.setRequestStatus(rs.getString("request_status"));
        r.setRequestedAt(rs.getTimestamp("requested_at"));
        r.setReviewedBy(rs.getObject("reviewed_by") != null ? rs.getLong("reviewed_by") : null);
        try { r.setReviewerName(rs.getString("reviewer_name")); } catch (SQLException ignored) {}
        r.setReviewedAt(rs.getTimestamp("reviewed_at"));
        return r;
    }

    public static String formatTimestamp(Timestamp ts) {
        if (ts == null) return "";
        long now = System.currentTimeMillis();
        long diff = now - ts.getTime();
        long oneDay = 24 * 60 * 60 * 1000L;

        SimpleDateFormat timeFmt = new SimpleDateFormat("hh:mm a");
        if (diff < oneDay && isSameDay(now, ts.getTime())) {
            return "Today at " + timeFmt.format(ts);
        } else if (diff < 2 * oneDay && isYesterday(now, ts.getTime())) {
            return "Yesterday at " + timeFmt.format(ts);
        } else {
            SimpleDateFormat dateFmt = new SimpleDateFormat("dd MMM yyyy, hh:mm a");
            return dateFmt.format(ts);
        }
    }

    private static boolean isSameDay(long t1, long t2) {
        SimpleDateFormat fmt = new SimpleDateFormat("yyyyMMdd");
        return fmt.format(new java.util.Date(t1)).equals(fmt.format(new java.util.Date(t2)));
    }

    private static boolean isYesterday(long now, long then) {
        SimpleDateFormat fmt = new SimpleDateFormat("yyyyMMdd");
        return fmt.format(new java.util.Date(now - 86400000L)).equals(fmt.format(new java.util.Date(then)));
    }
}
