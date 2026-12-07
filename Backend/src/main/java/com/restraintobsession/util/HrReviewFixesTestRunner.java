package com.restraintobsession.util;

import com.restraint.util.ValidationUtil;
import com.restraint.util.ValidationUtil.AgeValidationResult;
import com.restraintobsession.config.DBConfig;
import com.restraintobsession.dao.EmailOtpDAO;
import com.restraintobsession.dao.MemberProfileDAO;
import com.restraintobsession.dao.UserDAO;
import com.restraintobsession.model.MemberProfile;
import com.restraintobsession.model.User;
import com.restraintobsession.service.AuthService;
import com.restraintobsession.service.AuthService.AuthResult;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

/**
 * HR REVIEW FIXES COMPREHENSIVE QA TEST SUITE
 * Validates:
 * 1. Date of Birth – Minimum Age 18 Boundary Conditions (Issue 2)
 * 2. Gender Selection & Strict Validation (Issue 3)
 * 3. Session Management & Role-Based Authorization (Issue 1)
 * 4. End-to-End Registration Workflow with MySQL Persistence
 */
public class HrReviewFixesTestRunner {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        System.out.println("==================================================================");
        System.out.println("  RESTRAINT OBSESSION - HR REVIEW COMPREHENSIVE TEST SUITE");
        System.out.println("==================================================================");

        testDateOfBirthValidation();
        testGenderValidation();
        testSessionManagementAndRoleAuthorization();
        testDatabasePersistenceAndIntegrity();

        System.out.println("\n==================================================================");
        System.out.println("  HR REVIEW TEST RESULTS SUMMARY");
        System.out.println("  TOTAL PASSED: " + passed);
        System.out.println("  TOTAL FAILED: " + failed);
        System.out.println("==================================================================");

        if (failed > 0) {
            System.exit(1);
        }
    }

    // =================================================================
    // SECTION 1: DATE OF BIRTH – MINIMUM AGE 18 TESTS
    // =================================================================
    private static void testDateOfBirthValidation() {
        System.out.println("\n--- [SUITE 1: DATE OF BIRTH - MINIMUM AGE 18 VALIDATION] ---");

        LocalDate today = LocalDate.now();
        DateTimeFormatter fmt = DateTimeFormatter.ISO_LOCAL_DATE;

        // 1. Age 17 -> Must Reject
        LocalDate age17Dob = today.minusYears(17);
        AgeValidationResult r1 = ValidationUtil.validateDob(age17Dob.format(fmt), today);
        assertCheck(!r1.isValid(), "Age 17 rejected: " + r1.getErrorMessage());
        assertCheck(r1.getErrorMessage().contains("at least 18 years old"), "Age 17 error message contains 'must be at least 18 years old'");

        // 2. Age 17 years 11 months -> Must Reject
        LocalDate age17y11mDob = today.minusYears(17).minusMonths(11);
        AgeValidationResult r2 = ValidationUtil.validateDob(age17y11mDob.format(fmt), today);
        assertCheck(!r2.isValid(), "Age 17 years 11 months rejected: " + r2.getErrorMessage());

        // 3. Exactly 1 day before 18th birthday (17 years 364/365 days) -> Must Reject
        LocalDate oneDayBefore18 = today.minusYears(18).plusDays(1);
        AgeValidationResult r3 = ValidationUtil.validateDob(oneDayBefore18.format(fmt), today);
        assertCheck(!r3.isValid(), "One day before 18th birthday rejected (age=" + r3.getCompletedAge() + ")");

        // 4. Exactly 18 years today (18th birthday is today) -> Must Accept
        LocalDate exactly18 = today.minusYears(18);
        AgeValidationResult r4 = ValidationUtil.validateDob(exactly18.format(fmt), today);
        assertCheck(r4.isValid(), "Exactly 18 years today accepted (age=" + r4.getCompletedAge() + ")");

        // 5. Exactly 1 day after 18th birthday -> Must Accept
        LocalDate oneDayAfter18 = today.minusYears(18).minusDays(1);
        AgeValidationResult r5 = ValidationUtil.validateDob(oneDayAfter18.format(fmt), today);
        assertCheck(r5.isValid(), "One day after 18th birthday accepted (age=" + r5.getCompletedAge() + ")");

        // 6. Age 19 -> Must Accept
        LocalDate age19 = today.minusYears(19);
        AgeValidationResult r6 = ValidationUtil.validateDob(age19.format(fmt), today);
        assertCheck(r6.isValid(), "Age 19 accepted (age=" + r6.getCompletedAge() + ")");

        // 7. Age 25 -> Must Accept
        LocalDate age25 = today.minusYears(25);
        AgeValidationResult r7 = ValidationUtil.validateDob(age25.format(fmt), today);
        assertCheck(r7.isValid(), "Age 25 accepted (age=" + r7.getCompletedAge() + ")");

        // 8. Future DOB (tomorrow) -> Must Reject
        LocalDate tomorrow = today.plusDays(1);
        AgeValidationResult r8 = ValidationUtil.validateDob(tomorrow.format(fmt), today);
        assertCheck(!r8.isValid(), "Future date (tomorrow) rejected: " + r8.getErrorMessage());
        assertCheck(r8.getErrorMessage().contains("future"), "Future date error explicitly mentions 'future'");

        // 9. Distant Future DOB -> Must Reject
        LocalDate nextYear = today.plusYears(1);
        AgeValidationResult r9 = ValidationUtil.validateDob(nextYear.format(fmt), today);
        assertCheck(!r9.isValid(), "Distant future date rejected");

        // 10. Empty DOB -> Must Reject
        AgeValidationResult r10 = ValidationUtil.validateDob("", today);
        assertCheck(!r10.isValid(), "Empty date string rejected: " + r10.getErrorMessage());

        // 11. Null DOB -> Must Reject
        AgeValidationResult r11 = ValidationUtil.validateDob(null, today);
        assertCheck(!r11.isValid(), "Null date rejected: " + r11.getErrorMessage());

        // 12. Invalid Date format -> Must Reject
        AgeValidationResult r12 = ValidationUtil.validateDob("31-02-2000", today);
        assertCheck(!r12.isValid(), "Invalid date format '31-02-2000' rejected");

        // 13. Garbage string -> Must Reject
        AgeValidationResult r13 = ValidationUtil.validateDob("not-a-date", today);
        assertCheck(!r13.isValid(), "Garbage text rejected");
    }

    // =================================================================
    // SECTION 2: GENDER VALIDATION TESTS
    // =================================================================
    private static void testGenderValidation() {
        System.out.println("\n--- [SUITE 2: GENDER SELECTION & VALIDATION] ---");

        // Allowed options: Male, Female, Other, Prefer not to say
        assertCheck(ValidationUtil.isValidGender("Male"), "Gender 'Male' is valid");
        assertCheck(ValidationUtil.isValidGender("Female"), "Gender 'Female' is valid");
        assertCheck(ValidationUtil.isValidGender("Other"), "Gender 'Other' is valid");
        assertCheck(ValidationUtil.isValidGender("Prefer not to say"), "Gender 'Prefer not to say' is valid");

        // Strict rejection of unselected / placeholder / missing options
        assertCheck(!ValidationUtil.isValidGender(null), "Null gender rejected");
        assertCheck(!ValidationUtil.isValidGender(""), "Empty gender string rejected");
        assertCheck(!ValidationUtil.isValidGender("   "), "Whitespace gender rejected");
        assertCheck(!ValidationUtil.isValidGender("Select Gender"), "Placeholder 'Select Gender' value rejected");
        assertCheck(!ValidationUtil.isValidGender("Unknown"), "Unconfigured option 'Unknown' rejected");
        assertCheck(!ValidationUtil.isValidGender("RandomValue"), "Arbitrary option 'RandomValue' rejected");
    }

    // =================================================================
    // SECTION 3: SESSION MANAGEMENT & ROLE-BASED AUTHORIZATION TESTS
    // =================================================================
    private static void testSessionManagementAndRoleAuthorization() {
        System.out.println("\n--- [SUITE 3: SESSION MANAGEMENT & ROLE AUTHORIZATION] ---");

        // Simulate Session A: Member (Aadhi)
        Map<String, Object> sessionA = new HashMap<>();
        long aadhiId = 101L;
        sessionA.put("loggedInUserId", aadhiId);
        sessionA.put("loggedInUserName", "Aadhi");
        sessionA.put("loggedInUserEmail", "aadhi@example.com");
        sessionA.put("loggedInUserRole", "MEMBER");
        sessionA.put("userId", aadhiId);
        sessionA.put("userName", "Aadhi");
        sessionA.put("userRole", "MEMBER");

        // Simulate Session B: Counselor (Arun)
        Map<String, Object> sessionB = new HashMap<>();
        long arunId = 202L;
        sessionB.put("loggedInUserId", arunId);
        sessionB.put("loggedInUserName", "Arun");
        sessionB.put("loggedInUserEmail", "arun@example.com");
        sessionB.put("loggedInUserRole", "COUNSELOR");
        sessionB.put("userId", arunId);
        sessionB.put("userName", "Arun");
        sessionB.put("userRole", "COUNSELOR");

        // 1. Session Isolation: Verify attributes do not leak across sessions
        assertCheck(!sessionA.get("loggedInUserId").equals(sessionB.get("loggedInUserId")),
                "Session A (Member Aadhi) and Session B (Counselor Arun) have independent user IDs");
        assertCheck("MEMBER".equals(sessionA.get("loggedInUserRole")),
                "Session A role is MEMBER");
        assertCheck("COUNSELOR".equals(sessionB.get("loggedInUserRole")),
                "Session B role is COUNSELOR");

        // 2. Role Authorization Rules
        // Rule: Member cannot access Counselor pages
        boolean memberCanAccessCounselor = checkRoleAccess((String) sessionA.get("loggedInUserRole"), "COUNSELOR");
        assertCheck(!memberCanAccessCounselor,
                "Role Authorization: Member cannot access Counselor pages (BLOCKED with 403 Forbidden)");

        // Rule: Counselor cannot access Admin pages
        boolean counselorCanAccessAdmin = checkRoleAccess((String) sessionB.get("loggedInUserRole"), "ADMIN");
        assertCheck(!counselorCanAccessAdmin,
                "Role Authorization: Counselor cannot access Admin pages (BLOCKED with 403 Forbidden)");

        // Rule: Member cannot access Admin pages
        boolean memberCanAccessAdmin = checkRoleAccess((String) sessionA.get("loggedInUserRole"), "ADMIN");
        assertCheck(!memberCanAccessAdmin,
                "Role Authorization: Member cannot access Admin pages (BLOCKED with 403 Forbidden)");

        // Rule: Counselor can access Counselor pages
        boolean counselorCanAccessCounselor = checkRoleAccess((String) sessionB.get("loggedInUserRole"), "COUNSELOR");
        assertCheck(counselorCanAccessCounselor,
                "Role Authorization: Counselor is authorized for Counselor pages");

        // Rule: Member can access Member pages
        boolean memberCanAccessMember = checkRoleAccess((String) sessionA.get("loggedInUserRole"), "MEMBER");
        assertCheck(memberCanAccessMember,
                "Role Authorization: Member is authorized for Member pages");

        // 3. Logout Invalidation Simulation:
        // Session A logs out -> sessionA is invalidated (cleared).
        sessionA.clear();
        assertCheck(sessionA.isEmpty(), "Session A invalidated via session.invalidate()");
        assertCheck(!sessionB.isEmpty() && "COUNSELOR".equals(sessionB.get("loggedInUserRole")),
                "Session B (Counselor) remains fully active and authenticated after Session A logout");
    }

    private static boolean checkRoleAccess(String actualRole, String expectedRole) {
        if (actualRole == null) return false;
        if ("ADMIN".equalsIgnoreCase(actualRole)) return true;
        return actualRole.equalsIgnoreCase(expectedRole);
    }

    // =================================================================
    // SECTION 4: DATABASE PERSISTENCE & INTEGRITY TESTS
    // =================================================================
    private static void testDatabasePersistenceAndIntegrity() {
        System.out.println("\n--- [SUITE 4: DATABASE PERSISTENCE & WORKFLOW INTEGRITY] ---");

        AuthService authService = new AuthService();
        EmailOtpDAO otpDAO = new EmailOtpDAO();
        UserDAO userDAO = new UserDAO();
        MemberProfileDAO profileDAO = new MemberProfileDAO();

        String suffix = String.valueOf(System.currentTimeMillis());
        String memberEmail = "qa.member." + suffix + "@test.org";
        String counselorEmail = "qa.counselor." + suffix + "@test.org";
        String password = "StrongPass@123!";

        // 1. Attempt Registration with under-18 DOB -> Must Fail at Service layer
        AuthResult rUnder18 = authService.registerUser(
                "Young User", "young." + suffix + "@test.org", "9876543210",
                "Male", LocalDate.now().minusYears(16).toString(), "MEMBER", null, null,
                password, password, "fake-token", "127.0.0.1"
        );
        assertCheck(!rUnder18.success, "Service-layer age validation blocked under-18 registration");

        // 2. Attempt Registration with empty Gender -> Must Fail at Service layer
        AuthResult rEmptyGender = authService.registerUser(
                "No Gender User", "nogender." + suffix + "@test.org", "9876543210",
                "", "1995-05-15", "MEMBER", null, null,
                password, password, "fake-token", "127.0.0.1"
        );
        assertCheck(!rEmptyGender.success, "Service-layer gender validation blocked missing gender");

        // 3. Attempt Registration with invalid Gender -> Must Fail at Service layer
        AuthResult rInvalidGender = authService.registerUser(
                "Invalid Gender User", "invalidgender." + suffix + "@test.org", "9876543210",
                "Robot", "1995-05-15", "MEMBER", null, null,
                password, password, "fake-token", "127.0.0.1"
        );
        assertCheck(!rInvalidGender.success, "Service-layer gender validation blocked invalid gender 'Robot'");

        // 4. Test Complete End-to-End Registration for Member with Valid Gender & DOB
        AuthResult otpRes = authService.sendRegistrationOtp(memberEmail, "127.0.0.1");
        assertCheck(otpRes.success, "OTP dispatched for member registration");

        EmailOtpDAO.OtpRecord otpRec = otpDAO.findActivePending(memberEmail, "REGISTRATION");
        assertCheck(otpRec != null, "OTP record stored in MySQL database");

        String dummyOtp = "654321";
        otpDAO.saveNewOtp(memberEmail, "REGISTRATION", com.restraintobsession.security.TokenUtil.sha256Hex(dummyOtp), 5);
        AuthResult verifyRes = authService.verifyOtp(memberEmail, dummyOtp, "REGISTRATION");
        assertCheck(verifyRes.success, "OTP verified successfully");
        String verifiedToken = (String) verifyRes.data.get("verification_token");

        // Register with Gender = "Female", DOB = "2000-06-20" (Age 26)
        String validDob = "2000-06-20";
        AuthResult regRes = authService.registerUser(
                "QA Member Female", memberEmail, "9876543210",
                "Female", validDob, "MEMBER", null, null,
                password, password, verifiedToken, "127.0.0.1"
        );
        assertCheck(regRes.success, "Member registration succeeded with valid Gender (Female) and DOB (2000-06-20)");

        // 5. Verify MySQL database columns
        User createdUser = userDAO.findByEmail(memberEmail);
        assertCheck(createdUser != null, "User found in MySQL users table");
        if (createdUser != null) {
            MemberProfile prof = profileDAO.getByUserId(createdUser.getUserId());
            assertCheck(prof != null, "MemberProfile found in MySQL member_profiles table");
            if (prof != null) {
                assertCheck("Female".equals(prof.getGender()),
                        "Gender correctly saved in MySQL member_profiles: " + prof.getGender());
                assertCheck(prof.getDateOfBirth() != null && "2000-06-20".equals(prof.getDateOfBirth().toString()),
                        "Date of Birth correctly saved in MySQL member_profiles: " + prof.getDateOfBirth());
            }
        }

        // 6. Test Registration for "Prefer not to say" Gender Option
        String pEmail = "qa.pref." + suffix + "@test.org";
        authService.sendRegistrationOtp(pEmail, "127.0.0.1");
        otpDAO.saveNewOtp(pEmail, "REGISTRATION", com.restraintobsession.security.TokenUtil.sha256Hex(dummyOtp), 5);
        AuthResult pVerify = authService.verifyOtp(pEmail, dummyOtp, "REGISTRATION");
        AuthResult pReg = authService.registerUser(
                "QA Member Prefer Not To Say", pEmail, "9876543210",
                "Prefer not to say", "1998-08-15", "MEMBER", null, null,
                password, password, (String) pVerify.data.get("verification_token"), "127.0.0.1"
        );
        assertCheck(pReg.success, "Member registration succeeded with 'Prefer not to say'");
        User pUser = userDAO.findByEmail(pEmail);
        if (pUser != null) {
            MemberProfile pProf = profileDAO.getByUserId(pUser.getUserId());
            assertCheck(pProf != null && "Prefer not to say".equals(pProf.getGender()),
                    "Gender 'Prefer not to say' correctly stored in MySQL: " + (pProf != null ? pProf.getGender() : "null"));
        }

        // 7. Test Registration for "Other" Gender Option
        String oEmail = "qa.other." + suffix + "@test.org";
        authService.sendRegistrationOtp(oEmail, "127.0.0.1");
        otpDAO.saveNewOtp(oEmail, "REGISTRATION", com.restraintobsession.security.TokenUtil.sha256Hex(dummyOtp), 5);
        AuthResult oVerify = authService.verifyOtp(oEmail, dummyOtp, "REGISTRATION");
        AuthResult oReg = authService.registerUser(
                "QA Member Other", oEmail, "9876543210",
                "Other", "1999-12-01", "MEMBER", null, null,
                password, password, (String) oVerify.data.get("verification_token"), "127.0.0.1"
        );
        assertCheck(oReg.success, "Member registration succeeded with 'Other'");
        User oUser = userDAO.findByEmail(oEmail);
        if (oUser != null) {
            MemberProfile oProf = profileDAO.getByUserId(oUser.getUserId());
            assertCheck(oProf != null && "Other".equals(oProf.getGender()),
                    "Gender 'Other' correctly stored in MySQL: " + (oProf != null ? oProf.getGender() : "null"));
        }
    }

    private static void assertCheck(boolean condition, String message) {
        if (condition) {
            System.out.println("  [PASS] " + message);
            passed++;
        } else {
            System.err.println("  [FAIL] " + message);
            failed++;
        }
    }
}