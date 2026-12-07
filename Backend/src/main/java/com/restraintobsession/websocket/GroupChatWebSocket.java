package com.restraintobsession.websocket;

import com.restraintobsession.dao.GroupDAO;
import com.restraintobsession.model.GroupMessage;
import com.restraintobsession.util.JsonUtil;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.websocket.*;
import javax.websocket.server.ServerEndpoint;

/**
 * Enterprise Secure Clinical Group Chat WebSocket Endpoint.
 * Enforces server-side authentication via WsHttpSessionConfigurator.
 * Rejects client-supplied sender identity and validates group membership against MySQL.
 */
@ServerEndpoint(value = "/ws/group-chat", configurator = WsHttpSessionConfigurator.class)
public class GroupChatWebSocket {

    private static final Logger LOGGER = Logger.getLogger(GroupChatWebSocket.class.getName());
    private static final GroupDAO GROUP_DAO = new GroupDAO();

    // Map: Group ID -> Active WebSocket Sessions in that group room
    private static final Map<Long, Set<Session>> GROUP_ROOMS = new ConcurrentHashMap<>();

    // Map: Session -> Group ID
    private static final Map<Session, Long> SESSION_GROUPS = new ConcurrentHashMap<>();

    @OnOpen
    public void onOpen(Session session, EndpointConfig config) {
        Map<String, Object> props = config.getUserProperties();
        Long userId = (Long) props.get(WsHttpSessionConfigurator.USER_ID_KEY);
        String userRole = (String) props.get(WsHttpSessionConfigurator.USER_ROLE_KEY);
        String userName = (String) props.get(WsHttpSessionConfigurator.USER_NAME_KEY);
        String userEmail = (String) props.get(WsHttpSessionConfigurator.USER_EMAIL_KEY);

        if (userId == null || userRole == null) {
            LOGGER.warning("GroupChatWebSocket: Unauthenticated connection rejected: " + session.getId());
            try {
                session.close(new CloseReason(CloseReason.CloseCodes.VIOLATED_POLICY, "Authentication required. Please log in."));
            } catch (IOException ignored) {}
            return;
        }

        session.getUserProperties().put("authUserId", userId);
        session.getUserProperties().put("authUserRole", userRole);
        session.getUserProperties().put("authUserName", userName != null ? userName : "Member");
        session.getUserProperties().put("authUserEmail", userEmail != null ? userEmail : "");

        LOGGER.info("GroupChatWebSocket connected: user=" + userId + ", role=" + userRole + ", session=" + session.getId());
    }

    @OnMessage
    public void onMessage(String message, Session session) {
        if (message == null || message.trim().isEmpty()) return;

        Long authUserId = (Long) session.getUserProperties().get("authUserId");
        String authUserRole = (String) session.getUserProperties().get("authUserRole");
        String authUserName = (String) session.getUserProperties().get("authUserName");

        if (authUserId == null || authUserRole == null) {
            LOGGER.warning("GroupChatWebSocket: Message rejected from unauthenticated session " + session.getId());
            try {
                session.close(new CloseReason(CloseReason.CloseCodes.VIOLATED_POLICY, "Authentication required"));
            } catch (IOException ignored) {}
            return;
        }

        try {
            Map<String, Object> data = JsonUtil.parseJsonObject(message);
            if (data == null || data.isEmpty()) return;

            String type = (String) data.get("type");
            if (type == null) type = (String) data.get("action");
            if (type == null) return;

            if ("JOIN_GROUP".equalsIgnoreCase(type)) {
                handleJoinGroup(data, session, authUserId, authUserRole, authUserName);
            } else if ("CHAT_MESSAGE".equalsIgnoreCase(type) || "SEND_MESSAGE".equalsIgnoreCase(type)) {
                handleChatMessage(data, session, authUserId, authUserRole, authUserName);
            } else if ("TYPING".equalsIgnoreCase(type)) {
                handleTyping(data, session, authUserId, authUserName);
            } else if ("LEAVE_GROUP".equalsIgnoreCase(type)) {
                handleLeaveGroup(session);
            } else if ("PING".equalsIgnoreCase(type)) {
                Map<String, Object> pong = new HashMap<>();
                pong.put("type", "PONG");
                pong.put("timestamp", System.currentTimeMillis());
                sendDirect(session, JsonUtil.toJson(pong));
            }

        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error handling group chat message", e);
        }
    }

    private void handleJoinGroup(Map<String, Object> data, Session session,
                                Long authUserId, String authUserRole, String authUserName) {
        try {
            Object gidObj = data.get("groupId");
            if (gidObj == null) {
                sendError(session, "Missing groupId parameter.");
                return;
            }
            long groupId = Long.parseLong(gidObj.toString().trim());

            // Verify group active status & membership strictly against MySQL database
            com.restraintobsession.model.Group targetGroup = GROUP_DAO.getGroupById(groupId, authUserId);
            if (targetGroup == null || !"ACTIVE".equalsIgnoreCase(targetGroup.getGroupStatus())) {
                sendError(session, "Group is unavailable or archived.");
                return;
            }
            boolean authorized = GROUP_DAO.isUserAuthorizedForGroup(groupId, authUserId, authUserRole);
            if (!authorized) {
                LOGGER.warning("Security alert: Unauthorized user " + authUserId + " attempted to join group " + groupId);
                sendError(session, "Unauthorized access: You must be an approved member or assigned counselor to join this group.");
                return;
            }

            // Leave any previous group room first
            handleLeaveGroup(session);

            session.getUserProperties().put("authorizedGroupId", groupId);
            SESSION_GROUPS.put(session, groupId);

            Set<Session> room = GROUP_ROOMS.computeIfAbsent(groupId, k -> Collections.newSetFromMap(new ConcurrentHashMap<>()));
            room.add(session);

            int onlineCount = getUniqueOnlineUserCount(groupId);

            // Send ACK to verified user
            Map<String, Object> ack = new HashMap<>();
            ack.put("type", "JOIN_ACK");
            ack.put("status", "SUCCESS");
            ack.put("groupId", groupId);
            ack.put("userId", authUserId);
            ack.put("userName", authUserName);
            ack.put("role", authUserRole);
            ack.put("onlineCount", onlineCount);
            sendDirect(session, JsonUtil.toJson(ack));

            // Broadcast updated online count to all members in group
            broadcastOnlineCount(groupId, onlineCount);

        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Invalid join group request", e);
            sendError(session, "Invalid request format.");
        }
    }

    private void handleChatMessage(Map<String, Object> data, Session session,
                                  Long authUserId, String authUserRole, String authUserName) {
        try {
            Long authorizedGroupId = (Long) session.getUserProperties().get("authorizedGroupId");
            Object gidObj = data.get("groupId");
            if (gidObj == null) return;
            long targetGroupId = Long.parseLong(gidObj.toString().trim());

            if (authorizedGroupId == null || authorizedGroupId.longValue() != targetGroupId) {
                sendError(session, "Message rejected: You have not joined group " + targetGroupId);
                return;
            }

            String content = (String) data.get("content");
            if (content == null || content.trim().isEmpty()) return;

            String msgType = (String) data.get("messageType");
            if (msgType == null || msgType.trim().isEmpty()) msgType = "TEXT";

            // Verify authorization against database
            if (!GROUP_DAO.isUserAuthorizedForGroup(targetGroupId, authUserId, authUserRole)) {
                sendError(session, "You must be an active group member to post messages.");
                return;
            }

            // Persist message to MySQL using trusted server-side identity (Never client-supplied!)
            GroupMessage gm = new GroupMessage();
            gm.setGroupId(targetGroupId);
            gm.setSenderId(authUserId);
            gm.setSenderName(authUserName);
            gm.setSenderRole(authUserRole);
            gm.setMessageContent(content.trim());
            gm.setMessageType(msgType);

            long msgId = GROUP_DAO.saveMessage(gm);
            if (msgId <= 0) {
                sendError(session, "Failed to save message to database.");
                return;
            }

            // Prepare broadcast payload with trusted sender identity
            Map<String, Object> out = new HashMap<>();
            out.put("type", "NEW_MESSAGE");
            out.put("messageId", msgId);
            out.put("groupId", targetGroupId);
            out.put("senderId", authUserId);
            out.put("senderName", authUserName);
            out.put("senderRole", authUserRole);
            out.put("content", content.trim());
            out.put("messageType", msgType);
            out.put("formattedTime", gm.getFormattedTime());
            out.put("createdAt", gm.getCreatedAt() != null ? gm.getCreatedAt().getTime() : System.currentTimeMillis());

            broadcastToRoom(targetGroupId, null, JsonUtil.toJson(out));
            GROUP_DAO.notifyGroupMessageParticipants(targetGroupId, authUserId, authUserName, content.trim());

        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error saving/broadcasting chat message", e);
        }
    }

    private void handleTyping(Map<String, Object> data, Session session,
                             Long authUserId, String authUserName) {
        Long groupId = (Long) session.getUserProperties().get("authorizedGroupId");
        if (groupId != null) {
            Map<String, Object> typingEvent = new HashMap<>();
            typingEvent.put("type", "TYPING");
            typingEvent.put("groupId", groupId);
            typingEvent.put("senderId", authUserId);
            typingEvent.put("senderName", authUserName);
            typingEvent.put("isTyping", Boolean.TRUE.equals(data.get("isTyping")));
            broadcastToRoom(groupId, session, JsonUtil.toJson(typingEvent));
        }
    }

    private void handleLeaveGroup(Session session) {
        cleanupSession(session);
    }

    @OnClose
    public void onClose(Session session, CloseReason reason) {
        cleanupSession(session);
        LOGGER.info("GroupChat WebSocket closed: " + session.getId());
    }

    @OnError
    public void onError(Session session, Throwable error) {
        LOGGER.log(Level.WARNING, "GroupChat WebSocket error for session " + (session != null ? session.getId() : "null"), error);
        cleanupSession(session);
    }

    private void cleanupSession(Session session) {
        Long groupId = SESSION_GROUPS.remove(session);
        session.getUserProperties().remove("authorizedGroupId");
        if (groupId != null) {
            Set<Session> room = GROUP_ROOMS.get(groupId);
            if (room != null) {
                room.remove(session);
                if (room.isEmpty()) {
                    GROUP_ROOMS.remove(groupId);
                } else {
                    int remaining = getUniqueOnlineUserCount(groupId);
                    broadcastOnlineCount(groupId, remaining);
                }
            }
        }
    }

    private static int getUniqueOnlineUserCount(long groupId) {
        Set<Session> room = GROUP_ROOMS.get(groupId);
        if (room == null || room.isEmpty()) return 0;

        Set<Long> uniqueUsers = new HashSet<>();
        for (Session s : room) {
            if (s.isOpen()) {
                Long uid = (Long) s.getUserProperties().get("authUserId");
                if (uid != null) {
                    uniqueUsers.add(uid);
                }
            }
        }
        return uniqueUsers.size();
    }

    private static void broadcastOnlineCount(long groupId, int count) {
        Map<String, Object> countNotice = new HashMap<>();
        countNotice.put("type", "ONLINE_COUNT");
        countNotice.put("groupId", groupId);
        countNotice.put("count", count);
        broadcastToRoom(groupId, null, JsonUtil.toJson(countNotice));
    }

    public static void broadcastToGroup(long groupId, String message) {
        broadcastToRoom(groupId, null, message);
    }

    private static void broadcastToRoom(long groupId, Session excludeSession, String message) {
        Set<Session> room = GROUP_ROOMS.get(groupId);
        if (room != null) {
            for (Session s : room) {
                if (s.isOpen() && (excludeSession == null || !s.equals(excludeSession))) {
                    try {
                        s.getAsyncRemote().sendText(message);
                    } catch (Exception e) {
                        LOGGER.log(Level.WARNING, "Error broadcasting message to group " + groupId, e);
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

    private static void sendError(Session session, String message) {
        Map<String, Object> err = new HashMap<>();
        err.put("type", "ERROR");
        err.put("message", message);
        sendDirect(session, JsonUtil.toJson(err));
    }
}
