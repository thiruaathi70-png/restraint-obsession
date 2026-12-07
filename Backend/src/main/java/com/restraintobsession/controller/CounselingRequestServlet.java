package com.restraintobsession.controller;

import com.restraintobsession.dao.CounselingRequestDAO;
import com.restraintobsession.dao.CounselorAvailabilityDAO;
import com.restraintobsession.dao.CounselorProfileDAO;
import com.restraintobsession.model.CounselingRequest;
import com.restraintobsession.model.CounselorAvailability;
import com.restraintobsession.model.CounselorProfile;
import com.restraintobsession.util.AppTimeUtil;
import com.restraintobsession.websocket.ConsultationWebSocket;
import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "CounselingRequestServlet", urlPatterns = {"/api/counseling-requests/*"})
public class CounselingRequestServlet extends BaseServlet {

    private static final Logger LOGGER = Logger.getLogger(CounselingRequestServlet.class.getName());
    private static final DateTimeFormatter TIME_24 = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter TIME_12 = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH);

    private final CounselingRequestDAO requestDAO = new CounselingRequestDAO();
    private final CounselorProfileDAO counselorDAO = new CounselorProfileDAO();
    private final CounselorAvailabilityDAO availabilityDAO = new CounselorAvailabilityDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Long userId = getSessionUserId(request);
        String role = getSessionUserRole(request);
        if (userId == null || role == null) {
            sendError(response, HttpServletResponse.SC_UNAUTHORIZED, "Authentication required");
            return;
        }

        String path = request.getPathInfo();
        if (path == null) path = "";

        try {
            // 0. Server-anchored booking window metadata (today .. today+2)
            if ("/booking-meta".equalsIgnoreCase(path)) {
                LocalDate today = AppTimeUtil.today();
                Map<String, Object> meta = new LinkedHashMap<>();
                meta.put("today", today.toString());
                meta.put("minDate", today.toString());
                meta.put("maxDate", today.plusDays(2).toString());
                meta.put("serverTime", AppTimeUtil.nowTime().format(TIME_24));
                meta.put("timezone", AppTimeUtil.getAppZoneId().getId());
                meta.put("allowedDates", AppTimeUtil.getBookingWindowMetadata());
                sendSuccess(response, "Booking window metadata retrieved", meta);
                return;
            }

            // 1. Available & active verified counselors directory
            if ("/counselors".equalsIgnoreCase(path) || "/available-counselors".equalsIgnoreCase(path)) {
                List<CounselorProfile> counselors = counselorDAO.listAvailableCounselors();
                sendSuccess(response, "Available counselors retrieved", counselors);
                return;
            }

            // 1b. Available slots for a counselor on a specific date inside the 3-day booking window
            if ("/available-slots".equalsIgnoreCase(path)) {
                handleAvailableSlots(request, response);
                return;
            }

            // 2. Consultation Session Access Check (Strict Security Validation)
            if (path.matches("^/\\d+/session-access$")) {
                long reqId = Long.parseLong(path.split("/")[1]);
                handleSessionAccessCheck(request, response, reqId, userId, role);
                return;
            }

            // 3. Single Request Detail
            if (path.matches("^/\\d+$")) {
                long reqId = Long.parseLong(path.substring(1));
                CounselingRequest req = requestDAO.findById(reqId);
                if (req == null) {
                    sendError(response, HttpServletResponse.SC_NOT_FOUND, "Counseling request not found");
                    return;
                }

                // Authorization: Member must own, counselor must be assigned/unassigned, or admin
                if ("MEMBER".equalsIgnoreCase(role) && req.getMemberId() != userId) {
                    sendError(response, HttpServletResponse.SC_FORBIDDEN, "Access denied to this request");
                    return;
                }
                if ("COUNSELOR".equalsIgnoreCase(role) && req.getCounselorId() != null
                        && req.getCounselorId() != 0 && req.getCounselorId() != userId) {
                    sendError(response, HttpServletResponse.SC_FORBIDDEN, "Access denied: request assigned to another counselor");
                    return;
                }

                sendSuccess(response, "Request details retrieved", req);
                return;
            }

            // 4. Default: List Requests based on authenticated role (uses session userId only)
            if ("COUNSELOR".equalsIgnoreCase(role)) {
                List<CounselingRequest> list = requestDAO.listByCounselor(userId);
                sendSuccess(response, "Counseling requests retrieved", list);
            } else if ("MEMBER".equalsIgnoreCase(role)) {
                List<CounselingRequest> list = requestDAO.listByMemberOrThrow(userId);
                sendSuccess(response, "My counseling requests retrieved", list);
            } else if ("ADMIN".equalsIgnoreCase(role)) {
                List<CounselingRequest> list = requestDAO.listByCounselor(0); // All
                sendSuccess(response, "All counseling requests retrieved", list);
            } else {
                sendError(response, HttpServletResponse.SC_FORBIDDEN, "Access denied");
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Database error in CounselingRequestServlet.doGet for userId=" + userId, e);
            sendError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "Unable to load counseling requests from database. Please try again.");
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Unexpected error in CounselingRequestServlet.doGet for userId=" + userId, e);
            sendError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "An unexpected error occurred while loading counseling requests.");
        }
    }

    private void handleAvailableSlots(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String cidStr = request.getParameter("counselorId");
        String dateStr = request.getParameter("date");
        if (cidStr == null || cidStr.trim().isEmpty() || dateStr == null || dateStr.trim().isEmpty()) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "counselorId and date are required.");
            return;
        }

        long counselorId;
        try {
            counselorId = Long.parseLong(cidStr.trim());
        } catch (NumberFormatException e) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid counselor ID.");
            return;
        }

        LocalDate date;
        try {
            date = LocalDate.parse(dateStr.trim());
        } catch (DateTimeParseException e) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid date format. Expected YYYY-MM-DD.");
            return;
        }

        LocalDate today = AppTimeUtil.today();
        LocalDate maxDate = today.plusDays(2);
        if (!AppTimeUtil.isWithinBookingWindow(date)) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST,
                "Bookings are allowed only for today (" + today + ") and the next two days (up to " + maxDate + ").");
            return;
        }

        boolean activeCounselor = false;
        for (CounselorProfile cp : counselorDAO.listApprovedCounselors()) {
            if (cp.getUserId() == counselorId) {
                activeCounselor = true;
                break;
            }
        }
        if (!activeCounselor) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Selected counselor is not currently active or verified.");
            return;
        }

        try {
            String dayOfWeek = date.getDayOfWeek().name();
            List<CounselorAvailability> rules = availabilityDAO.listActiveByCounselorAndDay(counselorId, dayOfWeek, null);
            Set<LocalTime> configuredSlots = availabilityDAO.generateValidSlotTimes(rules);
            Set<LocalTime> bookedSlots = requestDAO.getBookedTimesForCounselorAndDate(counselorId, date, null);

            List<String> availableTimeStrings = new ArrayList<>();
            List<Map<String, Object>> slotDetails = new ArrayList<>();
            for (LocalTime t : configuredSlots) {
                if (!AppTimeUtil.isFutureSlot(date, t)) {
                    continue;
                }
                if (bookedSlots.contains(t)) {
                    continue;
                }
                String t24 = t.format(TIME_24);
                availableTimeStrings.add(t24);
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("time", t24);
                item.put("label", t.format(TIME_12));
                item.put("dateTimeIso", date + "T" + t24);
                slotDetails.add(item);
            }

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("counselorId", counselorId);
            result.put("date", date.toString());
            result.put("dayOfWeek", dayOfWeek);
            result.put("serverTime", AppTimeUtil.nowTime().format(TIME_24));
            result.put("timezone", AppTimeUtil.getAppZoneId().getId());
            result.put("availableSlots", availableTimeStrings);
            result.put("slots", slotDetails);
            sendSuccess(response, "Available time slots retrieved", result);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error fetching available slots for counselor " + counselorId, e);
            sendError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Unable to load counselor availability slots.");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Long userId = getSessionUserId(request);
        String role = getSessionUserRole(request);
        if (userId == null || role == null) {
            sendError(response, HttpServletResponse.SC_UNAUTHORIZED, "Authentication required");
            return;
        }

        String path = request.getPathInfo();
        if (path == null) path = "";

        // Sub-actions on existing requests
        if (path.matches("^/\\d+/accept$")) {
            long reqId = Long.parseLong(path.split("/")[1]);
            handleAccept(request, response, reqId, userId, role);
            return;
        }
        if (path.matches("^/\\d+/reject$")) {
            long reqId = Long.parseLong(path.split("/")[1]);
            handleReject(request, response, reqId, userId, role);
            return;
        }
        if (path.matches("^/\\d+/start-session$")) {
            long reqId = Long.parseLong(path.split("/")[1]);
            handleStartSession(request, response, reqId, userId, role);
            return;
        }
        if (path.matches("^/\\d+/end-session$")) {
            long reqId = Long.parseLong(path.split("/")[1]);
            handleEndSession(request, response, reqId, userId, role);
            return;
        }
        if (path.matches("^/\\d+/cancel$")) {
            long reqId = Long.parseLong(path.split("/")[1]);
            handleMemberCancel(request, response, reqId, userId, role);
            return;
        }

        // Default POST: Member creates new consultation request
        if (!"MEMBER".equalsIgnoreCase(role)) {
            sendError(response, HttpServletResponse.SC_FORBIDDEN, "Only authenticated members can book consultation requests");
            return;
        }

        Map<String, Object> body = readJsonBody(request);
        String subject = body.get("subject") != null ? String.valueOf(body.get("subject")).trim() : null;
        String message = body.get("message") != null ? String.valueOf(body.get("message")).trim() : null;
        if (message == null && body.get("requestMessage") != null) {
            message = String.valueOf(body.get("requestMessage")).trim();
        }
        String consultationType = body.get("consultationType") != null ? String.valueOf(body.get("consultationType")).trim().toUpperCase() : "";
        if (consultationType.isEmpty()) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Please select a consultation mode.");
            return;
        }
        if (!"VIDEO".equals(consultationType) && !"AUDIO".equals(consultationType) && !"CHAT".equals(consultationType)) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid consultation mode. Allowed values are VIDEO, AUDIO, or CHAT.");
            return;
        }

        Long counselorId = null;
        Object cidObj = body.get("counselorId");
        if (cidObj != null && !cidObj.toString().trim().isEmpty()) {
            try { counselorId = Long.parseLong(cidObj.toString().trim()); } catch (NumberFormatException ignored) {}
        }

        if (counselorId == null || counselorId <= 0) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Please select an active available counselor.");
            return;
        }
        if (subject == null || subject.isEmpty()) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Consultation subject is required");
            return;
        }

        LocalDate chosenDate = null;
        LocalTime chosenTime = null;
        String datePart = firstNonEmpty(body, "date", "preferredDateOnly", "bookingDate");
        String timePart = firstNonEmpty(body, "time", "preferredTime", "slotTime", "bookingTime");
        String combined = firstNonEmpty(body, "preferredDate", "requestedAt");

        try {
            if (datePart != null && timePart != null) {
                chosenDate = LocalDate.parse(datePart);
                chosenTime = parseFlexibleTime(timePart);
            } else if (combined != null) {
                String clean = combined.replace("T", " ");
                if (clean.length() == 10 && timePart != null) {
                    chosenDate = LocalDate.parse(clean);
                    chosenTime = parseFlexibleTime(timePart);
                } else if (clean.contains(" ")) {
                    String[] parts = clean.split("\\s+");
                    chosenDate = LocalDate.parse(parts[0]);
                    chosenTime = parseFlexibleTime(parts[1]);
                }
            }
        } catch (DateTimeParseException | IllegalArgumentException ex) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid consultation date or time format.");
            return;
        }

        if (chosenDate == null || chosenTime == null) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Please select a valid date and available time slot.");
            return;
        }

        CounselingRequest cr = new CounselingRequest();
        cr.setMemberId(userId);
        cr.setCounselorId(counselorId);
        cr.setConsultationType(consultationType);
        cr.setSubject(subject);
        cr.setMessage(message != null && !message.isEmpty() ? message : null);
        cr.setStatus("PENDING");

        CounselingRequestDAO.BookingResult bookingRes = requestDAO.createWithSlotValidation(cr, chosenDate, chosenTime);
        if (bookingRes.success) {
            ConsultationWebSocket.notifyRequestUpdate(userId, counselorId, bookingRes.requestId,
                "PENDING", "New consultation request submitted", "CREATE", consultationType, null);

            Map<String, Object> respData = new HashMap<>();
            respData.put("requestId", bookingRes.requestId);
            respData.put("counselingRequestId", bookingRes.requestId);
            respData.put("status", "PENDING");
            respData.put("consultationType", consultationType);
            respData.put("date", chosenDate.toString());
            respData.put("time", chosenTime.format(TIME_24));
            respData.put("preferredDate", cr.getPreferredDate());

            sendSuccess(response, "Consultation request submitted successfully. A healthcare counselor will review your request.", respData);
        } else {
            sendError(response, bookingRes.httpStatus, bookingRes.errorMessage);
        }
    }

    private String firstNonEmpty(Map<String, Object> body, String... keys) {
        if (body == null) return null;
        for (String key : keys) {
            Object v = body.get(key);
            if (v != null) {
                String s = String.valueOf(v).trim();
                if (!s.isEmpty()) return s;
            }
        }
        return null;
    }

    private LocalTime parseFlexibleTime(String raw) {
        String s = raw.trim();
        if (s.length() >= 8) {
            s = s.substring(0, 8);
        }
        return LocalTime.parse(s).withSecond(0).withNano(0);
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Long counselorId = getSessionUserId(request);
        String role = getSessionUserRole(request);
        if (counselorId == null || (!"COUNSELOR".equalsIgnoreCase(role) && !"ADMIN".equalsIgnoreCase(role))) {
            sendError(response, HttpServletResponse.SC_FORBIDDEN, "Counselor authorization required to update request status");
            return;
        }

        String path = request.getPathInfo();
        if (path == null || path.length() <= 1) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Missing request ID");
            return;
        }

        try {
            long reqId = Long.parseLong(path.replaceAll("[^0-9]", ""));
            Map<String, Object> body = readJsonBody(request);
            String status = (String) body.get("status");
            String action = (String) body.get("action");
            String responseNote = (String) body.get("response");
            if (responseNote == null) responseNote = (String) body.get("notes");

            String decision = (action != null) ? action : status;
            if (decision == null || decision.trim().isEmpty()) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Status or action parameter is required");
                return;
            }

            decision = decision.trim().toUpperCase();
            if ("ACCEPT".equals(decision) || "ACCEPTED".equals(decision) || "APPROVED".equals(decision)) {
                handleAccept(request, response, reqId, counselorId, role, responseNote);
            } else if ("REJECT".equals(decision) || "REJECTED".equals(decision) || "DECLINE".equals(decision) || "DECLINED".equals(decision)) {
                handleReject(request, response, reqId, counselorId, role, responseNote);
            } else {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid status action: " + decision);
            }

        } catch (NumberFormatException e) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid request ID");
        }
    }

    private void handleAccept(HttpServletRequest request, HttpServletResponse response, long reqId,
                              Long counselorId, String role) throws IOException {
        Map<String, Object> body = readJsonBody(request);
        String note = (String) body.get("response");
        if (note == null) note = (String) body.get("notes");
        handleAccept(request, response, reqId, counselorId, role, note);
    }

    private void handleAccept(HttpServletRequest request, HttpServletResponse response, long reqId,
                              Long counselorId, String role, String note) throws IOException {
        if (!"COUNSELOR".equalsIgnoreCase(role) && !"ADMIN".equalsIgnoreCase(role)) {
            sendError(response, HttpServletResponse.SC_FORBIDDEN, "Only counselors can accept consultation requests");
            return;
        }

        CounselingRequest existing = requestDAO.findById(reqId);
        if (existing == null) {
            sendError(response, HttpServletResponse.SC_NOT_FOUND, "Request not found");
            return;
        }

        // Verify that the logged-in counselor is assigned or it's unassigned
        if (existing.getCounselorId() != null && existing.getCounselorId() != 0
                && existing.getCounselorId().longValue() != counselorId.longValue() && !"ADMIN".equalsIgnoreCase(role)) {
            sendError(response, HttpServletResponse.SC_FORBIDDEN, "This request is assigned to another counselor");
            return;
        }

        if (!"PENDING".equalsIgnoreCase(existing.getStatus())) {
            sendError(response, HttpServletResponse.SC_CONFLICT, "Request is already " + existing.getStatus());
            return;
        }

        CounselingRequestDAO.BookingResult acceptRes = requestDAO.acceptRequestWithLocking(reqId, counselorId, note);
        if (acceptRes.success) {
            CounselingRequest updated = requestDAO.findById(reqId);
            ConsultationWebSocket.notifyRequestUpdate(
                updated.getMemberId(), counselorId, reqId, "ACCEPTED",
                note != null ? note : "Consultation request accepted", "ACCEPT",
                updated.getConsultationType(), updated.getSessionId()
            );
            for (long[] rejectedPair : acceptRes.autoRejectedMemberRequests) {
                ConsultationWebSocket.notifyRequestUpdate(
                    rejectedPair[1], counselorId, rejectedPair[0], "REJECTED",
                    "Selected time slot is no longer available because another booking was confirmed.",
                    "REJECT", updated.getConsultationType(), null
                );
            }

            Map<String, Object> data = new HashMap<>();
            data.put("status", "ACCEPTED");
            data.put("requestStatus", "ACCEPTED");
            data.put("sessionId", updated.getSessionId());
            data.put("consultationType", updated.getConsultationType());
            data.put("counselorName", updated.getCounselorName());
            data.put("autoRejectedCount", acceptRes.autoRejectedMemberRequests.size());

            sendSuccess(response, "Consultation request accepted and time slot locked. Session room created.", data);
        } else {
            sendError(response, acceptRes.httpStatus, acceptRes.errorMessage != null ? acceptRes.errorMessage : "Failed to accept consultation request");
        }
    }

    private void handleReject(HttpServletRequest request, HttpServletResponse response, long reqId,
                              Long counselorId, String role) throws IOException {
        Map<String, Object> body = readJsonBody(request);
        String note = (String) body.get("response");
        if (note == null) note = (String) body.get("notes");
        if (note == null) note = (String) body.get("reason");
        handleReject(request, response, reqId, counselorId, role, note);
    }

    private void handleReject(HttpServletRequest request, HttpServletResponse response, long reqId,
                              Long counselorId, String role, String note) throws IOException {
        if (!"COUNSELOR".equalsIgnoreCase(role) && !"ADMIN".equalsIgnoreCase(role)) {
            sendError(response, HttpServletResponse.SC_FORBIDDEN, "Only counselors can decline consultation requests");
            return;
        }

        CounselingRequest existing = requestDAO.findById(reqId);
        if (existing == null) {
            sendError(response, HttpServletResponse.SC_NOT_FOUND, "Request not found");
            return;
        }

        if (existing.getCounselorId() != null && existing.getCounselorId() != 0
                && existing.getCounselorId().longValue() != counselorId.longValue() && !"ADMIN".equalsIgnoreCase(role)) {
            sendError(response, HttpServletResponse.SC_FORBIDDEN, "This request is assigned to another counselor");
            return;
        }

        if (!"PENDING".equalsIgnoreCase(existing.getStatus())) {
            sendError(response, HttpServletResponse.SC_CONFLICT, "Request is already " + existing.getStatus());
            return;
        }

        boolean ok = requestDAO.rejectRequest(reqId, counselorId, note);
        if (ok) {
            CounselingRequest updated = requestDAO.findById(reqId);
            ConsultationWebSocket.notifyRequestUpdate(
                updated.getMemberId(), counselorId, reqId, "REJECTED",
                note != null ? note : "Consultation request declined", "REJECT",
                updated.getConsultationType(), null
            );

            Map<String, Object> data = new HashMap<>();
            data.put("status", "REJECTED");
            data.put("requestStatus", "REJECTED");

            sendSuccess(response, "Consultation request declined.", data);
        } else {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Failed to decline consultation request");
        }
    }

    private void handleStartSession(HttpServletRequest request, HttpServletResponse response, long reqId,
                                    Long counselorId, String role) throws IOException {
        if (!"COUNSELOR".equalsIgnoreCase(role)) {
            sendError(response, HttpServletResponse.SC_FORBIDDEN, "Only the assigned counselor can start the session");
            return;
        }

        CounselingRequest cr = requestDAO.findById(reqId);
        CounselingRequestDAO.SessionAccessResult access = requestDAO.validateSessionAccess(cr, counselorId);
        if (!access.allowed) {
            sendError(response, access.httpStatus, access.message);
            return;
        }

        boolean ok = requestDAO.startSession(reqId, counselorId);
        if (ok) {
            ConsultationWebSocket.notifyRequestUpdate(
                cr.getMemberId(), counselorId, reqId, "ACCEPTED",
                "Counselor started the session. Ready to join.", "START_SESSION",
                cr.getConsultationType(), cr.getSessionId()
            );
            sendSuccess(response, "Consultation session started.", null);
        } else {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Failed to start consultation session");
        }
    }

    private void handleEndSession(HttpServletRequest request, HttpServletResponse response, long reqId,
                                  Long userId, String role) throws IOException {
        CounselingRequest cr = requestDAO.findById(reqId);
        if (cr == null) {
            sendError(response, HttpServletResponse.SC_NOT_FOUND, "Request not found");
            return;
        }

        boolean isMember = (cr.getMemberId() == userId);
        boolean isCounselor = (cr.getCounselorId() != null && cr.getCounselorId().longValue() == userId);
        if (!isMember && !isCounselor && !"ADMIN".equalsIgnoreCase(role)) {
            sendError(response, HttpServletResponse.SC_FORBIDDEN, "Not authorized to conclude this session");
            return;
        }

        boolean ok = requestDAO.endSession(reqId, userId);
        if (ok) {
            ConsultationWebSocket.notifyRequestUpdate(
                cr.getMemberId(), cr.getCounselorId(), reqId, "COMPLETED",
                "Consultation session concluded.", "END_SESSION",
                cr.getConsultationType(), cr.getSessionId()
            );
            ConsultationWebSocket.revokeRoomSessions(cr.getSessionId(), "Consultation session has ended.");
            sendSuccess(response, "Consultation session concluded.", null);
        } else {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Failed to conclude session");
        }
    }

    private void handleSessionAccessCheck(HttpServletRequest request, HttpServletResponse response,
                                          long reqId, Long userId, String role) throws IOException {
        CounselingRequest cr = requestDAO.findById(reqId);
        CounselingRequestDAO.SessionAccessResult access = requestDAO.validateSessionAccess(cr, userId);
        if (!access.allowed) {
            sendError(response, access.httpStatus, access.message);
            return;
        }

        Map<String, Object> data = new HashMap<>();
        data.put("authorized", true);
        data.put("windowStart", access.windowStart != null ? access.windowStart.toString() : null);
        data.put("windowEnd", access.windowEnd != null ? access.windowEnd.toString() : null);
        data.put("requestId", cr.getCounselingRequestId());
        data.put("sessionId", cr.getSessionId());
        data.put("consultationType", cr.getConsultationType());
        data.put("status", cr.getStatus());
        data.put("sessionStatus", cr.getSessionStatus());
        data.put("subject", cr.getSubject());
        data.put("message", cr.getMessage());
        data.put("memberName", cr.getMemberName());
        data.put("memberId", cr.getMemberId());
        data.put("counselorName", cr.getCounselorName());
        data.put("counselorId", cr.getCounselorId());
        boolean isMember = (cr.getMemberId() == userId);
        boolean isCounselor = (cr.getCounselorId() != null && cr.getCounselorId().longValue() == userId);
        data.put("isCounselor", isCounselor);
        data.put("isMember", isMember);
        data.put("currentUserId", userId);

        sendSuccess(response, "Access granted to consultation session", data);
    }

    private void handleMemberCancel(HttpServletRequest request, HttpServletResponse response,
                                    long reqId, Long userId, String role) throws IOException {
        if (!"MEMBER".equalsIgnoreCase(role)) {
            sendError(response, HttpServletResponse.SC_FORBIDDEN, "Only the requesting member can cancel this consultation request.");
            return;
        }
        CounselingRequest existing = requestDAO.findById(reqId);
        CounselingRequestDAO.BookingResult result = requestDAO.cancelRequestByMember(reqId, userId);
        if (!result.success) {
            sendError(response, result.httpStatus, result.errorMessage);
            return;
        }
        if (existing != null) {
            ConsultationWebSocket.notifyRequestUpdate(
                existing.getMemberId(), existing.getCounselorId(), reqId, "CANCELLED",
                "Consultation request #" + reqId + " was cancelled by the member.", "CANCEL",
                existing.getConsultationType(), existing.getSessionId()
            );
        }
        Map<String, Object> data = new HashMap<>();
        data.put("requestId", reqId);
        data.put("status", "CANCELLED");
        sendSuccess(response, "Consultation request cancelled successfully.", data);
    }
}
