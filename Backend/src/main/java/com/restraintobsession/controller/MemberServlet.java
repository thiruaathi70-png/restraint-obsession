package com.restraintobsession.controller;

import com.restraint.dao.AppointmentCommentDAO;
import com.restraint.dao.CounselingAppointmentDAO;
import com.restraint.model.AppointmentComment;
import com.restraint.model.CounselingAppointment;
import com.restraintobsession.dao.ArticleDAO;
import com.restraintobsession.dao.AuditLogDAO;
import com.restraintobsession.dao.CounselingRequestDAO;
import com.restraintobsession.dao.DiscussionDAO;
import com.restraintobsession.dao.GroupDAO;
import com.restraintobsession.dao.NotificationDAO;
import com.restraintobsession.dao.UserDAO;
import com.restraintobsession.model.*;
import com.restraintobsession.service.MemberService;
import java.io.IOException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.Part;
import com.restraintobsession.dao.MemberProfileDAO;
import com.restraintobsession.util.FileUploadUtil;

@WebServlet(name = "MemberServlet", urlPatterns = {"/api/member/*"})
@MultipartConfig(
    fileSizeThreshold = 1024 * 1024,
    maxFileSize = 5 * 1024 * 1024,
    maxRequestSize = 10 * 1024 * 1024
)
public class MemberServlet extends BaseServlet {

    private final MemberService memberService = new MemberService();
    private final MemberProfileDAO memberProfileDAO = new MemberProfileDAO();
    private final UserDAO userDAO = new UserDAO();
    private final CounselingAppointmentDAO appointmentDAO = new CounselingAppointmentDAO();
    private final CounselingRequestDAO requestDAO = new CounselingRequestDAO();
    private final AuditLogDAO auditLogDAO = new AuditLogDAO();
    private final AppointmentCommentDAO commentDAO = new AppointmentCommentDAO();
    private final DiscussionDAO discussionDAO = new DiscussionDAO();
    private final GroupDAO groupDAO = new GroupDAO();
    private final NotificationDAO notificationDAO = new NotificationDAO();
    private final ArticleDAO articleDAO = new ArticleDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!checkSessionRole(request, response, "MEMBER")) {
            return;
        }
        Long userId = getSessionUserId(request);

        String path = request.getPathInfo();
        if (path == null) path = "";

        if ("/profile".equalsIgnoreCase(path)) {
            MemberProfile profile = memberService.getMemberProfile(userId);
            if (profile != null) {
                sendSuccess(response, "Member profile retrieved", profile);
            } else {
                sendError(response, HttpServletResponse.SC_NOT_FOUND, "Member profile not found");
            }
        } else if ("/dashboard-data".equalsIgnoreCase(path) || "/dashboard".equalsIgnoreCase(path)) {
            handleDashboardData(request, response, userId);
        } else if ("/appointments".equalsIgnoreCase(path)) {
            List<CounselingAppointment> list = appointmentDAO.listByMember(userId.intValue());
            sendSuccess(response, "Appointments retrieved", list);
        } else if ("/activities".equalsIgnoreCase(path)) {
            List<AuditLog> list = auditLogDAO.listByUser(userId, 20);
            sendSuccess(response, "Activities retrieved", list);
        } else if ("/comments".equalsIgnoreCase(path)) {
            List<AppointmentComment> list = commentDAO.listByUser(userId.intValue(), 20);
            sendSuccess(response, "Comments retrieved", list);
        } else {
            sendError(response, HttpServletResponse.SC_NOT_FOUND, "Endpoint not found: " + path);
        }
    }

    private void handleDashboardData(HttpServletRequest request, HttpServletResponse response, Long userId)
            throws IOException {
        User user = userDAO.findById(userId);
        if (user == null) {
            sendError(response, HttpServletResponse.SC_NOT_FOUND, "User record not found");
            return;
        }

        MemberProfile profile = memberService.getMemberProfile(userId);

        // Calculate real user statistics
        int totalAppts = appointmentDAO.countTotalByMember(userId.intValue());
        int upcomingAppts = appointmentDAO.countUpcomingByMember(userId.intValue());
        int completedAppts = appointmentDAO.countCompletedByMember(userId.intValue());
        int totalBookings = requestDAO.countTotalByMember(userId);
        int pendingRequests = requestDAO.countPendingByMember(userId);
        int completedRequests = requestDAO.countCompletedByMember(userId);
        int totalActivities = auditLogDAO.countByUser(userId);

        // Retrieve user records strictly isolated by user ID
        List<CounselingAppointment> recentAppts = appointmentDAO.listByMember(userId.intValue());
        if (recentAppts.size() > 10) {
            recentAppts = recentAppts.subList(0, 10);
        }

        List<CounselingRequest> recentBookings = requestDAO.listByMember(userId);
        if (recentBookings.size() > 10) {
            recentBookings = recentBookings.subList(0, 10);
        }

        List<AuditLog> recentActivities = auditLogDAO.listByUser(userId, 10);
        List<AppointmentComment> userComments = commentDAO.listByUser(userId.intValue(), 10);
        List<DiscussionComment> discussionComments = discussionDAO.listCommentsByUser(userId, 10);

        CounselingAppointment nextSession = appointmentDAO.getNextUpcomingByMember(userId.intValue());

        // Calculate recovery milestone days
        long memberSinceMs = (user.getCreatedAt() != null) ? user.getCreatedAt().getTime() : System.currentTimeMillis();
        long daysInJourney = Math.max(1, (System.currentTimeMillis() - memberSinceMs) / (1000L * 60 * 60 * 24));

        // Profile completion percentage
        int completionScore = 30; // base score for registered account with email & name
        if (user.getPhone() != null && !user.getPhone().trim().isEmpty()) completionScore += 15;
        if (profile != null) {
            if (profile.getGender() != null && !profile.getGender().trim().isEmpty()) completionScore += 10;
            if (profile.getDateOfBirth() != null) completionScore += 15;
            if (profile.getAddress() != null && !profile.getAddress().trim().isEmpty()) completionScore += 10;
            if (profile.getEmergencyContactName() != null && !profile.getEmergencyContactName().trim().isEmpty()) completionScore += 10;
            if (profile.getEmergencyContactPhone() != null && !profile.getEmergencyContactPhone().trim().isEmpty()) completionScore += 10;
        }
        completionScore = Math.min(100, completionScore);

        Map<String, Object> data = new HashMap<>();

        // User and profile information
        Map<String, Object> userInfo = new HashMap<>();
        userInfo.put("id", user.getUserId());
        userInfo.put("fullName", user.getFullName());
        userInfo.put("email", user.getEmail());
        userInfo.put("phone", user.getPhone() != null ? user.getPhone() : "");
        userInfo.put("role", user.getRole());
        userInfo.put("status", user.getAccountStatus());
        userInfo.put("profileCompletion", completionScore);
        userInfo.put("daysInJourney", daysInJourney);
        if (profile != null) {
            userInfo.put("gender", profile.getGender() != null ? profile.getGender() : "");
            userInfo.put("dateOfBirth", profile.getDateOfBirth() != null ? profile.getDateOfBirth().toString() : "");
            userInfo.put("address", profile.getAddress() != null ? profile.getAddress() : "");
            userInfo.put("state", profile.getState() != null ? profile.getState() : "");
            userInfo.put("district", profile.getDistrict() != null ? profile.getDistrict() : "");
            userInfo.put("city", profile.getCity() != null ? profile.getCity() : "");
            userInfo.put("area", profile.getArea() != null ? profile.getArea() : "");
            userInfo.put("pincode", profile.getPincode() != null ? profile.getPincode() : "");
            userInfo.put("hasLocation", com.restraintobsession.util.LocationUtil.hasMemberLocation(profile));
            userInfo.put("emergencyContactName", profile.getEmergencyContactName() != null ? profile.getEmergencyContactName() : "");
            userInfo.put("emergencyContactPhone", profile.getEmergencyContactPhone() != null ? profile.getEmergencyContactPhone() : "");
            userInfo.put("profilePhoto", profile.getProfilePhoto() != null ? profile.getProfilePhoto() : "");
        } else {
            userInfo.put("hasLocation", false);
        }
        data.put("user", userInfo);

        // Real-time calculated statistics
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalAppointments", totalAppts);
        stats.put("upcomingAppointments", upcomingAppts);
        stats.put("completedAppointments", completedAppts);
        stats.put("totalBookings", totalBookings);
        stats.put("pendingRequests", pendingRequests);
        stats.put("acceptedRequests", requestDAO.countAcceptedByMember(userId));
        stats.put("completedRequests", completedRequests);
        stats.put("recentActivities", totalActivities);
        stats.put("daysInJourney", daysInJourney);

        List<Group> joinedGroups = groupDAO.listUserJoinedGroups(userId);
        List<Group> allActiveGroups = groupDAO.listGroups(null, null, "ACTIVE", userId);
        int pendingGroupRequests = 0;
        for (Group g : allActiveGroups) {
            if ("REQUEST_PENDING".equalsIgnoreCase(g.getUserMembershipStatus())) {
                pendingGroupRequests++;
            }
        }
        int unreadNotifications = notificationDAO.countUnread(userId);
        List<Notification> recentNotifications = notificationDAO.listByUser(userId, 5, "ALL");
        List<Article> recommendedArticles = articleDAO.listArticles("PUBLISHED", null, null, 4, 0);

        stats.put("joinedGroups", joinedGroups.size());
        stats.put("pendingGroupRequests", pendingGroupRequests);
        stats.put("unreadNotifications", unreadNotifications);
        data.put("stats", stats);

        // Associated user lists
        data.put("appointments", recentAppts);
        data.put("bookings", recentBookings);
        data.put("activities", recentActivities);
        data.put("appointmentComments", userComments);
        data.put("discussionComments", discussionComments);
        data.put("nextSession", nextSession);
        data.put("joinedGroups", joinedGroups);
        data.put("notifications", recentNotifications);
        data.put("recommendedArticles", recommendedArticles);
        data.put("assignedCounselor", new com.restraintobsession.dao.CounselorAssignmentDAO().getAssignedCounselorForMember(userId));

        sendSuccess(response, "Dashboard data loaded successfully", data);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!checkSessionRole(request, response, "MEMBER")) {
            return;
        }
        Long userId = getSessionUserId(request);

        String path = request.getPathInfo();
        if (path == null) path = "";

        if ("/cancel-appointment".equalsIgnoreCase(path)) {
            Map<String, Object> body = readJsonBody(request);
            if (body.get("appointmentId") == null) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Appointment ID required");
                return;
            }
            int apptId = ((Number) body.get("appointmentId")).intValue();
            CounselingAppointment appt = appointmentDAO.findById(apptId);
            if (appt == null) {
                sendError(response, HttpServletResponse.SC_NOT_FOUND, "Appointment not found");
                return;
            }
            // Strict user data isolation check!
            if (appt.getMemberId() != userId.intValue()) {
                sendError(response, HttpServletResponse.SC_FORBIDDEN, "Access denied: You do not own this appointment");
                return;
            }
            boolean ok = appointmentDAO.updateStatus(apptId, "CANCELLED");
            if (ok) {
                auditLogDAO.log(userId, "APPOINTMENT_CANCELLED", "counseling_appointments", (long) apptId, "Member cancelled appointment", getClientIp(request));
                sendSuccess(response, "Appointment cancelled successfully", null);
            } else {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Could not cancel appointment");
            }
        } else if ("/cancel-booking".equalsIgnoreCase(path)) {
            Map<String, Object> body = readJsonBody(request);
            if (body.get("requestId") == null) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Request ID required");
                return;
            }
            long reqId = ((Number) body.get("requestId")).longValue();
            // Verify ownership
            List<CounselingRequest> userReqs = requestDAO.listByMember(userId);
            boolean owns = false;
            for (CounselingRequest cr : userReqs) {
                if (cr.getCounselingRequestId() == reqId) {
                    owns = true;
                    break;
                }
            }
            if (!owns) {
                sendError(response, HttpServletResponse.SC_FORBIDDEN, "Access denied: You do not own this counseling request");
                return;
            }
            boolean ok = requestDAO.updateStatusAndResponse(reqId, 0, "CANCELLED", "Cancelled by member");
            if (ok) {
                auditLogDAO.log(userId, "BOOKING_CANCELLED", "counseling_requests", reqId, "Member cancelled counseling booking", getClientIp(request));
                sendSuccess(response, "Counseling request cancelled successfully", null);
            } else {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Could not cancel counseling request");
            }
        } else if ("/comments".equalsIgnoreCase(path)) {
            Map<String, Object> body = readJsonBody(request);
            String commentText = (String) body.get("commentText");
            Integer apptId = body.get("appointmentId") != null ? ((Number) body.get("appointmentId")).intValue() : null;
            if (commentText == null || commentText.trim().isEmpty()) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Comment text is required");
                return;
            }
            if (apptId != null) {
                CounselingAppointment appt = appointmentDAO.findById(apptId);
                if (appt == null || appt.getMemberId() != userId.intValue()) {
                    sendError(response, HttpServletResponse.SC_FORBIDDEN, "Cannot comment on this appointment");
                    return;
                }
                AppointmentComment c = new AppointmentComment();
                c.setAppointmentId(apptId);
                c.setSenderId(userId.intValue());
                c.setCommentText(commentText.trim());
                int cid = commentDAO.create(c);
                if (cid > 0) {
                    auditLogDAO.log(userId, "COMMENT_POSTED", "appointment_comments", (long) cid, "Comment on appointment #" + apptId, getClientIp(request));
                    sendSuccess(response, "Comment posted successfully", cid);
                } else {
                    sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Failed to post comment");
                }
            } else {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Appointment ID required for comment");
            }
        } else if ("/profile-image".equalsIgnoreCase(path)) {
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
                String imageRelPath = FileUploadUtil.saveProfileImage(imagePart, getServletContext(), "member", userId, vr.getSanitizedExtension());
                boolean ok = memberProfileDAO.updateProfileImage(userId, imageRelPath);
                if (ok) {
                    auditLogDAO.log(userId, "UPDATE_PROFILE_IMAGE", "member_profiles", userId, "Member uploaded profile image", getClientIp(request));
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
        if (!checkSessionRole(request, response, "MEMBER")) {
            return;
        }
        Long userId = getSessionUserId(request);

        String path = request.getPathInfo();
        if (path == null) path = "";

        if ("/profile".equalsIgnoreCase(path)) {
            Map<String, Object> body = readJsonBody(request);
            MemberProfile existingProfile = memberService.getMemberProfile(userId);
            String phone = (String) body.get("phone");
            // Gender and Date of Birth are read-only after registration; always preserve DB values
            String gender = existingProfile != null ? existingProfile.getGender() : null;
            String dob = (existingProfile != null && existingProfile.getDateOfBirth() != null)
                    ? existingProfile.getDateOfBirth().toString() : null;
            String address = (String) body.get("address");
            String emergencyName = (String) body.get("emergencyContactName");
            String emergencyPhone = (String) body.get("emergencyContactPhone");
            String state = body.get("state") != null ? String.valueOf(body.get("state")).trim() : null;
            String district = body.get("district") != null ? String.valueOf(body.get("district")).trim() : null;
            String city = body.get("city") != null ? String.valueOf(body.get("city")).trim() : null;
            String area = body.get("area") != null ? String.valueOf(body.get("area")).trim() : null;
            String pincode = body.get("pincode") != null ? String.valueOf(body.get("pincode")).trim() : null;
            Double latitude = parseOptionalDouble(body.get("latitude"));
            Double longitude = parseOptionalDouble(body.get("longitude"));

            if (district != null && !district.isEmpty() && (state == null || state.isEmpty())) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Please select a state before selecting a district.");
                return;
            }
            if (pincode != null && !pincode.isEmpty() && !pincode.matches("^\\d{6}$")) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "PIN code must be a valid 6-digit postal code");
                return;
            }

            // Name, email, gender, and DOB are protected and cannot be changed here
            boolean ok = memberService.updateMemberProfile(
                    userId, phone, gender, dob, address, emergencyName, emergencyPhone,
                    state, district, city, area, pincode, latitude, longitude);
            if (ok) {
                MemberProfile updated = memberService.getMemberProfile(userId);
                javax.servlet.http.HttpSession session = request.getSession(false);
                if (session != null && updated != null) {
                    session.setAttribute("memberState", updated.getState());
                    session.setAttribute("memberDistrict", updated.getDistrict());
                    session.setAttribute("memberCity", updated.getCity());
                    session.setAttribute("memberArea", updated.getArea());
                    session.setAttribute("memberPincode", updated.getPincode());
                }
                sendSuccess(response, "Profile updated successfully", updated);
            } else {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Failed to update profile");
            }

        } else {
            sendError(response, HttpServletResponse.SC_NOT_FOUND, "Endpoint not found: " + path);
        }
    }

    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!checkSessionRole(request, response, "MEMBER")) {
            return;
        }
        String path = request.getPathInfo();
        sendError(response, HttpServletResponse.SC_NOT_FOUND, "Endpoint not found: " + path);
    }

    private Double parseOptionalDouble(Object val) {
        if (val == null) return null;
        if (val instanceof Number) return ((Number) val).doubleValue();
        String s = String.valueOf(val).trim();
        if (s.isEmpty()) return null;
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
