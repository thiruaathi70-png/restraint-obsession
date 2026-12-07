package com.restraintobsession.controller;

import com.restraintobsession.dao.CounselorAssignmentDAO;
import com.restraintobsession.model.CounselorProfile;
import com.restraintobsession.model.CounselorRequest;
import com.restraintobsession.model.MemberProfile;
import com.restraintobsession.model.User;
import com.restraintobsession.service.AdminService;
import com.restraintobsession.service.CounselorAssignmentService;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "AdminServlet", urlPatterns = {"/api/admin/*"})
public class AdminServlet extends BaseServlet {

    private final AdminService adminService = new AdminService();
    private final CounselorAssignmentService assignmentService = new CounselorAssignmentService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!checkSessionRole(request, response, "ADMIN")) {
            return;
        }
        String path = request.getPathInfo();
        if (path == null) path = "";

        if ("/stats".equalsIgnoreCase(path)) {
            Map<String, Object> stats = adminService.getDashboardStats();
            sendSuccess(response, "Statistics retrieved", stats);

        } else if ("/reports".equalsIgnoreCase(path)) {
            String startDate = request.getParameter("startDate");
            String endDate = request.getParameter("endDate");
            LocalDate parsedStart = null;
            LocalDate parsedEnd = null;
            if (startDate != null && !startDate.trim().isEmpty()) {
                try {
                    parsedStart = LocalDate.parse(startDate.trim());
                } catch (DateTimeParseException e) {
                    sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid startDate format. Expected YYYY-MM-DD.");
                    return;
                }
            }
            if (endDate != null && !endDate.trim().isEmpty()) {
                try {
                    parsedEnd = LocalDate.parse(endDate.trim());
                } catch (DateTimeParseException e) {
                    sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid endDate format. Expected YYYY-MM-DD.");
                    return;
                }
            }
            if (parsedStart != null && parsedEnd != null && parsedStart.isAfter(parsedEnd)) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid date range: Start date cannot be after end date.");
                return;
            }
            Map<String, Object> reports = adminService.getReportsData(
                    parsedStart != null ? parsedStart.toString() : null,
                    parsedEnd != null ? parsedEnd.toString() : null);
            sendSuccess(response, "Analytics reports retrieved", reports);

        } else if ("/users".equalsIgnoreCase(path)) {
            String search = request.getParameter("search");
            String status = request.getParameter("status");
            List<User> members = adminService.listMembersOnly(search, status);
            sendSuccess(response, "Members retrieved", members);

        } else if (path.startsWith("/users/")) {
            String idStr = path.substring("/users/".length());
            try {
                long userId = Long.parseLong(idStr);
                MemberProfile profile = adminService.getMemberDetails(userId);
                if (profile != null) {
                    sendSuccess(response, "Member details retrieved", profile);
                } else {
                    sendError(response, HttpServletResponse.SC_NOT_FOUND, "Member not found");
                }
            } catch (NumberFormatException e) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid user ID");
            }

        } else if ("/counselors".equalsIgnoreCase(path)) {
            String search = request.getParameter("search");
            String status = request.getParameter("status");
            List<CounselorProfile> counselors = adminService.listCounselorsDetailed(search, status);
            sendSuccess(response, "Counselors retrieved", counselors);

        } else if (path.startsWith("/counselors/")) {
            String idStr = path.substring("/counselors/".length());
            try {
                long userId = Long.parseLong(idStr);
                CounselorProfile profile = adminService.getCounselorDetails(userId);
                if (profile != null) {
                    sendSuccess(response, "Counselor details retrieved", profile);
                } else {
                    sendError(response, HttpServletResponse.SC_NOT_FOUND, "Counselor not found");
                }
            } catch (NumberFormatException e) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid counselor ID");
            }

        } else if ("/counselor-requests".equalsIgnoreCase(path)) {
            String status = request.getParameter("status");
            List<CounselorRequest> requests = adminService.listCounselorRequests(status);
            sendSuccess(response, "Counselor requests retrieved", requests);

        } else if ("/assignments".equalsIgnoreCase(path)) {
            String search = request.getParameter("search");
            String status = request.getParameter("status");
            Map<String, Object> dashboard = assignmentService.getAdminDashboard(search, status);
            sendSuccess(response, "Assignment data retrieved", dashboard);

        } else {
            sendError(response, HttpServletResponse.SC_NOT_FOUND, "Endpoint not found: " + path);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!checkSessionRole(request, response, "ADMIN")) {
            return;
        }
        String path = request.getPathInfo();
        if (path == null) path = "";
        Long adminId = getSessionUserId(request);
        String ip = getClientIp(request);

        if ("/counselors/review".equalsIgnoreCase(path) || (path.startsWith("/counselors/") && path.endsWith("/review"))) {
            Map<String, Object> body = readJsonBody(request);
            long counselorUserId = -1;
            if (path.startsWith("/counselors/") && path.endsWith("/review")) {
                String[] segments = path.split("/");
                if (segments.length >= 4) {
                    try { counselorUserId = Long.parseLong(segments[2]); } catch (NumberFormatException ignored) {}
                }
            } else if (body.get("counselorUserId") != null) {
                try { counselorUserId = Long.parseLong(body.get("counselorUserId").toString()); } catch (NumberFormatException ignored) {}
            }

            if (counselorUserId <= 0) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid counselor user ID");
                return;
            }

            String decision = (String) body.get("decision");
            String notes = (String) body.get("notes");
            String appBaseUrl = getAppBaseUrl(request);

            AdminService.CounselorReviewResult res = adminService.reviewCounselorDetailed(
                    adminId, counselorUserId, decision, notes, ip, appBaseUrl);

            if (res.success) {
                Map<String, Object> data = new HashMap<>();
                data.put("decision", res.decision);
                data.put("emailDispatched", res.emailDispatched);
                data.put("emailDeliveryStatus", res.emailDeliveryStatus);
                data.put("emailError", res.emailError);
                sendSuccess(response, res.message, data);
            } else {
                int code = res.duplicateBlocked ? HttpServletResponse.SC_CONFLICT : HttpServletResponse.SC_BAD_REQUEST;
                sendError(response, code, res.message);
            }

        } else if (path.matches("^/counselors/\\d+/retry-email$")) {
            String[] segments = path.split("/");
            long counselorUserId = -1;
            try { counselorUserId = Long.parseLong(segments[2]); } catch (NumberFormatException ignored) {}
            if (counselorUserId <= 0) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid counselor user ID");
                return;
            }
            String appBaseUrl = getAppBaseUrl(request);
            AdminService.CounselorReviewResult res = adminService.retryCounselorDecisionEmail(adminId, counselorUserId, ip, appBaseUrl);
            Map<String, Object> data = new HashMap<>();
            data.put("decision", res.decision);
            data.put("emailDispatched", res.emailDispatched);
            data.put("emailDeliveryStatus", res.emailDeliveryStatus);
            data.put("emailError", res.emailError);
            if (res.success) {
                sendSuccess(response, res.message, data);
            } else {
                Map<String, Object> resp = new HashMap<>();
                resp.put("success", false);
                resp.put("error", res.message);
                resp.put("data", data);
                sendJson(response, HttpServletResponse.SC_BAD_GATEWAY, resp);
            }

        } else if (path.matches("^/(users|counselors)/\\d+/reset-password$") || "/reset-password".equalsIgnoreCase(path)) {
            long targetUserId = -1;
            if (path.matches("^/(users|counselors)/\\d+/reset-password$")) {
                String[] segments = path.split("/");
                try { targetUserId = Long.parseLong(segments[2]); } catch (NumberFormatException ignored) {}
            } else {
                Map<String, Object> body = readJsonBody(request);
                if (body.get("userId") != null) {
                    try { targetUserId = Long.parseLong(body.get("userId").toString()); } catch (NumberFormatException ignored) {}
                }
            }

            if (targetUserId <= 0) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid user ID for password reset.");
                return;
            }

            try {
                String appBaseUrl = getAppBaseUrl(request);
                AdminService.PasswordResetResult res = adminService.adminResetPassword(adminId, targetUserId, ip, appBaseUrl);
                if (res.success) {
                    Map<String, Object> data = new HashMap<>();
                    data.put("temporaryPassword", res.temporaryPassword);
                    data.put("emailDispatched", res.emailDispatched);
                    sendSuccess(response, res.message, data);
                } else {
                    sendError(response, HttpServletResponse.SC_BAD_REQUEST, res.message);
                }
            } catch (SecurityException se) {
                // STRICT VISITOR RESTRICTION ENFORCEMENT
                sendError(response, HttpServletResponse.SC_FORBIDDEN, se.getMessage());
            } catch (Exception e) {
                sendError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Server error: " + e.getMessage());
            }

        } else if ("/counselor-requests/review".equalsIgnoreCase(path)) {
            Map<String, Object> body = readJsonBody(request);
            long reqId = Long.parseLong(body.get("requestId").toString());
            String decision = (String) body.get("decision");
            String reason = (String) body.get("reason");

            boolean ok = adminService.reviewCounselorRequest(adminId, reqId, decision, reason, ip);
            if (ok) {
                sendSuccess(response, "Recruitment request " + decision.toLowerCase() + " successfully", null);
            } else {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Failed to update recruitment request");
            }

        } else if ("/assignments/auto-assign".equalsIgnoreCase(path)) {
            CounselorAssignmentDAO.AssignmentBatchResult res = assignmentService.autoAssignAllUnassigned(adminId, ip);
            if (res.success) {
                Map<String, Object> data = new HashMap<>();
                data.put("assignedCount", res.assignedCount);
                data.put("assignments", res.assignments);
                data.put("code", res.code);
                sendSuccess(response, res.message, data);
            } else {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, res.message);
            }

        } else if ("/assignments/assign".equalsIgnoreCase(path)) {
            Map<String, Object> body = readJsonBody(request);
            long memberId = parsePositiveLong(body.get("memberId"));
            long counselorId = parsePositiveLong(body.get("counselorId"));
            String notes = body.get("notes") != null ? String.valueOf(body.get("notes")) : null;
            if (memberId <= 0 || counselorId <= 0) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Valid memberId and counselorId are required.");
                return;
            }
            CounselorAssignmentDAO.SingleAssignmentResult res =
                    assignmentService.assignOrReassignMember(adminId, memberId, counselorId, notes, ip);
            if (res.success) {
                Map<String, Object> data = new HashMap<>();
                data.put("assignmentId", res.assignmentId);
                data.put("memberId", res.memberId);
                data.put("counselorId", res.counselorId);
                data.put("code", res.code);
                sendSuccess(response, res.message, data);
            } else {
                int statusCode = "DUPLICATE_ASSIGNMENT".equals(res.code)
                        ? HttpServletResponse.SC_CONFLICT
                        : HttpServletResponse.SC_BAD_REQUEST;
                sendError(response, statusCode, res.message);
            }

        } else if ("/assignments/reassign-inactive".equalsIgnoreCase(path)) {
            Map<String, Object> body = readJsonBody(request);
            long counselorId = parsePositiveLong(body.get("counselorId"));
            String reason = body.get("reason") != null ? String.valueOf(body.get("reason")) : "Manual Admin redistribution";
            if (counselorId <= 0) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Valid counselorId is required.");
                return;
            }
            CounselorAssignmentDAO.AssignmentBatchResult res =
                    assignmentService.handleCounselorBecameInactive(adminId, counselorId, reason, ip);
            if (res.success) {
                Map<String, Object> data = new HashMap<>();
                data.put("assignedCount", res.assignedCount);
                data.put("remainingUnassignedCount", res.remainingUnassignedCount);
                data.put("assignments", res.assignments);
                sendSuccess(response, res.message, data);
            } else {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, res.message);
            }

        } else {
            sendError(response, HttpServletResponse.SC_NOT_FOUND, "Endpoint not found: " + path);
        }
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!checkSessionRole(request, response, "ADMIN")) {
            return;
        }
        String path = request.getPathInfo();
        if (path == null) path = "";
        Long adminId = getSessionUserId(request);
        String ip = getClientIp(request);

        if (path.startsWith("/users/") && path.endsWith("/status")) {
            String[] parts = path.split("/");
            if (parts.length >= 4) {
                try {
                    long userId = Long.parseLong(parts[2]);
                    Map<String, Object> body = readJsonBody(request);
                    String newStatus = (String) body.get("status");
                    boolean ok = adminService.updateMemberStatus(adminId, userId, newStatus, ip);
                    if (ok) {
                        sendSuccess(response, "User status updated to " + newStatus, null);
                    } else {
                        sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Unable to update status");
                    }
                } catch (NumberFormatException e) {
                    sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid user ID");
                }
            } else {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Malformed path");
            }
        } else if (path.startsWith("/counselors/") && path.endsWith("/status")) {
            String[] parts = path.split("/");
            if (parts.length >= 4) {
                try {
                    long counselorUserId = Long.parseLong(parts[2]);
                    Map<String, Object> body = readJsonBody(request);
                    String newStatus = (String) body.get("status");
                    CounselorAssignmentDAO.AssignmentBatchResult res =
                            adminService.updateCounselorStatus(adminId, counselorUserId, newStatus, ip);
                    if (res.success) {
                        Map<String, Object> data = new HashMap<>();
                        data.put("reassignedCount", res.assignedCount);
                        data.put("remainingUnassignedCount", res.remainingUnassignedCount);
                        sendSuccess(response, res.message, data);
                    } else {
                        sendError(response, HttpServletResponse.SC_BAD_REQUEST, res.message);
                    }
                } catch (NumberFormatException e) {
                    sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid counselor ID");
                }
            } else {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Malformed path");
            }
        } else {
            sendError(response, HttpServletResponse.SC_NOT_FOUND, "Endpoint not found: " + path);
        }
    }

    private long parsePositiveLong(Object raw) {
        if (raw == null) return -1;
        try {
            return Long.parseLong(String.valueOf(raw).trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
