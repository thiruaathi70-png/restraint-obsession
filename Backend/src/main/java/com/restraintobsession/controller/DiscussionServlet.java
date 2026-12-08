package com.restraintobsession.controller;

import com.restraintobsession.dao.CounselorAssignmentDAO;
import com.restraintobsession.dao.DiscussionDAO;
import com.restraintobsession.dao.NotificationDAO;
import com.restraintobsession.model.Discussion;
import com.restraintobsession.model.DiscussionComment;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "DiscussionServlet", urlPatterns = {"/api/discussions/*"})
public class DiscussionServlet extends BaseServlet {

    private final DiscussionDAO discussionDAO = new DiscussionDAO();
    private final CounselorAssignmentDAO assignmentDAO = new CounselorAssignmentDAO();
    private final NotificationDAO notificationDAO = new NotificationDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Long userId = getSessionUserId(request);
        String role = getSessionUserRole(request);
        if (userId == null || role == null) {
            sendError(response, HttpServletResponse.SC_UNAUTHORIZED, "Authentication required to view Q&A discussions.");
            return;
        }

        String path = request.getPathInfo();
        if (path == null) path = "";

        if (path.isEmpty() || "/".equals(path)) {
            String status = request.getParameter("status");
            String category = request.getParameter("category");
            String search = request.getParameter("search");
            boolean assignedOnly = "true".equalsIgnoreCase(request.getParameter("assignedOnly"))
                    || "mine".equalsIgnoreCase(request.getParameter("scope"));

            if (!"ADMIN".equalsIgnoreCase(role) && (status == null || "all".equalsIgnoreCase(status))) {
                status = "ALL";
            }

            try {
                List<Discussion> list = discussionDAO.listDiscussionsScopedOrThrow(status, category, search, userId, role, assignedOnly);
                sendSuccess(response, "Discussions retrieved", list);
            } catch (java.sql.SQLException e) {
                getServletContext().log("Database error loading discussions", e);
                sendError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Unable to load discussions from database.");
            }

        } else if (path.matches("^/\\d+$")) {
            long id = Long.parseLong(path.substring(1));
            Discussion d = discussionDAO.getDiscussionById(id);
            if (d == null) {
                sendError(response, HttpServletResponse.SC_NOT_FOUND, "Discussion not found");
                return;
            }
            if (!discussionDAO.canUserAccessDiscussion(d, userId, role)) {
                sendError(response, HttpServletResponse.SC_FORBIDDEN, "You are not authorized to view this question.");
                return;
            }
            List<DiscussionComment> comments = discussionDAO.listComments(id, "ADMIN".equalsIgnoreCase(role));
            Map<String, Object> result = new HashMap<>();
            result.put("discussion", d);
            result.put("comments", comments);
            sendSuccess(response, "Discussion thread retrieved", result);

        } else if (path.matches("^/\\d+/comments$")) {
            String[] parts = path.split("/");
            long id = Long.parseLong(parts[1]);
            Discussion d = discussionDAO.getDiscussionById(id);
            if (d == null) {
                sendError(response, HttpServletResponse.SC_NOT_FOUND, "Discussion not found");
                return;
            }
            if (!discussionDAO.canUserAccessDiscussion(d, userId, role)) {
                sendError(response, HttpServletResponse.SC_FORBIDDEN, "You are not authorized to view replies for this question.");
                return;
            }
            List<DiscussionComment> comments = discussionDAO.listComments(id, "ADMIN".equalsIgnoreCase(role));
            sendSuccess(response, "Comments retrieved", comments);

        } else {
            sendError(response, HttpServletResponse.SC_NOT_FOUND, "Endpoint not found: " + path);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Long userId = getSessionUserId(request);
        String role = getSessionUserRole(request);
        if (userId == null || role == null) {
            sendError(response, HttpServletResponse.SC_UNAUTHORIZED, "Please sign in to participate in Q&A discussions.");
            return;
        }

        String path = request.getPathInfo();
        if (path == null) path = "";

        if (path.isEmpty() || "/".equals(path)) {
            Map<String, Object> body = readJsonBody(request);
            String title = body.get("title") != null ? String.valueOf(body.get("title")) : null;
            String content = body.get("content") != null ? String.valueOf(body.get("content")) : null;
            String category = body.get("category") != null ? String.valueOf(body.get("category")).trim() : "General Recovery";
            String scope = body.get("visibilityScope") != null ? String.valueOf(body.get("visibilityScope")).trim().toUpperCase() : "PUBLIC";

            if (title == null || title.trim().isEmpty() || content == null || content.trim().isEmpty()) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Question title and details are required.");
                return;
            }
            if (!"PUBLIC".equals(scope) && !"PRIVATE".equals(scope)) {
                scope = "PUBLIC";
            }

            Long assignedCounselorId = null;
            if ("MEMBER".equalsIgnoreCase(role)) {
                assignedCounselorId = assignmentDAO.getAssignedCounselorIdForMember(userId);
            }

            Discussion d = new Discussion();
            d.setUserId(userId);
            d.setTitle(title.trim());
            d.setCategory(category.isEmpty() ? "General Recovery" : category);
            d.setContent(content.trim());
            d.setStatus("OPEN");
            d.setVisibilityScope(scope);
            d.setAssignedCounselorId(assignedCounselorId);

            long id = discussionDAO.createDiscussion(d);
            if (id > 0) {
                if (assignedCounselorId != null && assignedCounselorId > 0) {
                    String authorName = com.restraintobsession.security.SessionUtil.getUserName(request.getSession(false));
                    notificationDAO.createNotification(
                            assignedCounselorId,
                            "New Question from Assigned Member",
                            (authorName != null ? authorName : "A member") + " submitted a Q&A question: \"" + d.getTitle() + "\".",
                            "QA_NEW_QUESTION",
                            null,
                            id,
                            "discussions.html"
                    );
                }
                sendSuccess(response, "Question submitted successfully", id);
            } else {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Could not publish question.");
            }

        } else if (path.matches("^/\\d+/comments$")) {
            String[] parts = path.split("/");
            long discussionId = Long.parseLong(parts[1]);

            Discussion d = discussionDAO.getDiscussionById(discussionId);
            if (d == null) {
                sendError(response, HttpServletResponse.SC_NOT_FOUND, "Question not found.");
                return;
            }
            if (!discussionDAO.canUserAccessDiscussion(d, userId, role)) {
                sendError(response, HttpServletResponse.SC_FORBIDDEN, "You are not authorized to reply to this question.");
                return;
            }
            if ("CLOSED".equalsIgnoreCase(d.getStatus()) || "HIDDEN".equalsIgnoreCase(d.getStatus())) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "This question is " + d.getStatus().toLowerCase() + " and no longer accepts replies.");
                return;
            }

            Map<String, Object> body = readJsonBody(request);
            String text = body.get("commentText") != null ? String.valueOf(body.get("commentText")) : null;
            if (text == null || text.trim().isEmpty()) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Reply text cannot be empty.");
                return;
            }

            boolean isOfficial = "COUNSELOR".equalsIgnoreCase(role) || "ADMIN".equalsIgnoreCase(role);
            DiscussionComment c = new DiscussionComment();
            c.setDiscussionId(discussionId);
            c.setUserId(userId);
            c.setAuthorRole(role);
            c.setOfficialAnswer(isOfficial);
            c.setCommentText(text.trim());
            c.setStatus("ACTIVE");

            long id = discussionDAO.addComment(c);
            if (id > 0) {
                String replierName = com.restraintobsession.security.SessionUtil.getUserName(request.getSession(false));
                if (isOfficial && d.getUserId() != userId) {
                    notificationDAO.createNotification(
                            d.getUserId(),
                            "Your Question Was Answered",
                            (replierName != null ? replierName : "A counselor") + " replied to \"" + d.getTitle() + "\".",
                            "QA_ANSWERED",
                            null,
                            discussionId,
                            "discussions.html"
                    );
                } else if (!isOfficial && d.getAssignedCounselorId() != null && d.getAssignedCounselorId() != userId) {
                    notificationDAO.createNotification(
                            d.getAssignedCounselorId(),
                            "Follow-up Reply on Member Question",
                            (replierName != null ? replierName : "Member") + " posted a follow-up on \"" + d.getTitle() + "\".",
                            "QA_FOLLOWUP",
                            null,
                            discussionId,
                            "discussions.html"
                    );
                }
                sendSuccess(response, isOfficial ? "Answer posted successfully" : "Reply posted successfully", id);
            } else {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Failed to submit reply.");
            }

        } else {
            sendError(response, HttpServletResponse.SC_NOT_FOUND, "Endpoint not found: " + path);
        }
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Long userId = getSessionUserId(request);
        String role = getSessionUserRole(request);
        if (userId == null || role == null) {
            sendError(response, HttpServletResponse.SC_UNAUTHORIZED, "Authentication required.");
            return;
        }

        String path = request.getPathInfo();
        if (path == null) path = "";
        Map<String, Object> body = readJsonBody(request);

        if (path.matches("^/\\d+/status$")) {
            long discussionId = Long.parseLong(path.split("/")[1]);
            Discussion existing = discussionDAO.getDiscussionById(discussionId);
            if (existing == null) {
                sendError(response, HttpServletResponse.SC_NOT_FOUND, "Question not found.");
                return;
            }
            String status = body.get("status") != null ? String.valueOf(body.get("status")).trim().toUpperCase() : "";
            boolean isAdmin = "ADMIN".equalsIgnoreCase(role);
            boolean isAssignedCounselorClosing = "COUNSELOR".equalsIgnoreCase(role)
                    && ("CLOSED".equals(status) || "ANSWERED".equals(status))
                    && discussionDAO.canUserAccessDiscussion(existing, userId, role)
                    && (existing.getAssignedCounselorId() != null && existing.getAssignedCounselorId().equals(userId));

            if (!isAdmin && !isAssignedCounselorClosing) {
                sendError(response, HttpServletResponse.SC_FORBIDDEN, "Insufficient permissions to change moderation status.");
                return;
            }

            boolean ok = discussionDAO.updateStatus(discussionId, status, userId);
            if (ok) {
                sendSuccess(response, "Question status updated to " + status, null);
            } else {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid status or failed update.");
            }

        } else if (path.matches("^/\\d+$")) {
            // Owner Member edits their own OPEN question
            long discussionId = Long.parseLong(path.substring(1));
            Discussion existing = discussionDAO.getDiscussionById(discussionId);
            if (existing == null) {
                sendError(response, HttpServletResponse.SC_NOT_FOUND, "Question not found.");
                return;
            }
            if (existing.getUserId() != userId && !"ADMIN".equalsIgnoreCase(role)) {
                sendError(response, HttpServletResponse.SC_FORBIDDEN, "You can only edit your own questions.");
                return;
            }
            String title = body.get("title") != null ? String.valueOf(body.get("title")) : existing.getTitle();
            String content = body.get("content") != null ? String.valueOf(body.get("content")) : existing.getContent();
            String category = body.get("category") != null ? String.valueOf(body.get("category")) : existing.getCategory();
            String scope = body.get("visibilityScope") != null ? String.valueOf(body.get("visibilityScope")) : existing.getVisibilityScope();
            if (title.trim().isEmpty() || content.trim().isEmpty()) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Title and content are required.");
                return;
            }
            boolean ok = discussionDAO.updateDiscussionByOwner(discussionId, existing.getUserId(), title, content, category, scope);
            if (ok) {
                sendSuccess(response, "Question updated successfully.", null);
            } else {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Only open questions can be edited.");
            }

        } else if (path.matches("^/\\d+/comments/\\d+$")) {
            String[] parts = path.split("/");
            long discussionId = Long.parseLong(parts[1]);
            long commentId = Long.parseLong(parts[3]);
            String newText = body.get("commentText") != null ? String.valueOf(body.get("commentText")) : "";
            if (newText.trim().isEmpty()) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Answer/reply text cannot be empty.");
                return;
            }
            boolean ok = discussionDAO.updateCommentByOwner(discussionId, commentId, userId, newText);
            if (ok) {
                sendSuccess(response, "Reply updated successfully.", null);
            } else {
                sendError(response, HttpServletResponse.SC_FORBIDDEN, "You can only edit your own reply while the thread is active.");
            }

        } else {
            sendError(response, HttpServletResponse.SC_NOT_FOUND, "Endpoint not found: " + path);
        }
    }

    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Long userId = getSessionUserId(request);
        String role = getSessionUserRole(request);
        if (userId == null || role == null) {
            sendError(response, HttpServletResponse.SC_UNAUTHORIZED, "Authentication required.");
            return;
        }
        String path = request.getPathInfo();
        if (path == null || !path.matches("^/\\d+$")) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Valid discussion ID is required.");
            return;
        }
        long discussionId = Long.parseLong(path.substring(1));
        Discussion existing = discussionDAO.getDiscussionById(discussionId);
        if (existing == null) {
            sendError(response, HttpServletResponse.SC_NOT_FOUND, "Question not found.");
            return;
        }
        if (!"ADMIN".equalsIgnoreCase(role) && existing.getUserId() != userId) {
            sendError(response, HttpServletResponse.SC_FORBIDDEN, "You can only delete your own open questions.");
            return;
        }
        boolean ok = discussionDAO.deleteDiscussion(discussionId, userId, role);
        if (ok) {
            sendSuccess(response, "Question deleted successfully.", null);
        } else {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Cannot delete an answered or closed question.");
        }
    }
}
