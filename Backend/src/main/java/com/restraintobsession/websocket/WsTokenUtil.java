package com.restraintobsession.websocket;

import com.restraintobsession.dao.UserDAO;
import com.restraintobsession.model.User;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Short-lived, single-use WebSocket handshake ticket manager.
 * Allows authenticated cross-origin frontend sessions (e.g. Vercel -> Render)
 * to authenticate WebSocket connections without exposing permanent session IDs or credentials.
 */
public final class WsTokenUtil {

    private static final long TICKET_TTL_MS = 60_000L; // 60 seconds
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final ConcurrentHashMap<String, WsTicket> TICKETS = new ConcurrentHashMap<>();

    public static final class WsTicket {
        public final long userId;
        public final String role;
        public final String name;
        public final String email;
        public final long issuedAt;
        public final long expiresAt;

        WsTicket(long userId, String role, String name, String email, long issuedAt, long expiresAt) {
            this.userId = userId;
            this.role = role;
            this.name = name;
            this.email = email;
            this.issuedAt = issuedAt;
            this.expiresAt = expiresAt;
        }
    }

    private WsTokenUtil() {}

    public static String issueTicket(long userId, String role, String name, String email) {
        purgeExpired();
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        long now = System.currentTimeMillis();
        TICKETS.put(token, new WsTicket(userId, role, name, email, now, now + TICKET_TTL_MS));
        return token;
    }

    /**
     * Atomically consumes and validates a single-use WebSocket ticket against live user state.
     */
    public static WsTicket consumeTicket(String token) {
        if (token == null || token.trim().isEmpty()) {
            return null;
        }
        WsTicket ticket = TICKETS.remove(token.trim());
        if (ticket == null || System.currentTimeMillis() > ticket.expiresAt) {
            return null;
        }
        try {
            User user = new UserDAO().findById(ticket.userId);
            if (user == null || !"ACTIVE".equalsIgnoreCase(user.getAccountStatus())) {
                return null;
            }
            if (ticket.role != null && user.getRole() != null && !ticket.role.equalsIgnoreCase(user.getRole())) {
                return null;
            }
            if (user.getPasswordChangedAt() != null && user.getPasswordChangedAt().getTime() > (ticket.issuedAt + 1000L)) {
                return null;
            }
            if ("COUNSELOR".equalsIgnoreCase(user.getRole())
                    && user.getCounselorApprovalStatus() != null
                    && !"APPROVED".equalsIgnoreCase(user.getCounselorApprovalStatus())) {
                return null;
            }
            return ticket;
        } catch (Exception e) {
            return null;
        }
    }

    private static void purgeExpired() {
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<String, WsTicket>> it = TICKETS.entrySet().iterator();
        while (it.hasNext()) {
            if (it.next().getValue().expiresAt < now) {
                it.remove();
            }
        }
    }
}
