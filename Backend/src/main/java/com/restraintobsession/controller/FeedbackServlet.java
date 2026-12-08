package com.restraintobsession.controller;

import com.restraintobsession.dao.FeedbackDAO;
import com.restraintobsession.model.Feedback;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "FeedbackServlet", urlPatterns = {"/api/feedback/*"})
public class FeedbackServlet extends BaseServlet {

    private final FeedbackDAO feedbackDAO = new FeedbackDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String role = getSessionUserRole(request);
        if (!"ADMIN".equalsIgnoreCase(role)) {
            sendError(response, HttpServletResponse.SC_FORBIDDEN, "Administrative privileges required");
            return;
        }

        String status = request.getParameter("status");
        try {
            List<Feedback> list = feedbackDAO.listAllOrThrow(status);
            sendSuccess(response, "Feedback records retrieved", list);
        } catch (java.sql.SQLException e) {
            getServletContext().log("Database error loading feedback", e);
            sendError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Unable to load feedback records from database.");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Long userId = getSessionUserId(request);
        Map<String, Object> body = readJsonBody(request);

        String name = body.get("name") != null ? body.get("name").toString().trim() : null;
        String email = body.get("email") != null ? body.get("email").toString().trim() : null;
        String subject = body.get("subject") != null ? body.get("subject").toString().trim() : null;
        String message = body.get("message") != null ? body.get("message").toString().trim() : null;
        Integer rating = null;
        if (body.get("rating") != null && !body.get("rating").toString().trim().isEmpty()) {
            try {
                rating = Integer.parseInt(body.get("rating").toString().trim());
                if (rating < 1 || rating > 5) {
                    sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Rating must be between 1 and 5");
                    return;
                }
            } catch (NumberFormatException e) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid rating value");
                return;
            }
        }

        if (subject == null || subject.isEmpty()) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Please select a feedback category or subject");
            return;
        }
        if (email != null && !email.isEmpty() && !email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Please enter a valid email address");
            return;
        }
        if (message == null || message.length() < 10) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Feedback message must be at least 10 characters");
            return;
        }

        Feedback fb = new Feedback();
        fb.setUserId(userId);
        fb.setName(name != null && !name.isEmpty() ? name : null);
        fb.setEmail(email != null && !email.isEmpty() ? email : null);
        fb.setSubject(subject);
        fb.setMessage(message);
        fb.setRating(rating);

        long id = feedbackDAO.create(fb);
        if (id > 0) {
            sendSuccess(response, "Thank you! Your feedback has been received.", id);
        } else {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Failed to submit feedback");
        }
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String role = getSessionUserRole(request);
        if (!"ADMIN".equalsIgnoreCase(role)) {
            sendError(response, HttpServletResponse.SC_FORBIDDEN, "Administrative privileges required");
            return;
        }

        String path = request.getPathInfo();
        if (path == null || path.length() <= 1) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Missing feedback ID");
            return;
        }

        try {
            long feedbackId = Long.parseLong(path.substring(1));
            Map<String, Object> body = readJsonBody(request);
            String status = body.get("status") != null ? body.get("status").toString().trim().toUpperCase() : "";
            if (!"NEW".equals(status) && !"REVIEWED".equals(status) && !"RESOLVED".equals(status)) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Valid feedback status (NEW, REVIEWED, or RESOLVED) is required");
                return;
            }

            boolean ok = feedbackDAO.updateStatus(feedbackId, status);
            if (ok) {
                sendSuccess(response, "Feedback status updated", null);
            } else {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Failed to update feedback status");
            }
        } catch (NumberFormatException e) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid feedback ID");
        }
    }
}
