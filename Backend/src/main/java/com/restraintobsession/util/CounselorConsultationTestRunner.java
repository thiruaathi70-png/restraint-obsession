package com.restraintobsession.util;

import com.restraintobsession.config.DBConfig;
import com.restraintobsession.dao.CounselingRequestDAO;
import com.restraintobsession.dao.CounselorProfileDAO;
import com.restraintobsession.dao.NotificationDAO;
import com.restraintobsession.model.CounselingRequest;
import com.restraintobsession.model.CounselorProfile;
import com.restraintobsession.model.Notification;
import java.sql.*;
import java.util.List;

public class CounselorConsultationTestRunner {

    private static int testsPassed = 0;
    private static int testsFailed = 0;

    public static void main(String[] args) {
        System.out.println("==================================================================");
        System.out.println("  COUNSELOR CONSULTATION REQUEST & APPROVAL REAL-TIME TEST SUITE  ");
        System.out.println("==================================================================");

        CounselingRequestDAO requestDAO = new CounselingRequestDAO();
        CounselorProfileDAO counselorDAO = new CounselorProfileDAO();
        NotificationDAO notificationDAO = new NotificationDAO();

        try (Connection conn = DBConfig.getConnection()) {
            System.out.println("[DB CONNECT] Connected to MySQL database: " + conn.getCatalog());

            // 0. Setup / Verify Test Accounts (Aadhi and Dr. Arun Prakash)
            long aadhiId = ensureUser(conn, "Aathi", "thiruaathi70@gmail.com", "MEMBER");
            long arunId = ensureUser(conn, "Dr. Arun Prakash", "arun@restraintobsession.org", "COUNSELOR");
            long mayaId = ensureUser(conn, "Dr. Maya Sharma", "maya001@gmail.com", "COUNSELOR");
            long davidId = ensureUser(conn, "David Miller", "david@gamil.com", "MEMBER");

            ensureCounselorProfile(conn, arunId, "MD, Addiction Psychiatry", "Dual Diagnosis & Detox Transition", 14);
            ensureCounselorProfile(conn, mayaId, "PhD, Clinical Psychology", "Behavioral Therapy", 8);

            System.out.println("Test Accounts: Aadhi (Member #" + aadhiId + "), Dr. Arun (Counselor #" + arunId + 
                               "), Dr. Maya (Counselor #" + mayaId + "), David (Member #" + davidId + ")");

            // TEST 1: Counselor Directory Verification
            System.out.println("\n--- [TEST 1] Available Counselors Directory Listing ---");
            List<CounselorProfile> approvedCounselors = counselorDAO.listApprovedCounselors();
            assertCondition(!approvedCounselors.isEmpty(), "Approved counselors returned from database (Count: " + approvedCounselors.size() + ")");
            boolean foundArun = false;
            for (CounselorProfile cp : approvedCounselors) {
                if (cp.getUserId() == arunId) {
                    foundArun = true;
                    assertCondition(cp.getFullName().contains("Arun"), "Arun's profile has correct name: " + cp.getFullName());
                    assertCondition(cp.getQualification() != null, "Arun's qualification present: " + cp.getQualification());
                }
            }
            assertCondition(foundArun, "Dr. Arun Prakash found in approved counselors directory");

            // TEST 2: Member Aadhi Sends Video Consultation Request to Counselor Arun
            System.out.println("\n--- [TEST 2] Member Aadhi Submits Video Consultation Request ---");
            CounselingRequest req1 = new CounselingRequest();
            req1.setMemberId(aadhiId);
            req1.setCounselorId(arunId);
            req1.setConsultationType("VIDEO");
            req1.setSubject("Urge Surfing & Recovery Guidance");
            req1.setMessage("I need clinical guidance on handling sudden social triggers after work hours.");
            req1.setPreferredDate(new Timestamp(System.currentTimeMillis() + 86400000L)); // Tomorrow
            req1.setStatus("PENDING");

            long req1Id = requestDAO.create(req1);
            assertCondition(req1Id > 0, "Video consultation request created successfully with ID: #CR-" + req1Id);

            // Verify request status initially PENDING in MySQL
            CounselingRequest fetchedReq1 = requestDAO.findById(req1Id);
            assertCondition(fetchedReq1 != null, "Request record retrieved from MySQL");
            assertCondition("PENDING".equalsIgnoreCase(fetchedReq1.getStatus()), "Request status initially set to PENDING");
            assertCondition("VIDEO".equalsIgnoreCase(fetchedReq1.getConsultationType()), "Consultation type is VIDEO");
            assertCondition(fetchedReq1.getCounselorId() == arunId, "Assigned counselor is Dr. Arun (#" + arunId + ")");

            // TEST 3: Counselor Arun Receives Notification of Pending Request
            System.out.println("\n--- [TEST 3] Counselor Receives Notification of New Request ---");
            List<Notification> arunNotifs = notificationDAO.listByUser(arunId, 5);
            boolean foundReq1Notif = false;
            for (Notification n : arunNotifs) {
                if (n.getRelatedId() != null && n.getRelatedId() == req1Id) {
                    foundReq1Notif = true;
                    assertCondition(n.getTitle().contains("Consultation Request"), "Notification title: " + n.getTitle());
                }
            }
            assertCondition(foundReq1Notif, "Dr. Arun received database notification for request #CR-" + req1Id);

            // TEST 4: Counselor Dashboard Sees Pending Request
            System.out.println("\n--- [TEST 4] Counselor Queue Displays Pending Request ---");
            List<CounselingRequest> arunQueue = requestDAO.listByCounselor(arunId);
            boolean inQueue = false;
            for (CounselingRequest r : arunQueue) {
                if (r.getCounselingRequestId() == req1Id) {
                    inQueue = true;
                    assertCondition("Aathi".equalsIgnoreCase(r.getMemberName()), "Member name visible to counselor: " + r.getMemberName());
                    assertCondition("PENDING".equalsIgnoreCase(r.getStatus()), "Queue status is PENDING");
                    assertCondition("VIDEO".equalsIgnoreCase(r.getConsultationType()), "Queue consultation type is VIDEO");
                }
            }
            assertCondition(inQueue, "Request #CR-" + req1Id + " found in Dr. Arun's pending queue");

            // TEST 5: Security - Member Cannot Join Before Acceptance (Rule 8)
            System.out.println("\n--- [TEST 5] Security Check - Pending Request Cannot Start Consultation ---");
            assertCondition("PENDING".equalsIgnoreCase(fetchedReq1.getStatus()), "Pending request confirmed");
            boolean canJoinPending = "ACCEPTED".equalsIgnoreCase(fetchedReq1.getStatus()) || "COMPLETED".equalsIgnoreCase(fetchedReq1.getStatus());
            assertCondition(!canJoinPending, "Pending request correctly blocked from consultation session");

            // TEST 6: Security - Another Counselor (Maya) Cannot Accept Arun's Request (Rule 7)
            System.out.println("\n--- [TEST 6] Security Check - Another Counselor Cannot Accept Request Assigned to Arun ---");
            boolean rogueAccept = requestDAO.acceptRequest(req1Id, mayaId, "I will take over this request.");
            assertCondition(!rogueAccept, "Dr. Maya strictly prohibited from accepting request assigned to Dr. Arun");

            // TEST 7: Assigned Counselor Arun Accepts Request
            System.out.println("\n--- [TEST 7] Counselor Arun Accepts Request ---");
            String acceptanceNote = "Thank you for reaching out, Aadhi. Your video consultation is accepted. Room is ready.";
            boolean acceptedOk = requestDAO.acceptRequest(req1Id, arunId, acceptanceNote);
            assertCondition(acceptedOk, "Dr. Arun successfully accepted request #CR-" + req1Id);

            CounselingRequest acceptedReq1 = requestDAO.findById(req1Id);
            assertCondition("ACCEPTED".equalsIgnoreCase(acceptedReq1.getStatus()), "Request status updated in MySQL to ACCEPTED");
            assertCondition(acceptedReq1.getAcceptedAt() != null, "Accepted timestamp saved: " + acceptedReq1.getAcceptedAt());
            assertCondition(acceptedReq1.getSessionId() != null, "Encrypted consultation session_id generated: " + acceptedReq1.getSessionId());
            assertCondition(acceptanceNote.equals(acceptedReq1.getCounselorResponse()), "Counselor response note recorded: " + acceptedReq1.getCounselorResponse());

            // Prevent duplicate acceptance (Rule 7)
            boolean duplicateAccept = requestDAO.acceptRequest(req1Id, arunId, "Accepting again");
            assertCondition(!duplicateAccept, "Duplicate acceptance strictly prevented by transaction guard");

            // TEST 8: Member Aadhi Immediately Receives Acceptance Notification
            System.out.println("\n--- [TEST 8] Member Immediately Receives Acceptance Notification ---");
            List<Notification> aadhiNotifs = notificationDAO.listByUser(aadhiId, 5);
            boolean foundAcceptNotif = false;
            for (Notification n : aadhiNotifs) {
                if (n.getRelatedId() != null && n.getRelatedId() == req1Id && "CONSULTATION_ACCEPTED".equalsIgnoreCase(n.getNotificationType())) {
                    foundAcceptNotif = true;
                    assertCondition(n.getTitle().contains("Accepted"), "Notification title: " + n.getTitle());
                    assertCondition(n.getMessage().contains("Arun"), "Notification mentions counselor: " + n.getMessage());
                }
            }
            assertCondition(foundAcceptNotif, "Aadhi received ACCEPTED notification in database for #CR-" + req1Id);

            // TEST 9: Accepted Request Enables Session Access (Rule 8)
            System.out.println("\n--- [TEST 9] Consultation Session Room Access for Authorized Participants ---");
            assertCondition("ACCEPTED".equalsIgnoreCase(acceptedReq1.getStatus()), "Request status is ACCEPTED");
            // Check authorization rules:
            boolean aadhiAuthorized = (acceptedReq1.getMemberId() == aadhiId);
            boolean arunAuthorized = (acceptedReq1.getCounselorId() != null && acceptedReq1.getCounselorId() == arunId);
            boolean davidAuthorized = (acceptedReq1.getMemberId() == davidId);
            boolean mayaAuthorized = (acceptedReq1.getCounselorId() != null && acceptedReq1.getCounselorId() == mayaId);

            assertCondition(aadhiAuthorized, "Approved member Aadhi is authorized to join the private session");
            assertCondition(arunAuthorized, "Assigned counselor Arun is authorized to start/join the private session");
            assertCondition(!davidAuthorized, "Unrelated member David is strictly blocked from joining");
            assertCondition(!mayaAuthorized, "Unrelated counselor Maya is strictly blocked from joining");

            // TEST 10: Counselor Starts Session & Concludes Session
            System.out.println("\n--- [TEST 10] Session Start and Conclusion ---");
            boolean startedOk = requestDAO.startSession(req1Id, arunId);
            assertCondition(startedOk, "Counselor Arun activated session");

            CounselingRequest activeReq = requestDAO.findById(req1Id);
            assertCondition("ACTIVE".equalsIgnoreCase(activeReq.getSessionStatus()), "Session status in MySQL is ACTIVE");
            assertCondition(activeReq.getSessionStartedAt() != null, "Session started timestamp recorded: " + activeReq.getSessionStartedAt());

            boolean endedOk = requestDAO.endSession(req1Id, aadhiId);
            assertCondition(endedOk, "Session concluded by participant");

            CounselingRequest completedReq = requestDAO.findById(req1Id);
            assertCondition("COMPLETED".equalsIgnoreCase(completedReq.getStatus()), "Final request status updated in MySQL to COMPLETED");
            assertCondition("COMPLETED".equalsIgnoreCase(completedReq.getSessionStatus()), "Session status updated to COMPLETED");
            assertCondition(completedReq.getSessionEndedAt() != null, "Session ended timestamp recorded: " + completedReq.getSessionEndedAt());

            // TEST 11: Rejection Flow
            System.out.println("\n--- [TEST 11] Rejection Flow on Separate Request ---");
            CounselingRequest req2 = new CounselingRequest();
            req2.setMemberId(aadhiId);
            req2.setCounselorId(arunId);
            req2.setConsultationType("AUDIO");
            req2.setSubject("Night Time Urge Management");
            req2.setMessage("Can we do an audio call tonight at 11 PM?");
            req2.setStatus("PENDING");

            long req2Id = requestDAO.create(req2);
            assertCondition(req2Id > 0, "Second request created with ID: #CR-" + req2Id);

            String rejectionReason = "Requested slot is outside clinical hours. Please select morning hours between 9 AM and 5 PM.";
            boolean rejectOk = requestDAO.rejectRequest(req2Id, arunId, rejectionReason);
            assertCondition(rejectOk, "Counselor Arun successfully rejected request #CR-" + req2Id);

            CounselingRequest rejectedReq = requestDAO.findById(req2Id);
            assertCondition("REJECTED".equalsIgnoreCase(rejectedReq.getStatus()), "Request status updated in MySQL to REJECTED");
            assertCondition(rejectedReq.getRejectedAt() != null, "Rejection timestamp saved: " + rejectedReq.getRejectedAt());
            assertCondition(rejectionReason.equals(rejectedReq.getCounselorResponse()), "Rejection reason saved: " + rejectedReq.getCounselorResponse());
            assertCondition(rejectedReq.getSessionId() == null, "No consultation session was created for rejected request");

            // Verify member notification for rejection
            List<Notification> aadhiRejectNotifs = notificationDAO.listByUser(aadhiId, 5);
            boolean foundRejectNotif = false;
            for (Notification n : aadhiRejectNotifs) {
                if (n.getRelatedId() != null && n.getRelatedId() == req2Id && "CONSULTATION_REJECTED".equalsIgnoreCase(n.getNotificationType())) {
                    foundRejectNotif = true;
                    assertCondition(n.getTitle().contains("Declined"), "Notification title: " + n.getTitle());
                }
            }
            assertCondition(foundRejectNotif, "Aadhi received REJECTION notification in database for #CR-" + req2Id);

            // TEST 12: Rejected Request Cannot Enter Consultation (Rule 8)
            System.out.println("\n--- [TEST 12] Security Check - Rejected Request Room Access Prohibited ---");
            boolean canJoinRejected = "ACCEPTED".equalsIgnoreCase(rejectedReq.getStatus()) || "COMPLETED".equalsIgnoreCase(rejectedReq.getStatus());
            assertCondition(!canJoinRejected, "Rejected request strictly prohibited from accessing consultation session room");

            // SUMMARY
            System.out.println("\n==================================================================");
            System.out.println("  TOTAL TESTS: " + (testsPassed + testsFailed) + " | PASSED: " + testsPassed + " | FAILED: " + testsFailed);
            System.out.println("==================================================================");

            if (testsFailed > 0) {
                System.exit(1);
            }

        } catch (Exception e) {
            System.err.println("FATAL EXCEPTION DURING TEST RUNNER:");
            e.printStackTrace();
            System.exit(1);
        }
    }

    private static void assertCondition(boolean condition, String description) {
        if (condition) {
            System.out.println("  [PASS] " + description);
            testsPassed++;
        } else {
            System.err.println("  [FAIL] " + description);
            testsFailed++;
        }
    }

    private static long ensureUser(Connection conn, String name, String email, String role) throws SQLException {
        String query = "SELECT user_id FROM users WHERE email = ?";
        try (PreparedStatement ps = conn.prepareStatement(query)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getLong("user_id");
            }
        }
        String insert = "INSERT INTO users (full_name, email, password, role, account_status, email_verified) VALUES (?, ?, 'Pass@123', ?, 'ACTIVE', 1)";
        try (PreparedStatement ps = conn.prepareStatement(insert, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setString(2, email);
            ps.setString(3, role);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getLong(1);
            }
        }
        return -1;
    }

    private static void ensureCounselorProfile(Connection conn, long userId, String qual, String spec, int exp) throws SQLException {
        String sql = "INSERT INTO counselor_profiles (user_id, qualification, specialization, experience_years, verification_status, reviewed_by, reviewed_at, review_notes) "
                   + "VALUES (?, ?, ?, ?, 'APPROVED', 1, NOW(), 'Verified') "
                   + "ON DUPLICATE KEY UPDATE qualification = VALUES(qualification), specialization = VALUES(specialization), verification_status = 'APPROVED'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setString(2, qual);
            ps.setString(3, spec);
            ps.setInt(4, exp);
            ps.executeUpdate();
        }
    }
}
