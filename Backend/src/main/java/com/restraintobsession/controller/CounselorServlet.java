package com.restraintobsession.controller;

import com.restraintobsession.config.DBConfig;
import com.restraintobsession.dao.AuditLogDAO;
import com.restraintobsession.dao.CounselorAvailabilityDAO;
import com.restraintobsession.dao.CounselorProfileDAO;
import com.restraintobsession.dao.GroupDAO;
import com.restraintobsession.dao.NotificationDAO;
import com.restraintobsession.dao.UserDAO;
import com.restraintobsession.model.CounselorAvailability;
import com.restraintobsession.model.CounselorProfile;
import com.restraintobsession.model.Group;
import com.restraintobsession.model.Notification;
import com.restraintobsession.model.User;
import com.restraintobsession.util.FileUploadUtil;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.Part;

@WebServlet(name = "CounselorServlet", urlPatterns = {"/api/counselor/*"})
@MultipartConfig(
    fileSizeThreshold = 1024 * 1024,
    maxFileSize = 5 * 1024 * 1024,
    maxRequestSize = 10 * 1024 * 1024
)
public class CounselorServlet extends BaseServlet {

    private static final Logger LOGGER = Logger.getLogger(CounselorServlet.class.getName());
    private final CounselorProfileDAO counselorProfileDAO = new CounselorProfileDAO();
    private final CounselorAvailabilityDAO availabilityDAO = new CounselorAvailabilityDAO();
    private final GroupDAO groupDAO = new GroupDAO();
    private final NotificationDAO notificationDAO = new NotificationDAO();
    private final UserDAO userDAO = new UserDAO();
    private final AuditLogDAO auditLogDAO = new AuditLogDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!checkSessionRole(request, response, "COUNSELOR")) {
            return;
        }
        Long userId = getSessionUserId(request);
        String path = request.getPathInfo();
        if (path == null) path = "";

        if ("/profile".equalsIgnoreCase(path)) {
            CounselorProfile cp = counselorProfileDAO.getByUserId(userId);
            if (cp != null) {
                sendSuccess(response, "Counselor profile retrieved", cp);
            } else {
                sendError(response, HttpServletResponse.SC_NOT_FOUND, "Counselor profile not found.");
            }
        } else if ("/availability".equalsIgnoreCase(path)) {
            List<CounselorAvailability> slots = availabilityDAO.listByCounselor(userId);
            sendSuccess(response, "Counselor availability retrieved", slots);
        } else if ("/dashboard".equalsIgnoreCase(path) || "/dashboard-data".equalsIgnoreCase(path)) {
            handleCounselorDashboard(response, userId);
        } else if ("/members".equalsIgnoreCase(path)) {
            String search = request.getParameter("search");
            List<Map<String, Object>> members = listAssignedMembersForCounselor(userId, search);
            sendSuccess(response, "Assigned members retrieved", members);
        } else if ("/reports".equalsIgnoreCase(path)) {
            String startDate = request.getParameter("startDate");
            String endDate = request.getParameter("endDate");
            Map<String, Object> report = buildCounselorReport(userId, startDate, endDate);
            sendSuccess(response, "Counselor activity reports retrieved", report);
        } else {
            sendError(response, HttpServletResponse.SC_NOT_FOUND, "Endpoint not found: " + path);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!checkSessionRole(request, response, "COUNSELOR")) {
            return;
        }
        Long userId = getSessionUserId(request);
        String path = request.getPathInfo();
        if (path == null) path = "";

        if ("/availability".equalsIgnoreCase(path)) {
            handleCreateAvailability(request, response, userId);
            return;
        }
        if ("/availability/weekly".equalsIgnoreCase(path)) {
            handleSaveWeeklyAvailability(request, response, userId);
            return;
        }

        if ("/profile-image".equalsIgnoreCase(path)) {
            Part imagePart = null;
            try {
                imagePart = request.getPart("profileImage");
                if (imagePart == null) imagePart = request.getPart("image");
            } catch (Exception ignored) {}

            if (imagePart == null || imagePart.getSize() <= 0) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Please select an image file to upload.");
                return;
            }

            FileUploadUtil.ValidationResult vr = FileUploadUtil.validateProfileImage(imagePart);
            if (!vr.isValid()) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, vr.getErrorMessage());
                return;
            }

            try {
                // Strict isolation: save with counselor userId derived strictly from authenticated session
                String imageRelPath = FileUploadUtil.saveProfileImage(imagePart, getServletContext(), "counselor", userId, vr.getSanitizedExtension());
                boolean ok = counselorProfileDAO.updateProfileImage(userId, imageRelPath);
                if (ok) {
                    auditLogDAO.log(userId, "UPDATE_PROFILE_IMAGE", "counselor_profiles", userId, "Counselor updated profile image", getClientIp(request));
                    Map<String, Object> resp = new HashMap<>();
                    resp.put("imageUrl", imageRelPath);
                    resp.put("profileImage", imageRelPath);
                    sendSuccess(response, "Profile image updated successfully.", resp);
                } else {
                    sendError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Failed to update profile image in database.");
                }
            } catch (IOException e) {
                sendError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "File storage error: " + e.getMessage());
            }
        } else {
            sendError(response, HttpServletResponse.SC_NOT_FOUND, "Endpoint not found: " + path);
        }
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!checkSessionRole(request, response, "COUNSELOR")) {
            return;
        }
        Long userId = getSessionUserId(request);
        String path = request.getPathInfo();
        if (path == null) path = "";

        if ("/profile".equalsIgnoreCase(path)) {
            Map<String, Object> body = readJsonBody(request);
            String bio = (String) body.get("bio");
            String phone = (String) body.get("phone");

            CounselorProfile cp = counselorProfileDAO.getByUserId(userId);
            if (cp == null) {
                sendError(response, HttpServletResponse.SC_NOT_FOUND, "Counselor profile not found.");
                return;
            }

            // Professional credentials (qualification/degree, specialization, license number)
            // are read-only after registration and cannot be modified via counselor profile updates.
            com.restraint.dao.CounselorProfileDAO legacyDao = new com.restraint.dao.CounselorProfileDAO();
            com.restraint.model.CounselorProfile legacyModel = new com.restraint.model.CounselorProfile();
            legacyModel.setUserId(userId.intValue());
            legacyModel.setQualification(cp.getQualification());
            legacyModel.setSpecialization(cp.getSpecialization());
            legacyModel.setBio(bio != null ? bio.trim() : cp.getBio());
            legacyModel.setExperienceYears(cp.getExperienceYears());
            legacyModel.setLicenseNumber(cp.getProfessionalRegistrationNumber());

            boolean ok = legacyDao.updateProfile(legacyModel);
            if (phone != null && !phone.trim().isEmpty()) {
                com.restraint.dao.UserDAO uDao = new com.restraint.dao.UserDAO();
                uDao.updateProfile(userId.intValue(), cp.getFullName(), phone.trim());
            }

            if (ok) {
                auditLogDAO.log(userId, "UPDATE_PROFILE", "counselor_profiles", userId, "Counselor updated profile details", getClientIp(request));
                sendSuccess(response, "Profile updated successfully.", null);
            } else {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Could not update counselor profile.");
            }
        } else if ("/availability/weekly".equalsIgnoreCase(path)) {
            handleSaveWeeklyAvailability(request, response, userId);
        } else if (path.matches("^/availability/\\d+$")) {
            long availId = Long.parseLong(path.substring("/availability/".length()));
            Map<String, Object> body = readJsonBody(request);
            boolean available = true;
            Object avObj = body.containsKey("available") ? body.get("available") : body.get("isAvailable");
            if (avObj != null) {
                available = Boolean.parseBoolean(String.valueOf(avObj));
            }
            boolean ok = availabilityDAO.toggleAvailability(availId, userId, available);
            if (ok) {
                auditLogDAO.log(userId, "UPDATE_AVAILABILITY", "counselor_availability", availId,
                        "Availability set to " + available, getClientIp(request));
                sendSuccess(response, "Availability updated successfully.", null);
            } else {
                sendError(response, HttpServletResponse.SC_NOT_FOUND, "Availability entry not found.");
            }
        } else {
            sendError(response, HttpServletResponse.SC_NOT_FOUND, "Endpoint not found: " + path);
        }
    }

    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!checkSessionRole(request, response, "COUNSELOR")) {
            return;
        }
        Long userId = getSessionUserId(request);
        String path = request.getPathInfo();
        if (path == null) path = "";

        if (path.matches("^/availability/\\d+$")) {
            long availId = Long.parseLong(path.substring("/availability/".length()));
            boolean ok = availabilityDAO.delete(availId, userId);
            if (ok) {
                auditLogDAO.log(userId, "DELETE_AVAILABILITY", "counselor_availability", availId,
                        "Removed availability rule", getClientIp(request));
                sendSuccess(response, "Availability slot removed.", null);
            } else {
                sendError(response, HttpServletResponse.SC_NOT_FOUND, "Availability entry not found.");
            }
        } else {
            sendError(response, HttpServletResponse.SC_NOT_FOUND, "Endpoint not found: " + path);
        }
    }

    private void handleCreateAvailability(HttpServletRequest request, HttpServletResponse response, long userId)
            throws IOException {
        Map<String, Object> body = readJsonBody(request);
        String dayRaw = body.get("dayOfWeek") != null ? String.valueOf(body.get("dayOfWeek")).trim().toUpperCase() : "";
        String startRaw = body.get("startTime") != null ? String.valueOf(body.get("startTime")).trim() : "";
        String endRaw = body.get("endTime") != null ? String.valueOf(body.get("endTime")).trim() : "";

        try {
            DayOfWeek.valueOf(dayRaw);
        } catch (IllegalArgumentException e) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Valid dayOfWeek (MONDAY..SUNDAY) is required.");
            return;
        }

        LocalTime startLocal;
        LocalTime endLocal;
        try {
            if (startRaw.length() == 5) startRaw += ":00";
            if (endRaw.length() == 5) endRaw += ":00";
            startLocal = LocalTime.parse(startRaw);
            endLocal = LocalTime.parse(endRaw);
        } catch (Exception e) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Valid startTime and endTime (HH:mm) are required.");
            return;
        }

        if (!endLocal.isAfter(startLocal)) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "End time must be after start time.");
            return;
        }

        int duration = 60;
        if (body.get("sessionDurationMinutes") != null) {
            try {
                duration = Integer.parseInt(String.valueOf(body.get("sessionDurationMinutes")).trim());
            } catch (NumberFormatException ignored) {}
        }
        if (duration < 15 || duration > 180) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Session duration must be between 15 and 180 minutes.");
            return;
        }

        boolean available = true;
        Object avObj = body.containsKey("available") ? body.get("available") : body.get("isAvailable");
        if (avObj != null) {
            available = Boolean.parseBoolean(String.valueOf(avObj));
        }

        if (availabilityDAO.existsForCounselorAndDay(userId, dayRaw)) {
            sendError(response, HttpServletResponse.SC_CONFLICT,
                    "Availability for " + dayRaw + " already exists. Please edit your weekly schedule instead of adding duplicate days.");
            return;
        }

        CounselorAvailability ca = new CounselorAvailability();
        ca.setCounselorId(userId);
        ca.setDayOfWeek(dayRaw);
        ca.setStartTime(Time.valueOf(startLocal));
        ca.setEndTime(Time.valueOf(endLocal));
        ca.setSessionDurationMinutes(duration);
        ca.setAvailable(available);

        long id = availabilityDAO.create(ca);
        if (id > 0) {
            auditLogDAO.log(userId, "CREATE_AVAILABILITY", "counselor_availability", id,
                    dayRaw + " " + startLocal + "-" + endLocal, getClientIp(request));
            sendSuccess(response, "Availability slot added successfully.", ca);
        } else {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Failed to save availability rule.");
        }
    }

    @SuppressWarnings("unchecked")
    private void handleSaveWeeklyAvailability(HttpServletRequest request, HttpServletResponse response, long userId)
            throws IOException {
        Map<String, Object> body = readJsonBody(request);
        Object daysObj = body.get("days");
        if (!(daysObj instanceof List)) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "A 'days' list is required.");
            return;
        }

        List<Object> rawDays = (List<Object>) daysObj;
        List<CounselorAvailability> parsed = new java.util.ArrayList<>();
        java.util.Set<String> seenDays = new java.util.HashSet<>();

        for (Object itemObj : rawDays) {
            if (!(itemObj instanceof Map)) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid day entry format.");
                return;
            }
            Map<String, Object> item = (Map<String, Object>) itemObj;
            String dayRaw = item.get("dayOfWeek") != null ? String.valueOf(item.get("dayOfWeek")).trim().toUpperCase() : "";
            try {
                DayOfWeek.valueOf(dayRaw);
            } catch (IllegalArgumentException e) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid dayOfWeek: " + dayRaw);
                return;
            }
            if (!seenDays.add(dayRaw)) {
                sendError(response, HttpServletResponse.SC_CONFLICT, "Duplicate weekday submitted: " + dayRaw);
                return;
            }

            String startRaw = item.get("startTime") != null ? String.valueOf(item.get("startTime")).trim() : "";
            String endRaw = item.get("endTime") != null ? String.valueOf(item.get("endTime")).trim() : "";
            LocalTime startLocal;
            LocalTime endLocal;
            try {
                if (startRaw.length() == 5) startRaw += ":00";
                if (endRaw.length() == 5) endRaw += ":00";
                startLocal = LocalTime.parse(startRaw);
                endLocal = LocalTime.parse(endRaw);
            } catch (Exception e) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid time range for " + dayRaw + ".");
                return;
            }

            if (!endLocal.isAfter(startLocal)) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST,
                        "End time must be after start time for " + dayRaw + ".");
                return;
            }

            int duration = 60;
            if (item.get("sessionDurationMinutes") != null) {
                try {
                    duration = Integer.parseInt(String.valueOf(item.get("sessionDurationMinutes")).trim());
                } catch (NumberFormatException ignored) {}
            }
            if (duration < 15 || duration > 180) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST,
                        "Session duration must be between 15 and 180 minutes for " + dayRaw + ".");
                return;
            }

            boolean available = true;
            Object avObj = item.containsKey("available") ? item.get("available") : item.get("isAvailable");
            if (avObj != null) {
                available = Boolean.parseBoolean(String.valueOf(avObj));
            }

            CounselorAvailability ca = new CounselorAvailability();
            ca.setCounselorId(userId);
            ca.setDayOfWeek(dayRaw);
            ca.setStartTime(Time.valueOf(startLocal));
            ca.setEndTime(Time.valueOf(endLocal));
            ca.setSessionDurationMinutes(duration);
            ca.setAvailable(available);
            parsed.add(ca);
        }

        boolean ok = availabilityDAO.saveWeeklySchedule(userId, parsed);
        if (ok) {
            auditLogDAO.log(userId, "SAVE_WEEKLY_AVAILABILITY", "counselor_availability", userId,
                    "Updated weekly availability (" + parsed.size() + " days)", getClientIp(request));
            List<CounselorAvailability> updated = availabilityDAO.listByCounselor(userId);
            sendSuccess(response, "Weekly consultation hours saved successfully.", updated);
        } else {
            sendError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Failed to save weekly consultation hours.");
        }
    }

    private void handleCounselorDashboard(HttpServletResponse response, long counselorId) throws IOException {
        CounselorProfile profile = counselorProfileDAO.getByUserId(counselorId);
        List<CounselorAvailability> availability = availabilityDAO.listByCounselor(counselorId);
        List<Group> assignedGroups = groupDAO.listCounselorAssignedGroups(counselorId);
        List<Notification> notifications = notificationDAO.listByUser(counselorId, 5, "ALL");
        int unreadNotifications = notificationDAO.countUnread(counselorId);
        List<Map<String, Object>> assignedMembers = listAssignedMembersForCounselor(counselorId, null);

        int pendingCount = queryCounselorInt("SELECT COUNT(*) FROM counseling_requests WHERE counselor_id = ? AND status = 'PENDING'", counselorId);
        int upcomingCount = queryCounselorInt("SELECT COUNT(*) FROM counseling_requests WHERE counselor_id = ? AND status = 'ACCEPTED'", counselorId);
        int completedCount = queryCounselorInt("SELECT COUNT(*) FROM counseling_requests WHERE counselor_id = ? AND status = 'COMPLETED'", counselorId);
        int rejectedCount = queryCounselorInt("SELECT COUNT(*) FROM counseling_requests WHERE counselor_id = ? AND status = 'REJECTED'", counselorId);
        int activeAvailCount = 0;
        for (CounselorAvailability ca : availability) {
            if (ca.isAvailable()) activeAvailCount++;
        }

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("assignedMembersCount", assignedMembers.size());
        stats.put("pendingRequestsCount", pendingCount);
        stats.put("upcomingSessionsCount", upcomingCount);
        stats.put("completedSessionsCount", completedCount);
        stats.put("rejectedRequestsCount", rejectedCount);
        stats.put("assignedGroupsCount", assignedGroups.size());
        stats.put("unreadNotificationsCount", unreadNotifications);
        stats.put("activeAvailabilitySlotsCount", activeAvailCount);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("profile", profile);
        data.put("stats", stats);
        data.put("availability", availability);
        data.put("assignedGroups", assignedGroups);
        data.put("notifications", notifications);
        sendSuccess(response, "Counselor dashboard data retrieved", data);
    }

    private List<Map<String, Object>> listAssignedMembersForCounselor(long counselorId, String search) {
        List<Map<String, Object>> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
            "SELECT u.user_id, u.full_name, u.email, u.phone, u.account_status, u.created_at, "
          + "mp.profile_image AS profile_image, mp.city, mp.district, "
          + "mca.assignment_id, mca.assignment_type, mca.assigned_at AS assignment_date, "
          + "(SELECT COUNT(*) FROM counseling_requests cr WHERE cr.member_id = u.user_id AND cr.counselor_id = ?) AS total_requests, "
          + "(SELECT COUNT(*) FROM counseling_requests cr WHERE cr.member_id = u.user_id AND cr.counselor_id = ? AND cr.status = 'COMPLETED') AS completed_sessions, "
          + "(SELECT COUNT(*) FROM counseling_requests cr WHERE cr.member_id = u.user_id AND cr.counselor_id = ? AND cr.status = 'ACCEPTED') AS active_sessions, "
          + "(SELECT MAX(cr.preferred_date) FROM counseling_requests cr WHERE cr.member_id = u.user_id AND cr.counselor_id = ?) AS last_session_date, "
          + "(SELECT COUNT(*) FROM group_members gm JOIN `groups` g ON gm.group_id = g.group_id "
          + " WHERE gm.user_id = u.user_id AND gm.membership_status = 'ACTIVE' AND g.assigned_counselor_id = ?) AS shared_groups_count, "
          + "(SELECT COUNT(*) FROM discussions d WHERE d.user_id = u.user_id AND d.status <> 'HIDDEN' "
          + " AND (d.visibility_scope = 'PUBLIC' OR d.assigned_counselor_id = ? OR EXISTS ( "
          + "   SELECT 1 FROM member_counselor_assignments mca3 "
          + "   WHERE mca3.member_id = d.user_id AND mca3.counselor_id = ? AND mca3.status = 'ACTIVE'"
          + " ))) AS questions_count "
          + "FROM users u "
          + "LEFT JOIN member_profiles mp ON u.user_id = mp.user_id "
          + "LEFT JOIN member_counselor_assignments mca ON u.user_id = mca.member_id AND mca.counselor_id = ? AND mca.status = 'ACTIVE' "
          + "WHERE u.role = 'MEMBER' AND ("
          + "  mca.assignment_id IS NOT NULL "
          + "  OR EXISTS (SELECT 1 FROM counseling_requests cr2 WHERE cr2.member_id = u.user_id AND cr2.counselor_id = ?) "
          + "  OR EXISTS (SELECT 1 FROM group_members gm2 JOIN `groups` g2 ON gm2.group_id = g2.group_id "
          + "             WHERE gm2.user_id = u.user_id AND gm2.membership_status = 'ACTIVE' AND g2.assigned_counselor_id = ?)"
          + ") ");
        List<Object> params = new ArrayList<>();
        for (int i = 0; i < 10; i++) params.add(counselorId);

        if (search != null && !search.trim().isEmpty()) {
            sql.append("AND (LOWER(u.full_name) LIKE ? OR LOWER(u.email) LIKE ? OR LOWER(COALESCE(mp.city,'')) LIKE ?) ");
            String term = "%" + search.trim().toLowerCase() + "%";
            params.add(term);
            params.add(term);
            params.add(term);
        }
        sql.append("ORDER BY (mca.assignment_id IS NOT NULL) DESC, mca.assigned_at DESC, last_session_date DESC, u.full_name ASC");

        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("userId", rs.getLong("user_id"));
                    m.put("fullName", rs.getString("full_name"));
                    m.put("email", rs.getString("email"));
                    m.put("phone", rs.getString("phone"));
                    m.put("accountStatus", rs.getString("account_status"));
                    m.put("profileImage", rs.getString("profile_image"));
                    m.put("city", rs.getString("city"));
                    m.put("district", rs.getString("district"));
                    long assignId = rs.getLong("assignment_id");
                    boolean directlyAssigned = !rs.wasNull();
                    m.put("isDirectlyAssigned", directlyAssigned);
                    m.put("assignmentType", rs.getString("assignment_type"));
                    m.put("assignmentDate", rs.getTimestamp("assignment_date"));
                    m.put("totalRequests", rs.getInt("total_requests"));
                    m.put("completedSessions", rs.getInt("completed_sessions"));
                    m.put("activeSessions", rs.getInt("active_sessions"));
                    m.put("lastSessionDate", rs.getTimestamp("last_session_date"));
                    m.put("sharedGroupsCount", rs.getInt("shared_groups_count"));
                    m.put("questionsCount", rs.getInt("questions_count"));
                    list.add(m);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing assigned members for counselor: " + counselorId, e);
        }
        return list;
    }

    private Map<String, Object> buildCounselorReport(long counselorId, String startDate, String endDate) {
        Map<String, Object> report = new LinkedHashMap<>();
        String cleanStart = (startDate != null && startDate.trim().matches("^\\d{4}-\\d{2}-\\d{2}$")) ? startDate.trim() : null;
        String cleanEnd = (endDate != null && endDate.trim().matches("^\\d{4}-\\d{2}-\\d{2}$")) ? endDate.trim() : null;

        List<Map<String, Object>> assignedMembers = listAssignedMembersForCounselor(counselorId, null);
        List<Group> assignedGroups = groupDAO.listCounselorAssignedGroups(counselorId);

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("assignedMembers", assignedMembers.size());
        summary.put("assignedGroups", assignedGroups.size());
        summary.put("totalRequests", queryFilteredCount(counselorId, null, cleanStart, cleanEnd));
        summary.put("pendingRequests", queryFilteredCount(counselorId, "PENDING", cleanStart, cleanEnd));
        summary.put("acceptedSessions", queryFilteredCount(counselorId, "ACCEPTED", cleanStart, cleanEnd));
        summary.put("completedSessions", queryFilteredCount(counselorId, "COMPLETED", cleanStart, cleanEnd));
        summary.put("rejectedRequests", queryFilteredCount(counselorId, "REJECTED", cleanStart, cleanEnd));
        summary.put("cancelledRequests", queryFilteredCount(counselorId, "CANCELLED", cleanStart, cleanEnd));
        report.put("summary", summary);

        report.put("byType", queryCounselorGrouped("consultation_type", counselorId, cleanStart, cleanEnd));
        report.put("byStatus", queryCounselorGrouped("status", counselorId, cleanStart, cleanEnd));
        report.put("monthlyLog", queryCounselorMonthly(counselorId, cleanStart, cleanEnd));
        report.put("assignedGroups", assignedGroups);
        report.put("startDate", cleanStart);
        report.put("endDate", cleanEnd);
        return report;
    }

    private int queryCounselorInt(String sql, long counselorId) {
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, counselorId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "Error querying counselor int stat", e);
        }
        return 0;
    }

    private int queryFilteredCount(long counselorId, String status, String startDate, String endDate) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM counseling_requests WHERE counselor_id = ? ");
        List<Object> params = new ArrayList<>();
        params.add(counselorId);
        if (status != null) {
            sql.append("AND status = ? ");
            params.add(status);
        }
        if (startDate != null) {
            sql.append("AND created_at >= ? ");
            params.add(startDate + " 00:00:00");
        }
        if (endDate != null) {
            sql.append("AND created_at <= ? ");
            params.add(endDate + " 23:59:59");
        }
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "Error querying filtered counselor count", e);
        }
        return 0;
    }

    private List<Map<String, Object>> queryCounselorGrouped(String column, long counselorId, String startDate, String endDate) {
        List<Map<String, Object>> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT ").append(column).append(" AS label, COUNT(*) AS total FROM counseling_requests WHERE counselor_id = ? ");
        List<Object> params = new ArrayList<>();
        params.add(counselorId);
        if (startDate != null) {
            sql.append("AND created_at >= ? ");
            params.add(startDate + " 00:00:00");
        }
        if (endDate != null) {
            sql.append("AND created_at <= ? ");
            params.add(endDate + " 23:59:59");
        }
        sql.append("GROUP BY ").append(column).append(" ORDER BY total DESC");
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("label", rs.getString("label"));
                    m.put("count", rs.getInt("total"));
                    list.add(m);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "Error querying counselor grouped stats", e);
        }
        return list;
    }

    private List<Map<String, Object>> queryCounselorMonthly(long counselorId, String startDate, String endDate) {
        List<Map<String, Object>> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
            "SELECT DATE_FORMAT(created_at, '%b %Y') AS month_label, "
          + "DATE_FORMAT(created_at, '%Y-%m') AS month_key, "
          + "COUNT(*) AS total_requests, "
          + "SUM(CASE WHEN status = 'COMPLETED' THEN 1 ELSE 0 END) AS completed_count, "
          + "SUM(CASE WHEN status = 'ACCEPTED' THEN 1 ELSE 0 END) AS accepted_count, "
          + "SUM(CASE WHEN status = 'PENDING' THEN 1 ELSE 0 END) AS pending_count "
          + "FROM counseling_requests WHERE counselor_id = ? ");
        List<Object> params = new ArrayList<>();
        params.add(counselorId);
        if (startDate != null) {
            sql.append("AND created_at >= ? ");
            params.add(startDate + " 00:00:00");
        }
        if (endDate != null) {
            sql.append("AND created_at <= ? ");
            params.add(endDate + " 23:59:59");
        }
        sql.append("GROUP BY month_key, month_label ORDER BY month_key DESC");
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("label", rs.getString("month_label"));
                    m.put("monthKey", rs.getString("month_key"));
                    m.put("totalRequests", rs.getInt("total_requests"));
                    m.put("completedCount", rs.getInt("completed_count"));
                    m.put("acceptedCount", rs.getInt("accepted_count"));
                    m.put("pendingCount", rs.getInt("pending_count"));
                    list.add(m);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "Error querying counselor monthly activity", e);
        }
        return list;
    }
}
