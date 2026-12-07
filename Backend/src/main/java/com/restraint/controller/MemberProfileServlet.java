package com.restraint.controller;

import com.restraint.dao.MemberProfileDAO;
import com.restraint.dao.UserDAO;
import com.restraint.model.MemberProfile;
import com.restraint.model.User;
import com.restraint.util.DateTimeUtil;
import com.restraint.util.PasswordUtil;
import com.restraint.util.ValidationUtil;
import java.io.IOException;
import java.sql.Date;
import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.Part;
import java.util.logging.Level;
import java.util.logging.Logger;

@WebServlet(name = "MemberProfileServlet", urlPatterns = {
    "/member/profile",
    "/member/change-password"
})
@MultipartConfig(
    fileSizeThreshold = 1024 * 1024,
    maxFileSize = 5 * 1024 * 1024,
    maxRequestSize = 10 * 1024 * 1024
)
public class MemberProfileServlet extends BaseServlet {

    private static final Logger LOGGER = Logger.getLogger(MemberProfileServlet.class.getName());
    private UserDAO userDAO = new UserDAO();
    private MemberProfileDAO profileDAO = new MemberProfileDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String path = request.getServletPath();
        User user = requireRole(request, response, "MEMBER");
        if (user == null) {
            return;
        }

        if ("/member/change-password".equals(path)) {
            forward(request, response, "/WEB-INF/views/member/change-password.jsp");
        } else {
            MemberProfile profile = profileDAO.findByUserId(user.getUserId());
            if (profile == null) {
                profile = new MemberProfile();
                profile.setUserId(user.getUserId());
                profile.setFullName(user.getFullName());
                profile.setEmail(user.getEmail());
                profile.setPhone(user.getPhone());
            }
            request.setAttribute("profile", profile);
            forward(request, response, "/WEB-INF/views/member/profile.jsp");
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

        if ("/member/change-password".equals(path)) {
            handleChangePassword(request, response, user);
        } else {
            handleUpdateProfile(request, response, user);
        }
    }

    private void handleUpdateProfile(HttpServletRequest request, HttpServletResponse response, User user)
            throws ServletException, IOException {
        String fullName = request.getParameter("fullName");
        String phone = request.getParameter("phone");
        String dobStr = request.getParameter("dateOfBirth");
        String gender = request.getParameter("gender");
        String address = request.getParameter("address");
        String city = request.getParameter("city");
        String state = request.getParameter("state");
        String pincode = request.getParameter("pincode");

        if (ValidationUtil.isEmpty(fullName)) {
            request.setAttribute("error", "Full Name is required.");
            doGet(request, response);
            return;
        }
        if (!ValidationUtil.isEmpty(gender) && !ValidationUtil.isValidGender(gender)) {
            request.setAttribute("error", "Please select a valid gender option.");
            doGet(request, response);
            return;
        }

        // Update basic user fields
        userDAO.updateProfile(user.getUserId(), fullName.trim(), phone != null ? phone.trim() : null);
        user.setFullName(fullName.trim());
        user.setPhone(phone != null ? phone.trim() : null);
        com.restraintobsession.security.SessionUtil.setAuthenticatedUser(
            request.getSession(), user.getUserId(), user.getFullName(), user.getEmail(), user.getRole(), user
        );

        // Update member profile
        Date dob = DateTimeUtil.parseDate(dobStr);
        MemberProfile mp = new MemberProfile();
        mp.setUserId(user.getUserId());
        mp.setDateOfBirth(dob);
        mp.setGender(!ValidationUtil.isEmpty(gender) ? gender.trim() : null);
        mp.setAddress(address != null ? address.trim() : null);
        mp.setCity(city != null ? city.trim() : null);
        mp.setState(state != null && !state.trim().isEmpty() ? state.trim() : null);
        mp.setPincode(pincode != null ? pincode.trim() : null);

        // Check for profile image upload
        Part imagePart = null;
        try {
            imagePart = request.getPart("profileImage");
            if (imagePart == null) imagePart = request.getPart("profilePhoto");
        } catch (Exception ignored) {}

        if (imagePart != null && imagePart.getSize() > 0) {
            com.restraintobsession.util.FileUploadUtil.ValidationResult vr = com.restraintobsession.util.FileUploadUtil.validateProfileImage(imagePart);
            if (vr.isValid()) {
                try {
                    String savedPath = com.restraintobsession.util.FileUploadUtil.saveProfileImage(imagePart, getServletContext(), "member", user.getUserId(), vr.getSanitizedExtension());
                    profileDAO.updateProfileImage(user.getUserId(), savedPath);
                    mp.setProfileImage(savedPath);
                } catch (IOException e) {
                    LOGGER.log(Level.WARNING, "Failed to save member profile image", e);
                }
            } else {
                request.setAttribute("error", vr.getErrorMessage());
                doGet(request, response);
                return;
            }
        }

        profileDAO.createOrUpdate(mp);

        logAudit(request, "UPDATE_PROFILE", "member_profiles", user.getUserId(), "Updated member profile");
        setSuccess(request, "Your profile has been updated successfully.");
        response.sendRedirect(request.getContextPath() + "/member/profile");
    }

    private void handleChangePassword(HttpServletRequest request, HttpServletResponse response, User user)
            throws ServletException, IOException {
        String currentPassword = request.getParameter("currentPassword");
        String newPassword = request.getParameter("newPassword");
        String confirmPassword = request.getParameter("confirmPassword");

        if (ValidationUtil.isEmpty(currentPassword) || ValidationUtil.isEmpty(newPassword)
                || ValidationUtil.isEmpty(confirmPassword)) {
            request.setAttribute("error", "All fields are required.");
            forward(request, response, "/WEB-INF/views/member/change-password.jsp");
            return;
        }

        // Fetch fresh user from DB
        User dbUser = userDAO.findById(user.getUserId());
        if (!PasswordUtil.checkPassword(currentPassword, dbUser.getPasswordHash())) {
            request.setAttribute("error", "Incorrect current password.");
            forward(request, response, "/WEB-INF/views/member/change-password.jsp");
            return;
        }

        if (!newPassword.equals(confirmPassword)) {
            request.setAttribute("error", "New password and confirmation do not match.");
            forward(request, response, "/WEB-INF/views/member/change-password.jsp");
            return;
        }

        if (!ValidationUtil.isValidPassword(newPassword)) {
            request.setAttribute("error", "New password must be at least 6 characters long.");
            forward(request, response, "/WEB-INF/views/member/change-password.jsp");
            return;
        }

        String newHash = PasswordUtil.hashPassword(newPassword);
        boolean ok = userDAO.updatePassword(user.getUserId(), newHash);

        if (ok) {
            logAudit(request, "CHANGE_PASSWORD", "users", user.getUserId(), "Member changed password");
            setSuccess(request, "Password changed successfully.");
            response.sendRedirect(request.getContextPath() + "/member/profile");
        } else {
            request.setAttribute("error", "Could not change password. Please try again.");
            forward(request, response, "/WEB-INF/views/member/change-password.jsp");
        }
    }
}
