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

@WebServlet(name = "AdminRehabCenterServlet", urlPatterns = {
    "/admin/rehab-centers",
    "/admin/rehab-form",
    "/admin/rehab-save",
    "/admin/rehab-status",
    "/admin/rehab-reviews",
    "/admin/review-status"
})
public class AdminRehabCenterServlet extends BaseServlet {

    private RehabilitationCenterDAO rehabDAO = new RehabilitationCenterDAO();
    private RehabilitationCenterReviewDAO reviewDAO = new RehabilitationCenterReviewDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User admin = requireRole(request, response, "ADMIN");
        if (admin == null) {
            return;
        }
        String path = request.getServletPath();

        if ("/admin/rehab-form".equals(path)) {
            int centerId = ValidationUtil.parseInt(request.getParameter("id"), 0);
            RehabilitationCenter center = null;
            if (centerId > 0) {
                center = rehabDAO.findById(centerId);
            }
            request.setAttribute("center", center);
            forward(request, response, "/WEB-INF/views/admin/rehab-form.jsp");

        } else if ("/admin/rehab-reviews".equals(path)) {
            String status = request.getParameter("status");
            int page = ValidationUtil.parseInt(request.getParameter("page"), 1);
            int pageSize = 20;
            int offset = (page - 1) * pageSize;

            List<RehabilitationCenterReview> reviews = reviewDAO.listAll(status, offset, pageSize);
            request.setAttribute("reviews", reviews);
            request.setAttribute("selectedStatus", status);
            forward(request, response, "/WEB-INF/views/admin/rehab-reviews.jsp");

        } else {
            String search = request.getParameter("q");
            String status = request.getParameter("status");
            List<RehabilitationCenter> centers = rehabDAO.listAll(search, status);

            request.setAttribute("centers", centers);
            request.setAttribute("searchQuery", search);
            request.setAttribute("selectedStatus", status);
            forward(request, response, "/WEB-INF/views/admin/rehab-centers.jsp");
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

        if ("/admin/rehab-status".equals(path)) {
            int centerId = ValidationUtil.parseInt(request.getParameter("centerId"), 0);
            String status = request.getParameter("status"); // ACTIVE or INACTIVE
            String normalizedStatus = status != null ? status.trim().toUpperCase() : "";
            if (centerId > 0 && ("ACTIVE".equals(normalizedStatus) || "INACTIVE".equals(normalizedStatus))) {
                rehabDAO.updateStatus(centerId, normalizedStatus);
                logAudit(request, "UPDATE_REHAB_STATUS", "rehabilitation_centers", centerId, "Set status to: " + normalizedStatus);
                setSuccess(request, "Rehabilitation center status updated.");
            } else {
                setError(request, "Please select a valid status (ACTIVE or INACTIVE).");
            }
            response.sendRedirect(request.getContextPath() + "/admin/rehab-centers");
            return;

        } else if ("/admin/review-status".equals(path)) {
            int reviewId = ValidationUtil.parseInt(request.getParameter("reviewId"), 0);
            String status = request.getParameter("status"); // PUBLISHED or HIDDEN
            String normalizedStatus = status != null ? status.trim().toUpperCase() : "";
            if (reviewId > 0 && ("PUBLISHED".equals(normalizedStatus) || "HIDDEN".equals(normalizedStatus))) {
                reviewDAO.updateStatus(reviewId, normalizedStatus, admin.getUserId());
                logAudit(request, "MODERATE_REVIEW", "rehabilitation_center_reviews", reviewId, "Set status to: " + normalizedStatus);
                setSuccess(request, "Review status updated to: " + normalizedStatus);
            } else {
                setError(request, "Please select a valid review status (PUBLISHED or HIDDEN).");
            }
            response.sendRedirect(request.getContextPath() + "/admin/rehab-reviews");
            return;
        }

        // Save (create or update) center
        int centerId = ValidationUtil.parseInt(request.getParameter("centerId"), 0);
        String name = request.getParameter("centerName");
        String desc = request.getParameter("description");
        String address = request.getParameter("address");
        String city = request.getParameter("city");
        String state = request.getParameter("state");
        String pincode = request.getParameter("pincode");
        String phone = request.getParameter("phone");
        String email = request.getParameter("email");
        String website = request.getParameter("website");
        String services = request.getParameter("services");
        String imagePath = request.getParameter("imagePath");
        String status = request.getParameter("status");
        String normalizedStatus = status != null ? status.trim().toUpperCase() : "";

        if (ValidationUtil.isEmpty(name) || ValidationUtil.isEmpty(address) || ValidationUtil.isEmpty(city)
                || ValidationUtil.isEmpty(state) || (!"ACTIVE".equals(normalizedStatus) && !"INACTIVE".equals(normalizedStatus))) {
            request.setAttribute("error", "Center name, address, city, state, and valid status (ACTIVE or INACTIVE) are required.");
            RehabilitationCenter rc = new RehabilitationCenter();
            rc.setCenterId(centerId);
            rc.setCenterName(name);
            rc.setDescription(desc);
            rc.setAddress(address);
            rc.setCity(city);
            rc.setState(state);
            rc.setPincode(pincode);
            rc.setPhone(phone);
            rc.setEmail(email);
            rc.setWebsite(website);
            rc.setServices(services);
            rc.setImagePath(imagePath);
            rc.setStatus(normalizedStatus);
            request.setAttribute("center", rc);
            forward(request, response, "/WEB-INF/views/admin/rehab-form.jsp");
            return;
        }

        RehabilitationCenter rc = new RehabilitationCenter();
        rc.setCenterId(centerId);
        rc.setCenterName(name.trim());
        rc.setDescription(desc != null ? desc.trim() : null);
        rc.setAddress(address.trim());
        rc.setCity(city.trim());
        rc.setState(state.trim());
        rc.setPincode(pincode != null ? pincode.trim() : null);
        rc.setPhone(phone != null ? phone.trim() : null);
        rc.setEmail(email != null ? email.trim() : null);
        rc.setWebsite(website != null ? website.trim() : null);
        rc.setServices(services != null ? services.trim() : null);
        rc.setImagePath(imagePath != null ? imagePath.trim() : null);
        rc.setStatus(normalizedStatus);
        rc.setCreatedBy(admin.getUserId());

        if (centerId > 0) {
            rehabDAO.update(rc);
            logAudit(request, "UPDATE_REHAB", "rehabilitation_centers", centerId, "Updated center: " + name);
            setSuccess(request, "Rehabilitation center updated successfully.");
        } else {
            int newId = rehabDAO.create(rc);
            logAudit(request, "CREATE_REHAB", "rehabilitation_centers", newId, "Created center: " + name);
            setSuccess(request, "Rehabilitation center added successfully.");
        }

        response.sendRedirect(request.getContextPath() + "/admin/rehab-centers");
    }
}
