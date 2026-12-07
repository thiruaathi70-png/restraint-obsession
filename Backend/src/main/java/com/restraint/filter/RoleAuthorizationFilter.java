package com.restraint.filter;

import com.restraint.dao.CounselorProfileDAO;
import com.restraint.model.CounselorProfile;
import com.restraint.model.User;
import com.restraintobsession.security.SessionUtil;
import java.io.IOException;
import javax.servlet.*;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

public class RoleAuthorizationFilter implements Filter {

    private CounselorProfileDAO counselorDAO;

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        counselorDAO = new CounselorProfileDAO();
    }

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;

        HttpSession session = request.getSession(false);
        Long userId = SessionUtil.getUserId(session);
        String role = SessionUtil.getUserRole(session);

        if (userId == null || role == null || !SessionUtil.isAuthenticated(session)
                || !SessionUtil.isSessionStillValid(session, userId)) {
            SessionUtil.invalidateSession(request, response);
            response.sendRedirect(request.getContextPath() + "/login.html?msg=auth_required");
            return;
        }

        String uri = request.getRequestURI();
        String contextPath = request.getContextPath();
        String path = uri.substring(contextPath.length()).toLowerCase();

        if (path.startsWith("/admin")) {
            if (!SessionUtil.ROLE_ADMIN.equals(role)) {
                String msg = "Access denied: You are signed in as " + role + " and cannot access Admin pages.";
                session.setAttribute("ERROR_MSG", msg);
                response.sendRedirect(SessionUtil.getPortalRedirectUrl(contextPath, role, msg));
                return;
            }
        } else if (path.startsWith("/counselor")) {
            if (!SessionUtil.ROLE_COUNSELOR.equals(role)) {
                String msg = "Access denied: You are signed in as " + role + " and cannot access Counselor pages.";
                session.setAttribute("ERROR_MSG", msg);
                response.sendRedirect(SessionUtil.getPortalRedirectUrl(contextPath, role, msg));
                return;
            }
            // Check approval status in database
            CounselorProfile cp = counselorDAO.findByUserId(userId.intValue());
            if (cp == null || !cp.isApproved()) {
                response.sendRedirect(contextPath + "/counselor-pending");
                return;
            }
        } else if (path.startsWith("/member")) {
            if (!SessionUtil.ROLE_MEMBER.equals(role)) {
                String msg = "Access denied: You are signed in as " + role + " and cannot access Member pages.";
                session.setAttribute("ERROR_MSG", msg);
                response.sendRedirect(SessionUtil.getPortalRedirectUrl(contextPath, role, msg));
                return;
            }
        }

        chain.doFilter(req, res);
    }

    @Override
    public void destroy() {}
}
