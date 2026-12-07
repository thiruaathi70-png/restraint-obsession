package com.restraint.controller;

import com.restraint.dao.SupportGroupDAO;
import com.restraint.model.SupportGroup;
import com.restraint.model.SupportGroupMember;
import com.restraint.model.User;
import com.restraint.util.ValidationUtil;
import java.io.IOException;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "AdminSupportGroupServlet", urlPatterns = {
    "/admin/support-groups",
    "/admin/group-form",
    "/admin/group-save",
    "/admin/group-status",
    "/admin/group-members"
})
public class AdminSupportGroupServlet extends BaseServlet {

    private SupportGroupDAO groupDAO = new SupportGroupDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User admin = requireRole(request, response, "ADMIN");
        if (admin == null) {
            return;
        }
        String path = request.getServletPath();

        if ("/admin/group-form".equals(path)) {
            int groupId = ValidationUtil.parseInt(request.getParameter("id"), 0);
            SupportGroup group = null;
            if (groupId > 0) {
                group = groupDAO.findById(groupId, null);
            }
            request.setAttribute("group", group);
            forward(request, response, "/WEB-INF/views/admin/group-form.jsp");

        } else if ("/admin/group-members".equals(path)) {
            int groupId = ValidationUtil.parseInt(request.getParameter("id"), 0);
            SupportGroup group = groupDAO.findById(groupId, null);
            if (group == null) {
                response.sendRedirect(request.getContextPath() + "/admin/support-groups");
                return;
            }
            List<SupportGroupMember> members = groupDAO.listGroupMembers(groupId);
            request.setAttribute("group", group);
            request.setAttribute("members", members);
            forward(request, response, "/WEB-INF/views/admin/group-members.jsp");

        } else {
            String search = request.getParameter("q");
            String status = request.getParameter("status");
            List<SupportGroup> groups = groupDAO.listAll(search, status);

            request.setAttribute("groups", groups);
            request.setAttribute("searchQuery", search);
            request.setAttribute("selectedStatus", status);
            forward(request, response, "/WEB-INF/views/admin/support-groups.jsp");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String path = request.getServletPath();
        User admin = requireRole(request, response, "ADMIN");
        if (admin == null) {
            return;
        }

        if ("/admin/group-status".equals(path)) {
            int groupId = ValidationUtil.parseInt(request.getParameter("groupId"), 0);
            String status = request.getParameter("status"); // ACTIVE or INACTIVE
            String normalizedStatus = status != null ? status.trim().toUpperCase() : "";
            if (groupId > 0 && ("ACTIVE".equals(normalizedStatus) || "INACTIVE".equals(normalizedStatus))) {
                groupDAO.updateStatus(groupId, normalizedStatus);
                logAudit(request, "UPDATE_GROUP_STATUS", "support_groups", groupId, "Set status to: " + normalizedStatus);
                setSuccess(request, "Support group status updated.");
            } else {
                setError(request, "Please select a valid group status (ACTIVE or INACTIVE).");
            }
            response.sendRedirect(request.getContextPath() + "/admin/support-groups");
            return;
        }

        // Save (create or update)
        int groupId = ValidationUtil.parseInt(request.getParameter("groupId"), 0);
        String name = request.getParameter("groupName");
        String category = request.getParameter("category");
        String desc = request.getParameter("description");
        String meetingType = request.getParameter("meetingType");
        String meetingDetails = request.getParameter("meetingDetails");
        int maxMembers = ValidationUtil.parseInt(request.getParameter("maxMembers"), 50);
        String status = request.getParameter("status");
        String normalizedMeetingType = meetingType != null ? meetingType.trim().toUpperCase() : "";
        String normalizedStatus = status != null ? status.trim().toUpperCase() : "";

        if (ValidationUtil.isEmpty(name) || ValidationUtil.isEmpty(category) || ValidationUtil.isEmpty(desc)
                || (!"ONLINE".equals(normalizedMeetingType) && !"IN_PERSON".equals(normalizedMeetingType) && !"HYBRID".equals(normalizedMeetingType))
                || (!"ACTIVE".equals(normalizedStatus) && !"INACTIVE".equals(normalizedStatus))) {
            request.setAttribute("error", "Group name, category, description, valid meeting type, and status are required.");
            SupportGroup g = new SupportGroup();
            g.setGroupId(groupId);
            g.setGroupName(name);
            g.setCategory(category);
            g.setDescription(desc);
            g.setMeetingType(normalizedMeetingType);
            g.setMeetingDetails(meetingDetails);
            g.setMaxMembers(maxMembers);
            g.setStatus(normalizedStatus);
            request.setAttribute("group", g);
            forward(request, response, "/WEB-INF/views/admin/group-form.jsp");
            return;
        }

        SupportGroup g = new SupportGroup();
        g.setGroupId(groupId);
        g.setGroupName(name.trim());
        g.setCategory(category.trim());
        g.setDescription(desc.trim());
        g.setMeetingType(normalizedMeetingType);
        g.setMeetingDetails(meetingDetails != null ? meetingDetails.trim() : null);
        g.setMaxMembers(maxMembers > 0 ? maxMembers : 50);
        g.setStatus(normalizedStatus);
        g.setCreatedBy(admin.getUserId());

        if (groupId > 0) {
            groupDAO.update(g);
            logAudit(request, "UPDATE_GROUP", "support_groups", groupId, "Updated group: " + name);
            setSuccess(request, "Support group updated successfully.");
        } else {
            int newId = groupDAO.create(g);
            logAudit(request, "CREATE_GROUP", "support_groups", newId, "Created group: " + name);
            setSuccess(request, "Support group created successfully.");
        }

        response.sendRedirect(request.getContextPath() + "/admin/support-groups");
    }
}
