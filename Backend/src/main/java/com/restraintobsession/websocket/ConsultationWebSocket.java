package com.restraintobsession.websocket;

import com.restraintobsession.dao.CounselingRequestDAO;
import com.restraintobsession.model.CounselingRequest;
import com.restraintobsession.util.JsonUtil;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.websocket.*;
import javax.websocket.server.ServerEndpoint;

/**
 * Enterprise Secure Clinical WebSocket Endpoint for Real-Time Consultation Signaling, Chat, and Session Updates.
 * Enforces server-side authentication via WsHttpSessionConfigurator.
 * Rejects client-supplied identities and validates room ownership/acceptance status against MySQL.
 */
@ServerEndpoint(value = "/ws/consultation", configurator = WsHttpSessionConfigurator.class)
public class ConsultationWebSocket {

    private static final Logger LOGGER = Logger.getLogger(ConsultationWebSocket.class.getName());
    private static final CounselingRequestDAO REQUEST_DAO = new CounselingRequestDAO();

    // Active sessions mapped by verified user ID
    private static final Map<Long, Set<Session>> USER_SESSIONS = new ConcurrentHashMap<>();

    // Active sessions mapped by verified room ID
    private static final Map<String, Set<Session>> ROOM_SESSIONS = new ConcurrentHashMap<>();

    // Reverse lookup maps
    private static final Map<Session, Long> SESSION_USERS = new ConcurrentHashMap<>();
    private static final Map<Session, String> SESSION_ROOMS = new ConcurrentHashMap<>();

    @OnOpen
    public void onOpen(Session session, EndpointConfig config) {
        Map<String, Object> props = config.getUserProperties();
        Long userId = (Long) props.get(WsHttpSessionConfigurator.USER_ID_KEY);
        String userRole = (String) props.get(WsHttpSessionConfigurator.USER_ROLE_KEY);
        String userName = (String) props.get(WsHttpSessionConfigurator.USER_NAME_KEY);
        String userEmail = (String) props.get(WsHttpSessionConfigurator.USER_EMAIL_KEY);

        if (userId == null || userRole == null) {
            LOGGER.warning("ConsultationWebSocket: Unauthenticated connection rejected: " + session.getId());
            try {
                session.close(new CloseReason(CloseReason.CloseCodes.VIOLATED_POLICY, "Authentication required. Please log in."));
            } catch (IOException ignored) {}
            return;
        }

        session.getUserProperties().put("authUserId", userId);
        session.getUserProperties().put("authUserRole", userRole);
        session.getUserProperties().put("authUserName", userName != null ? userName : "User");
        session.getUserProperties().put("authUserEmail", userEmail != null ? userEmail : "");

        SESSION_USERS.put(session, userId);
        USER_SESSIONS.computeIfAbsent(userId, k -> Collections.newSetFromMap(new ConcurrentHashMap<>())).add(session);

        LOGGER.info("ConsultationWebSocket connected: user=" + userId + ", role=" + userRole + ", session=" + session.getId());
    }

    @OnMessage
    public void onMessage(String message, Session session) {
        if (message == null || message.trim().isEmpty()) return;

        Long authUserId = (Long) session.getUserProperties().get("authUserId");
        String authUserRole = (String) session.getUserProperties().get("authUserRole");
        String authUserName = (String) session.getUserProperties().get("authUserName");

        if (authUserId == null || authUserRole == null) {
            LOGGER.warning("ConsultationWebSocket: Dropping message from unauthenticated session " + session.getId());
            try {
                session.close(new CloseReason(CloseReason.CloseCodes.VIOLATED_POLICY, "Authentication required"));
            } catch (IOException ignored) {}
            return;
        }

        try {
            Map<String, Object> data = JsonUtil.parseJsonObject(message);
            if (data == null) return;

            String type = (String) data.get("type");
            if (type == null) type = (String) data.get("action");
            if (type == null) return;

            if ("IDENTIFY".equalsIgnoreCase(type) || "PING".equalsIgnoreCase(type)) {
                Map<String, Object> ack = new HashMap<>();
                ack.put("type", "IDENTIFY_ACK");
                ack.put("status", "CONNECTED");
                ack.put("userId", authUserId);
                ack.put("role", authUserRole);
                ack.put("name", authUserName);
                ack.put("timestamp", System.currentTimeMillis());
                sendDirect(session, JsonUtil.toJson(ack));

            } else if ("JOIN_ROOM".equalsIgnoreCase(type)) {
                handleJoinRoom(data, session, authUserId, authUserRole, authUserName);

            } else if ("SIGNAL".equalsIgnoreCase(type)) {
                handleSignal(data, session, authUserId, authUserRole, authUserName, message);

            } else if ("CHAT_MESSAGE".equalsIgnoreCase(type)) {
                handleChatMessage(data, session, authUserId, authUserRole, authUserName);

            } else if ("SESSION_CONTROL".equalsIgnoreCase(type)) {
                handleSessionControl(data, session, authUserId, authUserRole, authUserName, message);

            } else if ("LEAVE_ROOM".equalsIgnoreCase(type)) {
                leaveCurrentRoom(session, authUserId, authUserName);
            }

        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Error processing consultation WebSocket message", e);
        }
    }

    private void handleJoinRoom(Map<String, Object> data, Session session,
                                Long authUserId, String authUserRole, String authUserName) {
        String roomId = (String) data.get("roomId");
        if (roomId == null || roomId.trim().isEmpty()) {
            sendError(session, "Invalid roomId provided.");
            return;
        }
        roomId = roomId.trim();

        // Validate consultation request ownership, ACCEPTED status, and session time window in MySQL
        CounselingRequest cr = resolveCounselingRequest(roomId);
        CounselingRequestDAO.SessionAccessResult access = REQUEST_DAO.validateSessionAccess(cr, authUserId);
        if (!access.allowed) {
            LOGGER.warning("ConsultationWebSocket access denied for user=" + authUserId + " room=" + roomId + ": " + access.message);
            sendError(session, access.message);
            return;
        }

        boolean isCounselor = (cr.getCounselorId() != null && cr.getCounselorId().longValue() == authUserId.longValue());

        // Leave any previous room
        leaveCurrentRoom(session, authUserId, authUserName);

        // Bind session to authorized room
        session.getUserProperties().put("authorizedRoomId", roomId);
        SESSION_ROOMS.put(session, roomId);
        ROOM_SESSIONS.computeIfAbsent(roomId, k -> Collections.newSetFromMap(new ConcurrentHashMap<>())).add(session);

        // Send JOIN_ACK to user
        Map<String, Object> ack = new HashMap<>();
        ack.put("type", "JOIN_ACK");
        ack.put("status", "SUCCESS");
        ack.put("roomId", roomId);
        ack.put("userId", authUserId);
        ack.put("role", authUserRole);
        ack.put("name", authUserName);
        ack.put("isCounselor", isCounselor);
        sendDirect(session, JsonUtil.toJson(ack));

        // Notify other participants in the room
        Map<String, Object> joinNotice = new HashMap<>();
        joinNotice.put("type", "PARTICIPANT_JOINED");
        joinNotice.put("roomId", roomId);
        joinNotice.put("userId", authUserId);
        joinNotice.put("role", authUserRole);
        joinNotice.put("name", authUserName);
        joinNotice.put("timestamp", System.currentTimeMillis());
        broadcastToRoom(roomId, session, JsonUtil.toJson(joinNotice));
    }

    private boolean verifyActiveRoomAccess(Session session, String authorizedRoom, Long authUserId) {
        CounselingRequest cr = resolveCounselingRequest(authorizedRoom);
        CounselingRequestDAO.SessionAccessResult access = REQUEST_DAO.validateSessionAccess(cr, authUserId);
        if (!access.allowed) {
            sendError(session, access.message);
            leaveCurrentRoom(session, authUserId, (String) session.getUserProperties().get("authUserName"));
            return false;
        }
        return true;
    }

    public static void revokeRoomSessions(String roomId, String reason) {
        if (roomId == null || roomId.trim().isEmpty()) return;
        Set<Session> roomSet = ROOM_SESSIONS.remove(roomId.trim());
        if (roomSet == null) return;
        Map<String, Object> notice = new HashMap<>();
        notice.put("type", "ERROR");
        notice.put("message", reason != null ? reason : "Consultation session closed.");
        String json = JsonUtil.toJson(notice);
        for (Session s : roomSet) {
            SESSION_ROOMS.remove(s);
            s.getUserProperties().remove("authorizedRoomId");
            if (s.isOpen()) {
                sendDirect(s, json);
            }
        }
    }

    private void handleSignal(Map<String, Object> data, Session session,
                             Long authUserId, String authUserRole, String authUserName, String rawMessage) {
        String authorizedRoom = (String) session.getUserProperties().get("authorizedRoomId");
        String targetRoom = (String) data.get("roomId");

        if (authorizedRoom == null || targetRoom == null || !authorizedRoom.equals(targetRoom)) {
            sendError(session, "Signaling rejected: Session not authorized for room " + targetRoom);
            return;
        }
        if (!verifyActiveRoomAccess(session, authorizedRoom, authUserId)) {
            return;
        }

        // Stamp verified sender identity into signaling payload
        data.put("senderId", authUserId);
        data.put("senderRole", authUserRole);
        data.put("senderName", authUserName);

        // Forward to the other participant(s) in the room (exclude sender)
        broadcastToRoom(authorizedRoom, session, JsonUtil.toJson(data));
    }

    private void handleChatMessage(Map<String, Object> data, Session session,
                                  Long authUserId, String authUserRole, String authUserName) {
        String authorizedRoom = (String) session.getUserProperties().get("authorizedRoomId");
        String targetRoom = (String) data.get("roomId");

        if (authorizedRoom == null || targetRoom == null || !authorizedRoom.equals(targetRoom)) {
            sendError(session, "Message rejected: Session not authorized for room " + targetRoom);
            return;
        }
        if (!verifyActiveRoomAccess(session, authorizedRoom, authUserId)) {
            return;
        }

        String text = (String) data.get("text");
        if (text == null || text.trim().isEmpty()) return;

        Map<String, Object> out = new HashMap<>();
        out.put("type", "CHAT_MESSAGE");
        out.put("roomId", authorizedRoom);
        out.put("senderId", authUserId);
        out.put("senderName", authUserName);
        out.put("senderRole", authUserRole);
        out.put("text", text.trim());
        out.put("timestamp", System.currentTimeMillis());

        // Broadcast to all participants in room including sender
        broadcastToRoom(authorizedRoom, null, JsonUtil.toJson(out));
    }

    private void handleSessionControl(Map<String, Object> data, Session session,
                                     Long authUserId, String authUserRole, String authUserName, String rawMessage) {
        String authorizedRoom = (String) session.getUserProperties().get("authorizedRoomId");
        String targetRoom = (String) data.get("roomId");

        if (authorizedRoom == null || targetRoom == null || !authorizedRoom.equals(targetRoom)) {
            sendError(session, "Session control rejected: Room mismatch");
            return;
        }
        if (!verifyActiveRoomAccess(session, authorizedRoom, authUserId)) {
            return;
        }

        data.put("senderId", authUserId);
        data.put("senderRole", authUserRole);
        broadcastToRoom(authorizedRoom, session, JsonUtil.toJson(data));
    }

    private void leaveCurrentRoom(Session session, Long authUserId, String authUserName) {
        String currentRoom = SESSION_ROOMS.remove(session);
        session.getUserProperties().remove("authorizedRoomId");
        if (currentRoom != null) {
            Set<Session> roomSet = ROOM_SESSIONS.get(currentRoom);
            if (roomSet != null) {
                roomSet.remove(session);
                if (roomSet.isEmpty()) ROOM_SESSIONS.remove(currentRoom);
            }

            Map<String, Object> leaveNotice = new HashMap<>();
            leaveNotice.put("type", "PARTICIPANT_LEFT");
            leaveNotice.put("roomId", currentRoom);
            leaveNotice.put("userId", authUserId);
            leaveNotice.put("name", authUserName);
            leaveNotice.put("timestamp", System.currentTimeMillis());
            broadcastToRoom(currentRoom, null, JsonUtil.toJson(leaveNotice));
        }
    }

    private CounselingRequest resolveCounselingRequest(String roomId) {
        if (roomId == null) return null;

        // Try find by session_id first
        CounselingRequest cr = REQUEST_DAO.findBySessionId(roomId);
        if (cr != null) return cr;

        // Try parsing numeric ID or prefixed ID e.g. "ROOM-12", "#CR-12", "12"
        String numStr = roomId.replaceAll("[^0-9]", "");
        if (!numStr.isEmpty()) {
            try {
                long reqId = Long.parseLong(numStr);
                return REQUEST_DAO.findById(reqId);
            } catch (NumberFormatException ignored) {}
        }
        return null;
    }

    @OnClose
    public void onClose(Session session, CloseReason reason) {
        Long userId = SESSION_USERS.remove(session);
        if (userId != null) {
            Set<Session> userSet = USER_SESSIONS.get(userId);
            if (userSet != null) {
                userSet.remove(session);
                if (userSet.isEmpty()) USER_SESSIONS.remove(userId);
            }
        }

        String authUserName = (String) session.getUserProperties().get("authUserName");
        leaveCurrentRoom(session, userId, authUserName);

        LOGGER.info("ConsultationWebSocket closed: " + session.getId() + " (" + reason.getReasonPhrase() + ")");
    }

    @OnError
    public void onError(Session session, Throwable error) {
        LOGGER.log(Level.WARNING, "ConsultationWebSocket error on session " + (session != null ? session.getId() : "null"), error);
        if (session != null) {
            try {
                session.close(new CloseReason(CloseReason.CloseCodes.UNEXPECTED_CONDITION, "Internal error"));
            } catch (IOException ignored) {}
        }
    }

    public static void notifyRequestUpdate(long memberId, Long counselorId, long requestId,
                                           String status, String message, String action,
                                           String consultationType, String sessionId) {
        Map<String, Object> event = new HashMap<>();
        event.put("type", "REQUEST_STATUS_UPDATE");
        event.put("requestId", requestId);
        event.put("counselingRequestId", requestId);
        event.put("status", status);
        event.put("requestStatus", status);
        event.put("message", message);
        event.put("action", action);
        event.put("consultationType", consultationType != null ? consultationType : "VIDEO");
        event.put("sessionId", sessionId);
        event.put("timestamp", System.currentTimeMillis());

        String json = JsonUtil.toJson(event);
        sendToUser(memberId, json);
        if (counselorId != null && counselorId > 0) {
            sendToUser(counselorId, json);
        }
    }

    public static void sendToUser(long userId, String textMessage) {
        Set<Session> sessions = USER_SESSIONS.get(userId);
        if (sessions != null) {
            for (Session s : sessions) {
                if (s.isOpen()) {
                    try {
                        s.getAsyncRemote().sendText(textMessage);
                    } catch (Exception e) {
                        LOGGER.log(Level.WARNING, "Error sending WebSocket text to user " + userId, e);
                    }
                }
            }
        }
    }

    private static void broadcastToRoom(String roomId, Session excludeSession, String message) {
        Set<Session> room = ROOM_SESSIONS.get(roomId);
        if (room != null) {
            for (Session s : room) {
                if (s.isOpen() && (excludeSession == null || !s.equals(excludeSession))) {
                    try {
                        s.getAsyncRemote().sendText(message);
                    } catch (Exception e) {
                        LOGGER.log(Level.WARNING, "Error broadcasting to consultation room " + roomId, e);
                    }
                }
            }
        }
    }

    private static void sendDirect(Session session, String message) {
        if (session != null && session.isOpen()) {
            try {
                session.getAsyncRemote().sendText(message);
            } catch (Exception e) {
                LOGGER.log(Level.WARNING, "Error sending direct WebSocket message", e);
            }
        }
    }

    private static void sendError(Session session, String errorMessage) {
        Map<String, Object> err = new HashMap<>();
        err.put("type", "ERROR");
        err.put("message", errorMessage);
        sendDirect(session, JsonUtil.toJson(err));
    }
}
