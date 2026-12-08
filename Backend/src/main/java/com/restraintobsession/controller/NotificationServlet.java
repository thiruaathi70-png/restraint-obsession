package com.restraintobsession.controller;

import com.restraintobsession.dao.NotificationDAO;
import com.restraintobsession.model.Notification;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "NotificationServlet", urlPatterns = {"/api/notifications/*"})
public class NotificationServlet extends BaseServlet {

    private final NotificationDAO notificationDAO = new NotificationDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Long userId = getSessionUserId(request);
        if (userId == null) {
            sendError(response, HttpServletResponse.SC_UNAUTHORIZED, "Authentication required");
            return;
        }

        String path = request.getPathInfo();
        if (path == null) path = "";

        if ("/broadcasts".equalsIgnoreCase(path)) {
            String role = getSessionUserRole(request);
            if (!"ADMIN".equalsIgnoreCase(role)) {
                sendError(response, HttpServletResponse.SC_FORBIDDEN, "Administrative privileges required");
                return;
            }
            List<Map<String, Object>> history = notificationDAO.listBroadcastHistory(30);
            sendSuccess(response, "Broadcast history retrieved", history);
            return;
        }

        String filter = request.getParameter("filter");
        if (filter == null || filter.trim().isEmpty()) {
            filter = "ALL";
        }

        int limit = 50;
        String limitParam = request.getParameter("limit");
        if (limitParam != null) {
            try { limit = Integer.parseInt(limitParam); } catch (NumberFormatException ignored) {}
        }

        try {
            List<Notification> list = notificationDAO.listByUserOrThrow(userId, limit, filter);
            int unread = notificationDAO.countUnreadOrThrow(userId);

            Map<String, Object> data = new HashMap<>();
            data.put("notifications", list);
            data.put("unreadCount", unread);

            sendSuccess(response, "Notifications retrieved", data);
        } catch (java.sql.SQLException e) {
            getServletContext().log("Database error loading notifications", e);
            sendError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Unable to load notifications from database.");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Long userId = getSessionUserId(request);
        String role = getSessionUserRole(request);
        if (userId == null || !"ADMIN".equalsIgnoreCase(role)) {
            sendError(response, HttpServletResponse.SC_FORBIDDEN, "Administrative privileges required");
            return;
        }

        String path = request.getPathInfo();
        if (path == null) path = "";
        if (!"/broadcast".equalsIgnoreCase(path) && !path.isEmpty() && !"/".equals(path)) {
            sendError(response, HttpServletResponse.SC_NOT_FOUND, "Endpoint not found");
            return;
        }

        Map<String, Object> body = readJsonBody(request);
        String audience = body.get("audience") != null ? body.get("audience").toString().trim().toUpperCase() : "";
        String title = body.get("title") != null ? body.get("title").toString().trim() : "";
        String message = body.get("message") != null ? body.get("message").toString().trim() : "";

        if (!"ALL".equals(audience) && !"MEMBER".equals(audience) && !"COUNSELOR".equals(audience)) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Valid target audience (ALL, MEMBER, or COUNSELOR) is required");
            return;
        }
        if (title.isEmpty() || message.isEmpty()) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Notification title and message are required");
            return;
        }

        int count = notificationDAO.broadcastToAudience(audience, title, message, "ADMIN_BROADCAST", "notifications.html");
        if (count > 0) {
            Map<String, Object> data = new HashMap<>();
            data.put("recipientCount", count);
            data.put("audience", audience.toUpperCase());
            sendSuccess(response, "Broadcast saved and delivered to " + count + " active users", data);
        } else if (count == 0) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "No active recipients found for selected audience");
        } else {
            sendError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Failed to dispatch broadcast");
        }
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Long userId = getSessionUserId(request);
        if (userId == null) {
            sendError(response, HttpServletResponse.SC_UNAUTHORIZED, "Authentication required");
            return;
        }

        String path = request.getPathInfo();
        if (path == null) path = "";

        if ("/read-all".equalsIgnoreCase(path) || "".equals(path) || "/".equals(path)) {
            boolean ok = notificationDAO.markAllAsRead(userId);
            if (ok) {
                sendSuccess(response, "All notifications marked as read", null);
            } else {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Failed to mark notifications as read");
            }
        } else {
            try {
                String idStr = path.replaceAll("[^0-9]", "");
                if (!idStr.isEmpty()) {
                    long notifId = Long.parseLong(idStr);
                    boolean ok = notificationDAO.markAsRead(notifId, userId);
                    if (ok) {
                        sendSuccess(response, "Notification marked as read", null);
                        return;
                    }
                }
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid notification ID");
            } catch (Exception e) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Error updating notification");
            }
        }
    }

    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Long userId = getSessionUserId(request);
        if (userId == null) {
            sendError(response, HttpServletResponse.SC_UNAUTHORIZED, "Authentication required");
            return;
        }

        String path = request.getPathInfo();
        if (path == null) path = "";

        String idStr = path.replaceAll("[^0-9]", "");
        if (!idStr.isEmpty()) {
            long notifId = Long.parseLong(idStr);
            boolean ok = notificationDAO.deleteNotification(notifId, userId);
            if (ok) {
                sendSuccess(response, "Notification deleted successfully", null);
                return;
            }
        }
        sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Failed to delete notification");
    }
}
