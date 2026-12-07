package com.restraint.filter;

import com.restraint.model.User;
import com.restraintobsession.security.SessionUtil;
import java.io.IOException;
import javax.servlet.*;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

public class AuthenticationFilter implements Filter {

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {}

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;

        HttpSession session = request.getSession(false);
        Long userId = SessionUtil.getUserId(session);

        if (userId != null && (!SessionUtil.isAuthenticated(session)
                || !SessionUtil.isSessionStillValid(session, userId))) {
            SessionUtil.invalidateSession(request, response);
            userId = null;
        }

        if (userId == null) {
            String contextPath = request.getContextPath();
            response.sendRedirect(contextPath + "/login.html?msg=auth_required");
            return;
        }

        Object userObj = (session != null) ? session.getAttribute(SessionUtil.ATTR_USER_OBJ) : null;
        if (userObj == null && session != null) {
            userObj = session.getAttribute(SessionUtil.LEGACY_USER_OBJ);
        }

        if (userObj instanceof User && ((User) userObj).isBlocked()) {
            SessionUtil.invalidateSession(request, response);
            response.sendRedirect(request.getContextPath() + "/login?error=blocked");
            return;
        }

        chain.doFilter(req, res);
    }

    @Override
    public void destroy() {}
}
