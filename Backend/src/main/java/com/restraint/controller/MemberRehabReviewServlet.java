package com.restraint.controller;

import com.restraint.dao.RehabilitationCenterReviewDAO;
import com.restraint.model.RehabilitationCenterReview;
import com.restraint.model.User;
import com.restraint.util.ValidationUtil;
import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "MemberRehabReviewServlet", urlPatterns = {"/member/rehab-review"})
public class MemberRehabReviewServlet extends BaseServlet {

    private RehabilitationCenterReviewDAO reviewDAO = new RehabilitationCenterReviewDAO();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User user = requireRole(request, response, "MEMBER");
        if (user == null) {
            return;
        }
        int centerId = ValidationUtil.parseInt(request.getParameter("centerId"), 0);
        int rating = ValidationUtil.parseInt(request.getParameter("rating"), 0);
        String reviewText = request.getParameter("reviewText");

        if (centerId <= 0) {
            response.sendRedirect(request.getContextPath() + "/rehab-centers");
            return;
        }
        if (rating < 1 || rating > 5) {
            setError(request, "Please select a valid rating between 1 and 5.");
            response.sendRedirect(request.getContextPath() + "/rehab-detail?id=" + centerId);
            return;
        }

        RehabilitationCenterReview r = new RehabilitationCenterReview();
        r.setCenterId(centerId);
        r.setUserId(user.getUserId());
        r.setRating(Math.max(1, Math.min(5, rating)));
        r.setReviewText(reviewText != null ? reviewText.trim() : "");

        boolean ok = reviewDAO.createOrUpdateReview(r);
        if (ok) {
            logAudit(request, "SUBMIT_REHAB_REVIEW", "rehabilitation_center_reviews", centerId, "Submitted review for rehab center: " + centerId);
            setSuccess(request, "Your review has been submitted and is pending administrator moderation.");
        } else {
            setError(request, "Could not submit review at this time. Please try again.");
        }

        response.sendRedirect(request.getContextPath() + "/rehab-detail?id=" + centerId);
    }
}
