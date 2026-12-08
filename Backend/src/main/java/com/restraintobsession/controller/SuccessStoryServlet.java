package com.restraintobsession.controller;

import com.restraintobsession.dao.AuditLogDAO;
import com.restraintobsession.dao.SuccessStoryDAO;
import com.restraintobsession.dao.UserDAO;
import com.restraintobsession.model.SuccessStory;
import com.restraintobsession.model.User;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "SuccessStoryServlet", urlPatterns = {"/api/success-stories/*"})
public class SuccessStoryServlet extends BaseServlet {

    private final SuccessStoryDAO storyDAO = new SuccessStoryDAO();
    private final UserDAO userDAO = new UserDAO();
    private final AuditLogDAO auditLogDAO = new AuditLogDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String path = request.getPathInfo();
        if (path == null) path = "";
        Long userId = getSessionUserId(request);
        String role = getSessionUserRole(request);
        boolean isAdmin = "ADMIN".equalsIgnoreCase(role);

        if (path.isEmpty() || "/".equals(path)) {
            boolean mine = "true".equalsIgnoreCase(request.getParameter("mine"));
            String requestedStatus = request.getParameter("status");
            String search = request.getParameter("search");

            String statusFilter;
            Long userFilter = null;
            if (mine && userId != null) {
                userFilter = userId;
                statusFilter = "ALL";
            } else if (isAdmin) {
                statusFilter = (requestedStatus == null || requestedStatus.trim().isEmpty()) ? "ALL" : requestedStatus;
            } else {
                statusFilter = "APPROVED";
            }

            try {
                List<SuccessStory> stories = storyDAO.listStoriesOrThrow(statusFilter, search, userFilter, 100, 0);
                Map<String, Object> data = new HashMap<>();
                data.put("stories", stories);
                data.put("total", stories.size());
                sendSuccess(response, "Success stories retrieved", data);
            } catch (java.sql.SQLException e) {
                getServletContext().log("Database error loading success stories", e);
                sendError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Unable to load success stories from database.");
            }
            return;
        }

        if (path.matches("^/\\d+$")) {
            long id = Long.parseLong(path.substring(1));
            SuccessStory story = storyDAO.findById(id);
            boolean isOwner = story != null && userId != null && userId.equals(story.getUserId());
            if (story == null || (!isAdmin && !isOwner && !"APPROVED".equalsIgnoreCase(story.getStatus()))) {
                sendError(response, HttpServletResponse.SC_NOT_FOUND, "Success story not found");
                return;
            }
            sendSuccess(response, "Success story retrieved", story);
            return;
        }

        sendError(response, HttpServletResponse.SC_NOT_FOUND, "Endpoint not found: " + path);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Long userId = getSessionUserId(request);
        String role = getSessionUserRole(request);
        if (userId == null || role == null) {
            sendError(response, HttpServletResponse.SC_UNAUTHORIZED, "Authentication required to share a recovery story.");
            return;
        }
        if (!"MEMBER".equalsIgnoreCase(role) && !"ADMIN".equalsIgnoreCase(role)) {
            sendError(response, HttpServletResponse.SC_FORBIDDEN, "Only members or administrators can submit success stories.");
            return;
        }

        User user = userDAO.findById(userId);
        if (user == null) {
            sendError(response, HttpServletResponse.SC_UNAUTHORIZED, "User account not found.");
            return;
        }

        Map<String, Object> body = readJsonBody(request);
        String title = getTrimmed(body, "title");
        String addictionFocus = getTrimmed(body, "addictionFocus");
        String milestone = getTrimmed(body, "recoveryMilestone");
        String summary = getTrimmed(body, "storySummary");
        String content = getTrimmed(body, "storyContent");
        String displayMode = getTrimmed(body, "displayPreference").toUpperCase();

        if (title.isEmpty() || addictionFocus.isEmpty() || content.isEmpty()) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Story title, recovery focus, and story details are required.");
            return;
        }
        if (!"ADMIN".equalsIgnoreCase(role) && !"FULL".equals(displayMode) && !"INITIALS".equals(displayMode)) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Valid privacy display preference (FULL or INITIALS) is required.");
            return;
        }
        if ("ADMIN".equalsIgnoreCase(role) && !displayMode.isEmpty() && !"FULL".equals(displayMode) && !"INITIALS".equals(displayMode)) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid privacy display preference.");
            return;
        }

        String displayName = user.getFullName();
        if ("INITIALS".equalsIgnoreCase(displayMode)) {
            displayName = toInitials(user.getFullName());
        } else if ("ADMIN".equalsIgnoreCase(role) && !getTrimmed(body, "authorDisplayName").isEmpty()) {
            displayName = getTrimmed(body, "authorDisplayName");
        }

        SuccessStory story = new SuccessStory();
        story.setUserId(userId);
        story.setAuthorDisplayName(displayName);
        story.setAddictionFocus(addictionFocus);
        story.setRecoveryMilestone(milestone.isEmpty() ? null : milestone);
        story.setTitle(title);
        story.setStorySummary(summary.isEmpty() ? buildSummary(content) : summary);
        story.setStoryContent(content);
        if ("ADMIN".equalsIgnoreCase(role)) {
            story.setStatus("APPROVED");
            story.setModeratedBy(userId);
        } else {
            story.setStatus("PENDING");
        }

        long id = storyDAO.create(story);
        if (id > 0) {
            auditLogDAO.log(userId, "SUBMIT_SUCCESS_STORY", "success_stories", id, "Submitted story: " + title, getClientIp(request));
            String msg = "ADMIN".equalsIgnoreCase(role)
                ? "Success story published."
                : "Your story has been submitted and is awaiting Admin review.";
            sendSuccess(response, msg, storyDAO.findById(id));
        } else {
            sendError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Failed to submit success story");
        }
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!checkSessionRole(request, response, "ADMIN")) {
            return;
        }
        Long adminId = getSessionUserId(request);
        String path = request.getPathInfo();
        if (path == null) path = "";

        if (path.matches("^/\\d+(/moderate)?$")) {
            long id = Long.parseLong(path.split("/")[1]);
            Map<String, Object> body = readJsonBody(request);
            String decision = getTrimmed(body, "status");
            if (decision.isEmpty()) decision = getTrimmed(body, "decision");
            String notes = getTrimmed(body, "moderationNotes");

            if (!"APPROVED".equalsIgnoreCase(decision) && !"REJECTED".equalsIgnoreCase(decision)) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Decision must be APPROVED or REJECTED");
                return;
            }

            if (storyDAO.moderate(id, decision, adminId, notes)) {
                auditLogDAO.log(adminId, "MODERATE_SUCCESS_STORY", "success_stories", id,
                    "Moderated story #" + id + " as " + decision.toUpperCase(), getClientIp(request));
                sendSuccess(response, "Success story " + decision.toLowerCase(), storyDAO.findById(id));
            } else {
                sendError(response, HttpServletResponse.SC_NOT_FOUND, "Success story not found");
            }
            return;
        }

        sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid success story endpoint");
    }

    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Long userId = getSessionUserId(request);
        String role = getSessionUserRole(request);
        if (userId == null || role == null) {
            sendError(response, HttpServletResponse.SC_UNAUTHORIZED, "Authentication required");
            return;
        }

        String path = request.getPathInfo();
        if (path != null && path.matches("^/\\d+$")) {
            long id = Long.parseLong(path.substring(1));
            SuccessStory existing = storyDAO.findById(id);
            if (existing == null) {
                sendError(response, HttpServletResponse.SC_NOT_FOUND, "Success story not found");
                return;
            }
            boolean isAdmin = "ADMIN".equalsIgnoreCase(role);
            boolean isOwner = existing.getUserId() != null && existing.getUserId().equals(userId);
            if (!isAdmin && !isOwner) {
                sendError(response, HttpServletResponse.SC_FORBIDDEN, "Not authorized to delete this story");
                return;
            }
            if (storyDAO.delete(id)) {
                auditLogDAO.log(userId, "DELETE_SUCCESS_STORY", "success_stories", id, "Deleted story #" + id, getClientIp(request));
                sendSuccess(response, "Success story deleted", null);
            } else {
                sendError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Failed to delete story");
            }
        } else {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid story ID");
        }
    }

    private String getTrimmed(Map<String, Object> body, String key) {
        if (body == null || body.get(key) == null) return "";
        return body.get(key).toString().trim();
    }

    private String buildSummary(String content) {
        String clean = content.replaceAll("\\s+", " ").trim();
        return clean.length() > 200 ? clean.substring(0, 197) + "..." : clean;
    }

    private String toInitials(String fullName) {
        if (fullName == null || fullName.trim().isEmpty()) return "Member";
        String[] parts = fullName.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (!parts[i].isEmpty()) {
                if (i == 0) {
                    sb.append(parts[i]);
                } else {
                    sb.append(" ").append(Character.toUpperCase(parts[i].charAt(0))).append(".");
                }
            }
        }
        return sb.toString();
    }
}
