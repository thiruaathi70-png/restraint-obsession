package com.restraint.controller;

import com.restraint.dao.CounselingAppointmentDAO;
import com.restraint.dao.UserNotificationDAO;
import com.restraint.model.CounselingAppointment;
import com.restraint.model.User;
import com.restraint.util.DateTimeUtil;
import com.restraint.util.ValidationUtil;
import java.io.IOException;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "CounselorRequestsServlet", urlPatterns = {
    "/counselor/requests",
    "/counselor/request-action"
})
public class CounselorRequestsServlet extends BaseServlet {

    private CounselingAppointmentDAO appointmentDAO = new CounselingAppointmentDAO();
    private UserNotificationDAO notificationDAO = new UserNotificationDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User user = requireRole(request, response, "COUNSELOR");
        if (user == null) {
            return;
        }
        List<CounselingAppointment> requests = appointmentDAO.listByCounselor(user.getUserId(), "PENDING");
        request.setAttribute("requests", requests);
        forward(request, response, "/WEB-INF/views/counselor/requests.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User user = requireRole(request, response, "COUNSELOR");
        if (user == null) {
            return;
        }
        int appointmentId = ValidationUtil.parseInt(request.getParameter("appointmentId"), 0);
        String action = request.getParameter("action"); // APPROVE or REJECT
        String notes = request.getParameter("counselorNotes");
        String meetingLink = request.getParameter("meetingLink");

        CounselingAppointment appt = appointmentDAO.findById(appointmentId);

        // Security check: Must belong to this counselor
        if (appt == null || appt.getCounselorId() == null || appt.getCounselorId() != user.getUserId()) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Not authorized to modify this appointment.");
            return;
        }

        if ("APPROVE".equalsIgnoreCase(action)) {
            appointmentDAO.updateStatus(appointmentId, "APPROVED");
            if (!ValidationUtil.isEmpty(meetingLink)) {
                appointmentDAO.updateMeetingLink(appointmentId, meetingLink.trim());
            }
            if (!ValidationUtil.isEmpty(notes)) {
                appointmentDAO.updateCounselorNotes(appointmentId, notes.trim());
            }

            notificationDAO.create(appt.getMemberId(), "Appointment Approved!",
                    "Counselor " + user.getFullName() + " has approved your counseling session scheduled for "
                    + DateTimeUtil.formatDate(appt.getAppointmentDate()) + " at " + DateTimeUtil.formatTime(appt.getAppointmentTime())
                    + (!ValidationUtil.isEmpty(meetingLink) ? ". Meeting link: " + meetingLink : "") + ".",
                    "APPOINTMENT", appointmentId);

            logAudit(request, "APPROVE_APPOINTMENT", "counseling_appointments", appointmentId, "Counselor approved appointment");
            setSuccess(request, "Appointment has been approved.");

        } else if ("REJECT".equalsIgnoreCase(action)) {
            appointmentDAO.updateStatus(appointmentId, "REJECTED");
            if (!ValidationUtil.isEmpty(notes)) {
                appointmentDAO.updateCounselorNotes(appointmentId, notes.trim());
            }

            notificationDAO.create(appt.getMemberId(), "Appointment Request Declined",
                    "Counselor " + user.getFullName() + " could not accept your appointment for "
                    + DateTimeUtil.formatDate(appt.getAppointmentDate())
                    + (!ValidationUtil.isEmpty(notes) ? ". Reason: " + notes : "") + ".",
                    "APPOINTMENT", appointmentId);

            logAudit(request, "REJECT_APPOINTMENT", "counseling_appointments", appointmentId, "Counselor rejected appointment");
            setSuccess(request, "Appointment request has been rejected.");
        }

        response.sendRedirect(request.getContextPath() + "/counselor/requests");
    }
}
