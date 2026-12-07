package com.restraintobsession.dao;

import com.restraintobsession.config.DBConfig;
import java.sql.*;
import java.util.*;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Transactional DAO for Member-to-Counselor load-balanced assignments,
 * manual assignment/reassignment, workload metrics, and full history preservation.
 */
public class CounselorAssignmentDAO {

    private static final Logger LOGGER = Logger.getLogger(CounselorAssignmentDAO.class.getName());

    public static class EligibleCounselor {
        public long counselorId;
        public String fullName;
        public String email;
        public int activeCount;
        public long lastAssignedMs;
        public long sequenceOrder;
    }

    public static class AssignmentBatchResult {
        public boolean success;
        public String code;
        public String message;
        public int assignedCount;
        public int skippedAlreadyAssignedCount;
        public int remainingUnassignedCount;
        public List<Map<String, Object>> assignments = new ArrayList<>();
    }

    public static class SingleAssignmentResult {
        public boolean success;
        public String code;
        public String message;
        public long assignmentId;
        public long memberId;
        public long counselorId;
        public Long previousCounselorId;
        public String memberName;
        public String counselorName;
    }

    /**
     * Retrieves an approved, ACTIVE counselor with lock/eligibility metadata.
     */
    private EligibleCounselor findEligibleCounselor(Connection conn, long counselorId) throws SQLException {
        String sql = "SELECT u.user_id, u.full_name, u.email, "
                   + "(SELECT COUNT(*) FROM member_counselor_assignments mca "
                   + " WHERE mca.counselor_id = u.user_id AND mca.status = 'ACTIVE') AS active_count, "
                   + "(SELECT MAX(mca2.assigned_at) FROM member_counselor_assignments mca2 "
                   + " WHERE mca2.counselor_id = u.user_id) AS last_assigned_at "
                   + "FROM users u "
                   + "JOIN counselor_profiles cp ON u.user_id = cp.user_id "
                   + "WHERE u.user_id = ? "
                   + "  AND u.role = 'COUNSELOR' "
                   + "  AND u.account_status = 'ACTIVE' "
                   + "  AND cp.verification_status = 'APPROVED' "
                   + "FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, counselorId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    EligibleCounselor ec = new EligibleCounselor();
                    ec.counselorId = rs.getLong("user_id");
                    ec.fullName = rs.getString("full_name");
                    ec.email = rs.getString("email");
                    ec.activeCount = rs.getInt("active_count");
                    Timestamp ts = rs.getTimestamp("last_assigned_at");
                    ec.lastAssignedMs = (ts != null) ? ts.getTime() : 0L;
                    return ec;
                }
            }
        }
        return null;
    }

    /**
     * Lists all approved, ACTIVE counselors ordered by current lowest active load,
     * then oldest assignment / round-robin tie-breaker.
     */
    private List<EligibleCounselor> listEligibleCounselorsForUpdate(Connection conn, Long excludeCounselorId) throws SQLException {
        StringBuilder sql = new StringBuilder(
            "SELECT u.user_id, u.full_name, u.email, "
          + "       COALESCE(cnt.active_count, 0) AS active_count, "
          + "       cnt.last_assigned_at "
          + "FROM users u "
          + "JOIN counselor_profiles cp ON u.user_id = cp.user_id "
          + "LEFT JOIN ( "
          + "    SELECT counselor_id, COUNT(*) AS active_count, MAX(assigned_at) AS last_assigned_at "
          + "    FROM member_counselor_assignments "
          + "    WHERE status = 'ACTIVE' "
          + "    GROUP BY counselor_id "
          + ") cnt ON u.user_id = cnt.counselor_id "
          + "WHERE u.role = 'COUNSELOR' "
          + "  AND u.account_status = 'ACTIVE' "
          + "  AND cp.verification_status = 'APPROVED' "
        );
        if (excludeCounselorId != null) {
            sql.append("AND u.user_id <> ? ");
        }
        sql.append("ORDER BY COALESCE(cnt.active_count, 0) ASC, "
                 + "CASE WHEN cnt.last_assigned_at IS NULL THEN 0 ELSE 1 END ASC, "
                 + "cnt.last_assigned_at ASC, u.user_id ASC "
                 + "FOR UPDATE");

        List<EligibleCounselor> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            if (excludeCounselorId != null) {
                ps.setLong(1, excludeCounselorId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                long seq = 0;
                while (rs.next()) {
                    EligibleCounselor ec = new EligibleCounselor();
                    ec.counselorId = rs.getLong("user_id");
                    ec.fullName = rs.getString("full_name");
                    ec.email = rs.getString("email");
                    ec.activeCount = rs.getInt("active_count");
                    Timestamp ts = rs.getTimestamp("last_assigned_at");
                    ec.lastAssignedMs = (ts != null) ? ts.getTime() : 0L;
                    ec.sequenceOrder = ++seq;
                    list.add(ec);
                }
            }
        }
        return list;
    }

    private EligibleCounselor pickLowestWorkloadCounselor(List<EligibleCounselor> counselors) {
        if (counselors == null || counselors.isEmpty()) return null;
        counselors.sort(Comparator
                .comparingInt((EligibleCounselor c) -> c.activeCount)
                .thenComparingLong(c -> c.lastAssignedMs)
                .thenComparingLong(c -> c.sequenceOrder)
                .thenComparingLong(c -> c.counselorId));
        return counselors.get(0);
    }

    /**
     * Evenly distributes all currently unassigned ACTIVE Members across approved ACTIVE Counselors
     * using transactional lowest-load selection + deterministic tie-breaking.
     */
    public AssignmentBatchResult autoAssignUnassignedMembers(Long adminUserId, Long specificMemberId, String notes) {
        AssignmentBatchResult result = new AssignmentBatchResult();
        Connection conn = null;
        try {
            conn = DBConfig.getConnection();
            conn.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);
            conn.setAutoCommit(false);

            List<EligibleCounselor> counselors = listEligibleCounselorsForUpdate(conn, null);
            if (counselors.isEmpty()) {
                conn.rollback();
                result.success = false;
                result.code = "NO_ELIGIBLE_COUNSELORS";
                result.message = "No active approved counselors are available for assignment.";
                return result;
            }

            StringBuilder memberSql = new StringBuilder(
                "SELECT u.user_id, u.full_name, u.email "
              + "FROM users u "
              + "WHERE u.role = 'MEMBER' "
              + "  AND u.account_status = 'ACTIVE' "
              + "  AND NOT EXISTS ( "
              + "      SELECT 1 FROM member_counselor_assignments mca "
              + "      WHERE mca.member_id = u.user_id AND mca.status = 'ACTIVE' "
              + "  ) "
            );
            if (specificMemberId != null && specificMemberId > 0) {
                memberSql.append("AND u.user_id = ? ");
            }
            memberSql.append("ORDER BY u.user_id ASC FOR UPDATE");

            List<Map<String, Object>> unassignedMembers = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(memberSql.toString())) {
                if (specificMemberId != null && specificMemberId > 0) {
                    ps.setLong(1, specificMemberId);
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Map<String, Object> m = new HashMap<>();
                        m.put("userId", rs.getLong("user_id"));
                        m.put("fullName", rs.getString("full_name"));
                        m.put("email", rs.getString("email"));
                        unassignedMembers.add(m);
                    }
                }
            }

            if (unassignedMembers.isEmpty()) {
                conn.commit();
                result.success = true;
                result.code = "NONE_UNASSIGNED";
                result.assignedCount = 0;
                result.message = (specificMemberId != null)
                        ? "Member is either already assigned, inactive, or not eligible."
                        : "All active members already have assigned counselors.";
                return result;
            }

            String insertSql = "INSERT INTO member_counselor_assignments "
                             + "(member_id, counselor_id, assigned_by, assignment_type, status, notes, assigned_at) "
                             + "VALUES (?, ?, ?, 'AUTO', 'ACTIVE', ?, NOW())";
            long seqCounter = counselors.size();
            try (PreparedStatement ins = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                for (Map<String, Object> m : unassignedMembers) {
                    long memberId = ((Number) m.get("userId")).longValue();
                    EligibleCounselor chosen = pickLowestWorkloadCounselor(counselors);
                    if (chosen == null) break;

                    ins.setLong(1, memberId);
                    ins.setLong(2, chosen.counselorId);
                    if (adminUserId != null && adminUserId > 0) {
                        ins.setLong(3, adminUserId);
                    } else {
                        ins.setNull(3, Types.BIGINT);
                    }
                    ins.setString(4, notes != null && !notes.trim().isEmpty()
                            ? notes.trim()
                            : "Load-balanced automatic counselor assignment");
                    ins.executeUpdate();

                    long assignmentId = -1;
                    try (ResultSet keys = ins.getGeneratedKeys()) {
                        if (keys.next()) assignmentId = keys.getLong(1);
                    }

                    chosen.activeCount++;
                    chosen.lastAssignedMs = System.currentTimeMillis();
                    chosen.sequenceOrder = ++seqCounter;

                    Map<String, Object> entry = new LinkedHashMap<>();
                    entry.put("assignmentId", assignmentId);
                    entry.put("memberId", memberId);
                    entry.put("memberName", m.get("fullName"));
                    entry.put("counselorId", chosen.counselorId);
                    entry.put("counselorName", chosen.fullName);
                    result.assignments.add(entry);
                    result.assignedCount++;
                }
            }

            conn.commit();
            result.success = true;
            result.code = "ASSIGNED";
            result.message = "Load-balanced assignment completed for " + result.assignedCount + " member(s).";
            return result;
        } catch (SQLException e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ignored) {}
            }
            LOGGER.log(Level.SEVERE, "Auto-assignment transaction failed", e);
            result.success = false;
            result.code = "DB_ERROR";
            result.message = "Database error during automatic assignment.";
            return result;
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException ignored) {}
            }
        }
    }

    /**
     * Manual Admin assignment or reassignment of a specific Member to an approved ACTIVE Counselor.
     * Preserves prior active assignment in history (`REASSIGNED` + `ended_at`).
     */
    public SingleAssignmentResult assignOrReassignMember(long memberId, long counselorId, long adminUserId, String notes) {
        SingleAssignmentResult res = new SingleAssignmentResult();
        Connection conn = null;
        try {
            conn = DBConfig.getConnection();
            conn.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);
            conn.setAutoCommit(false);

            // Verify member exists and is ACTIVE MEMBER
            String memberName = null;
            String mSql = "SELECT user_id, full_name, role, account_status FROM users WHERE user_id = ? FOR UPDATE";
            try (PreparedStatement ps = conn.prepareStatement(mSql)) {
                ps.setLong(1, memberId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        conn.rollback();
                        res.success = false;
                        res.code = "MEMBER_NOT_FOUND";
                        res.message = "Member account not found.";
                        return res;
                    }
                    if (!"MEMBER".equalsIgnoreCase(rs.getString("role"))
                            || !"ACTIVE".equalsIgnoreCase(rs.getString("account_status"))) {
                        conn.rollback();
                        res.success = false;
                        res.code = "MEMBER_NOT_ELIGIBLE";
                        res.message = "Only active MEMBER accounts can be assigned to a counselor.";
                        return res;
                    }
                    memberName = rs.getString("full_name");
                }
            }

            EligibleCounselor target = findEligibleCounselor(conn, counselorId);
            if (target == null) {
                conn.rollback();
                res.success = false;
                res.code = "COUNSELOR_NOT_ELIGIBLE";
                res.message = "Target counselor must be ACTIVE and APPROVED.";
                return res;
            }

            Long activeAssignmentId = null;
            Long existingCounselorId = null;
            String existingSql = "SELECT assignment_id, counselor_id FROM member_counselor_assignments "
                               + "WHERE member_id = ? AND status = 'ACTIVE' FOR UPDATE";
            try (PreparedStatement ps = conn.prepareStatement(existingSql)) {
                ps.setLong(1, memberId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        activeAssignmentId = rs.getLong("assignment_id");
                        existingCounselorId = rs.getLong("counselor_id");
                    }
                }
            }

            if (existingCounselorId != null && existingCounselorId == counselorId) {
                conn.rollback();
                res.success = false;
                res.code = "DUPLICATE_ASSIGNMENT";
                res.message = "Member is already actively assigned to " + target.fullName + ".";
                return res;
            }

            String assignmentType = (activeAssignmentId != null) ? "REASSIGNED" : "MANUAL";
            if (activeAssignmentId != null) {
                String closeSql = "UPDATE member_counselor_assignments "
                                + "SET status = 'REASSIGNED', ended_at = NOW() "
                                + "WHERE assignment_id = ? AND status = 'ACTIVE'";
                try (PreparedStatement ps = conn.prepareStatement(closeSql)) {
                    ps.setLong(1, activeAssignmentId);
                    ps.executeUpdate();
                }
            }

            String insertSql = "INSERT INTO member_counselor_assignments "
                             + "(member_id, counselor_id, assigned_by, assignment_type, status, notes, assigned_at) "
                             + "VALUES (?, ?, ?, ?, 'ACTIVE', ?, NOW())";
            long newAssignmentId = -1;
            try (PreparedStatement ins = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                ins.setLong(1, memberId);
                ins.setLong(2, counselorId);
                ins.setLong(3, adminUserId);
                ins.setString(4, assignmentType);
                ins.setString(5, (notes != null && !notes.trim().isEmpty())
                        ? notes.trim()
                        : (activeAssignmentId != null ? "Manual reassignment by Admin" : "Manual assignment by Admin"));
                ins.executeUpdate();
                try (ResultSet keys = ins.getGeneratedKeys()) {
                    if (keys.next()) newAssignmentId = keys.getLong(1);
                }
            }

            conn.commit();
            res.success = true;
            res.code = assignmentType;
            res.assignmentId = newAssignmentId;
            res.memberId = memberId;
            res.counselorId = counselorId;
            res.previousCounselorId = existingCounselorId;
            res.memberName = memberName;
            res.counselorName = target.fullName;
            res.message = (existingCounselorId != null)
                    ? "Member reassigned to " + target.fullName + " successfully."
                    : "Member assigned to " + target.fullName + " successfully.";
            return res;
        } catch (SQLException e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ignored) {}
            }
            LOGGER.log(Level.SEVERE, "Manual assign/reassign failed", e);
            res.success = false;
            res.code = "DB_ERROR";
            res.message = "Database error during assignment.";
            return res;
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException ignored) {}
            }
        }
    }

    /**
     * Reassigns all active Members currently assigned to a counselor who became inactive/suspended/rejected,
     * distributing them evenly across remaining active approved counselors.
     * If zero eligible counselors remain, closes active assignments cleanly as UNASSIGNED.
     */
    public AssignmentBatchResult reassignMembersFromInactiveCounselor(long inactiveCounselorId, Long adminUserId, String reason) {
        AssignmentBatchResult result = new AssignmentBatchResult();
        Connection conn = null;
        try {
            conn = DBConfig.getConnection();
            conn.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);
            conn.setAutoCommit(false);

            String fetchSql = "SELECT mca.assignment_id, mca.member_id, u.full_name, u.account_status "
                            + "FROM member_counselor_assignments mca "
                            + "JOIN users u ON mca.member_id = u.user_id "
                            + "WHERE mca.counselor_id = ? AND mca.status = 'ACTIVE' "
                            + "ORDER BY mca.assigned_at ASC FOR UPDATE";
            List<Map<String, Object>> impacted = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(fetchSql)) {
                ps.setLong(1, inactiveCounselorId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Map<String, Object> row = new HashMap<>();
                        row.put("assignmentId", rs.getLong("assignment_id"));
                        row.put("memberId", rs.getLong("member_id"));
                        row.put("memberName", rs.getString("full_name"));
                        row.put("memberStatus", rs.getString("account_status"));
                        impacted.add(row);
                    }
                }
            }

            if (impacted.isEmpty()) {
                conn.commit();
                result.success = true;
                result.code = "NO_ACTIVE_MEMBERS";
                result.message = "No active member assignments needed reassignment for counselor #" + inactiveCounselorId + ".";
                return result;
            }

            List<EligibleCounselor> remainingCounselors = listEligibleCounselorsForUpdate(conn, inactiveCounselorId);

            String closeStatus = remainingCounselors.isEmpty() ? "UNASSIGNED" : "REASSIGNED";
            String closeSql = "UPDATE member_counselor_assignments "
                            + "SET status = ?, ended_at = NOW(), "
                            + "    notes = COALESCE(CONCAT(COALESCE(notes,''), ' | Closed: ', ?), ?) "
                            + "WHERE assignment_id = ?";
            String closeReason = (reason != null && !reason.trim().isEmpty())
                    ? reason.trim()
                    : "Previous counselor became inactive";

            try (PreparedStatement closePs = conn.prepareStatement(closeSql)) {
                for (Map<String, Object> item : impacted) {
                    closePs.setString(1, closeStatus);
                    closePs.setString(2, closeReason);
                    closePs.setString(3, closeReason);
                    closePs.setLong(4, ((Number) item.get("assignmentId")).longValue());
                    closePs.addBatch();
                }
                closePs.executeBatch();
            }

            if (remainingCounselors.isEmpty()) {
                conn.commit();
                result.success = true;
                result.code = "UNASSIGNED_NO_COUNSELORS";
                result.assignedCount = 0;
                result.remainingUnassignedCount = impacted.size();
                result.message = impacted.size() + " assignment(s) closed cleanly; no other active counselors available right now.";
                return result;
            }

            String insertSql = "INSERT INTO member_counselor_assignments "
                             + "(member_id, counselor_id, assigned_by, assignment_type, status, notes, assigned_at) "
                             + "VALUES (?, ?, ?, 'REASSIGNED', 'ACTIVE', ?, NOW())";
            long seqCounter = remainingCounselors.size();
            try (PreparedStatement ins = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                for (Map<String, Object> item : impacted) {
                    if (!"ACTIVE".equalsIgnoreCase(String.valueOf(item.get("memberStatus")))) {
                        result.remainingUnassignedCount++;
                        continue;
                    }
                    long memberId = ((Number) item.get("memberId")).longValue();
                    EligibleCounselor chosen = pickLowestWorkloadCounselor(remainingCounselors);
                    ins.setLong(1, memberId);
                    ins.setLong(2, chosen.counselorId);
                    if (adminUserId != null && adminUserId > 0) {
                        ins.setLong(3, adminUserId);
                    } else {
                        ins.setNull(3, Types.BIGINT);
                    }
                    ins.setString(4, "Automatic balanced reassignment (" + closeReason + ")");
                    ins.executeUpdate();

                    long newId = -1;
                    try (ResultSet keys = ins.getGeneratedKeys()) {
                        if (keys.next()) newId = keys.getLong(1);
                    }

                    chosen.activeCount++;
                    chosen.lastAssignedMs = System.currentTimeMillis();
                    chosen.sequenceOrder = ++seqCounter;

                    Map<String, Object> entry = new LinkedHashMap<>();
                    entry.put("assignmentId", newId);
                    entry.put("memberId", memberId);
                    entry.put("memberName", item.get("memberName"));
                    entry.put("counselorId", chosen.counselorId);
                    entry.put("counselorName", chosen.fullName);
                    result.assignments.add(entry);
                    result.assignedCount++;
                }
            }

            conn.commit();
            result.success = true;
            result.code = "REASSIGNED";
            result.message = "Reassigned " + result.assignedCount + " member(s) evenly across active counselors.";
            return result;
        } catch (SQLException e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ignored) {}
            }
            LOGGER.log(Level.SEVERE, "Failed reassigning members from inactive counselor " + inactiveCounselorId, e);
            result.success = false;
            result.code = "DB_ERROR";
            result.message = "Database error during counselor deactivation reassignment.";
            return result;
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException ignored) {}
            }
        }
    }

    /**
     * Fetches the active assigned Counselor details for a Member, or null if unassigned.
     */
    public Map<String, Object> getAssignedCounselorForMember(long memberId) {
        String sql = "SELECT mca.assignment_id, mca.counselor_id, mca.assignment_type, mca.assigned_at, mca.notes, "
                   + "       u.full_name, u.email, u.phone, u.account_status, "
                   + "       cp.qualification, cp.specialization, cp.experience_years, cp.bio, cp.profile_image "
                   + "FROM member_counselor_assignments mca "
                   + "JOIN users u ON mca.counselor_id = u.user_id "
                   + "JOIN counselor_profiles cp ON u.user_id = cp.user_id "
                   + "WHERE mca.member_id = ? "
                   + "  AND mca.status = 'ACTIVE' "
                   + "  AND u.role = 'COUNSELOR' "
                   + "  AND u.account_status = 'ACTIVE' "
                   + "  AND cp.verification_status = 'APPROVED' "
                   + "LIMIT 1";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Map<String, Object> c = new LinkedHashMap<>();
                    c.put("assignmentId", rs.getLong("assignment_id"));
                    c.put("counselorId", rs.getLong("counselor_id"));
                    c.put("assignmentType", rs.getString("assignment_type"));
                    c.put("assignedAt", rs.getTimestamp("assigned_at"));
                    c.put("notes", rs.getString("notes"));
                    c.put("fullName", rs.getString("full_name"));
                    c.put("email", rs.getString("email"));
                    c.put("phone", rs.getString("phone"));
                    c.put("qualification", rs.getString("qualification"));
                    c.put("specialization", rs.getString("specialization"));
                    c.put("experienceYears", rs.getInt("experience_years"));
                    c.put("bio", rs.getString("bio"));
                    c.put("profileImage", rs.getString("profile_image"));
                    return c;
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error fetching assigned counselor for member " + memberId, e);
        }
        return null;
    }

    public Long getAssignedCounselorIdForMember(long memberId) {
        String sql = "SELECT mca.counselor_id "
                   + "FROM member_counselor_assignments mca "
                   + "JOIN users u ON mca.counselor_id = u.user_id "
                   + "JOIN counselor_profiles cp ON u.user_id = cp.user_id "
                   + "WHERE mca.member_id = ? AND mca.status = 'ACTIVE' "
                   + "  AND u.account_status = 'ACTIVE' AND cp.verification_status = 'APPROVED' "
                   + "LIMIT 1";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getLong(1);
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error resolving assigned counselor ID for member " + memberId, e);
        }
        return null;
    }

    public boolean isMemberAssignedToCounselor(long memberId, long counselorId) {
        String sql = "SELECT 1 FROM member_counselor_assignments mca "
                   + "WHERE mca.member_id = ? AND mca.counselor_id = ? AND mca.status = 'ACTIVE' LIMIT 1";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, memberId);
            ps.setLong(2, counselorId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error checking member assignment", e);
        }
        return false;
    }

    /**
     * Builds the complete Admin Assignment Dashboard payload from live MySQL records:
     * summary counts, per-counselor workload, member assignment table, and history log.
     */
    public Map<String, Object> getAdminAssignmentDashboard(String search, String filterStatus) {
        Map<String, Object> payload = new LinkedHashMap<>();
        Map<String, Object> summary = new LinkedHashMap<>();
        List<Map<String, Object>> workload = new ArrayList<>();
        List<Map<String, Object>> members = new ArrayList<>();
        List<Map<String, Object>> history = new ArrayList<>();

        try (Connection conn = DBConfig.getConnection()) {
            // 1. Summary counts
            String sumSql = "SELECT "
                          + "(SELECT COUNT(*) FROM users WHERE role = 'MEMBER' AND account_status = 'ACTIVE') AS total_eligible_members, "
                          + "(SELECT COUNT(*) FROM users u JOIN counselor_profiles cp ON u.user_id = cp.user_id "
                          + " WHERE u.role = 'COUNSELOR' AND u.account_status = 'ACTIVE' AND cp.verification_status = 'APPROVED') AS total_active_counselors, "
                          + "(SELECT COUNT(*) FROM member_counselor_assignments mca "
                          + " JOIN users mu ON mca.member_id = mu.user_id "
                          + " WHERE mca.status = 'ACTIVE' AND mu.role = 'MEMBER' AND mu.account_status = 'ACTIVE') AS assigned_members";
            try (PreparedStatement ps = conn.prepareStatement(sumSql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int eligible = rs.getInt("total_eligible_members");
                    int counselors = rs.getInt("total_active_counselors");
                    int assigned = rs.getInt("assigned_members");
                    summary.put("totalEligibleMembers", eligible);
                    summary.put("totalActiveCounselors", counselors);
                    summary.put("assignedMembers", assigned);
                    summary.put("unassignedMembers", Math.max(0, eligible - assigned));
                }
            }

            // 2. Per-counselor workload
            String workSql = "SELECT u.user_id, u.full_name, u.email, u.account_status, "
                           + "       cp.specialization, cp.verification_status, "
                           + "       COALESCE(cnt.active_count, 0) AS assigned_count, "
                           + "       cnt.last_assigned_at, "
                           + "       (SELECT COUNT(*) FROM `groups` g WHERE g.assigned_counselor_id = u.user_id AND g.group_status = 'ACTIVE') AS active_groups_count "
                           + "FROM users u "
                           + "JOIN counselor_profiles cp ON u.user_id = cp.user_id "
                           + "LEFT JOIN ( "
                           + "    SELECT counselor_id, COUNT(*) AS active_count, MAX(assigned_at) AS last_assigned_at "
                           + "    FROM member_counselor_assignments WHERE status = 'ACTIVE' GROUP BY counselor_id "
                           + ") cnt ON u.user_id = cnt.counselor_id "
                           + "WHERE u.role = 'COUNSELOR' AND u.account_status = 'ACTIVE' AND cp.verification_status = 'APPROVED' "
                           + "ORDER BY assigned_count ASC, u.full_name ASC";
            try (PreparedStatement ps = conn.prepareStatement(workSql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> c = new LinkedHashMap<>();
                    c.put("counselorId", rs.getLong("user_id"));
                    c.put("fullName", rs.getString("full_name"));
                    c.put("email", rs.getString("email"));
                    c.put("specialization", rs.getString("specialization"));
                    c.put("accountStatus", rs.getString("account_status"));
                    c.put("verificationStatus", rs.getString("verification_status"));
                    c.put("assignedCount", rs.getInt("assigned_count"));
                    c.put("lastAssignedAt", rs.getTimestamp("last_assigned_at"));
                    c.put("activeGroupsCount", rs.getInt("active_groups_count"));
                    workload.add(c);
                }
            }

            // 3. Eligible Members with current active assignment (or unassigned)
            StringBuilder memSql = new StringBuilder(
                "SELECT u.user_id, u.full_name, u.email, u.phone, u.account_status, mp.city, mp.district, "
              + "       mca.assignment_id, mca.counselor_id, mca.assignment_type, mca.assigned_at, "
              + "       cu.full_name AS counselor_name, cu.email AS counselor_email, ab.full_name AS assigned_by_name "
              + "FROM users u "
              + "LEFT JOIN member_profiles mp ON u.user_id = mp.user_id "
              + "LEFT JOIN member_counselor_assignments mca ON u.user_id = mca.member_id AND mca.status = 'ACTIVE' "
              + "LEFT JOIN users cu ON mca.counselor_id = cu.user_id "
              + "LEFT JOIN users ab ON mca.assigned_by = ab.user_id "
              + "WHERE u.role = 'MEMBER' AND u.account_status = 'ACTIVE' "
            );
            List<Object> params = new ArrayList<>();
            if ("ASSIGNED".equalsIgnoreCase(filterStatus)) {
                memSql.append("AND mca.assignment_id IS NOT NULL ");
            } else if ("UNASSIGNED".equalsIgnoreCase(filterStatus)) {
                memSql.append("AND mca.assignment_id IS NULL ");
            }
            if (search != null && !search.trim().isEmpty()) {
                memSql.append("AND (LOWER(u.full_name) LIKE ? OR LOWER(u.email) LIKE ? OR LOWER(COALESCE(cu.full_name,'')) LIKE ?) ");
                String term = "%" + search.trim().toLowerCase() + "%";
                params.add(term);
                params.add(term);
                params.add(term);
            }
            memSql.append("ORDER BY (mca.assignment_id IS NULL) DESC, mca.assigned_at DESC, u.full_name ASC");
            try (PreparedStatement ps = conn.prepareStatement(memSql.toString())) {
                for (int i = 0; i < params.size(); i++) {
                    ps.setObject(i + 1, params.get(i));
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Map<String, Object> m = new LinkedHashMap<>();
                        m.put("memberId", rs.getLong("user_id"));
                        m.put("fullName", rs.getString("full_name"));
                        m.put("email", rs.getString("email"));
                        m.put("phone", rs.getString("phone"));
                        m.put("city", rs.getString("city"));
                        m.put("district", rs.getString("district"));
                        long aId = rs.getLong("assignment_id");
                        m.put("assignmentId", rs.wasNull() ? null : aId);
                        long cId = rs.getLong("counselor_id");
                        m.put("counselorId", rs.wasNull() ? null : cId);
                        m.put("counselorName", rs.getString("counselor_name"));
                        m.put("counselorEmail", rs.getString("counselor_email"));
                        m.put("assignmentType", rs.getString("assignment_type"));
                        m.put("assignedAt", rs.getTimestamp("assigned_at"));
                        m.put("assignedByName", rs.getString("assigned_by_name"));
                        members.add(m);
                    }
                }
            }

            // 4. Assignment History (most recent 50 events)
            String histSql = "SELECT mca.assignment_id, mca.member_id, mca.counselor_id, mca.assignment_type, mca.status, "
                           + "       mca.notes, mca.assigned_at, mca.ended_at, "
                           + "       mu.full_name AS member_name, cu.full_name AS counselor_name, ab.full_name AS assigned_by_name "
                           + "FROM member_counselor_assignments mca "
                           + "JOIN users mu ON mca.member_id = mu.user_id "
                           + "JOIN users cu ON mca.counselor_id = cu.user_id "
                           + "LEFT JOIN users ab ON mca.assigned_by = ab.user_id "
                           + "ORDER BY mca.assigned_at DESC, mca.assignment_id DESC LIMIT 50";
            try (PreparedStatement ps = conn.prepareStatement(histSql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> h = new LinkedHashMap<>();
                    h.put("assignmentId", rs.getLong("assignment_id"));
                    h.put("memberId", rs.getLong("member_id"));
                    h.put("memberName", rs.getString("member_name"));
                    h.put("counselorId", rs.getLong("counselor_id"));
                    h.put("counselorName", rs.getString("counselor_name"));
                    h.put("assignmentType", rs.getString("assignment_type"));
                    h.put("status", rs.getString("status"));
                    h.put("notes", rs.getString("notes"));
                    h.put("assignedAt", rs.getTimestamp("assigned_at"));
                    h.put("endedAt", rs.getTimestamp("ended_at"));
                    h.put("assignedByName", rs.getString("assigned_by_name"));
                    history.add(h);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error building admin assignment dashboard", e);
        }

        payload.put("summary", summary);
        payload.put("workload", workload);
        payload.put("members", members);
        payload.put("history", history);
        return payload;
    }
}
