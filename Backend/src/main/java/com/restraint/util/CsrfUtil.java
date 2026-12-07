package com.restraint.util;

import java.security.SecureRandom;
import java.util.Base64;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

/**
 * Utility for CSRF token generation and verification.
 */
public class CsrfUtil {

    private static final String CSRF_TOKEN_SESSION_ATTR = "CSRF_TOKEN";
    private static final String CSRF_TOKEN_PARAM = "csrf_token";
    private static final SecureRandom RANDOM = new SecureRandom();

    /**
     * Retrieves or generates a CSRF token for the current session.
     */
    public static String getToken(HttpSession session) {
        if (session == null) return "";
        synchronized (session) {
            String token = (String) session.getAttribute(CSRF_TOKEN_SESSION_ATTR);
            if (token == null || token.isEmpty()) {
                byte[] bytes = new byte[32];
                RANDOM.nextBytes(bytes);
                token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
                session.setAttribute(CSRF_TOKEN_SESSION_ATTR, token);
            }
            return token;
        }
    }

    /**
     * Validates the CSRF token in the request against the session token.
     */
    public static boolean isValidToken(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) return false;

        String sessionToken = (String) session.getAttribute(CSRF_TOKEN_SESSION_ATTR);
        if (sessionToken == null || sessionToken.isEmpty()) return false;

        String requestToken = request.getParameter(CSRF_TOKEN_PARAM);
        if (requestToken == null || requestToken.isEmpty()) {
            requestToken = request.getHeader("X-CSRF-Token");
        }

        return sessionToken.equals(requestToken);
    }
}
