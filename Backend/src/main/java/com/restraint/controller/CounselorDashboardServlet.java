package com.restraint.controller;

import com.restraint.dao.CounselingAppointmentDAO;
import com.restraint.dao.CounselorAvailabilityDAO;
import com.restraint.dao.UserNotificationDAO;
import com.restraint.model.CounselingAppointment;
import com.restraint.model.CounselorAvailability;
import com.restraint.model.User;
import com.restraint.model.UserNotification;
import java.io.IOException;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "CounselorDashboardServlet", urlPatterns = {"/counselor/dashboard"})
public class CounselorDashboardServlet extends BaseServlet {

    private CounselingAppointmentDAO appointmentDAO = new CounselingAppointmentDAO();
    private CounselorAvailabilityDAO availabilityDAO = new CounselorAvailabilityDAO();
    private UserNotificationDAO notificationDAO = new UserNotificationDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User user = requireRole(request, response, "COUNSELOR");
        if (user == null) {
            return;
        }
        int counselorId = user.getUserId();

        int pendingRequests = appointmentDAO.countPendingByCounselor(counselorId);
        int upcomingAppointments = appointmentDAO.countUpcomingByCounselor(counselorId);
        int completedAppointments = appointmentDAO.countCompletedByCounselor(counselorId);
        int unreadNotifications = notificationDAO.countUnread(counselorId);

        List<CounselingAppointment> pendingList = appointmentDAO.listByCounselor(counselorId, "PENDING");
        List<CounselingAppointment> upcomingList = appointmentDAO.listByCounselor(counselorId, "APPROVED");
        List<CounselorAvailability> availabilityList = availabilityDAO.listByCounselor(counselorId);
        List<UserNotification> notifications = notificationDAO.listByUser(counselorId, 5);

        request.setAttribute("pendingRequests", pendingRequests);
        request.setAttribute("upcomingAppointments", upcomingAppointments);
        request.setAttribute("completedAppointments", completedAppointments);
        request.setAttribute("unreadNotifications", unreadNotifications);
        request.setAttribute("pendingList", pendingList);
        request.setAttribute("upcomingList", upcomingList);
        request.setAttribute("availabilityList", availabilityList);
        request.setAttribute("notifications", notifications);

        forward(request, response, "/WEB-INF/views/counselor/dashboard.jsp");
    }
}
