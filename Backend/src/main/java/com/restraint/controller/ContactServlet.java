package com.restraint.controller;

import com.restraint.dao.ContactMessageDAO;
import com.restraint.model.ContactMessage;
import com.restraint.model.User;
import com.restraint.util.ValidationUtil;
import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "ContactServlet", urlPatterns = {"/contact"})
public class ContactServlet extends BaseServlet {

    private ContactMessageDAO contactDAO = new ContactMessageDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        forward(request, response, "/WEB-INF/views/visitor/contact.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String fullName = request.getParameter("fullName");
        String email = request.getParameter("email");
        String phone = request.getParameter("phone");
        String subject = request.getParameter("subject");
        String message = request.getParameter("message");

        if (ValidationUtil.isEmpty(fullName) || ValidationUtil.isEmpty(email)
                || ValidationUtil.isEmpty(subject) || ValidationUtil.isEmpty(message)) {
            request.setAttribute("error", "Please fill in all required fields.");
            request.setAttribute("fullName", fullName);
            request.setAttribute("email", email);
            request.setAttribute("phone", phone);
            request.setAttribute("subject", subject);
            request.setAttribute("message", message);
            forward(request, response, "/WEB-INF/views/visitor/contact.jsp");
            return;
        }

        if (!ValidationUtil.isValidEmail(email)) {
            request.setAttribute("error", "Please enter a valid email address.");
            request.setAttribute("fullName", fullName);
            request.setAttribute("email", email);
            request.setAttribute("phone", phone);
            request.setAttribute("subject", subject);
            request.setAttribute("message", message);
            forward(request, response, "/WEB-INF/views/visitor/contact.jsp");
            return;
        }

        ContactMessage msg = new ContactMessage();
        msg.setFullName(fullName.trim());
        msg.setEmail(email.trim().toLowerCase());
        msg.setPhone(phone != null ? phone.trim() : null);
        msg.setSubject(subject.trim());
        msg.setMessage(message.trim());

        int id = contactDAO.create(msg);
        if (id > 0) {
            logAudit(request, "SUBMIT_CONTACT", "contact_messages", id, "Contact message submitted by " + email);
            setSuccess(request, "Thank you! Your message has been sent successfully. We will respond soon.");
            response.sendRedirect(request.getContextPath() + "/contact?success=1");
        } else {
            request.setAttribute("error", "An error occurred while sending your message. Please try again.");
            forward(request, response, "/WEB-INF/views/visitor/contact.jsp");
        }
    }
}
