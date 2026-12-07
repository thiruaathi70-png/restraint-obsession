package com.restraint.controller;

import com.restraint.dao.CounselingAppointmentDAO;
import com.restraint.model.CounselingAppointment;
import com.restraint.model.User;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "CounselorMembersServlet", urlPatterns = {"/counselor/members"})
public class CounselorMembersServlet extends BaseServlet {

    private CounselingAppointmentDAO appointmentDAO = new CounselingAppointmentDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User user = requireRole(request, response, "COUNSELOR");
        if (user == null) {
            return;
        }

        // Fetch only appointments belonging to this counselor
        List<CounselingAppointment> appointments = appointmentDAO.listByCounselor(user.getUserId(), null);

        // Deduplicate distinct members connected to this counselor
        Map<Integer, CounselingAppointment> distinctMembers = new LinkedHashMap<>();
        for (CounselingAppointment appt : appointments) {
            if (!distinctMembers.containsKey(appt.getMemberId())) {
                distinctMembers.put(appt.getMemberId(), appt);
            }
        }

        request.setAttribute("connectedMembers", new ArrayList<>(distinctMembers.values()));
        forward(request, response, "/WEB-INF/views/counselor/members.jsp");
    }
}
