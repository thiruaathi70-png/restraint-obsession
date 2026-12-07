package com.restraintobsession.test;

import com.restraint.util.ValidationUtil;
import com.restraint.util.ValidationUtil.AgeValidationResult;
import com.restraintobsession.config.DBConfig;
import com.restraintobsession.dao.CounselingRequestDAO;
import com.restraintobsession.dao.CounselorAvailabilityDAO;
import com.restraintobsession.dao.CounselorProfileDAO;
import com.restraintobsession.dao.FeedbackDAO;
import com.restraintobsession.dao.NotificationDAO;
import com.restraintobsession.model.CounselingRequest;
import com.restraintobsession.model.CounselorAvailability;
import com.restraintobsession.model.CounselorProfile;
import com.restraintobsession.model.Feedback;
import com.restraintobsession.model.Notification;
import com.restraintobsession.service.AdminService;
import com.restraintobsession.util.AppTimeUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Verifies all Company Review Final Corrections against live MySQL database and DAOs/Services.
 * Cleans up all temporary test records after execution.
 */
public class CompanyReviewVerificationTest {

    private static int passed = 0;
    private static int failed = 0;

    private static void check(String name, boolean cond, String detail) {
        if (cond) {
            passed++;
            System.out.println("  [PASS] " + name);
        } else {
            failed++;
            System.err.println("  [FAIL] " + name + (detail != null ? " -> " + detail : ""));
        }
    }

    public static void main(String[] args) throws Exception {
        System.out.println("================================================================================");
        System.out.println("  RESTRAINT OBSESSION - COMPANY REVIEW FINAL CORRECTIONS VERIFICATION");
        System.out.println("================================================================================");

        testRoleSpecificRegistrationDob();
        testVisitorFeedbackSubmission();
        testWeeklyAvailabilityUniqueWeekdays();
        testBookingSlotLockingAndConcurrency();
        testConsultationSessionWindowAccess();
        testAdminCounselorDefaultSorting();
        testNotificationReadPersistence();
        testAdminPasswordResetSecurity();

        System.out.println("--------------------------------------------------------------------------------");
        System.out.println("SUMMARY: PASSED=" + passed + " | FAILED=" + failed);
        System.out.println("================================================================================");
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void testRoleSpecificRegistrationDob() {
        System.out.println("\n[1] Role-Specific Registration DOB Validation");
        LocalDate ref = LocalDate.of(2026, 11, 12);
        DateTimeFormatter fmt = DateTimeFormatter.ISO_LOCAL_DATE;

        AgeValidationResult m18 = ValidationUtil.validateDobForRole(ref.minusYears(18).format(fmt), "MEMBER", ref);
        check("Member aged exactly 18 can register", m18.isValid(), m18.getErrorMessage());

        AgeValidationResult m17 = ValidationUtil.validateDobForRole(ref.minusYears(18).plusDays(1).format(fmt), "MEMBER", ref);
        check("Member below 18 (1 day short) is rejected", !m17.isValid(), m17.getErrorMessage());

        AgeValidationResult c25 = ValidationUtil.validateDobForRole(ref.minusYears(25).format(fmt), "COUNSELOR", ref);
        check("Counselor aged exactly 25 can register", c25.isValid(), c25.getErrorMessage());

        AgeValidationResult c24 = ValidationUtil.validateDobForRole(ref.minusYears(25).plusDays(1).format(fmt), "COUNSELOR", ref);
        check("Counselor below 25 (24y364d) is rejected", !c24.isValid(), c24.getErrorMessage());

        AgeValidationResult c20 = ValidationUtil.validateDobForRole(ref.minusYears(20).format(fmt), "COUNSELOR", ref);
        check("Counselor aged 20 is rejected", !c20.isValid(), c20.getErrorMessage());

        AgeValidationResult fut = ValidationUtil.validateDobForRole(ref.plusDays(1).format(fmt), "COUNSELOR", ref);
        check("Future DOB is rejected", !fut.isValid(), fut.getErrorMessage());
    }

    private static void testVisitorFeedbackSubmission() throws Exception {
        System.out.println("\n[2] Visitor Unauthenticated Feedback Submission");
        FeedbackDAO dao = new FeedbackDAO();
        Feedback fb = new Feedback();
        fb.setUserId(null);
        fb.setName("QA Visitor");
        fb.setEmail("visitor_qa@example.com");
        fb.setSubject("Website Usability");
        fb.setMessage("Automated verification feedback message without login.");
        fb.setRating(5);
        long id = dao.create(fb);
        check("Visitor feedback inserted into MySQL without user_id", id > 0, "id=" + id);
        if (id > 0) {
            try (Connection c = DBConfig.getConnection();
                 PreparedStatement ps = c.prepareStatement("DELETE FROM feedback WHERE feedback_id = ?")) {
                ps.setLong(1, id);
                ps.executeUpdate();
            }
        }
    }

    private static void testWeeklyAvailabilityUniqueWeekdays() throws Exception {
        System.out.println("\n[3] Counselor Weekly Availability Unique Weekdays & DB Constraint");
        try (Connection c = DBConfig.getConnection()) {
            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery(
                     "SELECT COUNT(*) FROM (SELECT counselor_id, day_of_week FROM counselor_availability GROUP BY counselor_id, day_of_week HAVING COUNT(*) > 1) t")) {
                rs.next();
                check("Zero duplicate (counselor_id, day_of_week) rows in DB", rs.getInt(1) == 0, "dups=" + rs.getInt(1));
            }
        }

        // Test saveWeeklySchedule on a temporary counselor
        long tempCounselorId = createTempUser("qa_avail_" + System.nanoTime() + "@test.local", "COUNSELOR");
        try {
            CounselorAvailabilityDAO dao = new CounselorAvailabilityDAO();
            List<CounselorAvailability> list = new ArrayList<>();
            CounselorAvailability mon = new CounselorAvailability();
            mon.setCounselorId(tempCounselorId);
            mon.setDayOfWeek("MONDAY");
            mon.setStartTime(Time.valueOf("09:00:00"));
            mon.setEndTime(Time.valueOf("17:00:00"));
            mon.setSessionDurationMinutes(60);
            mon.setAvailable(true);
            list.add(mon);

            CounselorAvailability wed = new CounselorAvailability();
            wed.setCounselorId(tempCounselorId);
            wed.setDayOfWeek("WEDNESDAY");
            wed.setStartTime(Time.valueOf("10:00:00"));
            wed.setEndTime(Time.valueOf("15:00:00"));
            wed.setSessionDurationMinutes(60);
            wed.setAvailable(true);
            list.add(wed);

            boolean saved = dao.saveWeeklySchedule(tempCounselorId, list);
            List<CounselorAvailability> loaded = dao.listByCounselor(tempCounselorId);
            check("saveWeeklySchedule saves only selected days (2 days)", saved && loaded.size() == 2, "size=" + loaded.size());

            // Try inserting duplicate MONDAY via create() - must fail due to UNIQUE constraint
            long dupId = dao.create(mon);
            check("DB UNIQUE constraint blocks duplicate weekday insert", dupId <= 0, "dupId=" + dupId);
        } finally {
            deleteTempUser(tempCounselorId);
        }
    }

    private static void testBookingSlotLockingAndConcurrency() throws Exception {
        System.out.println("\n[4] Booking Slot Locking, Overlap & Concurrent Booking Protection");
        long counselorId = createTempUser("qa_c_slot_" + System.nanoTime() + "@test.local", "COUNSELOR");
        long member1 = createTempUser("qa_m1_slot_" + System.nanoTime() + "@test.local", "MEMBER");
        long member2 = createTempUser("qa_m2_slot_" + System.nanoTime() + "@test.local", "MEMBER");

        try {
            try (Connection c = DBConfig.getConnection();
                 PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO counselor_profiles (user_id, qualification, specialization, professional_registration_number, verification_status) VALUES (?, 'MD', 'Recovery', ?, 'APPROVED')")) {
                ps.setLong(1, counselorId);
                ps.setString(2, "QA-LIC-" + counselorId);
                ps.executeUpdate();
            }

            LocalDate tomorrow = AppTimeUtil.today().plusDays(1);
            CounselorAvailabilityDAO availDAO = new CounselorAvailabilityDAO();
            CounselorAvailability av = new CounselorAvailability();
            av.setCounselorId(counselorId);
            av.setDayOfWeek(tomorrow.getDayOfWeek().name());
            av.setStartTime(Time.valueOf("09:00:00"));
            av.setEndTime(Time.valueOf("17:00:00"));
            av.setSessionDurationMinutes(60);
            av.setAvailable(true);
            availDAO.create(av);

            CounselingRequestDAO reqDAO = new CounselingRequestDAO();
            LocalTime slotTime = LocalTime.of(10, 0);

            // Insert two PENDING requests manually (simulating pre-existing pending requests for same slot)
            long req1Id = insertPendingRequest(member1, counselorId, Timestamp.valueOf(LocalDateTime.of(tomorrow, slotTime)), "Slot Test 1");
            long req2Id = insertPendingRequest(member2, counselorId, Timestamp.valueOf(LocalDateTime.of(tomorrow, slotTime)), "Slot Test 2");

            // Concurrent accept race between req1 and req2
            ExecutorService pool = Executors.newFixedThreadPool(2);
            Callable<CounselingRequestDAO.BookingResult> task1 = () -> reqDAO.acceptRequestWithLocking(req1Id, counselorId, "Accepted 1");
            Callable<CounselingRequestDAO.BookingResult> task2 = () -> reqDAO.acceptRequestWithLocking(req2Id, counselorId, "Accepted 2");
            List<Future<CounselingRequestDAO.BookingResult>> futures = pool.invokeAll(java.util.Arrays.asList(task1, task2));
            pool.shutdown();

            int successCount = 0;
            for (Future<CounselingRequestDAO.BookingResult> f : futures) {
                if (f.get().success) successCount++;
            }
            check("Concurrent accept on same slot allows ONLY ONE winner", successCount == 1, "successCount=" + successCount);

            // Verify losing request was auto-rejected and member notified
            CounselingRequest r1 = reqDAO.findById(req1Id);
            CounselingRequest r2 = reqDAO.findById(req2Id);
            boolean oneAcceptedOneRejected =
                    ("ACCEPTED".equals(r1.getStatus()) && "REJECTED".equals(r2.getStatus())) ||
                    ("ACCEPTED".equals(r2.getStatus()) && "REJECTED".equals(r1.getStatus()));
            check("Conflicting pending request auto-rejected when slot locked", oneAcceptedOneRejected,
                    "r1=" + r1.getStatus() + ", r2=" + r2.getStatus());

            // Verify slot disappears from available slots (is in booked times)
            boolean isBooked = reqDAO.getBookedTimesForCounselorAndDate(counselorId, tomorrow, null).contains(slotTime);
            check("Locked slot is marked booked/unavailable", isBooked, null);

            // Verify another member cannot book same slot
            CounselingRequest newReq = new CounselingRequest();
            newReq.setMemberId(member2);
            newReq.setCounselorId(counselorId);
            newReq.setConsultationType("VIDEO");
            newReq.setSubject("Late Attempt");
            CounselingRequestDAO.BookingResult conflictBook = reqDAO.createWithSlotValidation(newReq, tomorrow, slotTime);
            check("New booking for locked slot is rejected (409)", !conflictBook.success && conflictBook.httpStatus == 409,
                    "http=" + conflictBook.httpStatus);

            // Verify other slot (11:00) remains available
            CounselingRequest otherReq = new CounselingRequest();
            otherReq.setMemberId(member2);
            otherReq.setCounselorId(counselorId);
            otherReq.setConsultationType("VIDEO");
            otherReq.setSubject("Different Slot");
            CounselingRequestDAO.BookingResult otherBook = reqDAO.createWithSlotValidation(otherReq, tomorrow, LocalTime.of(11, 0));
            check("Other time slot (11:00) remains available", otherBook.success, otherBook.errorMessage);
        } finally {
            deleteTempUser(member2);
            deleteTempUser(member1);
            deleteTempUser(counselorId);
        }
    }

    private static void testConsultationSessionWindowAccess() {
        System.out.println("\n[5] Consultation Video/Audio/Chat Session Window Access Control");
        CounselingRequestDAO dao = new CounselingRequestDAO();
        LocalDateTime now = LocalDateTime.now(AppTimeUtil.getAppZoneId());

        CounselingRequest futureAccepted = new CounselingRequest();
        futureAccepted.setCounselingRequestId(1001L);
        futureAccepted.setMemberId(10L);
        futureAccepted.setCounselorId(20L);
        futureAccepted.setStatus("ACCEPTED");
        futureAccepted.setSessionStatus("NOT_STARTED");
        futureAccepted.setPreferredDate(Timestamp.valueOf(now.plusHours(2)));

        CounselingRequestDAO.SessionAccessResult beforeRes = dao.validateSessionAccess(futureAccepted, 10L);
        check("Access blocked before appointment time ('Session has not started yet')",
                !beforeRes.allowed && beforeRes.message.contains("Session has not started yet"), beforeRes.message);

        CounselingRequest activeAccepted = new CounselingRequest();
        activeAccepted.setCounselingRequestId(1002L);
        activeAccepted.setMemberId(10L);
        activeAccepted.setCounselorId(20L);
        activeAccepted.setStatus("ACCEPTED");
        activeAccepted.setSessionStatus("ACTIVE");
        activeAccepted.setPreferredDate(Timestamp.valueOf(now.minusMinutes(10)));

        check("Member allowed during valid booking window", dao.validateSessionAccess(activeAccepted, 10L).allowed, null);
        check("Counselor allowed during valid booking window", dao.validateSessionAccess(activeAccepted, 20L).allowed, null);
        check("Unauthorized third party (user 99) denied", !dao.validateSessionAccess(activeAccepted, 99L).allowed, null);

        CounselingRequest expiredAccepted = new CounselingRequest();
        expiredAccepted.setCounselingRequestId(1003L);
        expiredAccepted.setMemberId(10L);
        expiredAccepted.setCounselorId(20L);
        expiredAccepted.setStatus("ACCEPTED");
        expiredAccepted.setSessionStatus("NOT_STARTED");
        expiredAccepted.setPreferredDate(Timestamp.valueOf(now.minusHours(2)));

        CounselingRequestDAO.SessionAccessResult afterRes = dao.validateSessionAccess(expiredAccepted, 10L);
        check("Access blocked after session expiry", !afterRes.allowed && afterRes.message.toLowerCase().contains("expired"), afterRes.message);

        CounselingRequest cancelledReq = new CounselingRequest();
        cancelledReq.setCounselingRequestId(1004L);
        cancelledReq.setMemberId(10L);
        cancelledReq.setCounselorId(20L);
        cancelledReq.setStatus("CANCELLED");
        cancelledReq.setPreferredDate(Timestamp.valueOf(now.minusMinutes(5)));
        check("Cancelled booking denied", !dao.validateSessionAccess(cancelledReq, 10L).allowed, null);
    }

    private static void testAdminCounselorDefaultSorting() {
        System.out.println("\n[6] Admin Counselor Applications Default Sorting");
        CounselorProfileDAO dao = new CounselorProfileDAO();
        List<CounselorProfile> list = dao.listCounselorsForAdmin(null, "all");
        boolean seenNonPending = false;
        boolean orderValid = true;
        for (CounselorProfile cp : list) {
            String st = cp.getVerificationStatus();
            if (!"PENDING".equalsIgnoreCase(st)) {
                seenNonPending = true;
            } else if (seenNonPending) {
                orderValid = false;
                break;
            }
        }
        check("PENDING counselor applications appear before APPROVED/REJECTED", orderValid, "total=" + list.size());
    }

    private static void testNotificationReadPersistence() throws Exception {
        System.out.println("\n[7] Notification Mark-As-Read Persistence");
        long mId = createTempUser("qa_notif_" + System.nanoTime() + "@test.local", "MEMBER");
        try {
            NotificationDAO nDao = new NotificationDAO();
            Notification notif = new Notification();
            notif.setUserId(mId);
            notif.setTitle("QA Notice");
            notif.setMessage("Testing read persistence");
            notif.setNotificationType("INFO");
            nDao.create(notif);
            List<Notification> list = nDao.listByUser(mId, 10, "ALL");
            check("Notification created for user", !list.isEmpty(), null);
            if (!list.isEmpty()) {
                long nid = list.get(0).getNotificationId();
                boolean marked = nDao.markAsRead(nid, mId);
                int unreadAfter = nDao.countUnread(mId);
                check("Notification marked as read and persisted in MySQL", marked && unreadAfter == 0, "unread=" + unreadAfter);
            }
        } finally {
            deleteTempUser(mId);
        }
    }

    private static void testAdminPasswordResetSecurity() throws Exception {
        System.out.println("\n[8] Admin Password Reset Security");
        long adminId = 1L;
        long mId = createTempUser("qa_pwd_" + System.nanoTime() + "@test.local", "MEMBER");
        try {
            AdminService svc = new AdminService();
            AdminService.PasswordResetResult res = svc.adminResetPassword(adminId, mId, "127.0.0.1", "http://localhost:8080/Restraint_Obsession_FullStack");
            check("Admin can reset member password and gets one-time temp password",
                    res.success && res.temporaryPassword != null && res.temporaryPassword.length() >= 8, res.message);
            try (Connection c = DBConfig.getConnection();
                 PreparedStatement ps = c.prepareStatement("SELECT password, must_change_password FROM users WHERE user_id = ?")) {
                ps.setLong(1, mId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        String hash = rs.getString("password");
                        int mustChange = rs.getInt("must_change_password");
                        check("Stored password is BCrypt hash (not plaintext) and must_change_password=1",
                                hash != null && hash.startsWith("$2") && !hash.equals(res.temporaryPassword) && mustChange == 1,
                                "mustChange=" + mustChange);
                    }
                }
            }
        } finally {
            deleteTempUser(mId);
        }
    }

    private static long createTempUser(String email, String role) throws Exception {
        try (Connection c = DBConfig.getConnection();
             PreparedStatement ps = c.prepareStatement(
                 "INSERT INTO users (full_name, email, password, role, account_status, email_verified) VALUES (?, ?, '$2a$10$dummyhashvalue123456789012345678901234567890', ?, 'ACTIVE', 1)",
                 Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, "QA Temp " + role);
            ps.setString(2, email);
            ps.setString(3, role);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    private static void deleteTempUser(long userId) {
        try (Connection c = DBConfig.getConnection()) {
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM notifications WHERE user_id = ?")) {
                ps.setLong(1, userId);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM counseling_requests WHERE member_id = ? OR counselor_id = ?")) {
                ps.setLong(1, userId);
                ps.setLong(2, userId);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM users WHERE user_id = ?")) {
                ps.setLong(1, userId);
                ps.executeUpdate();
            }
        } catch (Exception ignored) {}
    }

    private static long insertPendingRequest(long memberId, long counselorId, Timestamp preferredDate, String subject) throws Exception {
        try (Connection c = DBConfig.getConnection();
             PreparedStatement ps = c.prepareStatement(
                 "INSERT INTO counseling_requests (member_id, counselor_id, consultation_type, subject, message, preferred_date, status) VALUES (?, ?, 'VIDEO', ?, 'QA test', ?, 'PENDING')",
                 Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, memberId);
            ps.setLong(2, counselorId);
            ps.setString(3, subject);
            ps.setTimestamp(4, preferredDate);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }
}
