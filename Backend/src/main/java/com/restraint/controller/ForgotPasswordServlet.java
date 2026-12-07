package com.restraint.controller;

import com.restraintobsession.service.AuthService;
import com.restraintobsession.service.AuthService.AuthResult;
import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

/**
 * Forgot Password Page & OTP Recovery Controller for MEMBER and COUNSELOR only.
 * Any Admin access or role=ADMIN parameter is strictly rejected with HTTP 403.
 */
@WebServlet(name = "ForgotPasswordServlet", urlPatterns = {
    "/forgot-password",
    "/admin/forgot-password"
})
public class ForgotPasswordServlet extends BaseServlet {

    private final AuthService authService = new AuthService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String uri = request.getRequestURI().toLowerCase();
        String roleParam = request.getParameter("role");

        if (uri.contains("/admin/forgot-password") || "ADMIN".equalsIgnoreCase(roleParam)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN,
                    "Password recovery is strictly disabled for Admin accounts.");
            return;
        }

        String normalizedRole = "";
        if ("COUNSELOR".equalsIgnoreCase(roleParam)) {
            normalizedRole = "COUNSELOR";
        } else if ("MEMBER".equalsIgnoreCase(roleParam)) {
            normalizedRole = "MEMBER";
        }
        request.setAttribute("selectedRole", normalizedRole);
        forward(request, response, "/WEB-INF/views/auth/forgot-password.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String uri = request.getRequestURI().toLowerCase();
        String role = request.getParameter("role");
        if (uri.contains("/admin/forgot-password") || "ADMIN".equalsIgnoreCase(role)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN,
                    "Password recovery is strictly disabled for Admin accounts.");
            return;
        }

        String step = request.getParameter("step");
        String email = request.getParameter("email");
        String ip = request.getRemoteAddr();
        String baseUrl = request.getScheme() + "://" + request.getServerName()
                + ((request.getServerPort() == 80 || request.getServerPort() == 443) ? "" : ":" + request.getServerPort())
                + request.getContextPath();

        if (!"reset".equalsIgnoreCase(step) && (role == null || role.trim().isEmpty()
                || (!"MEMBER".equalsIgnoreCase(role.trim()) && !"COUNSELOR".equalsIgnoreCase(role.trim())))) {
            request.setAttribute("selectedRole", "");
            request.setAttribute("email", email);
            request.setAttribute("stage", "verify-otp".equalsIgnoreCase(step) ? "VERIFY" : "REQUEST");
            request.setAttribute("error", "Please select an account type (Member or Counselor).");
            forward(request, response, "/WEB-INF/views/auth/forgot-password.jsp");
            return;
        }

        String normalizedRole = (role != null && ("COUNSELOR".equalsIgnoreCase(role.trim()) || "MEMBER".equalsIgnoreCase(role.trim())))
                ? role.trim().toUpperCase() : "";
        request.setAttribute("selectedRole", normalizedRole);
        request.setAttribute("email", email);

        if ("verify-otp".equalsIgnoreCase(step)) {
            String otp = request.getParameter("otp");
            AuthResult res = authService.verifyForgotPasswordOtp(email, normalizedRole, otp, ip);
            if (res.success) {
                HttpSession session = request.getSession(true);
                session.setAttribute("fpVerifiedEmail", email != null ? email.trim().toLowerCase() : null);
                session.setAttribute("fpVerifiedRole", normalizedRole);
                session.setAttribute("fpResetToken", res.data.get("reset_token"));
                request.setAttribute("stage", "RESET");
                request.setAttribute("success", res.message);
            } else {
                request.setAttribute("stage", "VERIFY");
                request.setAttribute("error", res.error);
            }
        } else if ("reset".equalsIgnoreCase(step)) {
            HttpSession session = request.getSession(false);
            String token = session != null && session.getAttribute("fpResetToken") != null
                    ? String.valueOf(session.getAttribute("fpResetToken")) : null;
            String sessEmail = session != null && session.getAttribute("fpVerifiedEmail") != null
                    ? String.valueOf(session.getAttribute("fpVerifiedEmail")) : email;
            String sessRole = session != null && session.getAttribute("fpVerifiedRole") != null
                    ? String.valueOf(session.getAttribute("fpVerifiedRole")) : normalizedRole;

            String newPassword = request.getParameter("newPassword");
            String confirmPassword = request.getParameter("confirmPassword");
            AuthResult res = authService.completeForgotPasswordReset(
                    sessEmail, sessRole, token, newPassword, confirmPassword, ip, baseUrl);
            if (res.success) {
                if (session != null) {
                    session.removeAttribute("fpVerifiedEmail");
                    session.removeAttribute("fpVerifiedRole");
                    session.removeAttribute("fpResetToken");
                }
                response.sendRedirect(request.getContextPath() + "/login?reset=1");
                return;
            } else {
                request.setAttribute("stage", "RESET");
                request.setAttribute("error", res.error);
            }
        } else {
            AuthResult res = authService.initiateForgotPasswordOtp(email, normalizedRole, ip);
            if (res.success) {
                request.setAttribute("stage", "VERIFY");
                request.setAttribute("success", res.message);
            } else {
                request.setAttribute("stage", "REQUEST");
                request.setAttribute("error", res.error);
            }
        }

        forward(request, response, "/WEB-INF/views/auth/forgot-password.jsp");
    }
}
