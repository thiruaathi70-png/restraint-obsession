package com.restraint.model;

import java.io.Serializable;
import java.sql.Timestamp;

public class SupportGroup implements Serializable {
    private static final long serialVersionUID = 1L;

    private int groupId;
    private String groupName;
    private String category;
    private String description;
    private Integer createdBy;
    private String meetingType; // ONLINE, OFFLINE, BOTH
    private String meetingDetails;
    private int maxMembers;
    private String status; // ACTIVE, INACTIVE
    private Timestamp createdAt;
    private Timestamp updatedAt;

    // Computed / Joined fields
    private int currentMemberCount;
    private String creatorName;
    private String userMembershipStatus; // JOINED, LEFT, REMOVED or null

    public SupportGroup() {}

    public int getGroupId() { return groupId; }
    public void setGroupId(int groupId) { this.groupId = groupId; }

    public String getGroupName() { return groupName; }
    public void setGroupName(String groupName) { this.groupName = groupName; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Integer getCreatedBy() { return createdBy; }
    public void setCreatedBy(Integer createdBy) { this.createdBy = createdBy; }

    public String getMeetingType() { return meetingType; }
    public void setMeetingType(String meetingType) { this.meetingType = meetingType; }

    public String getMeetingDetails() { return meetingDetails; }
    public void setMeetingDetails(String meetingDetails) { this.meetingDetails = meetingDetails; }

    public int getMaxMembers() { return maxMembers; }
    public void setMaxMembers(int maxMembers) { this.maxMembers = maxMembers; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    public Timestamp getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Timestamp updatedAt) { this.updatedAt = updatedAt; }

    public int getCurrentMemberCount() { return currentMemberCount; }
    public void setCurrentMemberCount(int currentMemberCount) { this.currentMemberCount = currentMemberCount; }

    public String getCreatorName() { return creatorName; }
    public void setCreatorName(String creatorName) { this.creatorName = creatorName; }

    public String getUserMembershipStatus() { return userMembershipStatus; }
    public void setUserMembershipStatus(String userMembershipStatus) { this.userMembershipStatus = userMembershipStatus; }

    public boolean isFull() { return maxMembers > 0 && currentMemberCount >= maxMembers; }
    public boolean isActive() { return "ACTIVE".equalsIgnoreCase(status); }
}
