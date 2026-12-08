package com.restraintobsession.controller;

import com.restraintobsession.dao.CounselorProfileDAO;
import com.restraintobsession.dao.GroupDAO;
import com.restraintobsession.model.CounselorProfile;
import com.restraintobsession.model.Group;
import com.restraintobsession.model.GroupJoinRequest;
import com.restraintobsession.model.GroupMember;
import com.restraintobsession.model.GroupMessage;
import com.restraintobsession.util.JsonUtil;
import com.restraintobsession.websocket.GroupChatWebSocket;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "GroupServlet", urlPatterns = {"/api/groups/*"})
public class GroupServlet extends BaseServlet {

    private final GroupDAO groupDAO = new GroupDAO();
    private final CounselorProfileDAO counselorProfileDAO = new CounselorProfileDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        Long currentUserId = getSessionUserId(request);
        String currentRole = getSessionUserRole(request);
        if (currentUserId == null || currentRole == null) {
            sendError(response, HttpServletResponse.SC_UNAUTHORIZED, "Authentication required.");
            return;
        }

        String pathInfo = request.getPathInfo();
        if (pathInfo == null || "/".equals(pathInfo) || "".equals(pathInfo)) {
            // GET /api/groups - List all groups
            try {
                String search = request.getParameter("search");
                String category = request.getParameter("category");
                String status = request.getParameter("status");
                if (status == null || status.trim().isEmpty()) {
                    status = "ADMIN".equalsIgnoreCase(currentRole) ? "ALL" : "ACTIVE";
                }
                List<Group> groups = groupDAO.listGroupsOrThrow(search, category, status, currentUserId);
                sendSuccess(response, "Groups retrieved", groups);
            } catch (java.sql.SQLException e) {
                getServletContext().log("Database error loading groups", e);
                sendError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Unable to load support groups from database.");
            }
            return;
        }

        String[] parts = pathInfo.split("/");

        if (parts.length >= 2 && "my-groups".equalsIgnoreCase(parts[1])) {
            // GET /api/groups/my-groups
            try {
                List<Group> userGroups = groupDAO.listUserJoinedGroupsOrThrow(currentUserId);
                sendSuccess(response, "My groups retrieved", userGroups);
            } catch (java.sql.SQLException e) {
                getServletContext().log("Database error loading joined groups", e);
                sendError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Unable to load joined groups from database.");
            }
            return;
        }

        if (parts.length >= 2 && "counselor-groups".equalsIgnoreCase(parts[1])) {
            // GET /api/groups/counselor-groups
            if (!"COUNSELOR".equalsIgnoreCase(currentRole) && !"ADMIN".equalsIgnoreCase(currentRole)) {
                sendError(response, HttpServletResponse.SC_FORBIDDEN, "Counselor role required.");
                return;
            }
            try {
                List<Group> counselorGroups = groupDAO.listCounselorAssignedGroupsOrThrow(currentUserId);
                sendSuccess(response, "Assigned counselor groups retrieved", counselorGroups);
            } catch (java.sql.SQLException e) {
                getServletContext().log("Database error loading counselor groups", e);
                sendError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Unable to load assigned groups from database.");
            }
            return;
        }

        if (parts.length >= 2 && "counselors".equalsIgnoreCase(parts[1])) {
            // GET /api/groups/counselors - List counselors for Admin assignment dropdown
            List<CounselorProfile> counselors = counselorProfileDAO.listApprovedCounselors();
            sendSuccess(response, "Counselors retrieved", counselors);
            return;
        }

        if (parts.length >= 3 && "counselor".equalsIgnoreCase(parts[1]) && "requests".equalsIgnoreCase(parts[2])) {
            // GET /api/groups/counselor/requests
            if (!"COUNSELOR".equalsIgnoreCase(currentRole) && !"ADMIN".equalsIgnoreCase(currentRole)) {
                sendError(response, HttpServletResponse.SC_FORBIDDEN, "Counselor role required.");
                return;
            }
            List<GroupJoinRequest> reqs = groupDAO.listCounselorAssignedRequests(currentUserId);
            sendSuccess(response, "Counselor pending requests retrieved", reqs);
            return;
        }

        // Numerical group ID routes: /api/groups/{id}
        long groupId;
        try {
            groupId = Long.parseLong(parts[1]);
        } catch (NumberFormatException e) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid group ID.");
            return;
        }

        if (parts.length == 2) {
            // GET /api/groups/{id}
            Group group = groupDAO.getGroupById(groupId, currentUserId);
            if (group == null) {
                sendError(response, HttpServletResponse.SC_NOT_FOUND, "Group not found.");
                return;
            }
            sendSuccess(response, "Group details retrieved", group);
            return;
        }

        String subAction = parts[2].toLowerCase();

        if ("members".equals(subAction)) {
            // GET /api/groups/{id}/members - Strict visibility enforcement
            if (!groupDAO.isUserAuthorizedForGroup(groupId, currentUserId, currentRole)) {
                sendError(response, HttpServletResponse.SC_FORBIDDEN, "You are not authorized to view this group's member roster.");
                return;
            }
            List<GroupMember> members = groupDAO.listGroupMembers(groupId);
            sendSuccess(response, "Group members retrieved", members);
            return;
        }

        if ("messages".equals(subAction)) {
            // GET /api/groups/{id}/messages
            // Verify permission
            if (!groupDAO.isUserAuthorizedForGroup(groupId, currentUserId, currentRole)) {
                sendError(response, HttpServletResponse.SC_FORBIDDEN, "You do not have access to view this group's messages.");
                return;
            }
            int limit = 50;
            String limitParam = request.getParameter("limit");
            if (limitParam != null) {
                try { limit = Integer.parseInt(limitParam); } catch (NumberFormatException ignored) {}
            }
            Long beforeId = null;
            String beforeParam = request.getParameter("before");
            if (beforeParam != null) {
                try { beforeId = Long.parseLong(beforeParam); } catch (NumberFormatException ignored) {}
            }
            List<GroupMessage> messages = groupDAO.listMessages(groupId, limit, beforeId);
            sendSuccess(response, "Messages retrieved", messages);
            return;
        }

        if ("requests".equals(subAction)) {
            // GET /api/groups/{id}/requests - Strictly Admin OR assigned counselor of this group
            boolean isAdmin = "ADMIN".equalsIgnoreCase(currentRole);
            boolean isAssignedCounselor = "COUNSELOR".equalsIgnoreCase(currentRole)
                    && groupDAO.isAssignedCounselor(groupId, currentUserId);
            if (!isAdmin && !isAssignedCounselor) {
                sendError(response, HttpServletResponse.SC_FORBIDDEN, "Unauthorized: Only Admin or the group's assigned counselor can view join requests.");
                return;
            }
            List<GroupJoinRequest> reqs = groupDAO.listGroupJoinRequests(groupId, request.getParameter("status"));
            sendSuccess(response, "Join requests retrieved", reqs);
            return;
        }

        sendError(response, HttpServletResponse.SC_NOT_FOUND, "Endpoint not found.");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        Long currentUserId = getSessionUserId(request);
        String currentRole = getSessionUserRole(request);
        if (currentUserId == null || currentRole == null) {
            sendError(response, HttpServletResponse.SC_UNAUTHORIZED, "Authentication required.");
            return;
        }

        String pathInfo = request.getPathInfo();
        Map<String, Object> body = readJsonBody(request);

        if (pathInfo == null || "/".equals(pathInfo) || "".equals(pathInfo)) {
            // POST /api/groups - Create Group (Admin only)
            if (!"ADMIN".equalsIgnoreCase(currentRole)) {
                sendError(response, HttpServletResponse.SC_FORBIDDEN, "Only administrators can create groups.");
                return;
            }

            String name = (String) body.get("groupName");
            String category = body.get("category") != null ? body.get("category").toString().trim() : "";
            String visibility = body.get("visibility") != null ? body.get("visibility").toString().trim().toUpperCase() : "";
            String groupStatus = body.get("groupStatus") != null ? body.get("groupStatus").toString().trim().toUpperCase() : "";
            if (name == null || name.trim().isEmpty()) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Group name is required.");
                return;
            }
            if (category.isEmpty()) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Group category is required.");
                return;
            }
            if (!"PUBLIC".equals(visibility) && !"PRIVATE".equals(visibility)) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Valid visibility (PUBLIC or PRIVATE) is required.");
                return;
            }
            if (!"ACTIVE".equals(groupStatus) && !"INACTIVE".equals(groupStatus) && !"ARCHIVED".equals(groupStatus)) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Valid group status (ACTIVE, INACTIVE, or ARCHIVED) is required.");
                return;
            }
            if (!body.containsKey("joinApprovalRequired") || body.get("joinApprovalRequired") == null
                    || body.get("joinApprovalRequired").toString().trim().isEmpty()) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Join approval setting is required.");
                return;
            }

            Group g = new Group();
            g.setGroupName(name.trim());
            g.setGroupDescription((String) body.get("groupDescription"));
            g.setGroupImage((String) body.get("groupImage"));
            g.setCategory(category);
            g.setCreatedBy(currentUserId);
            Object cidObj = body.get("assignedCounselorId");
            if (cidObj != null && !cidObj.toString().trim().isEmpty()) {
                long assignedCid;
                try {
                    assignedCid = Long.parseLong(cidObj.toString().trim());
                } catch (NumberFormatException e) {
                    sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid assigned counselor ID.");
                    return;
                }
                CounselorProfile counselor = counselorProfileDAO.getByUserId(assignedCid);
                if (counselor == null || !"APPROVED".equalsIgnoreCase(counselor.getVerificationStatus())) {
                    sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Selected assigned counselor is not found or not approved.");
                    return;
                }
                g.setAssignedCounselorId(assignedCid);
            }
            g.setVisibility(visibility);
            g.setJoinApprovalRequired(Boolean.TRUE.equals(body.get("joinApprovalRequired")) || "true".equalsIgnoreCase(String.valueOf(body.get("joinApprovalRequired"))));
            g.setGroupStatus(groupStatus);

            long newGroupId = groupDAO.createGroup(g);
            if (newGroupId > 0) {
                Group created = groupDAO.getGroupById(newGroupId, currentUserId);
                sendSuccess(response, "Group created successfully", created);
            } else {
                sendError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Failed to create group in database.");
            }
            return;
        }

        String[] parts = pathInfo.split("/");

        // Route: POST /api/groups/requests/{requestId}/review
        if (parts.length >= 4 && "requests".equalsIgnoreCase(parts[1]) && "review".equalsIgnoreCase(parts[3])) {
            if (!"ADMIN".equalsIgnoreCase(currentRole) && !"COUNSELOR".equalsIgnoreCase(currentRole)) {
                sendError(response, HttpServletResponse.SC_FORBIDDEN, "Unauthorized to review requests.");
                return;
            }
            long reqId;
            try {
                reqId = Long.parseLong(parts[2]);
            } catch (NumberFormatException e) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid request ID.");
                return;
            }
            Long reqGroupId = groupDAO.getRequestGroupId(reqId);
            if (reqGroupId == null) {
                sendError(response, HttpServletResponse.SC_NOT_FOUND, "Join request not found.");
                return;
            }
            if (!"ADMIN".equalsIgnoreCase(currentRole) && !groupDAO.isAssignedCounselor(reqGroupId, currentUserId)) {
                sendError(response, HttpServletResponse.SC_FORBIDDEN, "Unauthorized: Only Admin or the group's assigned counselor can review requests.");
                return;
            }
            String status = (String) body.get("status");
            if (!"APPROVED".equalsIgnoreCase(status) && !"REJECTED".equalsIgnoreCase(status)) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Status must be APPROVED or REJECTED.");
                return;
            }
            boolean ok = groupDAO.reviewJoinRequest(reqId, status.toUpperCase(), currentUserId);
            if (ok) {
                sendSuccess(response, "Request " + status.toLowerCase() + " successfully", null);
            } else {
                sendError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Failed to update request.");
            }
            return;
        }

        // Operations on group {id}
        long groupId;
        try {
            groupId = Long.parseLong(parts[1]);
        } catch (NumberFormatException e) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid group ID.");
            return;
        }

        if (parts.length >= 3) {
            String action = parts[2].toLowerCase();

            if ("join".equals(action)) {
                // POST /api/groups/{id}/join
                Group group = groupDAO.getGroupById(groupId, currentUserId);
                if (group == null) {
                    sendError(response, HttpServletResponse.SC_NOT_FOUND, "Group not found.");
                    return;
                }
                if (!"ACTIVE".equalsIgnoreCase(group.getGroupStatus())) {
                    sendError(response, HttpServletResponse.SC_BAD_REQUEST, "This group is inactive or closed.");
                    return;
                }
                if (group.isJoinApprovalRequired() && !"ADMIN".equalsIgnoreCase(currentRole)) {
                    // Requires approval: submit request instead (blocks duplicates)
                    GroupDAO.JoinRequestOutcome outcome = groupDAO.submitJoinRequestWithStatus(groupId, currentUserId);
                    if (outcome.success) {
                        sendSuccess(response, outcome.message, java.util.Collections.singletonMap("status", "REQUEST_PENDING"));
                    } else {
                        int errCode = ("ALREADY_PENDING".equals(outcome.code) || "ALREADY_MEMBER".equals(outcome.code))
                                ? HttpServletResponse.SC_CONFLICT : HttpServletResponse.SC_BAD_REQUEST;
                        sendError(response, errCode, outcome.message);
                    }
                    return;
                }

                String memberRole = "COUNSELOR".equalsIgnoreCase(currentRole) ? "COUNSELOR" : "MEMBER";
                boolean joined = groupDAO.joinGroup(groupId, currentUserId, memberRole);
                if (joined) {
                    sendSuccess(response, "You have joined the group successfully!", java.util.Collections.singletonMap("status", "ACTIVE"));
                } else {
                    sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Failed to join group.");
                }
                return;
            }

            if ("request-join".equals(action)) {
                // POST /api/groups/{id}/request-join
                GroupDAO.JoinRequestOutcome outcome = groupDAO.submitJoinRequestWithStatus(groupId, currentUserId);
                if (outcome.success) {
                    sendSuccess(response, outcome.message, java.util.Collections.singletonMap("status", "REQUEST_PENDING"));
                } else {
                    int errCode = ("ALREADY_PENDING".equals(outcome.code) || "ALREADY_MEMBER".equals(outcome.code))
                            ? HttpServletResponse.SC_CONFLICT
                            : ("NOT_FOUND".equals(outcome.code) ? HttpServletResponse.SC_NOT_FOUND : HttpServletResponse.SC_BAD_REQUEST);
                    sendError(response, errCode, outcome.message);
                }
                return;
            }

            if ("leave".equals(action)) {
                // POST /api/groups/{id}/leave
                boolean left = groupDAO.leaveGroup(groupId, currentUserId);
                if (left) {
                    sendSuccess(response, "You have left the group.", null);
                } else {
                    sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Failed to leave group.");
                }
                return;
            }

            if ("messages".equals(action)) {
                // POST /api/groups/{id}/messages (HTTP fallback / AJAX sending)
                Group targetGroup = groupDAO.getGroupById(groupId, currentUserId);
                if (targetGroup == null || !"ACTIVE".equalsIgnoreCase(targetGroup.getGroupStatus())) {
                    sendError(response, HttpServletResponse.SC_BAD_REQUEST, "This group is unavailable or closed.");
                    return;
                }
                if (!groupDAO.isUserAuthorizedForGroup(groupId, currentUserId, currentRole)) {
                    sendError(response, HttpServletResponse.SC_FORBIDDEN, "Not authorized to post in this group.");
                    return;
                }
                String content = (String) body.get("content");
                if (content == null || content.trim().isEmpty()) {
                    sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Message content cannot be empty.");
                    return;
                }

                String userName = com.restraintobsession.security.SessionUtil.getUserName(request.getSession(false));
                if (userName == null || userName.isEmpty()) userName = "Member";

                GroupMessage msg = new GroupMessage();
                msg.setGroupId(groupId);
                msg.setSenderId(currentUserId);
                msg.setSenderName(userName);
                msg.setSenderRole(currentRole);
                msg.setMessageContent(content.trim());
                msg.setMessageType(body.get("messageType") != null ? body.get("messageType").toString() : "TEXT");

                long msgId = groupDAO.saveMessage(msg);
                if (msgId > 0) {
                    // Broadcast via WebSocket
                    Map<String, Object> out = new HashMap<>();
                    out.put("type", "NEW_MESSAGE");
                    out.put("messageId", msgId);
                    out.put("groupId", groupId);
                    out.put("senderId", currentUserId);
                    out.put("senderName", userName);
                    out.put("senderRole", currentRole);
                    out.put("content", content.trim());
                    out.put("messageType", msg.getMessageType());
                    out.put("formattedTime", msg.getFormattedTime());
                    out.put("createdAt", msg.getCreatedAt() != null ? msg.getCreatedAt().getTime() : System.currentTimeMillis());

                    GroupChatWebSocket.broadcastToGroup(groupId, JsonUtil.toJson(out));
                    groupDAO.notifyGroupMessageParticipants(groupId, currentUserId, userName, content.trim());

                    sendSuccess(response, "Message sent successfully", msg);
                } else {
                    sendError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Failed to save message.");
                }
                return;
            }

            // POST /api/groups/{id}/members/{userId}/remove
            if ("members".equals(action) && parts.length >= 5 && "remove".equalsIgnoreCase(parts[4])) {
                boolean isAdmin = "ADMIN".equalsIgnoreCase(currentRole);
                boolean isAssignedCounselor = "COUNSELOR".equalsIgnoreCase(currentRole)
                        && groupDAO.isAssignedCounselor(groupId, currentUserId);
                if (!isAdmin && !isAssignedCounselor) {
                    sendError(response, HttpServletResponse.SC_FORBIDDEN, "Unauthorized: Only Admin or the group's assigned counselor can remove members.");
                    return;
                }
                long targetUserId = Long.parseLong(parts[3]);
                boolean removed = groupDAO.removeMember(groupId, targetUserId);
                if (removed) {
                    sendSuccess(response, "Member removed from group", null);
                } else {
                    sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Failed to remove member.");
                }
                return;
            }
        }

        sendError(response, HttpServletResponse.SC_NOT_FOUND, "Endpoint not found.");
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        Long currentUserId = getSessionUserId(request);
        String currentRole = getSessionUserRole(request);
        if (currentUserId == null || currentRole == null) {
            sendError(response, HttpServletResponse.SC_UNAUTHORIZED, "Authentication required.");
            return;
        }

        if (!"ADMIN".equalsIgnoreCase(currentRole)) {
            sendError(response, HttpServletResponse.SC_FORBIDDEN, "Only administrators can modify group configuration.");
            return;
        }

        String pathInfo = request.getPathInfo();
        if (pathInfo == null || "/".equals(pathInfo)) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Group ID required.");
            return;
        }

        String[] parts = pathInfo.split("/");
        long groupId;
        try {
            groupId = Long.parseLong(parts[1]);
        } catch (NumberFormatException e) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid group ID.");
            return;
        }

        Map<String, Object> body = readJsonBody(request);
        Group g = groupDAO.getGroupById(groupId, currentUserId);
        if (g == null) {
            sendError(response, HttpServletResponse.SC_NOT_FOUND, "Group not found.");
            return;
        }

        if (body.containsKey("groupName")) {
            String gn = body.get("groupName") != null ? body.get("groupName").toString().trim() : "";
            if (gn.isEmpty()) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Group name is required.");
                return;
            }
            g.setGroupName(gn);
        }
        if (body.get("groupDescription") != null) g.setGroupDescription(body.get("groupDescription").toString());
        if (body.get("groupImage") != null) g.setGroupImage(body.get("groupImage").toString());
        if (body.containsKey("category")) {
            String cat = body.get("category") != null ? body.get("category").toString().trim() : "";
            if (cat.isEmpty()) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Group category is required.");
                return;
            }
            g.setCategory(cat);
        }
        if (body.containsKey("assignedCounselorId")) {
            Object cid = body.get("assignedCounselorId");
            if (cid != null && !cid.toString().trim().isEmpty()) {
                long assignedCid;
                try {
                    assignedCid = Long.parseLong(cid.toString().trim());
                } catch (NumberFormatException e) {
                    sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid assigned counselor ID.");
                    return;
                }
                CounselorProfile counselor = counselorProfileDAO.getByUserId(assignedCid);
                if (counselor == null || !"APPROVED".equalsIgnoreCase(counselor.getVerificationStatus())) {
                    sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Selected assigned counselor is not found or not approved.");
                    return;
                }
                g.setAssignedCounselorId(assignedCid);
            } else {
                g.setAssignedCounselorId(null);
            }
        }
        if (body.containsKey("visibility")) {
            String vis = body.get("visibility") != null ? body.get("visibility").toString().trim().toUpperCase() : "";
            if (!"PUBLIC".equals(vis) && !"PRIVATE".equals(vis)) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Valid visibility (PUBLIC or PRIVATE) is required.");
                return;
            }
            g.setVisibility(vis);
        }
        if (body.containsKey("joinApprovalRequired")) {
            Object jar = body.get("joinApprovalRequired");
            if (jar == null || jar.toString().trim().isEmpty()) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Join approval setting is required.");
                return;
            }
            g.setJoinApprovalRequired(Boolean.TRUE.equals(jar) || "true".equalsIgnoreCase(String.valueOf(jar)));
        }
        if (body.containsKey("groupStatus")) {
            String gs = body.get("groupStatus") != null ? body.get("groupStatus").toString().trim().toUpperCase() : "";
            if (!"ACTIVE".equals(gs) && !"INACTIVE".equals(gs) && !"ARCHIVED".equals(gs)) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Valid group status (ACTIVE, INACTIVE, or ARCHIVED) is required.");
                return;
            }
            g.setGroupStatus(gs);
        }

        boolean ok = groupDAO.updateGroup(g);
        if (ok) {
            Group updated = groupDAO.getGroupById(groupId, currentUserId);
            sendSuccess(response, "Group updated successfully", updated);
        } else {
            sendError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Failed to update group.");
        }
    }

    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        Long currentUserId = getSessionUserId(request);
        String currentRole = getSessionUserRole(request);
        if (currentUserId == null || !"ADMIN".equalsIgnoreCase(currentRole)) {
            sendError(response, HttpServletResponse.SC_FORBIDDEN, "Only administrators can archive or delete groups.");
            return;
        }

        String pathInfo = request.getPathInfo();
        if (pathInfo == null) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Group ID required.");
            return;
        }

        String[] parts = pathInfo.split("/");
        long groupId;
        try {
            groupId = Long.parseLong(parts[1]);
        } catch (NumberFormatException e) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid group ID.");
            return;
        }

        boolean permanent = "true".equalsIgnoreCase(request.getParameter("permanent"));
        boolean ok = groupDAO.archiveOrDeleteGroup(groupId, permanent);
        if (ok) {
            sendSuccess(response, permanent ? "Group permanently deleted." : "Group archived successfully.", null);
        } else {
            sendError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Failed to archive/delete group.");
        }
    }
}
