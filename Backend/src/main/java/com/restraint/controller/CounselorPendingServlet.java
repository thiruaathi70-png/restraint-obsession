package com.restraint.controller;

import com.restraint.dao.CounselorProfileDAO;
import com.restraint.model.CounselorProfile;
import com.restraint.model.User;
import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "CounselorPendingServlet", urlPatterns = {"/counselor-pending"})
public class CounselorPendingServlet extends BaseServlet {

    private CounselorProfileDAO counselorDAO = new CounselorProfileDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User user = getCurrentUser(request);
        if (user == null || !user.isCounselor()) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        CounselorProfile cp = counselorDAO.findByUserId(user.getUserId());
        request.setAttribute("profile", cp);
        forward(request, response, "/WEB-INF/views/counselor/pending-approval.jsp");
    }
}
