package com.restraintobsession.security;

import java.io.IOException;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpServletResponseWrapper;

/**
 * Central CORS & Cross-Site Cookie Compatibility Filter.
 * Allows Vercel frontend origins and local dev origins to invoke Render backend APIs
 * with credentials, handles OPTIONS preflights, and enforces SameSite=None; Secure
 * on cross-site HTTPS session cookies.
 */
public class CorsFilter implements Filter {

    private static final Set<String> EXACT_ALLOWED_ORIGINS = new HashSet<>(Arrays.asList(
            "https://restraint-obsession.vercel.app",
            "https://restraint-obsession.onrender.com"
    ));

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        String extra = System.getenv("CORS_ALLOWED_ORIGINS");
        if (extra != null && !extra.trim().isEmpty()) {
            for (String origin : extra.split(",")) {
                String clean = origin.trim();
                if (!clean.isEmpty()) {
                    EXACT_ALLOWED_ORIGINS.add(clean);
                }
            }
        }
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;

        String origin = req.getHeader("Origin");
        boolean allowed = isAllowedOrigin(origin);

        if (allowed) {
            res.setHeader("Access-Control-Allow-Origin", origin);
            res.setHeader("Vary", "Origin");
            res.setHeader("Access-Control-Allow-Credentials", "true");
            res.setHeader("Access-Control-Allow-Methods", "GET, POST, PUT, PATCH, DELETE, OPTIONS");
            res.setHeader("Access-Control-Allow-Headers", "Content-Type, Authorization, X-Requested-With, Accept, Origin");
            res.setHeader("Access-Control-Max-Age", "86400");
        }

        if ("OPTIONS".equalsIgnoreCase(req.getMethod())) {
            if (allowed || origin == null) {
                res.setStatus(HttpServletResponse.SC_NO_CONTENT);
            } else {
                res.setStatus(HttpServletResponse.SC_FORBIDDEN);
            }
            return;
        }

        boolean isHttps = req.isSecure()
                || "https".equalsIgnoreCase(req.getHeader("X-Forwarded-Proto"));

        if (allowed && isHttps && isCrossSiteOrigin(req, origin)) {
            chain.doFilter(request, new SameSiteCookieResponseWrapper(res));
        } else {
            chain.doFilter(request, response);
        }
    }

    public static boolean isAllowedOrigin(String origin) {
        if (origin == null || origin.trim().isEmpty()) {
            return false;
        }
        String o = origin.trim();
        if (EXACT_ALLOWED_ORIGINS.contains(o)) {
            return true;
        }
        String lower = o.toLowerCase();
        if (lower.startsWith("https://restraint-obsession-") && lower.endsWith(".vercel.app")) {
            return true;
        }
        if (lower.startsWith("http://localhost:") || lower.equals("http://localhost")
                || lower.startsWith("http://127.0.0.1:") || lower.equals("http://127.0.0.1")) {
            return true;
        }
        return false;
    }

    private boolean isCrossSiteOrigin(HttpServletRequest req, String origin) {
        if (origin == null) return false;
        String host = req.getHeader("Host");
        if (host == null || host.isEmpty()) {
            host = req.getServerName();
        }
        return !origin.toLowerCase().contains("://" + host.toLowerCase());
    }

    @Override
    public void destroy() {}

    /**
     * Ensures Set-Cookie headers for JSESSIONID include SameSite=None; Secure on cross-site HTTPS responses.
     */
    private static class SameSiteCookieResponseWrapper extends HttpServletResponseWrapper {

        SameSiteCookieResponseWrapper(HttpServletResponse response) {
            super(response);
        }

        @Override
        public void addHeader(String name, String value) {
            if ("Set-Cookie".equalsIgnoreCase(name)) {
                super.addHeader(name, enforceSameSiteNone(value));
            } else {
                super.addHeader(name, value);
            }
        }

        @Override
        public void setHeader(String name, String value) {
            if ("Set-Cookie".equalsIgnoreCase(name)) {
                super.setHeader(name, enforceSameSiteNone(value));
            } else {
                super.setHeader(name, value);
            }
        }

        private String enforceSameSiteNone(String cookieHeader) {
            if (cookieHeader == null || !cookieHeader.startsWith("JSESSIONID=")) {
                return cookieHeader;
            }
            String lower = cookieHeader.toLowerCase();
            String updated = cookieHeader;
            if (!lower.contains("; secure")) {
                updated += "; Secure";
            }
            if (!lower.contains("samesite=")) {
                updated += "; SameSite=None";
            }
            return updated;
        }

        @Override
        public void flushBuffer() throws IOException {
            Collection<String> headers = getHeaders("Set-Cookie");
            if (headers != null && !headers.isEmpty()) {
                boolean needsRewrite = false;
                for (String h : headers) {
                    if (h.startsWith("JSESSIONID=") && !h.toLowerCase().contains("samesite=")) {
                        needsRewrite = true;
                        break;
                    }
                }
                if (needsRewrite) {
                    boolean first = true;
                    for (String h : headers) {
                        String fixed = enforceSameSiteNone(h);
                        if (first) {
                            super.setHeader("Set-Cookie", fixed);
                            first = false;
                        } else {
                            super.addHeader("Set-Cookie", fixed);
                        }
                    }
                }
            }
            super.flushBuffer();
        }
    }
}
