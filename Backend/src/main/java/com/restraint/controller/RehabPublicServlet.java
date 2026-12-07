package com.restraint.controller;

import com.restraint.dao.RehabilitationCenterDAO;
import com.restraint.dao.RehabilitationCenterReviewDAO;
import com.restraint.model.RehabilitationCenter;
import com.restraint.model.RehabilitationCenterReview;
import com.restraint.model.User;
import com.restraint.util.ValidationUtil;
import java.io.IOException;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "RehabPublicServlet", urlPatterns = {"/rehab-centers", "/rehab-detail"})
public class RehabPublicServlet extends BaseServlet {

    private RehabilitationCenterDAO rehabDAO = new RehabilitationCenterDAO();
    private RehabilitationCenterReviewDAO reviewDAO = new RehabilitationCenterReviewDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String servletPath = request.getServletPath();

        if ("/rehab-detail".equals(servletPath)) {
            int centerId = ValidationUtil.parseInt(request.getParameter("id"), 0);
            RehabilitationCenter center = rehabDAO.findById(centerId);

            if (center == null || !center.isActive()) {
                response.sendRedirect(request.getContextPath() + "/rehab-centers");
                return;
            }

            List<RehabilitationCenterReview> reviews = reviewDAO.listPublishedByCenter(centerId);

            User currentUser = getCurrentUser(request);
            RehabilitationCenterReview userReview = null;
            if (currentUser != null && currentUser.isMember()) {
                userReview = reviewDAO.findByCenterAndUser(centerId, currentUser.getUserId());
            }

            request.setAttribute("center", center);
            request.setAttribute("reviews", reviews);
            request.setAttribute("userReview", userReview);
            forward(request, response, "/WEB-INF/views/visitor/rehab-detail.jsp");
        } else {
            String search = request.getParameter("q");
            String city = request.getParameter("city");

            List<RehabilitationCenter> centers = rehabDAO.listActive(search, city);
            List<String> cities = rehabDAO.getCities();

            request.setAttribute("centers", centers);
            request.setAttribute("cities", cities);
            request.setAttribute("searchQuery", search);
            request.setAttribute("selectedCity", city);

            forward(request, response, "/WEB-INF/views/visitor/rehab-centers.jsp");
        }
    }
}
