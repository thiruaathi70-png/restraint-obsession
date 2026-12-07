package com.restraint.controller;

import com.restraint.dao.ContactMessageDAO;
import com.restraint.dao.UserFeedbackDAO;
import com.restraint.model.ContactMessage;
import com.restraint.model.User;
import com.restraint.model.UserFeedback;
import com.restraint.util.ValidationUtil;
import java.io.IOException;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "AdminMessagesServlet", urlPatterns = {
    "/admin/messages",
    "/admin/message-reply",
    "/admin/message-status",
    "/admin/feedback",
    "/admin/feedback-reply"
})
public class AdminMessagesServlet extends BaseServlet {

    private ContactMessageDAO contactDAO = new ContactMessageDAO();
    private UserFeedbackDAO feedbackDAO = new UserFeedbackDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User admin = requireRole(request, response, "ADMIN");
        if (admin == null) {
            return;
        }
        String path = request.getServletPath();

        if ("/admin/feedback".equals(path)) {
            String status = request.getParameter("status");
            List<UserFeedback> feedbackList = feedbackDAO.listAll(status);
            request.setAttribute("feedbackList", feedbackList);
            request.setAttribute("selectedStatus", status);
            forward(request, response, "/WEB-INF/views/admin/feedback.jsp");

        } else {
            String status = request.getParameter("status");
            List<ContactMessage> messages = contactDAO.listAll(status);
            request.setAttribute("messages", messages);
            request.setAttribute("selectedStatus", status);
            forward(request, response, "/WEB-INF/views/admin/messages.jsp");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String path = request.getServletPath();
        User admin = requireRole(request, response, "ADMIN");
        if (admin == null) {
            return;
        }

        if ("/admin/message-reply".equals(path)) {
            int messageId = ValidationUtil.parseInt(request.getParameter("messageId"), 0);
            String replyText = request.getParameter("replyText");
            if (messageId > 0 && !ValidationUtil.isEmpty(replyText)) {
                contactDAO.reply(messageId, replyText.trim(), admin.getUserId());
                logAudit(request, "REPLY_CONTACT", "contact_messages", messageId, "Admin replied to message #" + messageId);
                setSuccess(request, "Reply recorded successfully.");
            }
            response.sendRedirect(request.getContextPath() + "/admin/messages");

        } else if ("/admin/message-status".equals(path)) {
            int messageId = ValidationUtil.parseInt(request.getParameter("messageId"), 0);
            String status = request.getParameter("status");
            String normalizedStatus = status != null ? status.trim().toUpperCase() : "";
            if (messageId > 0 && ("NEW".equals(normalizedStatus) || "REPLIED".equals(normalizedStatus) || "CLOSED".equals(normalizedStatus))) {
                contactDAO.updateStatus(messageId, normalizedStatus);
                setSuccess(request, "Message marked as " + normalizedStatus);
            } else {
                setError(request, "Please select a valid message status (NEW, REPLIED, or CLOSED).");
            }
            response.sendRedirect(request.getContextPath() + "/admin/messages");

        } else if ("/admin/feedback-reply".equals(path)) {
            int feedbackId = ValidationUtil.parseInt(request.getParameter("feedbackId"), 0);
            String responseText = request.getParameter("adminResponse");
            String status = request.getParameter("status"); // REVIEWED or RESOLVED
            String normalizedStatus = status != null ? status.trim().toUpperCase() : "";
            if (feedbackId > 0 && ("REVIEWED".equals(normalizedStatus) || "RESOLVED".equals(normalizedStatus))) {
                feedbackDAO.updateStatus(feedbackId, normalizedStatus,
                        responseText != null ? responseText.trim() : "", admin.getUserId());
                logAudit(request, "REVIEW_FEEDBACK", "user_feedback", feedbackId, "Admin reviewed feedback #" + feedbackId);
                setSuccess(request, "Feedback status and response recorded.");
            } else {
                setError(request, "Please select a valid feedback status (REVIEWED or RESOLVED).");
            }
            response.sendRedirect(request.getContextPath() + "/admin/feedback");
        }
    }
}
