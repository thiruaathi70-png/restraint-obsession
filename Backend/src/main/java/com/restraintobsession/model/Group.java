package com.restraintobsession.model;

import java.io.Serializable;
import java.sql.Timestamp;

public class Group implements Serializable {
    private static final long serialVersionUID = 1L;

    private long groupId;
    private String groupName;
    private String groupDescription;
    private String groupImage;
    private String category;
    private long createdBy;
    private String creatorName;
    private Long assignedCounselorId;
    private String counselorName;
    private String visibility; // PUBLIC, PRIVATE
    private boolean joinApprovalRequired;
    private String groupStatus; // ACTIVE, INACTIVE, ARCHIVED
    private Timestamp createdAt;
    private Timestamp updatedAt;

    // Computed / Session-specific fields
    private int totalMembers;
    private String userMembershipStatus; // ACTIVE, REMOVED, LEFT, PENDING, null
    private String userRole; // ADMIN, COUNSELOR, MEMBER, null
    private String lastMessage;
    private Timestamp lastMessageTime;
    private int unreadCount;

    public Group() {}

    public long getGroupId() { return groupId; }
    public void setGroupId(long groupId) { this.groupId = groupId; }

    public String getGroupName() { return groupName; }
    public void setGroupName(String groupName) { this.groupName = groupName; }

    public String getGroupDescription() { return groupDescription; }
    public void setGroupDescription(String groupDescription) { this.groupDescription = groupDescription; }

    public String getGroupImage() { return groupImage; }
    public void setGroupImage(String groupImage) { this.groupImage = groupImage; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public long getCreatedBy() { return createdBy; }
    public void setCreatedBy(long createdBy) { this.createdBy = createdBy; }

    public String getCreatorName() { return creatorName; }
    public void setCreatorName(String creatorName) { this.creatorName = creatorName; }

    public Long getAssignedCounselorId() { return assignedCounselorId; }
    public void setAssignedCounselorId(Long assignedCounselorId) { this.assignedCounselorId = assignedCounselorId; }

    public String getCounselorName() { return counselorName; }
    public void setCounselorName(String counselorName) { this.counselorName = counselorName; }

    public String getVisibility() { return visibility; }
    public void setVisibility(String visibility) { this.visibility = visibility; }

    public boolean isJoinApprovalRequired() { return joinApprovalRequired; }
    public void setJoinApprovalRequired(boolean joinApprovalRequired) { this.joinApprovalRequired = joinApprovalRequired; }

    public String getGroupStatus() { return groupStatus; }
    public void setGroupStatus(String groupStatus) { this.groupStatus = groupStatus; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    public Timestamp getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Timestamp updatedAt) { this.updatedAt = updatedAt; }

    public int getTotalMembers() { return totalMembers; }
    public void setTotalMembers(int totalMembers) { this.totalMembers = totalMembers; }

    public String getUserMembershipStatus() { return userMembershipStatus; }
    public void setUserMembershipStatus(String userMembershipStatus) { this.userMembershipStatus = userMembershipStatus; }

    public String getUserRole() { return userRole; }
    public void setUserRole(String userRole) { this.userRole = userRole; }

    public String getLastMessage() { return lastMessage; }
    public void setLastMessage(String lastMessage) { this.lastMessage = lastMessage; }

    public Timestamp getLastMessageTime() { return lastMessageTime; }
    public void setLastMessageTime(Timestamp lastMessageTime) { this.lastMessageTime = lastMessageTime; }

    public int getUnreadCount() { return unreadCount; }
    public void setUnreadCount(int unreadCount) { this.unreadCount = unreadCount; }
}
