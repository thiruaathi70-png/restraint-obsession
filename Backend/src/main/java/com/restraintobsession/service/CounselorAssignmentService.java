package com.restraintobsession.service;

import com.restraintobsession.dao.AuditLogDAO;
import com.restraintobsession.dao.CounselorAssignmentDAO;
import com.restraintobsession.dao.NotificationDAO;
import java.util.Map;

/**
 * Service layer coordinating balanced Member-to-Counselor assignments,
 * manual reassignment, counselor deactivation redistribution, notifications,
 * and audit logging.
 */
public class CounselorAssignmentService {

    private final CounselorAssignmentDAO assignmentDAO = new CounselorAssignmentDAO();
    private final NotificationDAO notificationDAO = new NotificationDAO();
    private final AuditLogDAO auditLogDAO = new AuditLogDAO();

    public Map<String, Object> getAdminDashboard(String search, String filterStatus) {
        return assignmentDAO.getAdminAssignmentDashboard(search, filterStatus);
    }

    public Map<String, Object> getAssignedCounselorForMember(long memberId) {
        return assignmentDAO.getAssignedCounselorForMember(memberId);
    }

    public Long getAssignedCounselorIdForMember(long memberId) {
        return assignmentDAO.getAssignedCounselorIdForMember(memberId);
    }

    public CounselorAssignmentDAO.AssignmentBatchResult autoAssignAllUnassigned(long adminUserId, String ipAddress) {
        CounselorAssignmentDAO.AssignmentBatchResult res =
                assignmentDAO.autoAssignUnassignedMembers(adminUserId, null, "Balanced automatic distribution by Admin");
        if (res.success && res.assignedCount > 0) {
            for (Map<String, Object> row : res.assignments) {
                long mId = ((Number) row.get("memberId")).longValue();
                long cId = ((Number) row.get("counselorId")).longValue();
                String mName = String.valueOf(row.get("memberName"));
                String cName = String.valueOf(row.get("counselorName"));

                notificationDAO.createNotification(mId,
                        "Counselor Assigned",
                        "You have been assigned to counselor " + cName + " for recovery guidance.",
                        "COUNSELOR_ASSIGNMENT", null, null, "/member/dashboard.html");
                notificationDAO.createNotification(cId,
                        "New Member Assigned",
                        mName + " has been assigned to your caseload.",
                        "MEMBER_ASSIGNED", null, null, "/counselor/members.html");
            }
            auditLogDAO.log(adminUserId, "AUTO_ASSIGN_MEMBERS", "member_counselor_assignments", null,
                    "Auto-assigned " + res.assignedCount + " member(s) evenly across active counselors", ipAddress);
        }
        return res;
    }

    public CounselorAssignmentDAO.SingleAssignmentResult assignOrReassignMember(
            long adminUserId, long memberId, long counselorId, String notes, String ipAddress) {
        CounselorAssignmentDAO.SingleAssignmentResult res =
                assignmentDAO.assignOrReassignMember(memberId, counselorId, adminUserId, notes);
        if (res.success) {
            notificationDAO.createNotification(res.memberId,
                    "REASSIGNED".equals(res.code) ? "Counselor Reassigned" : "Counselor Assigned",
                    "Your assigned counselor is now " + res.counselorName + ".",
                    "COUNSELOR_ASSIGNMENT", null, null, "/member/dashboard.html");
            notificationDAO.createNotification(res.counselorId,
                    "Member Assigned to You",
                    res.memberName + " has been assigned to your caseload by Admin.",
                    "MEMBER_ASSIGNED", null, null, "/counselor/members.html");
            if (res.previousCounselorId != null && res.previousCounselorId > 0) {
                notificationDAO.createNotification(res.previousCounselorId,
                        "Member Reassigned",
                        res.memberName + " has been reassigned to another counselor by Admin.",
                        "MEMBER_REASSIGNED", null, null, "/counselor/members.html");
            }
            auditLogDAO.log(adminUserId, "REASSIGNED".equals(res.code) ? "REASSIGN_MEMBER" : "MANUAL_ASSIGN_MEMBER",
                    "member_counselor_assignments", res.assignmentId,
                    "Member #" + memberId + " -> Counselor #" + counselorId + " (" + res.counselorName + ")", ipAddress);
        }
        return res;
    }

    public CounselorAssignmentDAO.AssignmentBatchResult handleCounselorBecameInactive(
            long adminUserId, long counselorId, String reason, String ipAddress) {
        CounselorAssignmentDAO.AssignmentBatchResult res =
                assignmentDAO.reassignMembersFromInactiveCounselor(counselorId, adminUserId, reason);
        if (res.success && !res.assignments.isEmpty()) {
            for (Map<String, Object> row : res.assignments) {
                long mId = ((Number) row.get("memberId")).longValue();
                long cId = ((Number) row.get("counselorId")).longValue();
                String mName = String.valueOf(row.get("memberName"));
                String cName = String.valueOf(row.get("counselorName"));

                notificationDAO.createNotification(mId,
                        "Counselor Reassigned",
                        "Your previous counselor is unavailable. You have been reassigned to " + cName + ".",
                        "COUNSELOR_ASSIGNMENT", null, null, "/member/dashboard.html");
                notificationDAO.createNotification(cId,
                        "Member Reassigned to You",
                        mName + " has been reassigned to your caseload.",
                        "MEMBER_ASSIGNED", null, null, "/counselor/members.html");
            }
        }
        if (res.success && (res.assignedCount > 0 || res.remainingUnassignedCount > 0)) {
            auditLogDAO.log(adminUserId, "REASSIGN_INACTIVE_COUNSELOR", "member_counselor_assignments", counselorId,
                    res.message, ipAddress);
        }
        return res;
    }
}
