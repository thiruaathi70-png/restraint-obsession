package com.restraintobsession.controller;

import com.restraintobsession.util.JsonUtil;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

public abstract class BaseServlet extends HttpServlet {

    protected Map<String, Object> readJsonBody(HttpServletRequest request) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = request.getReader()) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
        }
        return JsonUtil.parseJsonObject(sb.toString());
    }

    protected void sendJson(HttpServletResponse response, int statusCode, Object data) throws IOException {
        response.setStatus(statusCode);
        response.setContentType("application/json;charset=UTF-8");
        response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        response.setHeader("Pragma", "no-cache");
        response.setDateHeader("Expires", 0);

        String json = (data instanceof String) ? (String) data : JsonUtil.toJson(data);
        response.getWriter().write(json);
        response.getWriter().flush();
    }

    protected void sendSuccess(HttpServletResponse response, String message, Object payload) throws IOException {
        Map<String, Object> map = new HashMap<>();
        map.put("success", true);
        map.put("message", message != null ? message : "Operation completed successfully");
        if (payload != null) {
            map.put("data", payload);
        }
        sendJson(response, HttpServletResponse.SC_OK, map);
    }

    protected void sendError(HttpServletResponse response, int statusCode, String message) throws IOException {
        Map<String, Object> map = new HashMap<>();
        map.put("success", false);
        map.put("message", message != null ? message : "An error occurred");
        map.put("error", message);
        sendJson(response, statusCode, map);
    }

    protected String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }

    protected Long getSessionUserId(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (!com.restraintobsession.security.SessionUtil.isAuthenticated(session)) {
            return null;
        }
        return com.restraintobsession.security.SessionUtil.getUserId(session);
    }

    protected String getSessionUserRole(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (!com.restraintobsession.security.SessionUtil.isAuthenticated(session)) {
            return null;
        }
        return com.restraintobsession.security.SessionUtil.getUserRole(session);
    }

    /**
     * Strictly verifies authenticated session and role authorization for protected APIs.
     */
    protected boolean checkSessionRole(HttpServletRequest request, HttpServletResponse response, String... allowedRoles) throws IOException {
        HttpSession session = request.getSession(false);
        Long userId = getSessionUserId(request);
        String role = getSessionUserRole(request);
        if (userId == null || role == null
                || !com.restraintobsession.security.SessionUtil.isSessionStillValid(session, userId)) {
            if (session != null) {
                com.restraintobsession.security.SessionUtil.invalidateSession(request, response);
            }
            sendError(response, HttpServletResponse.SC_UNAUTHORIZED, "Authentication required. Please sign in to continue.");
            return false;
        }
        for (String allowed : allowedRoles) {
            if (allowed.equalsIgnoreCase(role)) {
                return true;
            }
        }
        sendError(response, HttpServletResponse.SC_FORBIDDEN, "Access denied. Insufficient permissions for this portal.");
        return false;
    }

    protected String getAppBaseUrl(HttpServletRequest request) {
        String configured = com.restraintobsession.config.DBConfig.getAppBaseUrl();
        if (configured != null && !configured.trim().isEmpty()) {
            String trimmed = configured.trim();
            return trimmed.endsWith("/") ? trimmed.substring(0, trimmed.length() - 1) : trimmed;
        }

        String forwardedProto = request.getHeader("X-Forwarded-Proto");
        String forwardedHost = request.getHeader("X-Forwarded-Host");
        String scheme = (forwardedProto != null && !forwardedProto.trim().isEmpty())
                ? forwardedProto.split(",")[0].trim()
                : request.getScheme();
        String host = (forwardedHost != null && !forwardedHost.trim().isEmpty())
                ? forwardedHost.split(",")[0].trim()
                : request.getServerName();
        int serverPort = request.getServerPort();
        String contextPath = request.getContextPath();

        StringBuilder sb = new StringBuilder();
        sb.append(scheme).append("://").append(host);
        if (forwardedHost == null || forwardedHost.trim().isEmpty()) {
            if (("http".equalsIgnoreCase(scheme) && serverPort != 80)
                    || ("https".equalsIgnoreCase(scheme) && serverPort != 443)) {
                sb.append(":").append(serverPort);
            }
        }
        sb.append(contextPath != null ? contextPath : "");
        return sb.toString();
    }
}
