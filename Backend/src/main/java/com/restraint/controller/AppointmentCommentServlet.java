package com.restraint.controller;

import com.restraint.dao.AppointmentCommentDAO;
import com.restraint.dao.CounselingAppointmentDAO;
import com.restraint.dao.UserNotificationDAO;
import com.restraint.model.AppointmentComment;
import com.restraint.model.CounselingAppointment;
import com.restraint.model.User;
import com.restraint.util.ValidationUtil;
import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "AppointmentCommentServlet", urlPatterns = {"/appointment-comment"})
public class AppointmentCommentServlet extends BaseServlet {

    private AppointmentCommentDAO commentDAO = new AppointmentCommentDAO();
    private CounselingAppointmentDAO appointmentDAO = new CounselingAppointmentDAO();
    private UserNotificationDAO notificationDAO = new UserNotificationDAO();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User user = getCurrentUser(request);
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        int appointmentId = ValidationUtil.parseInt(request.getParameter("appointmentId"), 0);
        String commentText = request.getParameter("commentText");

        CounselingAppointment appt = appointmentDAO.findById(appointmentId);
        if (appt == null) {
            response.sendRedirect(request.getContextPath() + "/home");
            return;
        }

        // Verify participant authorization: sender must be the member or counselor
        boolean isMemberParticipant = (user.isMember() && appt.getMemberId() == user.getUserId());
        boolean isCounselorParticipant = (user.isCounselor() && appt.getCounselorId() != null
                && appt.getCounselorId() == user.getUserId());

        if (!isMemberParticipant && !isCounselorParticipant && !user.isAdmin()) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Not authorized to comment on this appointment.");
            return;
        }

        if (!ValidationUtil.isEmpty(commentText)) {
            AppointmentComment comment = new AppointmentComment();
            comment.setAppointmentId(appointmentId);
            comment.setSenderId(user.getUserId());
            comment.setCommentText(commentText.trim());
            commentDAO.create(comment);

            // Notify counterpart
            if (isMemberParticipant && appt.getCounselorId() != null) {
                notificationDAO.create(appt.getCounselorId(), "New Comment on Appointment",
                        user.getFullName() + " left a message regarding appointment #" + appointmentId,
                        "APPOINTMENT", appointmentId);
            } else if (isCounselorParticipant) {
                notificationDAO.create(appt.getMemberId(), "New Message from Counselor",
                        "Counselor " + user.getFullName() + " replied on your appointment #" + appointmentId,
                        "APPOINTMENT", appointmentId);
            }
        }

        String redirectUrl;
        if (user.isCounselor()) {
            redirectUrl = request.getContextPath() + "/counselor/appointment-detail?id=" + appointmentId;
        } else {
            redirectUrl = request.getContextPath() + "/member/appointment-detail?id=" + appointmentId;
        }
        response.sendRedirect(redirectUrl);
    }
}
