package com.restraint.controller;

import com.restraint.dao.*;
import com.restraint.model.AuditLog;
import com.restraint.model.CounselingAppointment;
import com.restraint.model.CounselorProfile;
import java.io.IOException;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "AdminDashboardServlet", urlPatterns = {"/admin/dashboard"})
public class AdminDashboardServlet extends BaseServlet {

    private UserDAO userDAO = new UserDAO();
    private CounselorProfileDAO counselorDAO = new CounselorProfileDAO();
    private CounselingAppointmentDAO appointmentDAO = new CounselingAppointmentDAO();
    private AwarenessArticleDAO articleDAO = new AwarenessArticleDAO();
    private SupportGroupDAO groupDAO = new SupportGroupDAO();
    private RehabilitationCenterDAO rehabDAO = new RehabilitationCenterDAO();
    private ContactMessageDAO contactDAO = new ContactMessageDAO();
    private UserFeedbackDAO feedbackDAO = new UserFeedbackDAO();
    private AuditLogDAO logDAO = new AuditLogDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        com.restraint.model.User admin = requireRole(request, response, "ADMIN");
        if (admin == null) {
            return;
        }

        int totalUsers = userDAO.countTotalUsers();
        int activeMembers = userDAO.countActiveMembers();
        int pendingCounselors = counselorDAO.countPendingCounselors();
        int approvedCounselors = counselorDAO.countApprovedCounselors();
        int totalAppointments = appointmentDAO.countTotalAppointments();
        int pendingAppointments = appointmentDAO.countPending();
        int publishedArticles = articleDAO.countPublished(null, null);
        int activeGroups = groupDAO.countActiveGroups();
        int activeCenters = rehabDAO.countActiveCenters();
        int newMessages = contactDAO.countNew();
        int newFeedback = feedbackDAO.countNewFeedback();

        List<CounselorProfile> pendingCounselorList = counselorDAO.listCounselors(null, "PENDING", 0, 5);
        List<CounselingAppointment> recentAppointments = appointmentDAO.listAll(null, null, 0, 5);
        List<AuditLog> recentLogs = logDAO.listRecent(8);

        request.setAttribute("totalUsers", totalUsers);
        request.setAttribute("activeMembers", activeMembers);
        request.setAttribute("pendingCounselors", pendingCounselors);
        request.setAttribute("approvedCounselors", approvedCounselors);
        request.setAttribute("totalAppointments", totalAppointments);
        request.setAttribute("pendingAppointments", pendingAppointments);
        request.setAttribute("publishedArticles", publishedArticles);
        request.setAttribute("activeGroups", activeGroups);
        request.setAttribute("activeCenters", activeCenters);
        request.setAttribute("newMessages", newMessages);
        request.setAttribute("newFeedback", newFeedback);

        request.setAttribute("pendingCounselorList", pendingCounselorList);
        request.setAttribute("recentAppointments", recentAppointments);
        request.setAttribute("recentLogs", recentLogs);

        forward(request, response, "/WEB-INF/views/admin/dashboard.jsp");
    }
}
