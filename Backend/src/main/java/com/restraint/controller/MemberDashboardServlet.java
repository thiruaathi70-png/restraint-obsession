package com.restraint.controller;

import com.restraint.dao.*;
import com.restraint.model.AppointmentComment;
import com.restraint.model.CounselingAppointment;
import com.restraint.model.User;
import com.restraint.model.UserNotification;
import com.restraintobsession.dao.AuditLogDAO;
import com.restraintobsession.dao.CounselingRequestDAO;
import com.restraintobsession.dao.MemberGoalDAO;
import com.restraintobsession.model.AuditLog;
import com.restraintobsession.model.CounselingRequest;
import com.restraintobsession.model.MemberGoal;
import java.io.IOException;
import java.util.Calendar;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "MemberDashboardServlet", urlPatterns = {"/member/dashboard"})
public class MemberDashboardServlet extends BaseServlet {

    private CounselingAppointmentDAO appointmentDAO = new CounselingAppointmentDAO();
    private CounselingRequestDAO requestDAO = new CounselingRequestDAO();
    private AwarenessArticleDAO articleDAO = new AwarenessArticleDAO();
    private SupportGroupDAO groupDAO = new SupportGroupDAO();
    private UserNotificationDAO notificationDAO = new UserNotificationDAO();
    private AuditLogDAO auditLogDAO = new AuditLogDAO();
    private AppointmentCommentDAO commentDAO = new AppointmentCommentDAO();
    private MemberGoalDAO memberGoalDAO = new MemberGoalDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User user = requireRole(request, response, "MEMBER");
        if (user == null) {
            return;
        }
        int userId = user.getUserId();

        // Calculate dynamic greeting based on time of day
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        String greetingPrefix;
        if (hour < 12) {
            greetingPrefix = "Good Morning";
        } else if (hour < 17) {
            greetingPrefix = "Good Afternoon";
        } else {
            greetingPrefix = "Good Evening";
        }
        String greeting = greetingPrefix + ", " + user.getFullName() + "!";

        int availableArticles = articleDAO.countPublished(null, null);
        int availableGroups = groupDAO.countActiveGroups();
        int totalAppointments = appointmentDAO.countTotalByMember(userId);
        int upcomingAppointments = appointmentDAO.countUpcomingByMember(userId);
        int completedAppointments = appointmentDAO.countCompletedByMember(userId);
        int pendingAppointments = appointmentDAO.countPendingByMember(userId);
        int totalBookings = requestDAO.countTotalByMember(userId);
        int pendingRequests = requestDAO.countPendingByMember(userId);
        int unreadNotifications = notificationDAO.countUnread(userId);

        List<CounselingAppointment> recentAppointments = appointmentDAO.listByMember(userId);
        if (recentAppointments.size() > 5) {
            recentAppointments = recentAppointments.subList(0, 5);
        }

        List<CounselingRequest> recentBookings = requestDAO.listByMember(userId);
        if (recentBookings.size() > 5) {
            recentBookings = recentBookings.subList(0, 5);
        }

        List<UserNotification> recentNotifications = notificationDAO.listByUser(userId, 5);
        List<AuditLog> recentActivities = auditLogDAO.listByUser(userId, 5);
        List<AppointmentComment> recentComments = commentDAO.listByUser(userId, 5);
        CounselingAppointment nextSession = appointmentDAO.getNextUpcomingByMember(userId);

        request.setAttribute("greeting", greeting);
        request.setAttribute("greetingPrefix", greetingPrefix);
        request.setAttribute("availableArticles", availableArticles);
        request.setAttribute("availableGroups", availableGroups);
        request.setAttribute("totalAppointments", totalAppointments);
        request.setAttribute("upcomingAppointments", upcomingAppointments);
        request.setAttribute("completedAppointments", completedAppointments);
        request.setAttribute("pendingAppointments", pendingAppointments);
        request.setAttribute("totalBookings", totalBookings);
        request.setAttribute("pendingRequests", pendingRequests);
        request.setAttribute("unreadNotifications", unreadNotifications);
        request.setAttribute("recentAppointments", recentAppointments);
        request.setAttribute("recentBookings", recentBookings);
        request.setAttribute("recentNotifications", recentNotifications);
        request.setAttribute("recentActivities", recentActivities);
        request.setAttribute("recentComments", recentComments);
        request.setAttribute("nextSession", nextSession);

        forward(request, response, "/WEB-INF/views/member/dashboard.jsp");
    }
}
