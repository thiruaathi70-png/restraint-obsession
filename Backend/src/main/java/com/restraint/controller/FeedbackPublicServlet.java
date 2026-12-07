package com.restraint.controller;

import com.restraint.dao.UserFeedbackDAO;
import com.restraint.model.User;
import com.restraint.model.UserFeedback;
import com.restraint.util.ValidationUtil;
import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "FeedbackPublicServlet", urlPatterns = {"/feedback"})
public class FeedbackPublicServlet extends BaseServlet {

    private UserFeedbackDAO feedbackDAO = new UserFeedbackDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        forward(request, response, "/WEB-INF/views/visitor/feedback.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String subject = request.getParameter("subject");
        String message = request.getParameter("message");
        String ratingParam = request.getParameter("rating");
        int rating = ValidationUtil.parseInt(ratingParam, 0);

        if (ValidationUtil.isEmpty(subject) || ValidationUtil.isEmpty(message) || rating < 1 || rating > 5) {
            request.setAttribute("error", "Subject, message, and a rating between 1 and 5 are required.");
            request.setAttribute("subject", subject);
            request.setAttribute("message", message);
            request.setAttribute("rating", (rating >= 1 && rating <= 5) ? rating : null);
            forward(request, response, "/WEB-INF/views/visitor/feedback.jsp");
            return;
        }

        User currentUser = getCurrentUser(request);
        UserFeedback fb = new UserFeedback();
        if (currentUser != null) {
            fb.setUserId(currentUser.getUserId());
        }
        fb.setSubject(subject.trim());
        fb.setMessage(message.trim());
        fb.setRating(Math.max(1, Math.min(5, rating)));

        int id = feedbackDAO.create(fb);
        if (id > 0) {
            logAudit(request, "SUBMIT_FEEDBACK", "user_feedback", id, "Feedback submitted");
            setSuccess(request, "Thank you for your valuable feedback! We appreciate your input.");
            response.sendRedirect(request.getContextPath() + "/feedback?success=1");
        } else {
            request.setAttribute("error", "Could not submit feedback at this time. Please try again.");
            forward(request, response, "/WEB-INF/views/visitor/feedback.jsp");
        }
    }
}
