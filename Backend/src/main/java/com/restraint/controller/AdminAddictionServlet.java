package com.restraint.controller;

import com.restraint.dao.AddictionTypeDAO;
import com.restraint.model.AddictionType;
import com.restraint.model.User;
import com.restraint.util.ValidationUtil;
import java.io.IOException;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "AdminAddictionServlet", urlPatterns = {
    "/admin/addictions",
    "/admin/addiction-form",
    "/admin/addiction-save",
    "/admin/addiction-status",
    "/admin/addiction-delete"
})
public class AdminAddictionServlet extends BaseServlet {

    private AddictionTypeDAO addictionDAO = new AddictionTypeDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User admin = requireRole(request, response, "ADMIN");
        if (admin == null) {
            return;
        }
        String path = request.getServletPath();

        if ("/admin/addiction-form".equals(path)) {
            int id = ValidationUtil.parseInt(request.getParameter("id"), 0);
            AddictionType addiction = null;
            if (id > 0) {
                addiction = addictionDAO.findById(id);
            }
            request.setAttribute("addiction", addiction);
            forward(request, response, "/WEB-INF/views/admin/addiction-form.jsp");

        } else {
            String search = request.getParameter("q");
            String status = request.getParameter("status");
            List<AddictionType> list = addictionDAO.listAll(search, status);

            request.setAttribute("addictions", list);
            request.setAttribute("searchQuery", search);
            request.setAttribute("selectedStatus", status);
            forward(request, response, "/WEB-INF/views/admin/addictions.jsp");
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

        if ("/admin/addiction-status".equals(path)) {
            int id = ValidationUtil.parseInt(request.getParameter("addictionId"), 0);
            String status = request.getParameter("status"); // ACTIVE or INACTIVE
            String normalizedStatus = status != null ? status.trim().toUpperCase() : "";
            if (id > 0 && ("ACTIVE".equals(normalizedStatus) || "INACTIVE".equals(normalizedStatus))) {
                addictionDAO.updateStatus(id, normalizedStatus);
                logAudit(request, "UPDATE_ADDICTION_STATUS", "addiction_types", id, "Set status to: " + normalizedStatus);
                setSuccess(request, "Addiction type status updated.");
            } else {
                setError(request, "Please select a valid status (ACTIVE or INACTIVE).");
            }
            response.sendRedirect(request.getContextPath() + "/admin/addictions");
            return;

        } else if ("/admin/addiction-delete".equals(path)) {
            int id = ValidationUtil.parseInt(request.getParameter("addictionId"), 0);
            if (id > 0) {
                addictionDAO.delete(id);
                logAudit(request, "DELETE_ADDICTION", "addiction_types", id, "Deleted addiction type #" + id);
                setSuccess(request, "Addiction type deleted.");
            }
            response.sendRedirect(request.getContextPath() + "/admin/addictions");
            return;
        }

        // Save (create or update)
        int id = ValidationUtil.parseInt(request.getParameter("addictionId"), 0);
        String name = request.getParameter("addictionName");
        String shortDesc = request.getParameter("shortDescription");
        String fullDesc = request.getParameter("fullDescription");
        String symptoms = request.getParameter("symptoms");
        String causes = request.getParameter("causes");
        String tips = request.getParameter("preventionTips");
        String imagePath = request.getParameter("imagePath");
        String status = request.getParameter("status");
        String normalizedStatus = status != null ? status.trim().toUpperCase() : "";

        if (ValidationUtil.isEmpty(name) || ValidationUtil.isEmpty(shortDesc) || ValidationUtil.isEmpty(fullDesc)
                || (!"ACTIVE".equals(normalizedStatus) && !"INACTIVE".equals(normalizedStatus))) {
            request.setAttribute("error", "Name, short description, full description, and valid status (ACTIVE or INACTIVE) are required.");
            AddictionType t = new AddictionType();
            t.setAddictionId(id);
            t.setAddictionName(name);
            t.setShortDescription(shortDesc);
            t.setFullDescription(fullDesc);
            t.setSymptoms(symptoms);
            t.setCauses(causes);
            t.setPreventionTips(tips);
            t.setImagePath(imagePath);
            t.setStatus(normalizedStatus);
            request.setAttribute("addiction", t);
            forward(request, response, "/WEB-INF/views/admin/addiction-form.jsp");
            return;
        }

        AddictionType t = new AddictionType();
        t.setAddictionId(id);
        t.setAddictionName(name.trim());
        t.setShortDescription(shortDesc.trim());
        t.setFullDescription(fullDesc.trim());
        t.setSymptoms(symptoms != null ? symptoms.trim() : null);
        t.setCauses(causes != null ? causes.trim() : null);
        t.setPreventionTips(tips != null ? tips.trim() : null);
        t.setImagePath(imagePath != null ? imagePath.trim() : null);
        t.setStatus(normalizedStatus);
        t.setCreatedBy(admin.getUserId());

        if (id > 0) {
            addictionDAO.update(t);
            logAudit(request, "UPDATE_ADDICTION", "addiction_types", id, "Updated addiction: " + name);
            setSuccess(request, "Addiction type updated successfully.");
        } else {
            int newId = addictionDAO.create(t);
            logAudit(request, "CREATE_ADDICTION", "addiction_types", newId, "Created addiction: " + name);
            setSuccess(request, "Addiction type created successfully.");
        }

        response.sendRedirect(request.getContextPath() + "/admin/addictions");
    }
}
