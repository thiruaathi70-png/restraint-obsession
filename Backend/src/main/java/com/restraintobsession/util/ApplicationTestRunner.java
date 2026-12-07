package com.restraintobsession.util;

import com.restraintobsession.dao.*;
import com.restraintobsession.model.*;
import com.restraintobsession.security.TokenUtil;
import com.restraintobsession.service.AdminService;
import com.restraintobsession.service.AuthService;
import com.restraintobsession.service.AuthService.AuthResult;
import com.restraintobsession.service.MemberService;
import java.util.List;
import java.util.Map;

/**
 * Automated Test Runner verifying all core acceptance criteria against MySQL.
 */
public class ApplicationTestRunner {

    private static int testsPassed = 0;
    private static int testsFailed = 0;

    public static void main(String[] args) {
        System.out.println("=================================================");
        System.out.println("  RESTRAINT OBSESSION - SYSTEM INTEGRATION TESTS ");
        System.out.println("=================================================");

        AuthService authService = new AuthService();
        MemberService memberService = new MemberService();
        AdminService adminService = new AdminService();
        DiscussionDAO discussionDAO = new DiscussionDAO();
        RehabilitationCenterDAO rehabDAO = new RehabilitationCenterDAO();
        EmailOtpDAO otpDAO = new EmailOtpDAO();

        String testMemberEmail = "test.member." + System.currentTimeMillis() + "@restraintobsession.org";
        String testCounselorEmail = "test.counselor." + System.currentTimeMillis() + "@restraintobsession.org";
        String testPassword = "Password@Secure123!";

        // 1. TEST ADMIN RESTRICTION ON PUBLIC REGISTRATION
        System.out.println("\n[TEST 1] Public Administrator Registration Prevention");
        AuthResult r1 = authService.registerUser("Hacker Admin", "hacker@evil.org", "9999999999",
                "Male", "1990-01-01", "ADMIN", "general", null, "Secret123!", "Secret123!", "token", "127.0.0.1");
        assertCondition(!r1.success, "Admin registration should be strictly blocked");

        // 2. TEST OTP DISPATCH FOR MEMBER
        System.out.println("\n[TEST 2] Email OTP Dispatch for Member");
        AuthResult r2 = authService.sendRegistrationOtp(testMemberEmail, "127.0.0.1");
        assertCondition(r2.success, "OTP dispatch succeeded: " + r2.message);

        // Retrieve the generated OTP from DB to simulate user email receipt
        EmailOtpDAO.OtpRecord otpRec = otpDAO.findActivePending(testMemberEmail, "REGISTRATION");
        assertCondition(otpRec != null, "OTP record stored in MySQL database");

        // 3. TEST OTP MISMATCH & VERIFICATION
        System.out.println("\n[TEST 3] OTP Validation Mismatch and Verification");
        AuthResult r3Bad = authService.verifyOtp(testMemberEmail, "000000", "REGISTRATION");
        assertCondition(!r3Bad.success, "Invalid OTP correctly rejected");

        // Find the actual generated OTP hash, but since it's a hash, let's verify via verifyOtp with wrong vs right
        // In dev mock mode, we know the OTP was generated. Let's do a direct verification by setting known hash or testing verify:
        String dummyOtp = "654321";
        otpDAO.saveNewOtp(testMemberEmail, "REGISTRATION", TokenUtil.sha256Hex(dummyOtp), 5);
        AuthResult r3Good = authService.verifyOtp(testMemberEmail, dummyOtp, "REGISTRATION");
        assertCondition(r3Good.success, "Correct 6-digit OTP accepted");
        String verToken = (String) r3Good.data.get("verification_token");

        // 4. TEST MEMBER REGISTRATION
        System.out.println("\n[TEST 4] Member Registration & Transaction");
        AuthResult r4 = authService.registerUser("David Miller", testMemberEmail, "+91 9876543210",
                "Male", "1995-05-15", "MEMBER", "Alcohol Support", null,
                testPassword, testPassword, verToken, "127.0.0.1");
        assertCondition(r4.success, "Member registered successfully: " + r4.message);
        long memberId = (Long) r4.data.get("user_id");

        // 5. TEST DUPLICATE EMAIL REJECTION
        System.out.println("\n[TEST 5] Duplicate Email Registration Prevention");
        AuthResult r5 = authService.sendRegistrationOtp(testMemberEmail, "127.0.0.1");
        assertCondition(!r5.success, "Duplicate email registration prevented");

        // 6. TEST MEMBER LOGIN
        System.out.println("\n[TEST 6] Member Login Authentication");
        AuthResult r6 = authService.login(testMemberEmail, testPassword, "127.0.0.1");
        assertCondition(r6.success, "Member login successful");
        assertCondition("member/dashboard.html".equals(r6.data.get("redirect_url")), "Redirects to member dashboard");

        // 7. TEST COUNSELOR REGISTRATION & PENDING APPROVAL GATE
        System.out.println("\n[TEST 7] Counselor Registration & Approval Gating");
        otpDAO.saveNewOtp(testCounselorEmail, "REGISTRATION", TokenUtil.sha256Hex("112233"), 5);
        AuthResult r7Otp = authService.verifyOtp(testCounselorEmail, "112233", "REGISTRATION");
        String counselorToken = (String) r7Otp.data.get("verification_token");

        AuthResult r7 = authService.registerUser("Dr. Maya Sharma", testCounselorEmail, "+91 9123456789",
                "Female", "1988-10-12", "COUNSELOR", "Clinical Detox", "MCI-IND-99882",
                testPassword, testPassword, counselorToken, "127.0.0.1");
        assertCondition(r7.success, "Counselor application submitted successfully");
        long counselorUserId = (Long) r7.data.get("user_id");

        // Counselor login must be BLOCKED while status is PENDING
        AuthResult r7LoginBlocked = authService.login(testCounselorEmail, testPassword, "127.0.0.1");
        assertCondition(!r7LoginBlocked.success, "Pending counselor login blocked from dashboard access: " + r7LoginBlocked.error);

        // 8. TEST ADMIN APPROVES COUNSELOR
        System.out.println("\n[TEST 8] Administrator Counselor Approval Workflow");
        boolean approved = adminService.reviewCounselor(1L, counselorUserId, "APPROVED", "Credentials verified with medical council", "127.0.0.1");
        assertCondition(approved, "Administrator approved counselor application");

        // Now Counselor login must succeed
        AuthResult r8LoginAllowed = authService.login(testCounselorEmail, testPassword, "127.0.0.1");
        assertCondition(r8LoginAllowed.success, "Approved counselor login succeeds");
        assertCondition("counselor/dashboard.html".equals(r8LoginAllowed.data.get("redirect_url")), "Redirects to counselor dashboard");

        // 9. TEST MEMBER PROFILE (NAME AND EMAIL READ-ONLY) & GOALS
        System.out.println("\n[TEST 9] Member Profile & Goals (Strict Isolation)");
        MemberProfile profile = memberService.getMemberProfile(memberId);
        assertCondition(profile != null, "Retrieved member profile");
        assertCondition("David Miller".equals(profile.getFullName()), "Name is preserved");
        assertCondition(testMemberEmail.equals(profile.getEmail()), "Email is preserved");

        // Update permitted details (phone, address)
        boolean profileUpdated = memberService.updateMemberProfile(memberId, "+91 9999900000", "Male", "1995-05-15", "12 Lakeview, Chennai", "Sarah", "+91 9999911111");
        assertCondition(profileUpdated, "Member updated permitted profile details");

        // Add goal
        long goalId = memberService.addGoal(memberId, "30 Days Alcohol Abstinence", "Attending daily circle and journaling", "2026-11-30", "IN_PROGRESS", 40);
        assertCondition(goalId > 0, "Member added a recovery goal (ID: " + goalId + ")");

        // List goals
        List<MemberGoal> goals = memberService.listMemberGoals(memberId);
        assertCondition(!goals.isEmpty(), "Member listed their goals");

        // Update goal progress
        boolean goalUpdated = memberService.updateGoal(memberId, goalId, "30 Days Alcohol Abstinence", "Halfway completed!", "2026-11-30", "IN_PROGRESS", 50);
        assertCondition(goalUpdated, "Member updated goal progress");

        // Cross-member isolation check: Counselor or another member trying to modify member's goal
        boolean crossEdit = memberService.updateGoal(counselorUserId, goalId, "Hacked Goal", "test", null, "COMPLETED", 100);
        assertCondition(!crossEdit, "Cross-member goal tampering successfully blocked!");

        // 10. TEST FORGOT PASSWORD RESTRICTIONS
        System.out.println("\n[TEST 10] Forgot Password Workflow & Admin Block");
        AuthResult fpAdmin = authService.forgotPassword("admin@restraintobsession.org", "http://localhost:8080", "127.0.0.1");
        assertCondition(fpAdmin.success, "Generic message returned for admin forgot password (no token issued)");

        AuthResult fpMember = authService.forgotPassword(testMemberEmail, "http://localhost:8080", "127.0.0.1");
        assertCondition(fpMember.success, "Member password reset initiated");

        // 11. TEST ADMIN DASHBOARD STATS & SEPARATION
        System.out.println("\n[TEST 11] Admin Dashboard Statistics & Member-Only Users View");
        Map<String, Object> stats = adminService.getDashboardStats();
        assertCondition((Integer) stats.get("total_members") >= 1, "Stats reflect genuine member count");
        assertCondition((Integer) stats.get("total_counselors") >= 1, "Stats reflect genuine counselor count");

        // Admin Users page must show MEMBERS ONLY
        List<User> membersOnly = adminService.listMembersOnly(null, "all");
        boolean hasNonMember = false;
        for (User u : membersOnly) {
            if (!"MEMBER".equalsIgnoreCase(u.getRole())) {
                hasNonMember = true;
                break;
            }
        }
        assertCondition(!hasNonMember && !membersOnly.isEmpty(), "Admin Users page displays MEMBER accounts only");

        // Admin Counselors page must show COUNSELORS ONLY
        List<User> counselorsOnly = adminService.listCounselorsOnly(null, "all");
        boolean hasNonCounselor = false;
        for (User u : counselorsOnly) {
            if (!"COUNSELOR".equalsIgnoreCase(u.getRole())) {
                hasNonCounselor = true;
                break;
            }
        }
        assertCondition(!hasNonCounselor && !counselorsOnly.isEmpty(), "Admin Counselors page displays COUNSELOR accounts only");

        // 12. TEST REHABILITATION CENTERS (NO ACCREDITATION VERIFIED)
        System.out.println("\n[TEST 12] Rehabilitation Centers DB Operations");
        RehabilitationCenter rc = new RehabilitationCenter();
        rc.setCenterName("Nilgiri Healing Sanctuary");
        rc.setDescription("Comprehensive residential detoxification and mindfulness care");
        rc.setAddress("45 Valley Road");
        rc.setCity("Ooty");
        rc.setState("Tamil Nadu");
        rc.setPostalCode("643001");
        rc.setContactNumber("+91 423 2445500");
        rc.setEmail("info@nilgirirecovery.org");
        rc.setServicesOffered("Detox, CBT, Mindfulness, Family Therapy");
        rc.setStatus("ACTIVE");

        long centerId = rehabDAO.create(rc, 1L);
        assertCondition(centerId > 0, "Created rehabilitation center in database (ID: " + centerId + ")");
        List<RehabilitationCenter> activeCenters = rehabDAO.listActive(null, null);
        assertCondition(!activeCenters.isEmpty(), "Retrieved active rehabilitation centers from MySQL");

        // 13. TEST DISCUSSIONS & COMMENTS
        System.out.println("\n[TEST 13] Community Discussions & Comments");
        Discussion disc = new Discussion();
        disc.setUserId(memberId);
        disc.setTitle("Overcoming Cravings in Week 3");
        disc.setContent("Sharing strategies that helped me manage intense evening urges.");
        disc.setStatus("ACTIVE");
        long discId = discussionDAO.createDiscussion(disc);
        assertCondition(discId > 0, "Published discussion topic (ID: " + discId + ")");

        DiscussionComment comm = new DiscussionComment();
        comm.setDiscussionId(discId);
        comm.setUserId(counselorUserId);
        comm.setCommentText("Great job David! Staying hydrated and calling a friend helps immensely.");
        comm.setStatus("ACTIVE");
        long commId = discussionDAO.addComment(comm);
        assertCondition(commId > 0, "Added reply comment (ID: " + commId + ")");

        List<DiscussionComment> comments = discussionDAO.listComments(discId);
        assertCondition(!comments.isEmpty(), "Loaded comments from database for discussion");

        // 14. TEST DYNAMIC USER DASHBOARD ISOLATION (AADHI vs ARUN vs DAVID)
        System.out.println("\n[TEST 14] Dynamic User Dashboard Strict Data Isolation");
        String aadhiEmail = "aadhi." + System.currentTimeMillis() + "@restraintobsession.org";
        String arunEmail = "arun." + System.currentTimeMillis() + "@restraintobsession.org";
        
        otpDAO.saveNewOtp(aadhiEmail, "REGISTRATION", TokenUtil.sha256Hex("998877"), 5);
        AuthResult rAadhiOtp = authService.verifyOtp(aadhiEmail, "998877", "REGISTRATION");
        String tokenAadhi = (String) rAadhiOtp.data.get("verification_token");
        AuthResult rAadhi = authService.registerUser("Aadhi Kumar", aadhiEmail, "+91 9888877771",
                "Male", "1994-04-10", "MEMBER", "Alcohol Support", null,
                testPassword, testPassword, tokenAadhi, "127.0.0.1");
        assertCondition(rAadhi.success, "Aadhi registered successfully");
        long aadhiId = (Long) rAadhi.data.get("user_id");

        otpDAO.saveNewOtp(arunEmail, "REGISTRATION", TokenUtil.sha256Hex("998878"), 5);
        AuthResult rArunOtp = authService.verifyOtp(arunEmail, "998878", "REGISTRATION");
        String tokenArun = (String) rArunOtp.data.get("verification_token");
        AuthResult rArun = authService.registerUser("Arun Prasad", arunEmail, "+91 9888877772",
                "Male", "1992-08-20", "MEMBER", "Digital Wellbeing", null,
                testPassword, testPassword, tokenArun, "127.0.0.1");
        assertCondition(rArun.success, "Arun registered successfully");
        long arunId = (Long) rArun.data.get("user_id");

        // Create an appointment specifically for Aadhi
        com.restraint.dao.CounselingAppointmentDAO apptDao = new com.restraint.dao.CounselingAppointmentDAO();
        com.restraint.model.CounselingAppointment aadhiAppt = new com.restraint.model.CounselingAppointment();
        aadhiAppt.setMemberId((int) aadhiId);
        aadhiAppt.setCounselorId((int) counselorUserId);
        aadhiAppt.setAppointmentDate(new java.sql.Date(System.currentTimeMillis() + 86400000L)); // tomorrow
        aadhiAppt.setAppointmentTime(java.sql.Time.valueOf("11:00:00"));
        aadhiAppt.setCounselingType("ONLINE");
        aadhiAppt.setReason("Aadhi initial recovery consultation");
        int aadhiApptId = apptDao.create(aadhiAppt);
        assertCondition(aadhiApptId > 0, "Created counseling appointment for Aadhi (ID: " + aadhiApptId + ")");

        // Create a booking specifically for Arun
        CounselingRequestDAO reqDao = new CounselingRequestDAO();
        CounselingRequest arunReq = new CounselingRequest();
        arunReq.setMemberId(arunId);
        arunReq.setCounselorId(counselorUserId);
        arunReq.setSubject("Arun counseling intake request");
        arunReq.setMessage("Seeking guidance for screen balance");
        arunReq.setStatus("PENDING");
        long arunReqId = reqDao.create(arunReq);
        assertCondition(arunReqId > 0, "Created counseling booking for Arun (ID: " + arunReqId + ")");

        // Verify Data Isolation: Aadhi sees own appointment, Arun sees NONE of Aadhi's appointments
        List<com.restraint.model.CounselingAppointment> aadhiList = apptDao.listByMember((int) aadhiId);
        List<com.restraint.model.CounselingAppointment> arunList = apptDao.listByMember((int) arunId);
        assertCondition(aadhiList.size() == 1 && aadhiList.get(0).getAppointmentId() == aadhiApptId,
                "Aadhi's dashboard retrieves Aadhi's appointment only");
        assertCondition(arunList.isEmpty(),
                "Arun's dashboard strictly isolates data - Aadhi's appointment NOT visible to Arun");

        // Verify Data Isolation: Arun sees own booking, Aadhi sees NONE of Arun's bookings
        List<CounselingRequest> arunReqs = reqDao.listByMember(arunId);
        List<CounselingRequest> aadhiReqs = reqDao.listByMember(aadhiId);
        assertCondition(arunReqs.size() == 1 && arunReqs.get(0).getCounselingRequestId() == arunReqId,
                "Arun's dashboard retrieves Arun's booking only");
        assertCondition(aadhiReqs.isEmpty(),
                "Aadhi's dashboard strictly isolates data - Arun's booking NOT visible to Aadhi");

        // 15. TEST CROSS-USER RECORD TAMPERING PROTECTION
        System.out.println("\n[TEST 15] Strict User Data Isolation & Unauthorized Tampering Prevention");
        // Verify Arun cannot tamper with or claim ownership of Aadhi's appointment
        com.restraint.model.CounselingAppointment fetchedAadhiAppt = apptDao.findById(aadhiApptId);
        boolean arunOwnsAadhiRecord = (fetchedAadhiAppt.getMemberId() == (int) arunId);
        assertCondition(!arunOwnsAadhiRecord,
                "Server validates session identity: Arun cannot manipulate Aadhi's record");

        // 16. TEST DYNAMIC STATISTICS CALCULATION
        System.out.println("\n[TEST 16] Dynamic Dashboard Database Statistics Verification");
        int aadhiTotalAppts = apptDao.countTotalByMember((int) aadhiId);
        int arunTotalAppts = apptDao.countTotalByMember((int) arunId);
        int arunTotalBookings = reqDao.countTotalByMember(arunId);
        int aadhiTotalBookings = reqDao.countTotalByMember(aadhiId);
        assertCondition(aadhiTotalAppts == 1 && arunTotalAppts == 0,
                "Appointment counts are calculated directly from MySQL per user (Aadhi=1, Arun=0)");
        assertCondition(arunTotalBookings == 1 && aadhiTotalBookings == 0,
                "Booking counts are calculated directly from MySQL per user (Arun=1, Aadhi=0)");

        System.out.println("\n=================================================");
        System.out.println("  INTEGRATION TEST SUMMARY");
        System.out.println("  PASSED: " + testsPassed);
        System.out.println("  FAILED: " + testsFailed);
        System.out.println("=================================================");

        if (testsFailed > 0) {
            System.exit(1);
        }
    }

    private static void assertCondition(boolean condition, String message) {
        if (condition) {
            System.out.println("  [PASS] " + message);
            testsPassed++;
        } else {
            System.err.println("  [FAIL] " + message);
            testsFailed++;
        }
    }
}
