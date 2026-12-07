package com.restraint.controller;

import com.restraint.dao.UserNotificationDAO;
import com.restraint.model.User;
import com.restraint.model.UserNotification;
import com.restraint.util.ValidationUtil;
import java.io.IOException;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "MemberNotificationServlet", urlPatterns = {
    "/member/notifications",
    "/member/notification-read"
})
public class MemberNotificationServlet extends BaseServlet {

    private UserNotificationDAO notificationDAO = new UserNotificationDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User user = requireRole(request, response, "MEMBER");
        if (user == null) {
            return;
        }
        List<UserNotification> notifications = notificationDAO.listByUser(user.getUserId(), 50);

        request.setAttribute("notifications", notifications);
        forward(request, response, "/WEB-INF/views/member/notifications.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User user = requireRole(request, response, "MEMBER");
        if (user == null) {
            return;
        }
        String action = request.getParameter("action");

        if ("markAll".equals(action)) {
            notificationDAO.markAllAsRead(user.getUserId());
        } else {
            int id = ValidationUtil.parseInt(request.getParameter("notificationId"), 0);
            if (id > 0) {
                notificationDAO.markAsRead(id, user.getUserId());
            }
        }
        response.sendRedirect(request.getContextPath() + "/member/notifications");
    }
}
