package com.restraintobsession.controller;

import com.restraintobsession.dao.UserDAO;
import com.restraintobsession.model.User;
import com.restraintobsession.service.AuthService;
import com.restraintobsession.service.AuthService.AuthResult;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import javax.servlet.http.Part;

@WebServlet(name = "AuthServlet", urlPatterns = {"/api/auth/*"})
@MultipartConfig(
    fileSizeThreshold = 1024 * 1024,        // 1 MB
    maxFileSize = 10 * 1024 * 1024,         // 10 MB
    maxRequestSize = 20 * 1024 * 1024       // 20 MB
)
public class AuthServlet extends BaseServlet {

    private final AuthService authService = new AuthService();
    private final UserDAO userDAO = new UserDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String pathInfo = request.getPathInfo();
        if (pathInfo == null) pathInfo = "";

        if ("/me".equalsIgnoreCase(pathInfo)) {
            handleSessionCheck(request, response);
        } else if ("/ws-token".equalsIgnoreCase(pathInfo)) {
            handleWsToken(request, response);
        } else {
            sendError(response, HttpServletResponse.SC_NOT_FOUND, "Resource not found");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String pathInfo = request.getPathInfo();
        if (pathInfo == null) pathInfo = "";

        switch (pathInfo.toLowerCase()) {
            case "/send-otp":
                handleSendOtp(request, response);
                break;
            case "/verify-otp":
                handleVerifyOtp(request, response);
                break;
            case "/register":
                handleRegister(request, response);
                break;
            case "/login":
                handleLogin(request, response);
                break;
            case "/logout":
                handleLogout(request, response);
                break;
            case "/forgot-password":
            case "/forgot-password/send-otp":
                handleForgotPasswordOtp(request, response);
                break;
            case "/forgot-password/verify-otp":
                handleVerifyForgotPasswordOtp(request, response);
                break;
            case "/forgot-password/reset":
            case "/reset-password":
                handleResetPassword(request, response);
                break;
            case "/change-password":
                handleChangePassword(request, response);
                break;
            case "/ws-token":
                handleWsToken(request, response);
                break;
            default:
                sendError(response, HttpServletResponse.SC_NOT_FOUND, "Unknown authentication endpoint: " + pathInfo);
                break;
        }
    }

    private void handleSendOtp(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Map<String, Object> body = readJsonBody(request);
        String email = (String) body.get("email");
        String ip = getClientIp(request);

        AuthResult result = authService.sendRegistrationOtp(email, ip);
        if (result.success) {
            Map<String, Object> resp = new HashMap<>(result.data);
            resp.put("success", true);
            resp.put("message", result.message);
            sendJson(response, HttpServletResponse.SC_OK, resp);
        } else {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, result.error);
        }
    }

    private void handleVerifyOtp(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Map<String, Object> body = readJsonBody(request);
        String email = (String) body.get("email");
        String otp = (String) body.get("otp");
        String purpose = (String) body.get("purpose");

        AuthResult result = authService.verifyOtp(email, otp, purpose != null ? purpose : "REGISTRATION");
        if (result.success) {
            Map<String, Object> resp = new HashMap<>(result.data);
            resp.put("success", true);
            resp.put("message", result.message);
            sendJson(response, HttpServletResponse.SC_OK, resp);
        } else {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, result.error);
        }
    }

    private void handleRegister(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        boolean isMultipart = request.getContentType() != null
                && request.getContentType().toLowerCase().startsWith("multipart/form-data");

        String fullName, email, phone, gender, dob, role, primaryInterest, licenseNo, password, confirmPassword, token;
        String state = null, district = null, city = null, area = null, pincode = null;
        String qualification = null, specialization = null, bio = null;
        int experienceYears = 0;
        Part counselorDoc = null;

        if (isMultipart) {
            fullName = request.getParameter("fullName");
            email = request.getParameter("email");
            phone = request.getParameter("phone");
            gender = request.getParameter("gender");
            dob = request.getParameter("dob");
            role = request.getParameter("role");
            primaryInterest = request.getParameter("primaryInterest");
            licenseNo = request.getParameter("licenseNo");
            password = request.getParameter("password");
            confirmPassword = request.getParameter("confirmPassword");
            token = request.getParameter("verificationToken");
            state = request.getParameter("state");
            district = request.getParameter("district");
            city = request.getParameter("city");
            area = request.getParameter("area");
            pincode = request.getParameter("pincode");
            qualification = request.getParameter("qualification");
            specialization = request.getParameter("specialization");
            bio = request.getParameter("bio");
            String expStr = request.getParameter("experienceYears");
            if (expStr != null && !expStr.trim().isEmpty()) {
                try { experienceYears = Math.max(0, Integer.parseInt(expStr.trim())); } catch (NumberFormatException ignored) {}
            }

            try {
                counselorDoc = request.getPart("counselorFile");
                if (counselorDoc == null) {
                    counselorDoc = request.getPart("document");
                }
            } catch (Exception ignored) {}
        } else {
            Map<String, Object> body = readJsonBody(request);
            fullName = (String) body.get("fullName");
            email = (String) body.get("email");
            phone = (String) body.get("phone");
            gender = (String) body.get("gender");
            dob = (String) body.get("dob");
            role = (String) body.get("role");
            primaryInterest = (String) body.get("primaryInterest");
            licenseNo = (String) body.get("licenseNo");
            password = (String) body.get("password");
            confirmPassword = (String) body.get("confirmPassword");
            token = (String) body.get("verificationToken");
            state = body.get("state") != null ? String.valueOf(body.get("state")) : null;
            district = body.get("district") != null ? String.valueOf(body.get("district")) : null;
            city = body.get("city") != null ? String.valueOf(body.get("city")) : null;
            area = body.get("area") != null ? String.valueOf(body.get("area")) : null;
            pincode = body.get("pincode") != null ? String.valueOf(body.get("pincode")) : null;
            qualification = body.get("qualification") != null ? String.valueOf(body.get("qualification")) : null;
            specialization = body.get("specialization") != null ? String.valueOf(body.get("specialization")) : null;
            bio = body.get("bio") != null ? String.valueOf(body.get("bio")) : null;
            Object expObj = body.get("experienceYears");
            if (expObj instanceof Number) {
                experienceYears = Math.max(0, ((Number) expObj).intValue());
            } else if (expObj != null) {
                try { experienceYears = Math.max(0, Integer.parseInt(String.valueOf(expObj).trim())); } catch (NumberFormatException ignored) {}
            }
        }

        String ip = getClientIp(request);

        AuthResult result = authService.registerUser(
            fullName, email, phone, gender, dob, role, primaryInterest, licenseNo,
            password, confirmPassword, token, ip, counselorDoc, getServletContext(),
            state, district, city, area, pincode, true,
            qualification, specialization, experienceYears, bio
        );

        if (result.success) {
            String regRole = result.data.get("role") != null ? String.valueOf(result.data.get("role")).toUpperCase() : "";
            if ("MEMBER".equals(regRole) && result.data.get("user_id") instanceof Number) {
                long uid = ((Number) result.data.get("user_id")).longValue();
                User registeredUser = userDAO.findById(uid);
                if (registeredUser != null && "ACTIVE".equalsIgnoreCase(registeredUser.getAccountStatus())) {
                    HttpSession newSession = com.restraintobsession.security.SessionUtil.regenerateSession(request);
                    com.restraintobsession.security.SessionUtil.setAuthenticatedUser(
                            newSession,
                            registeredUser.getUserId(),
                            registeredUser.getFullName(),
                            registeredUser.getEmail(),
                            registeredUser.getRole(),
                            registeredUser.getAccountStatus(),
                            null
                    );
                    newSession.setAttribute("mustChangePassword", false);
                }
            }
            Map<String, Object> resp = new HashMap<>(result.data);
            resp.put("success", true);
            resp.put("message", result.message);
            sendJson(response, HttpServletResponse.SC_CREATED, resp);
        } else {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, result.error);
        }
    }

    private void handleLogin(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Map<String, Object> body = readJsonBody(request);
        String email = (String) body.get("email");
        String password = (String) body.get("password");
        String ip = getClientIp(request);

        AuthResult result = authService.login(email, password, ip);
        if (result.success) {
            // Establish fresh, secure session with session fixation protection and ID rotation
            HttpSession newSession = com.restraintobsession.security.SessionUtil.regenerateSession(request);

            Map<String, Object> userData = (Map<String, Object>) result.data.get("user");
            long uid = ((Number) userData.get("id")).longValue();
            String uName = (String) userData.get("name");
            String uEmail = (String) userData.get("email");
            String uRole = ((String) userData.get("role")).toUpperCase();
            String uStatus = userData.get("accountStatus") != null
                    ? String.valueOf(userData.get("accountStatus")).toUpperCase()
                    : "ACTIVE";

            // Set canonical, unified, and legacy session attributes strictly from DB-verified result
            com.restraintobsession.security.SessionUtil.setAuthenticatedUser(
                    newSession, uid, uName, uEmail, uRole, uStatus, null
            );
            if ("MEMBER".equals(uRole)) {
                newSession.setAttribute("memberState", userData.get("state"));
                newSession.setAttribute("memberDistrict", userData.get("district"));
                newSession.setAttribute("memberCity", userData.get("city"));
                newSession.setAttribute("memberArea", userData.get("area"));
                newSession.setAttribute("memberPincode", userData.get("pincode"));
            }

            boolean mustChange = Boolean.TRUE.equals(result.data.get("must_change_password"));
            newSession.setAttribute("mustChangePassword", mustChange);

            Map<String, Object> resp = new HashMap<>(result.data);
            resp.put("success", true);
            resp.put("message", result.message);
            sendJson(response, HttpServletResponse.SC_OK, resp);
        } else {
            sendError(response, HttpServletResponse.SC_UNAUTHORIZED, result.error);
        }
    }

    private void handleSessionCheck(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        Long userId = com.restraintobsession.security.SessionUtil.getUserId(session);
        if (!com.restraintobsession.security.SessionUtil.isAuthenticated(session)
                || userId == null
                || !com.restraintobsession.security.SessionUtil.isSessionStillValid(session, userId)) {
            if (session != null) {
                com.restraintobsession.security.SessionUtil.invalidateSession(request, response);
            }
            Map<String, Object> res = new HashMap<>();
            res.put("authenticated", false);
            sendJson(response, HttpServletResponse.SC_OK, res);
            return;
        }

        User user = userDAO.findById(userId);

        if (user == null || !"ACTIVE".equalsIgnoreCase(user.getAccountStatus())
                || ("COUNSELOR".equalsIgnoreCase(user.getRole())
                    && user.getCounselorApprovalStatus() != null
                    && !"APPROVED".equalsIgnoreCase(user.getCounselorApprovalStatus()))) {
            com.restraintobsession.security.SessionUtil.invalidateSession(request, response);
            Map<String, Object> res = new HashMap<>();
            res.put("authenticated", false);
            sendJson(response, HttpServletResponse.SC_OK, res);
            return;
        }

        Map<String, Object> userData = new HashMap<>();
        userData.put("id", user.getUserId());
        userData.put("userId", user.getUserId());
        userData.put("name", user.getFullName());
        userData.put("fullName", user.getFullName());
        userData.put("email", user.getEmail());
        userData.put("phone", user.getPhone() != null ? user.getPhone() : "");
        userData.put("role", user.getRole().toLowerCase());
        userData.put("status", user.getAccountStatus());
        userData.put("accountStatus", user.getAccountStatus());
        userData.put("authenticated", true);
        userData.put("mustChangePassword", user.isMustChangePassword());

        // Attach profile photo if exists
        try {
            if ("COUNSELOR".equalsIgnoreCase(user.getRole())) {
                com.restraintobsession.dao.CounselorProfileDAO cpDao = new com.restraintobsession.dao.CounselorProfileDAO();
                com.restraintobsession.model.CounselorProfile cp = cpDao.getByUserId(userId);
                if (cp != null && cp.getProfileImage() != null) {
                    userData.put("profilePhoto", cp.getProfileImage());
                    userData.put("profileImage", cp.getProfileImage());
                }
            } else {
                com.restraintobsession.dao.MemberProfileDAO mpDao = new com.restraintobsession.dao.MemberProfileDAO();
                com.restraintobsession.model.MemberProfile mp = mpDao.getByUserId(userId);
                if (mp != null) {
                    if (mp.getProfileImage() != null) {
                        userData.put("profilePhoto", mp.getProfileImage());
                        userData.put("profileImage", mp.getProfileImage());
                    }
                    userData.put("state", mp.getState() != null ? mp.getState() : "");
                    userData.put("district", mp.getDistrict() != null ? mp.getDistrict() : "");
                    userData.put("city", mp.getCity() != null ? mp.getCity() : "");
                    userData.put("area", mp.getArea() != null ? mp.getArea() : "");
                    userData.put("pincode", mp.getPincode() != null ? mp.getPincode() : "");
                }
            }
        } catch (Exception ignored) {}

        Map<String, Object> res = new HashMap<>();
        res.put("authenticated", true);
        res.put("user", userData);
        sendJson(response, HttpServletResponse.SC_OK, res);
    }

    private void handleLogout(HttpServletRequest request, HttpServletResponse response) throws IOException {
        com.restraintobsession.security.SessionUtil.invalidateSession(request, response);
        sendSuccess(response, "Logged out successfully", null);
    }

    private void handleForgotPasswordOtp(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Map<String, Object> body = readJsonBody(request);
        String email = body.get("email") != null ? String.valueOf(body.get("email")) : null;
        String role = body.get("role") != null ? String.valueOf(body.get("role")) : null;
        String ip = getClientIp(request);

        AuthResult result = authService.initiateForgotPasswordOtp(email, role, ip);
        sendAuthResult(response, result);
    }

    private void handleVerifyForgotPasswordOtp(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Map<String, Object> body = readJsonBody(request);
        String email = body.get("email") != null ? String.valueOf(body.get("email")) : null;
        String role = body.get("role") != null ? String.valueOf(body.get("role")) : null;
        String otp = body.get("otp") != null ? String.valueOf(body.get("otp")) : null;
        String ip = getClientIp(request);

        AuthResult result = authService.verifyForgotPasswordOtp(email, role, otp, ip);
        if (result.success) {
            HttpSession session = request.getSession(true);
            session.setAttribute("fpVerifiedEmail", email != null ? email.trim().toLowerCase() : null);
            session.setAttribute("fpVerifiedRole", role != null ? role.trim().toUpperCase() : null);
            session.setAttribute("fpResetToken", result.data.get("reset_token"));
        }
        sendAuthResult(response, result);
    }

    private void handleResetPassword(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Map<String, Object> body = readJsonBody(request);
        String email = body.get("email") != null ? String.valueOf(body.get("email")) : null;
        String role = body.get("role") != null ? String.valueOf(body.get("role")) : null;
        String resetToken = body.get("resetToken") != null ? String.valueOf(body.get("resetToken")) : null;
        String legacyToken = body.get("token") != null ? String.valueOf(body.get("token")) : null;
        String newPassword = body.get("newPassword") != null ? String.valueOf(body.get("newPassword")) : null;
        String confirmPassword = body.get("confirmPassword") != null ? String.valueOf(body.get("confirmPassword")) : null;
        String ip = getClientIp(request);
        String baseUrl = getAppBaseUrl(request);

        if ("ADMIN".equalsIgnoreCase(role != null ? role.trim() : "")) {
            sendError(response, HttpServletResponse.SC_FORBIDDEN, "Password recovery is not permitted for Admin accounts.");
            return;
        }

        HttpSession session = request.getSession(false);
        if ((resetToken == null || resetToken.trim().isEmpty()) && session != null) {
            Object sessToken = session.getAttribute("fpResetToken");
            if (sessToken != null) resetToken = String.valueOf(sessToken);
            if ((email == null || email.trim().isEmpty()) && session.getAttribute("fpVerifiedEmail") != null) {
                email = String.valueOf(session.getAttribute("fpVerifiedEmail"));
            }
            if ((role == null || role.trim().isEmpty()) && session.getAttribute("fpVerifiedRole") != null) {
                role = String.valueOf(session.getAttribute("fpVerifiedRole"));
            }
        }

        AuthResult result;
        if (email != null && role != null && resetToken != null && !resetToken.trim().isEmpty()) {
            result = authService.completeForgotPasswordReset(email, role, resetToken, newPassword, confirmPassword, ip, baseUrl);
            if (result.success && session != null) {
                session.removeAttribute("fpVerifiedEmail");
                session.removeAttribute("fpVerifiedRole");
                session.removeAttribute("fpResetToken");
            }
        } else if (legacyToken != null && !legacyToken.trim().isEmpty()) {
            result = authService.resetPassword(legacyToken, newPassword, confirmPassword, ip);
        } else {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "OTP verification is required before resetting your password.");
            return;
        }

        sendAuthResult(response, result);
    }

    private void sendAuthResult(HttpServletResponse response, AuthResult result) throws IOException {
        if (result.success) {
            Map<String, Object> resp = new HashMap<>(result.data);
            resp.put("success", true);
            resp.put("message", result.message);
            sendJson(response, HttpServletResponse.SC_OK, resp);
        } else {
            int status = HttpServletResponse.SC_BAD_REQUEST;
            Object customStatus = result.data.get("http_status");
            if (customStatus instanceof Number) {
                status = ((Number) customStatus).intValue();
            }
            sendError(response, status, result.error);
        }
    }

    private void handleChangePassword(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        Long userId = com.restraintobsession.security.SessionUtil.getUserId(session);
        if (userId == null) {
            sendError(response, HttpServletResponse.SC_UNAUTHORIZED, "Please sign in to change your password.");
            return;
        }

        Map<String, Object> body = readJsonBody(request);
        String currentPassword = (String) body.get("currentPassword");
        String newPassword = (String) body.get("newPassword");
        String confirmPassword = (String) body.get("confirmPassword");
        String ip = getClientIp(request);

        AuthResult result = authService.changePassword(userId, currentPassword, newPassword, confirmPassword, ip);
        if (result.success) {
            com.restraintobsession.security.SessionUtil.refreshSessionAuthTime(session);
            Map<String, Object> resp = new HashMap<>(result.data);
            resp.put("success", true);
            resp.put("message", result.message);
            sendJson(response, HttpServletResponse.SC_OK, resp);
        } else {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, result.error);
        }
    }

    private void handleWsToken(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        Long userId = com.restraintobsession.security.SessionUtil.getUserId(session);
        if (!com.restraintobsession.security.SessionUtil.isAuthenticated(session)
                || userId == null
                || !com.restraintobsession.security.SessionUtil.isSessionStillValid(session, userId)) {
            sendError(response, HttpServletResponse.SC_UNAUTHORIZED, "Authentication required for WebSocket token.");
            return;
        }
        String role = com.restraintobsession.security.SessionUtil.getUserRole(session);
        String name = com.restraintobsession.security.SessionUtil.getUserName(session);
        String email = com.restraintobsession.security.SessionUtil.getUserEmail(session);
        String token = com.restraintobsession.websocket.WsTokenUtil.issueTicket(userId, role, name, email);
        Map<String, Object> data = new HashMap<>();
        data.put("wsToken", token);
        data.put("expiresInSeconds", 60);
        sendSuccess(response, "WebSocket token issued", data);
    }
}
