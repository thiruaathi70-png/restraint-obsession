package com.restraint.controller;

import com.restraint.dao.CounselingAppointmentDAO;
import com.restraint.dao.CounselingRecordDAO;
import com.restraint.dao.UserNotificationDAO;
import com.restraint.model.CounselingAppointment;
import com.restraint.model.CounselingRecord;
import com.restraint.model.User;
import com.restraint.util.DateTimeUtil;
import com.restraint.util.ValidationUtil;
import java.io.IOException;
import java.sql.Date;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "CounselorRecordsServlet", urlPatterns = {
    "/counselor/records",
    "/counselor/record-form",
    "/counselor/save-record"
})
public class CounselorRecordsServlet extends BaseServlet {

    private CounselingRecordDAO recordDAO = new CounselingRecordDAO();
    private CounselingAppointmentDAO appointmentDAO = new CounselingAppointmentDAO();
    private UserNotificationDAO notificationDAO = new UserNotificationDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String path = request.getServletPath();
        User user = requireRole(request, response, "COUNSELOR");
        if (user == null) {
            return;
        }

        if ("/counselor/record-form".equals(path)) {
            int appointmentId = ValidationUtil.parseInt(request.getParameter("appointmentId"), 0);
            CounselingAppointment appt = appointmentDAO.findById(appointmentId);

            // Verify appointment belongs to this counselor and is COMPLETED
            if (appt == null || appt.getCounselorId() == null || appt.getCounselorId() != user.getUserId()) {
                response.sendRedirect(request.getContextPath() + "/counselor/appointments");
                return;
            }

            CounselingRecord existingRecord = recordDAO.findByAppointmentId(appointmentId);

            request.setAttribute("appointment", appt);
            request.setAttribute("record", existingRecord);
            forward(request, response, "/WEB-INF/views/counselor/record-form.jsp");

        } else {
            List<CounselingRecord> records = recordDAO.listByCounselor(user.getUserId());
            request.setAttribute("records", records);
            forward(request, response, "/WEB-INF/views/counselor/records.jsp");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User user = requireRole(request, response, "COUNSELOR");
        if (user == null) {
            return;
        }
        int appointmentId = ValidationUtil.parseInt(request.getParameter("appointmentId"), 0);
        String sessionSummary = request.getParameter("sessionSummary");
        String recommendations = request.getParameter("recommendations");
        boolean followUpRequired = "true".equalsIgnoreCase(request.getParameter("followUpRequired"))
                || "on".equalsIgnoreCase(request.getParameter("followUpRequired"))
                || "1".equals(request.getParameter("followUpRequired"));
        String followUpDateStr = request.getParameter("followUpDate");

        CounselingAppointment appt = appointmentDAO.findById(appointmentId);
        if (appt == null || appt.getCounselorId() == null || appt.getCounselorId() != user.getUserId()) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Not authorized.");
            return;
        }

        if (ValidationUtil.isEmpty(sessionSummary)) {
            request.setAttribute("error", "Session summary cannot be empty.");
            request.setAttribute("appointment", appt);
            forward(request, response, "/WEB-INF/views/counselor/record-form.jsp");
            return;
        }

        Date followUpDate = null;
        if (followUpRequired && !ValidationUtil.isEmpty(followUpDateStr)) {
            followUpDate = DateTimeUtil.parseDate(followUpDateStr);
        }

        CounselingRecord existing = recordDAO.findByAppointmentId(appointmentId);
        if (existing != null) {
            existing.setSessionSummary(sessionSummary.trim());
            existing.setRecommendations(recommendations != null ? recommendations.trim() : null);
            existing.setFollowUpRequired(followUpRequired);
            existing.setFollowUpDate(followUpDate);
            recordDAO.update(existing);
            logAudit(request, "UPDATE_COUNSELING_RECORD", "counseling_records", existing.getRecordId(), "Updated counseling record");
            setSuccess(request, "Counseling session record updated successfully.");
        } else {
            CounselingRecord r = new CounselingRecord();
            r.setAppointmentId(appointmentId);
            r.setMemberId(appt.getMemberId());
            r.setCounselorId(user.getUserId());
            r.setSessionSummary(sessionSummary.trim());
            r.setRecommendations(recommendations != null ? recommendations.trim() : null);
            r.setFollowUpRequired(followUpRequired);
            r.setFollowUpDate(followUpDate);
            int recId = recordDAO.create(r);

            if (recId > 0) {
                notificationDAO.create(appt.getMemberId(), "Session Summary Available",
                        "Your counselor has added notes and recommendations for your completed session on "
                        + DateTimeUtil.formatDate(appt.getAppointmentDate()) + ".",
                        "APPOINTMENT", appointmentId);

                logAudit(request, "CREATE_COUNSELING_RECORD", "counseling_records", recId, "Created counseling record");
                setSuccess(request, "Counseling session record saved successfully.");
            } else {
                setError(request, "Failed to save counseling record.");
            }
        }

        response.sendRedirect(request.getContextPath() + "/counselor/records");
    }
}
