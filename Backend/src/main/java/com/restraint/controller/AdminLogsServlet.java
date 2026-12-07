package com.restraint.controller;

import com.restraint.dao.AuditLogDAO;
import com.restraint.model.AuditLog;
import java.io.IOException;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "AdminLogsServlet", urlPatterns = {"/admin/audit-logs"})
public class AdminLogsServlet extends BaseServlet {

    private AuditLogDAO logDAO = new AuditLogDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        com.restraint.model.User admin = requireRole(request, response, "ADMIN");
        if (admin == null) {
            return;
        }
        List<AuditLog> logs = logDAO.listRecent(100);
        request.setAttribute("logs", logs);
        forward(request, response, "/WEB-INF/views/admin/audit-logs.jsp");
    }
}
