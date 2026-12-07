package com.restraint.controller;

import com.restraint.dao.CounselorAvailabilityDAO;
import com.restraint.model.CounselorAvailability;
import com.restraint.model.User;
import com.restraint.util.DateTimeUtil;
import com.restraint.util.ValidationUtil;
import java.io.IOException;
import java.sql.Time;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "CounselorAvailabilityServlet", urlPatterns = {
    "/counselor/availability",
    "/counselor/add-availability",
    "/counselor/delete-availability"
})
public class CounselorAvailabilityServlet extends BaseServlet {

    private CounselorAvailabilityDAO availabilityDAO = new CounselorAvailabilityDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User user = requireRole(request, response, "COUNSELOR");
        if (user == null) {
            return;
        }
        List<CounselorAvailability> slots = availabilityDAO.listByCounselor(user.getUserId());
        request.setAttribute("availabilityList", slots);
        forward(request, response, "/WEB-INF/views/counselor/availability.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User user = requireRole(request, response, "COUNSELOR");
        if (user == null) {
            return;
        }
        String path = request.getServletPath();

        if ("/counselor/add-availability".equals(path)) {
            String day = request.getParameter("dayOfWeek");
            String startStr = request.getParameter("startTime");
            String endStr = request.getParameter("endTime");
            String durationStr = request.getParameter("duration");
            int duration = ValidationUtil.parseInt(durationStr, -1);

            Time startTime = DateTimeUtil.parseTime(startStr);
            Time endTime = DateTimeUtil.parseTime(endStr);

            boolean validDay = false;
            if (day != null && !day.trim().isEmpty()) {
                try {
                    java.time.DayOfWeek.valueOf(day.trim().toUpperCase());
                    validDay = true;
                } catch (IllegalArgumentException ignored) {}
            }

            if (!validDay || startTime == null || endTime == null) {
                setError(request, "Please select a valid day of week and time format.");
            } else if (duration != 30 && duration != 45 && duration != 60 && duration != 15) {
                setError(request, "Please select a valid session duration (15, 30, 45, or 60 minutes).");
            } else if (!endTime.after(startTime)) {
                setError(request, "End time must be after start time.");
            } else {
                CounselorAvailability ca = new CounselorAvailability();
                ca.setCounselorId(user.getUserId());
                ca.setDayOfWeek(day.trim().toUpperCase());
                ca.setStartTime(startTime);
                ca.setEndTime(endTime);
                ca.setSessionDurationMinutes(duration);
                ca.setAvailable(true);

                boolean ok = availabilityDAO.create(ca);
                if (ok) {
                    setSuccess(request, "Availability slot added.");
                } else {
                    setError(request, "Could not add availability slot.");
                }
            }
        } else if ("/counselor/delete-availability".equals(path)) {
            int id = ValidationUtil.parseInt(request.getParameter("availabilityId"), 0);
            if (id > 0) {
                availabilityDAO.delete(id, user.getUserId());
                setSuccess(request, "Availability slot removed.");
            }
        }

        response.sendRedirect(request.getContextPath() + "/counselor/availability");
    }
}
