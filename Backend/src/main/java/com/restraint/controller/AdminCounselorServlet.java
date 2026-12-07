package com.restraint.controller;

import com.restraint.dao.CounselorProfileDAO;
import com.restraint.model.CounselorProfile;
import com.restraint.model.User;
import com.restraint.util.ValidationUtil;
import com.restraintobsession.config.DBConfig;
import com.restraintobsession.service.AdminService;
import java.io.IOException;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "AdminCounselorServlet", urlPatterns = {
    "/admin/counselors",
    "/admin/counselor-action"
})
public class AdminCounselorServlet extends BaseServlet {

    private final CounselorProfileDAO counselorDAO = new CounselorProfileDAO();
    private final AdminService adminService = new AdminService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User admin = requireRole(request, response, "ADMIN");
        if (admin == null) {
            return;
        }
        String search = request.getParameter("q");
        String status = request.getParameter("status");
        int page = ValidationUtil.parseInt(request.getParameter("page"), 1);
        int pageSize = 15;
        int offset = (page - 1) * pageSize;

        List<CounselorProfile> counselors = counselorDAO.listCounselors(search, status, offset, pageSize);
        int total = counselorDAO.countCounselors(search, status);
        int totalPages = (int) Math.ceil((double) total / pageSize);

        request.setAttribute("counselors", counselors);
        request.setAttribute("searchQuery", search);
        request.setAttribute("selectedStatus", status);
        request.setAttribute("currentPage", page);
        request.setAttribute("totalPages", totalPages);
        request.setAttribute("totalCounselors", total);

        forward(request, response, "/WEB-INF/views/admin/counselors.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User admin = requireRole(request, response, "ADMIN");
        if (admin == null) {
            return;
        }
        int targetUserId = ValidationUtil.parseInt(request.getParameter("userId"), 0);
        String action = request.getParameter("action"); // APPROVE, REJECT, RETRY_EMAIL
        String reason = request.getParameter("rejectionReason");
        String requestUrl = request.getScheme() + "://" + request.getServerName()
                + ((request.getServerPort() == 80 || request.getServerPort() == 443) ? "" : ":" + request.getServerPort())
                + request.getContextPath();
        String appUrl = DBConfig.resolveAppBaseUrl(requestUrl);
        String ip = request.getRemoteAddr();

        if ("APPROVE".equalsIgnoreCase(action) || "REJECT".equalsIgnoreCase(action)) {
            String decision = "APPROVE".equalsIgnoreCase(action) ? "APPROVED" : "REJECTED";
            AdminService.CounselorReviewResult res = adminService.reviewCounselorDetailed(
                    admin.getUserId(), targetUserId, decision, reason, ip, appUrl);
            if (res.success) {
                if (res.emailDispatched) {
                    setSuccess(request, res.message);
                } else {
                    setError(request, res.message);
                }
            } else {
                setError(request, res.message);
            }
        } else if ("RETRY_EMAIL".equalsIgnoreCase(action)) {
            AdminService.CounselorReviewResult res = adminService.retryCounselorDecisionEmail(
                    admin.getUserId(), targetUserId, ip, appUrl);
            if (res.success) {
                setSuccess(request, res.message);
            } else {
                setError(request, res.message);
            }
        } else {
            setError(request, "Unknown counselor action.");
        }

        response.sendRedirect(request.getContextPath() + "/admin/counselors");
    }
}
