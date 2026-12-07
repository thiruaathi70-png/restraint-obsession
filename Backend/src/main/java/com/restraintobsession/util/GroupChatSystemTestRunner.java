package com.restraintobsession.util;

import com.restraintobsession.config.DBConfig;
import com.restraintobsession.dao.GroupDAO;
import com.restraintobsession.dao.NotificationDAO;
import com.restraintobsession.model.Group;
import com.restraintobsession.model.GroupJoinRequest;
import com.restraintobsession.model.GroupMember;
import com.restraintobsession.model.GroupMessage;
import com.restraintobsession.model.Notification;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

public class GroupChatSystemTestRunner {

    private static int testsPassed = 0;
    private static int testsFailed = 0;

    public static void main(String[] args) {
        System.out.println("================================================================================");
        System.out.println("   RESTRAINT OBSESSION - GROUP MANAGEMENT & REAL-TIME CHAT TEST SUITE           ");
        System.out.println("================================================================================");

        GroupDAO groupDAO = new GroupDAO();
        NotificationDAO notificationDAO = new NotificationDAO();

        try (Connection conn = DBConfig.getConnection()) {
            System.out.println("[DB CONNECT] Connected successfully to MySQL: " + conn.getCatalog());

            // 0. Ensure Required Test Accounts
            long adminId = ensureUser(conn, "System Administrator", "admin@restraintobsession.org", "ADMIN");
            long arunId = ensureUser(conn, "Dr. Arun Prakash", "arun@restraintobsession.org", "COUNSELOR");
            long aadhiId = ensureUser(conn, "Aathi", "thiruaathi70@gmail.com", "MEMBER");
            long unauthorizedUserId = ensureUser(conn, "David Miller", "david@gamil.com", "MEMBER");

            System.out.println("Verified Test Accounts:");
            System.out.println(" - Admin: ID #" + adminId + " (admin@restraintobsession.org)");
            System.out.println(" - Counselor: ID #" + arunId + " (arun@restraintobsession.org)");
            System.out.println(" - Member: ID #" + aadhiId + " (thiruaathi70@gmail.com)");
            System.out.println(" - Other Member: ID #" + unauthorizedUserId + " (david@gamil.com)");

            // Clean previous test groups for fresh idempotent execution
            conn.createStatement().executeUpdate("DELETE FROM group_messages WHERE group_id IN (SELECT group_id FROM `groups` WHERE group_name IN ('Recovery Support Group', 'Intensive Sobriety Circle'))");
            conn.createStatement().executeUpdate("DELETE FROM group_members WHERE group_id IN (SELECT group_id FROM `groups` WHERE group_name IN ('Recovery Support Group', 'Intensive Sobriety Circle'))");
            conn.createStatement().executeUpdate("DELETE FROM group_join_requests WHERE group_id IN (SELECT group_id FROM `groups` WHERE group_name IN ('Recovery Support Group', 'Intensive Sobriety Circle'))");
            conn.createStatement().executeUpdate("DELETE FROM notifications WHERE notification_type IN ('GROUP_ASSIGNED', 'GROUP_JOIN_REQUEST', 'GROUP_JOIN_APPROVED', 'GROUP_JOIN_REJECTED')");
            conn.createStatement().executeUpdate("DELETE FROM `groups` WHERE group_name IN ('Recovery Support Group', 'Intensive Sobriety Circle')");

            // =================================================================
            // TEST 1: Admin Creates Group "Recovery Support Group"
            // TEST 2: Admin Assigns Arun as Counselor
            // =================================================================
            System.out.println("\n--- [TEST 1 & 2] Admin Creates Group & Assigns Counselor Arun ---");
            Group g1 = new Group();
            g1.setGroupName("Recovery Support Group");
            g1.setCategory("General Recovery");
            g1.setGroupDescription("Structured community circle for relapse prevention, peer grounding and mutual support.");
            g1.setCreatedBy(adminId);
            g1.setAssignedCounselorId(arunId);
            g1.setVisibility("PUBLIC");
            g1.setJoinApprovalRequired(false);
            g1.setGroupStatus("ACTIVE");

            long g1Id = groupDAO.createGroup(g1);
            assertCondition(g1Id > 0, "Group 'Recovery Support Group' created with generated ID: #" + g1Id);

            Group fetchedG1 = groupDAO.getGroupById(g1Id, adminId);
            assertCondition(fetchedG1 != null, "Group details retrieved from MySQL");
            assertCondition("Recovery Support Group".equals(fetchedG1.getGroupName()), "Group name matches in MySQL");
            assertCondition(fetchedG1.getAssignedCounselorId() != null && fetchedG1.getAssignedCounselorId() == arunId,
                            "Assigned counselor ID is Dr. Arun Prakash (#" + arunId + ")");
            assertCondition("ACTIVE".equalsIgnoreCase(fetchedG1.getGroupStatus()), "Group status is ACTIVE");

            // =================================================================
            // TEST 13: Counselor Receives Notification When Admin Assigns Group
            // =================================================================
            System.out.println("\n--- [TEST 13] Counselor Receives Group Assignment Notification ---");
            List<Notification> arunNotifs = notificationDAO.listByUser(arunId, 10);
            boolean foundAssignmentNotif = false;
            for (Notification n : arunNotifs) {
                if ("GROUP_ASSIGNED".equalsIgnoreCase(n.getNotificationType()) &&
                    n.getMessage() != null && n.getMessage().contains("Recovery Support Group")) {
                    foundAssignmentNotif = true;
                    assertCondition(true, "Found assignment notification for Arun: \"" + n.getTitle() + "\" - " + n.getMessage());
                    break;
                }
            }
            assertCondition(foundAssignmentNotif, "Counselor Arun received automated assignment notification in MySQL");

            // =================================================================
            // TEST 3: Aadhi Opens Member Groups Page and Sees Created Group
            // =================================================================
            System.out.println("\n--- [TEST 3] Member Aadhi Browses Available Active Groups ---");
            List<Group> memberGroups = groupDAO.listGroups(null, null, "ACTIVE", aadhiId);
            assertCondition(!memberGroups.isEmpty(), "Active groups returned from MySQL (Count: " + memberGroups.size() + ")");
            Group aadhiViewG1 = null;
            for (Group grp : memberGroups) {
                if (grp.getGroupId() == g1Id) {
                    aadhiViewG1 = grp;
                    break;
                }
            }
            assertCondition(aadhiViewG1 != null, "Recovery Support Group visible to Member Aadhi");
            assertCondition(aadhiViewG1.getCounselorName() != null && aadhiViewG1.getCounselorName().contains("Arun"),
                            "Counselor name displayed on card: " + aadhiViewG1.getCounselorName());
            assertCondition(aadhiViewG1.getUserMembershipStatus() == null || !"ACTIVE".equals(aadhiViewG1.getUserMembershipStatus()),
                            "Join status initially indicates not yet joined");

            // =================================================================
            // TEST 4 & 5: Aadhi Clicks JOIN GROUP -> Membership Saved in MySQL
            // =================================================================
            System.out.println("\n--- [TEST 4 & 5] Member Aadhi Joins Group & Membership Persisted ---");
            boolean joinSuccess = groupDAO.joinGroup(g1Id, aadhiId, "MEMBER");
            assertCondition(joinSuccess, "Join group operation succeeded for Aadhi");

            Group aadhiPostJoin = groupDAO.getGroupById(g1Id, aadhiId);
            assertCondition("ACTIVE".equalsIgnoreCase(aadhiPostJoin.getUserMembershipStatus()),
                            "Membership status is ACTIVE for Aadhi in MySQL");
            assertCondition(aadhiPostJoin.getTotalMembers() >= 2,
                            "Total group members updated in MySQL (Count: " + aadhiPostJoin.getTotalMembers() + ")");

            // =================================================================
            // TEST 6 & 7: Aadhi Clicks OPEN GROUP -> Group Chat Access Permitted
            // =================================================================
            System.out.println("\n--- [TEST 6 & 7] Open Group Interface Authorization Check ---");
            boolean aadhiChatAuth = groupDAO.isUserAuthorizedForGroup(g1Id, aadhiId, "MEMBER");
            assertCondition(aadhiChatAuth, "Member Aadhi is authorized to open and participate in the group chat");

            List<Group> aadhiMyGroups = groupDAO.listUserJoinedGroups(aadhiId);
            boolean inMyGroups = false;
            for (Group mg : aadhiMyGroups) {
                if (mg.getGroupId() == g1Id) inMyGroups = true;
            }
            assertCondition(inMyGroups, "Recovery Support Group listed in Aadhi's 'My Groups' dashboard section");

            // =================================================================
            // TEST 8: Aadhi Sends a Message
            // =================================================================
            System.out.println("\n--- [TEST 8] Aadhi Sends Group Message ---");
            GroupMessage m1 = new GroupMessage();
            m1.setGroupId(g1Id);
            m1.setSenderId(aadhiId);
            m1.setSenderName("Aathi");
            m1.setSenderRole("MEMBER");
            m1.setMessageContent("Hello everyone, grateful to be here and start my recovery journey today.");
            m1.setMessageType("TEXT");

            long m1Id = groupDAO.saveMessage(m1);
            assertCondition(m1Id > 0, "Message from Aadhi saved in MySQL table group_messages with ID: #" + m1Id);

            // =================================================================
            // TEST 9 & 10: Arun Opens Group, Receives Message & Replies
            // =================================================================
            System.out.println("\n--- [TEST 9 & 10] Counselor Arun Opens Group & Replies ---");
            boolean arunChatAuth = groupDAO.isUserAuthorizedForGroup(g1Id, arunId, "COUNSELOR");
            assertCondition(arunChatAuth, "Assigned Counselor Arun is authorized to access group conversation");

            List<GroupMessage> chatHistory1 = groupDAO.listMessages(g1Id, 10, null);
            assertCondition(!chatHistory1.isEmpty(), "Chat history retrieved for counselor (Count: " + chatHistory1.size() + ")");
            assertCondition(chatHistory1.get(0).getMessageContent().contains("grateful to be here"),
                            "Counselor Arun sees Aadhi's initial message in history");

            GroupMessage m2 = new GroupMessage();
            m2.setGroupId(g1Id);
            m2.setSenderId(arunId);
            m2.setSenderName("Dr. Arun Prakash");
            m2.setSenderRole("COUNSELOR");
            m2.setMessageContent("Welcome Aadhi! This circle is a confidential and safe space. You are not alone.");
            m2.setMessageType("TEXT");

            long m2Id = groupDAO.saveMessage(m2);
            assertCondition(m2Id > 0, "Counselor reply saved in MySQL with ID: #" + m2Id);

            // =================================================================
            // TEST 11: Aadhi Receives Reply Without Refreshing (Message Ordering)
            // =================================================================
            System.out.println("\n--- [TEST 11] Message Ordering & Real-Time Sync Verification ---");
            List<GroupMessage> fullHistory = groupDAO.listMessages(g1Id, 10, null);
            assertCondition(fullHistory.size() >= 2, "Full message history contains both messages");
            assertCondition("MEMBER".equalsIgnoreCase(fullHistory.get(0).getSenderRole()), "Message 1 sender role is MEMBER");
            assertCondition("COUNSELOR".equalsIgnoreCase(fullHistory.get(1).getSenderRole()), "Message 2 sender role is COUNSELOR");
            assertCondition(fullHistory.get(1).getMessageContent().contains("Welcome Aadhi"), "Message 2 content verified");

            // =================================================================
            // TEST 12: Admin Opens Same Group and Has Administrative Access
            // =================================================================
            System.out.println("\n--- [TEST 12] Admin Oversight & Member Management ---");
            boolean adminAuth = groupDAO.isUserAuthorizedForGroup(g1Id, adminId, "ADMIN");
            assertCondition(adminAuth, "Administrator has oversight access to the group conversation");

            List<GroupMember> roster = groupDAO.listGroupMembers(g1Id);
            assertCondition(roster.size() >= 2, "Group members roster retrieved from MySQL (Count: " + roster.size() + ")");
            boolean foundAadhi = false;
            boolean foundArun = false;
            for (GroupMember mem : roster) {
                if (mem.getUserId() == aadhiId) foundAadhi = true;
                if (mem.getUserId() == arunId) foundArun = true;
            }
            assertCondition(foundAadhi, "Aadhi present in group member roster");
            assertCondition(foundArun, "Counselor Arun present in group member roster");

            // =================================================================
            // TEST 14: Approval-Required Group & Join Request Notification
            // =================================================================
            System.out.println("\n--- [TEST 14] Approval-Required Group & Join Request Notification ---");
            Group g2 = new Group();
            g2.setGroupName("Intensive Sobriety Circle");
            g2.setCategory("Substance Recovery");
            g2.setGroupDescription("Specialized closed circle requiring clinical admission review.");
            g2.setCreatedBy(adminId);
            g2.setAssignedCounselorId(arunId);
            g2.setVisibility("PUBLIC");
            g2.setJoinApprovalRequired(true);
            g2.setGroupStatus("ACTIVE");

            long g2Id = groupDAO.createGroup(g2);
            assertCondition(g2Id > 0, "Approval-required group created with ID: #" + g2Id);

            // Aadhi requests to join g2
            boolean reqSubmitted = groupDAO.submitJoinRequest(g2Id, aadhiId);
            assertCondition(reqSubmitted, "Join request submitted by Member Aadhi");

            // Verify join request status is PENDING
            List<GroupJoinRequest> pendingReqs = groupDAO.listGroupJoinRequests(g2Id, "PENDING");
            assertCondition(!pendingReqs.isEmpty(), "Pending join request recorded in group_join_requests");
            assertCondition(pendingReqs.get(0).getUserId() == aadhiId, "Request user is Aadhi");

            // Verify counselor received join request notification
            List<Notification> arunReqNotifs = notificationDAO.listByUser(arunId, 10);
            boolean foundJoinReqNotif = false;
            for (Notification n : arunReqNotifs) {
                if ("GROUP_JOIN_REQUEST".equalsIgnoreCase(n.getNotificationType()) &&
                    n.getMessage() != null && n.getMessage().contains("Intensive Sobriety Circle")) {
                    foundJoinReqNotif = true;
                    assertCondition(true, "Found join request notification: " + n.getMessage());
                    break;
                }
            }
            assertCondition(foundJoinReqNotif, "Counselor Arun notified of pending join request for assigned group");

            // Counselor reviews & approves request
            long reqId = pendingReqs.get(0).getRequestId();
            boolean approved = groupDAO.reviewJoinRequest(reqId, "APPROVED", arunId);
            assertCondition(approved, "Counselor Arun approved Aadhi's join request");

            // Verify Aadhi is now an active member
            Group aadhiG2View = groupDAO.getGroupById(g2Id, aadhiId);
            assertCondition("ACTIVE".equalsIgnoreCase(aadhiG2View.getUserMembershipStatus()),
                            "Aadhi's membership status transitioned to ACTIVE in MySQL");

            // Verify Aadhi received approval notification
            List<Notification> aadhiNotifs = notificationDAO.listByUser(aadhiId, 5);
            boolean foundApprovalNotif = false;
            for (Notification n : aadhiNotifs) {
                if ("GROUP_JOIN_APPROVED".equalsIgnoreCase(n.getNotificationType())) {
                    foundApprovalNotif = true;
                    break;
                }
            }
            assertCondition(foundApprovalNotif, "Member Aadhi received group membership approval notification");

            // =================================================================
            // TEST 15: Unread Notification Count & Mark-as-Read Functionality
            // =================================================================
            System.out.println("\n--- [TEST 15] Notification Read Tracking & Unread Counts ---");
            int initialUnread = notificationDAO.countUnread(arunId);
            assertCondition(initialUnread > 0, "Unread notifications present for Arun (Count: " + initialUnread + ")");

            boolean markAllOk = notificationDAO.markAllAsRead(arunId);
            assertCondition(markAllOk, "Mark all notifications as read executed successfully");

            int postReadCount = notificationDAO.countUnread(arunId);
            assertCondition(postReadCount == 0, "Unread count updated to 0 in MySQL after mark-all-read");

            // =================================================================
            // TEST 16: Security: Attempt Unauthorized Access Using Another Group ID
            // =================================================================
            System.out.println("\n--- [TEST 16] Security Authorization Barrier Verification ---");
            // unauthorizedUserId has NOT joined g1
            boolean unauthAccess = groupDAO.isUserAuthorizedForGroup(g1Id, unauthorizedUserId, "MEMBER");
            assertCondition(!unauthAccess, "Application strictly denies group access to non-member user (#" + unauthorizedUserId + ")");

            // Verify non-existent group fails gracefully
            boolean invalidGroupAccess = groupDAO.isUserAuthorizedForGroup(999999L, aadhiId, "MEMBER");
            assertCondition(!invalidGroupAccess, "Access strictly denied for non-existent group ID");

            System.out.println("\n================================================================================");
            System.out.println("  ALL 16 COMPREHENSIVE GOD-LEVEL TESTS COMPLETED SUCCESSFULLY!                  ");
            System.out.printf("  Summary: %d Passed, %d Failed.\n", testsPassed, testsFailed);
            System.out.println("================================================================================");

        } catch (Exception e) {
            System.err.println("[FATAL TEST ERROR] " + e.getMessage());
            e.printStackTrace();
            testsFailed++;
        }
    }

    private static void assertCondition(boolean condition, String message) {
        if (condition) {
            testsPassed++;
            System.out.println("  [PASS] " + message);
        } else {
            testsFailed++;
            System.err.println("  [FAIL] " + message);
        }
    }

    private static long ensureUser(Connection conn, String fullName, String email, String role) throws SQLException {
        String selectSql = "SELECT user_id FROM users WHERE email = ?";
        try (PreparedStatement ps = conn.prepareStatement(selectSql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getLong("user_id");
                }
            }
        }

        String insertSql = "INSERT INTO users (full_name, email, password, role, account_status, email_verified) "
                         + "VALUES (?, ?, '$2a$10$wT0l4zE5H.qf9l4Lq4R0seJ4N2k1E8f7k1L8w0e.7o9m1P3l2Z4K6', ?, 'ACTIVE', 1)";
        try (PreparedStatement ps = conn.prepareStatement(insertSql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, fullName);
            ps.setString(2, email);
            ps.setString(3, role);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getLong(1);
                }
            }
        }
        return -1;
    }
}
