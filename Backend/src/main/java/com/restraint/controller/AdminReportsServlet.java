package com.restraint.controller;

import com.restraint.dao.ReportDAO;
import com.restraint.model.User;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.Map;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "AdminReportsServlet", urlPatterns = {
    "/admin/reports",
    "/admin/reports-export"
})
public class AdminReportsServlet extends BaseServlet {

    private ReportDAO reportDAO = new ReportDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User admin = requireRole(request, response, "ADMIN");
        if (admin == null) {
            return;
        }
        String path = request.getServletPath();

        if ("/admin/reports-export".equals(path)) {
            exportCsv(request, response);
            return;
        }

        Map<String, Integer> usersByRole = reportDAO.getUserCountsByRole();
        Map<String, Integer> counselorApproval = reportDAO.getCounselorApprovalSummary();
        Map<String, Integer> appointmentStatus = reportDAO.getAppointmentStatusSummary();
        Map<String, Integer> appointmentsByMonth = reportDAO.getAppointmentsByMonth();
        Map<String, Integer> feedbackStatus = reportDAO.getFeedbackStatusSummary();
        int publishedArticles = reportDAO.getPublishedArticlesCount();
        int totalGroupMemberships = reportDAO.getTotalSupportGroupMemberships();

        request.setAttribute("usersByRole", usersByRole);
        request.setAttribute("counselorApproval", counselorApproval);
        request.setAttribute("appointmentStatus", appointmentStatus);
        request.setAttribute("appointmentsByMonth", appointmentsByMonth);
        request.setAttribute("feedbackStatus", feedbackStatus);
        request.setAttribute("publishedArticles", publishedArticles);
        request.setAttribute("totalGroupMemberships", totalGroupMemberships);

        forward(request, response, "/WEB-INF/views/admin/reports.jsp");
    }

    private void exportCsv(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        response.setContentType("text/csv");
        response.setHeader("Content-Disposition", "attachment; filename=\"restraint_obsession_metrics.csv\"");

        PrintWriter writer = response.getWriter();
        writer.println("Metric Category,Metric Name,Count");

        for (Map.Entry<String, Integer> e : reportDAO.getUserCountsByRole().entrySet()) {
            writer.println("Users by Role," + e.getKey() + "," + e.getValue());
        }
        for (Map.Entry<String, Integer> e : reportDAO.getCounselorApprovalSummary().entrySet()) {
            writer.println("Counselor Applications," + e.getKey() + "," + e.getValue());
        }
        for (Map.Entry<String, Integer> e : reportDAO.getAppointmentStatusSummary().entrySet()) {
            writer.println("Appointment Status," + e.getKey() + "," + e.getValue());
        }
        for (Map.Entry<String, Integer> e : reportDAO.getAppointmentsByMonth().entrySet()) {
            writer.println("Appointments By Month," + e.getKey() + "," + e.getValue());
        }
        for (Map.Entry<String, Integer> e : reportDAO.getFeedbackStatusSummary().entrySet()) {
            writer.println("User Feedback Status," + e.getKey() + "," + e.getValue());
        }
        writer.println("Awareness Articles,Published Count," + reportDAO.getPublishedArticlesCount());
        writer.println("Support Groups,Total Memberships," + reportDAO.getTotalSupportGroupMemberships());

        writer.flush();
    }
}
