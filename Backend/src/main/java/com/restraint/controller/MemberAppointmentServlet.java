package com.restraint.controller;

import com.restraint.dao.AppointmentCommentDAO;
import com.restraint.dao.CounselingAppointmentDAO;
import com.restraint.dao.CounselingRecordDAO;
import com.restraint.dao.CounselorProfileDAO;
import com.restraint.dao.UserNotificationDAO;
import com.restraint.model.AppointmentComment;
import com.restraint.model.CounselingAppointment;
import com.restraint.model.CounselingRecord;
import com.restraint.model.CounselorProfile;
import com.restraint.model.User;
import com.restraint.util.DateTimeUtil;
import com.restraint.util.ValidationUtil;
import com.restraintobsession.dao.CounselorAvailabilityDAO;
import com.restraintobsession.model.CounselorAvailability;
import com.restraintobsession.util.AppTimeUtil;
import java.io.IOException;
import java.sql.Date;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "MemberAppointmentServlet", urlPatterns = {
    "/member/appointments",
    "/member/request-counseling",
    "/member/appointment-detail",
    "/member/cancel-appointment"
})
public class MemberAppointmentServlet extends BaseServlet {

    private CounselingAppointmentDAO appointmentDAO = new CounselingAppointmentDAO();
    private CounselorProfileDAO counselorDAO = new CounselorProfileDAO();
    private CounselingRecordDAO recordDAO = new CounselingRecordDAO();
    private AppointmentCommentDAO commentDAO = new AppointmentCommentDAO();
    private UserNotificationDAO notificationDAO = new UserNotificationDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String path = request.getServletPath();
        User user = requireRole(request, response, "MEMBER");
        if (user == null) {
            return;
        }

        if ("/member/request-counseling".equals(path)) {
            List<CounselorProfile> approvedCounselors = counselorDAO.listApprovedCounselors();
            request.setAttribute("counselors", approvedCounselors);
            forward(request, response, "/WEB-INF/views/member/request-counseling.jsp");

        } else if ("/member/appointment-detail".equals(path)) {
            int appointmentId = ValidationUtil.parseInt(request.getParameter("id"), 0);
            CounselingAppointment appt = appointmentDAO.findById(appointmentId);

            // Ownership check: must belong to logged in member!
            if (appt == null || appt.getMemberId() != user.getUserId()) {
                response.sendRedirect(request.getContextPath() + "/member/appointments");
                return;
            }

            List<AppointmentComment> comments = commentDAO.listByAppointment(appointmentId);
            CounselingRecord record = recordDAO.findByAppointmentId(appointmentId);

            request.setAttribute("appointment", appt);
            request.setAttribute("comments", comments);
            request.setAttribute("record", record);
            forward(request, response, "/WEB-INF/views/member/appointment-detail.jsp");

        } else {
            // /member/appointments
            List<CounselingAppointment> appointments = appointmentDAO.listByMember(user.getUserId());
            request.setAttribute("appointments", appointments);
            forward(request, response, "/WEB-INF/views/member/appointments.jsp");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String path = request.getServletPath();
        User user = requireRole(request, response, "MEMBER");
        if (user == null) {
            return;
        }

        if ("/member/request-counseling".equals(path)) {
            handleRequestCounseling(request, response, user);
        } else if ("/member/cancel-appointment".equals(path)) {
            handleCancelAppointment(request, response, user);
        }
    }

    private void handleRequestCounseling(HttpServletRequest request, HttpServletResponse response, User user)
            throws ServletException, IOException {
        int counselorId = ValidationUtil.parseInt(request.getParameter("counselorId"), 0);
        String dateStr = request.getParameter("appointmentDate");
        String timeStr = request.getParameter("appointmentTime");
        String counselingType = request.getParameter("counselingType");
        String reason = request.getParameter("reason");

        if (counselorId <= 0) {
            request.setAttribute("error", "Please select an approved counselor.");
            request.setAttribute("counselors", counselorDAO.listApprovedCounselors());
            repopulate(request, counselorId, dateStr, timeStr, counselingType, reason);
            forward(request, response, "/WEB-INF/views/member/request-counseling.jsp");
            return;
        }
        boolean validCounselor = false;
        List<CounselorProfile> approvedList = counselorDAO.listApprovedCounselors();
        for (CounselorProfile cp : approvedList) {
            if (cp.getUserId() == counselorId) {
                validCounselor = true;
                break;
            }
        }
        if (!validCounselor) {
            request.setAttribute("error", "Selected counselor is invalid or not currently approved.");
            request.setAttribute("counselors", approvedList);
            repopulate(request, counselorId, dateStr, timeStr, counselingType, reason);
            forward(request, response, "/WEB-INF/views/member/request-counseling.jsp");
            return;
        }
        String normalizedType = counselingType != null ? counselingType.trim().toUpperCase() : "";
        if (!"ONLINE".equals(normalizedType) && !"IN_PERSON".equals(normalizedType)) {
            request.setAttribute("error", "Please select a valid session format (ONLINE or IN_PERSON).");
            request.setAttribute("counselors", approvedList);
            repopulate(request, counselorId, dateStr, timeStr, counselingType, reason);
            forward(request, response, "/WEB-INF/views/member/request-counseling.jsp");
            return;
        }
        if (ValidationUtil.isEmpty(dateStr) || ValidationUtil.isEmpty(timeStr) || ValidationUtil.isEmpty(reason)) {
            request.setAttribute("error", "Please fill in all required fields.");
            request.setAttribute("counselors", approvedList);
            repopulate(request, counselorId, dateStr, timeStr, counselingType, reason);
            forward(request, response, "/WEB-INF/views/member/request-counseling.jsp");
            return;
        }

        Date apptDate = DateTimeUtil.parseDate(dateStr);
        Time apptTime = DateTimeUtil.parseTime(timeStr);

        if (apptDate == null || apptTime == null) {
            request.setAttribute("error", "Invalid date or time format.");
            repopulate(request, counselorId, dateStr, timeStr, counselingType, reason);
            forward(request, response, "/WEB-INF/views/member/request-counseling.jsp");
            return;
        }

        // Enforce 3-day booking window (today, tomorrow, day after tomorrow) and future time today
        LocalDate chosenDate = apptDate.toLocalDate();
        LocalTime chosenTime = apptTime.toLocalTime().withSecond(0).withNano(0);
        if (!AppTimeUtil.isWithinBookingWindow(chosenDate)) {
            request.setAttribute("error", "Bookings are allowed only for today (" + AppTimeUtil.today()
                    + ") and the next two days (up to " + AppTimeUtil.today().plusDays(2) + ").");
            repopulate(request, counselorId, dateStr, timeStr, counselingType, reason);
            forward(request, response, "/WEB-INF/views/member/request-counseling.jsp");
            return;
        }
        if (!AppTimeUtil.isFutureSlot(chosenDate, chosenTime)) {
            request.setAttribute("error", "Past time slots cannot be booked for today. Please select a future time.");
            repopulate(request, counselorId, dateStr, timeStr, counselingType, reason);
            forward(request, response, "/WEB-INF/views/member/request-counseling.jsp");
            return;
        }

        if (counselorId > 0) {
            try {
                CounselorAvailabilityDAO availDAO = new CounselorAvailabilityDAO();
                if (availDAO.hasAnyActiveAvailability(counselorId)) {
                    List<CounselorAvailability> rules = availDAO.listActiveByCounselorAndDay(
                            counselorId, chosenDate.getDayOfWeek().name(), null);
                    Set<LocalTime> validSlots = availDAO.generateValidSlotTimes(rules);
                    if (!validSlots.contains(chosenTime)) {
                        request.setAttribute("error", "Selected time slot is outside the counselor's configured availability.");
                        repopulate(request, counselorId, dateStr, timeStr, counselingType, reason);
                        forward(request, response, "/WEB-INF/views/member/request-counseling.jsp");
                        return;
                    }
                }
            } catch (Exception ignored) {}
        }

        // Check counselor slot conflict
        if (counselorId > 0 && appointmentDAO.isSlotTaken(counselorId, apptDate, apptTime, null)) {
            request.setAttribute("error", "The selected counselor already has an appointment booked for this date and time slot. Please choose another time or counselor.");
            repopulate(request, counselorId, dateStr, timeStr, counselingType, reason);
            forward(request, response, "/WEB-INF/views/member/request-counseling.jsp");
            return;
        }

        CounselingAppointment appt = new CounselingAppointment();
        appt.setMemberId(user.getUserId()); // Derived from authenticated session
        if (counselorId > 0) {
            appt.setCounselorId(counselorId);
        }
        appt.setAppointmentDate(apptDate);
        appt.setAppointmentTime(apptTime);
        appt.setCounselingType(normalizedType);
        appt.setReason(reason.trim());

        int apptId = appointmentDAO.create(appt);
        if (apptId > 0) {
            // Notify member
            notificationDAO.create(user.getUserId(), "Appointment Request Submitted",
                    "Your counseling appointment request for " + DateTimeUtil.formatDate(apptDate) + " at "
                    + DateTimeUtil.formatTime(apptTime) + " has been submitted and is currently pending counselor approval.",
                    "APPOINTMENT", apptId);

            // Notify counselor if assigned
            if (counselorId > 0) {
                notificationDAO.create(counselorId, "New Counseling Request",
                        "You have a new counseling appointment request from " + user.getFullName() + " for "
                        + DateTimeUtil.formatDate(apptDate) + " at " + DateTimeUtil.formatTime(apptTime) + ".",
                        "APPOINTMENT", apptId);
            }

            logAudit(request, "REQUEST_APPOINTMENT", "counseling_appointments", apptId, "Requested counseling appointment");
            setSuccess(request, "Your counseling appointment request has been submitted successfully and is pending counselor approval.");
            response.sendRedirect(request.getContextPath() + "/member/appointments");
        } else {
            request.setAttribute("error", "Could not submit appointment request. Please try again.");
            repopulate(request, counselorId, dateStr, timeStr, counselingType, reason);
            forward(request, response, "/WEB-INF/views/member/request-counseling.jsp");
        }
    }

    private void handleCancelAppointment(HttpServletRequest request, HttpServletResponse response, User user)
            throws IOException {
        int appointmentId = ValidationUtil.parseInt(request.getParameter("appointmentId"), 0);
        CounselingAppointment appt = appointmentDAO.findById(appointmentId);

        // Security check: must belong to member and be in cancelable state (PENDING or APPROVED)
        if (appt != null && appt.getMemberId() == user.getUserId()
                && (appt.isPending() || appt.isApproved())) {
            boolean ok = appointmentDAO.updateStatus(appointmentId, "CANCELLED");
            if (ok) {
                if (appt.getCounselorId() != null) {
                    notificationDAO.create(appt.getCounselorId(), "Appointment Cancelled by Member",
                            "The appointment with " + user.getFullName() + " scheduled for "
                            + DateTimeUtil.formatDate(appt.getAppointmentDate()) + " has been cancelled.",
                            "APPOINTMENT", appointmentId);
                }
                logAudit(request, "CANCEL_APPOINTMENT", "counseling_appointments", appointmentId, "Member cancelled appointment");
                setSuccess(request, "Appointment has been cancelled.");
            } else {
                setError(request, "Failed to cancel appointment.");
            }
        }
        response.sendRedirect(request.getContextPath() + "/member/appointments");
    }

    private void repopulate(HttpServletRequest request, int counselorId, String date, String time, String type, String reason) {
        request.setAttribute("counselors", counselorDAO.listApprovedCounselors());
        request.setAttribute("counselorId", counselorId);
        request.setAttribute("appointmentDate", date);
        request.setAttribute("appointmentTime", time);
        request.setAttribute("counselingType", type);
        request.setAttribute("reason", reason);
    }
}
