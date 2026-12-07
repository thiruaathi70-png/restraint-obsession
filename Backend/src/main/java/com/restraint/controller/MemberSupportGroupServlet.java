package com.restraint.controller;

import com.restraint.dao.SupportGroupDAO;
import com.restraint.dao.UserNotificationDAO;
import com.restraint.model.SupportGroup;
import com.restraint.model.User;
import com.restraint.util.ValidationUtil;
import java.io.IOException;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "MemberSupportGroupServlet", urlPatterns = {
    "/member/support-groups",
    "/member/join-group",
    "/member/leave-group"
})
public class MemberSupportGroupServlet extends BaseServlet {

    private SupportGroupDAO groupDAO = new SupportGroupDAO();
    private UserNotificationDAO notificationDAO = new UserNotificationDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User user = requireRole(request, response, "MEMBER");
        if (user == null) {
            return;
        }
        String search = request.getParameter("q");
        String category = request.getParameter("category");

        List<SupportGroup> groups = groupDAO.listActive(search, category, user.getUserId());

        request.setAttribute("groups", groups);
        request.setAttribute("searchQuery", search);
        request.setAttribute("selectedCategory", category);
        forward(request, response, "/WEB-INF/views/member/support-groups.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User user = requireRole(request, response, "MEMBER");
        if (user == null) {
            return;
        }
        String path = request.getServletPath();
        int groupId = ValidationUtil.parseInt(request.getParameter("groupId"), 0);

        if ("/member/join-group".equals(path)) {
            SupportGroup g = groupDAO.findById(groupId, user.getUserId());
            if (g == null || !g.isActive()) {
                setError(request, "Support group not found or inactive.");
            } else if (g.isFull()) {
                setError(request, "This support group has reached its maximum member capacity (" + g.getMaxMembers() + ").");
            } else if ("JOINED".equalsIgnoreCase(g.getUserMembershipStatus())) {
                setSuccess(request, "You are already a member of this support group.");
            } else {
                boolean ok = groupDAO.joinGroup(groupId, user.getUserId());
                if (ok) {
                    notificationDAO.create(user.getUserId(), "Joined Support Group: " + g.getGroupName(),
                            "You have joined " + g.getGroupName() + ". Meeting type: " + g.getMeetingType()
                            + (g.getMeetingDetails() != null ? " (" + g.getMeetingDetails() + ")" : ""),
                            "SUPPORT_GROUP", groupId);

                    logAudit(request, "JOIN_GROUP", "support_groups", groupId, "User joined group: " + g.getGroupName());
                    setSuccess(request, "You have successfully joined the group: " + g.getGroupName());
                } else {
                    setError(request, "Could not join the support group. Please try again.");
                }
            }
        } else if ("/member/leave-group".equals(path)) {
            boolean ok = groupDAO.leaveGroup(groupId, user.getUserId());
            if (ok) {
                logAudit(request, "LEAVE_GROUP", "support_groups", groupId, "User left group");
                setSuccess(request, "You have left the support group.");
            } else {
                setError(request, "Could not leave the support group.");
            }
        }

        response.sendRedirect(request.getContextPath() + "/member/support-groups");
    }
}
