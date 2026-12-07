package com.restraint.controller;

import com.restraint.dao.AppointmentCommentDAO;
import com.restraint.dao.CounselingAppointmentDAO;
import com.restraint.dao.CounselingRecordDAO;
import com.restraint.dao.UserNotificationDAO;
import com.restraint.model.AppointmentComment;
import com.restraint.model.CounselingAppointment;
import com.restraint.model.CounselingRecord;
import com.restraint.model.User;
import com.restraint.util.ValidationUtil;
import java.io.IOException;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "CounselorAppointmentsServlet", urlPatterns = {
    "/counselor/appointments",
    "/counselor/appointment-detail",
    "/counselor/complete-appointment",
    "/counselor/update-meeting-link"
})
public class CounselorAppointmentsServlet extends BaseServlet {

    private CounselingAppointmentDAO appointmentDAO = new CounselingAppointmentDAO();
    private CounselingRecordDAO recordDAO = new CounselingRecordDAO();
    private AppointmentCommentDAO commentDAO = new AppointmentCommentDAO();
    private UserNotificationDAO notificationDAO = new UserNotificationDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String path = request.getServletPath();
        User user = requireRole(request, response, "COUNSELOR");
        if (user == null) {
            return;
        }

        if ("/counselor/appointment-detail".equals(path)) {
            int apptId = ValidationUtil.parseInt(request.getParameter("id"), 0);
            CounselingAppointment appt = appointmentDAO.findById(apptId);

            if (appt == null || appt.getCounselorId() == null || appt.getCounselorId() != user.getUserId()) {
                response.sendRedirect(request.getContextPath() + "/counselor/appointments");
                return;
            }

            List<AppointmentComment> comments = commentDAO.listByAppointment(apptId);
            CounselingRecord record = recordDAO.findByAppointmentId(apptId);

            request.setAttribute("appointment", appt);
            request.setAttribute("comments", comments);
            request.setAttribute("record", record);
            forward(request, response, "/WEB-INF/views/counselor/appointment-detail.jsp");

        } else {
            String status = request.getParameter("status");
            List<CounselingAppointment> appointments = appointmentDAO.listByCounselor(user.getUserId(), status);
            request.setAttribute("appointments", appointments);
            request.setAttribute("selectedStatus", status);
            forward(request, response, "/WEB-INF/views/counselor/appointments.jsp");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String path = request.getServletPath();
        User user = requireRole(request, response, "COUNSELOR");
        if (user == null) {
            return;
        }
        int apptId = ValidationUtil.parseInt(request.getParameter("appointmentId"), 0);

        CounselingAppointment appt = appointmentDAO.findById(apptId);
        if (appt == null || appt.getCounselorId() == null || appt.getCounselorId() != user.getUserId()) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Not authorized.");
            return;
        }

        if ("/counselor/complete-appointment".equals(path)) {
            appointmentDAO.updateStatus(apptId, "COMPLETED");
            notificationDAO.create(appt.getMemberId(), "Counseling Session Completed",
                    "Your counseling session on " + appt.getAppointmentDate() + " has been marked as completed by your counselor.",
                    "APPOINTMENT", apptId);
            logAudit(request, "COMPLETE_APPOINTMENT", "counseling_appointments", apptId, "Marked appointment as completed");
            setSuccess(request, "Appointment marked as completed. You can now add the session summary and counseling record.");
            response.sendRedirect(request.getContextPath() + "/counselor/record-form?appointmentId=" + apptId);
            return;

        } else if ("/counselor/update-meeting-link".equals(path)) {
            String link = request.getParameter("meetingLink");
            if (link != null) {
                appointmentDAO.updateMeetingLink(apptId, link.trim());
                notificationDAO.create(appt.getMemberId(), "Meeting Link Updated",
                        "The meeting link for your session has been updated to: " + link.trim(),
                        "APPOINTMENT", apptId);
                setSuccess(request, "Meeting link updated successfully.");
            }
        }

        response.sendRedirect(request.getContextPath() + "/counselor/appointment-detail?id=" + apptId);
    }
}
