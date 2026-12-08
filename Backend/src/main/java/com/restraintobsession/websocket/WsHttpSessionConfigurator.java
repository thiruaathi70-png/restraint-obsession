package com.restraintobsession.websocket;

import com.restraintobsession.security.CorsFilter;
import java.util.List;
import java.util.Map;
import javax.servlet.http.HttpSession;
import javax.websocket.HandshakeResponse;
import javax.websocket.server.HandshakeRequest;
import javax.websocket.server.ServerEndpointConfig;

/**
 * WebSocket Handshake Configurator for JSR 356 endpoints.
 * Securely extracts authenticated identity from the HTTP session (or a short-lived single-use wsToken)
 * during handshake and copies verified identity attributes into ServerEndpointConfig user properties.
 */
public class WsHttpSessionConfigurator extends ServerEndpointConfig.Configurator {

    public static final String HTTP_SESSION_KEY = "WS_HTTP_SESSION";
    public static final String USER_ID_KEY = "WS_USER_ID";
    public static final String USER_ROLE_KEY = "WS_USER_ROLE";
    public static final String USER_NAME_KEY = "WS_USER_NAME";
    public static final String USER_EMAIL_KEY = "WS_USER_EMAIL";

    @Override
    public boolean checkOrigin(String originHeaderValue) {
        if (originHeaderValue == null || originHeaderValue.trim().isEmpty()) {
            return true;
        }
        return CorsFilter.isAllowedOrigin(originHeaderValue);
    }

    @Override
    public void modifyHandshake(ServerEndpointConfig sec, HandshakeRequest request, HandshakeResponse response) {
        // GlassFish/Tyrus reuses ServerEndpointConfig.getUserProperties() across handshakes:
        // always clear previous connection identity keys first so unauthenticated/other clients never inherit stale state.
        Map<String, Object> props = sec.getUserProperties();
        props.remove(HTTP_SESSION_KEY);
        props.remove(USER_ID_KEY);
        props.remove(USER_ROLE_KEY);
        props.remove(USER_NAME_KEY);
        props.remove(USER_EMAIL_KEY);

        HttpSession httpSession = (HttpSession) request.getHttpSession();
        if (httpSession != null && com.restraintobsession.security.SessionUtil.isAuthenticated(httpSession)) {
            Long userId = com.restraintobsession.security.SessionUtil.getUserId(httpSession);
            if (userId != null && com.restraintobsession.security.SessionUtil.isSessionStillValid(httpSession, userId)) {
                props.put(HTTP_SESSION_KEY, httpSession);
                String userRole = com.restraintobsession.security.SessionUtil.getUserRole(httpSession);
                String userName = com.restraintobsession.security.SessionUtil.getUserName(httpSession);
                String userEmail = com.restraintobsession.security.SessionUtil.getUserEmail(httpSession);

                props.put(USER_ID_KEY, userId);
                if (userRole != null) props.put(USER_ROLE_KEY, userRole);
                if (userName != null) props.put(USER_NAME_KEY, userName);
                if (userEmail != null) props.put(USER_EMAIL_KEY, userEmail);
                return;
            }
        }

        // Cross-origin fallback: single-use short-lived WebSocket auth ticket
        Map<String, List<String>> params = request.getParameterMap();
        if (params != null && params.containsKey("wsToken")) {
            List<String> vals = params.get("wsToken");
            if (vals != null && !vals.isEmpty()) {
                WsTokenUtil.WsTicket ticket = WsTokenUtil.consumeTicket(vals.get(0));
                if (ticket != null) {
                    props.put(USER_ID_KEY, ticket.userId);
                    if (ticket.role != null) props.put(USER_ROLE_KEY, ticket.role);
                    if (ticket.name != null) props.put(USER_NAME_KEY, ticket.name);
                    if (ticket.email != null) props.put(USER_EMAIL_KEY, ticket.email);
                }
            }
        }
    }
}
