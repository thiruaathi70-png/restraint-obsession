package com.restraintobsession.websocket;

import javax.servlet.http.HttpSession;
import javax.websocket.HandshakeResponse;
import javax.websocket.server.HandshakeRequest;
import javax.websocket.server.ServerEndpointConfig;

/**
 * WebSocket Handshake Configurator for JSR 356 endpoints.
 * Securely extracts authenticated identity from the HTTP session during handshake
 * and copies verified identity attributes into the ServerEndpointConfig user properties.
 */
public class WsHttpSessionConfigurator extends ServerEndpointConfig.Configurator {

    public static final String HTTP_SESSION_KEY = "WS_HTTP_SESSION";
    public static final String USER_ID_KEY = "WS_USER_ID";
    public static final String USER_ROLE_KEY = "WS_USER_ROLE";
    public static final String USER_NAME_KEY = "WS_USER_NAME";
    public static final String USER_EMAIL_KEY = "WS_USER_EMAIL";

    @Override
    public void modifyHandshake(ServerEndpointConfig sec, HandshakeRequest request, HandshakeResponse response) {
        // GlassFish/Tyrus reuses ServerEndpointConfig.getUserProperties() across handshakes:
        // always clear previous connection identity keys first so unauthenticated/other clients never inherit stale state.
        java.util.Map<String, Object> props = sec.getUserProperties();
        props.remove(HTTP_SESSION_KEY);
        props.remove(USER_ID_KEY);
        props.remove(USER_ROLE_KEY);
        props.remove(USER_NAME_KEY);
        props.remove(USER_EMAIL_KEY);

        HttpSession httpSession = (HttpSession) request.getHttpSession();
        if (httpSession != null && com.restraintobsession.security.SessionUtil.isAuthenticated(httpSession)) {
            Long userId = com.restraintobsession.security.SessionUtil.getUserId(httpSession);
            if (userId != null && com.restraintobsession.security.SessionUtil.isSessionStillValid(httpSession, userId)) {
                sec.getUserProperties().put(HTTP_SESSION_KEY, httpSession);
                String userRole = com.restraintobsession.security.SessionUtil.getUserRole(httpSession);
                String userName = com.restraintobsession.security.SessionUtil.getUserName(httpSession);
                String userEmail = com.restraintobsession.security.SessionUtil.getUserEmail(httpSession);

                sec.getUserProperties().put(USER_ID_KEY, userId);
                if (userRole != null) {
                    sec.getUserProperties().put(USER_ROLE_KEY, userRole);
                }
                if (userName != null) {
                    sec.getUserProperties().put(USER_NAME_KEY, userName);
                }
                if (userEmail != null) {
                    sec.getUserProperties().put(USER_EMAIL_KEY, userEmail);
                }
            }
        }
    }
}
