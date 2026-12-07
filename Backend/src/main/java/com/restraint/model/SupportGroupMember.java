package com.restraint.model;

import java.io.Serializable;
import java.sql.Timestamp;

public class SupportGroupMember implements Serializable {
    private static final long serialVersionUID = 1L;

    private int membershipId;
    private int groupId;
    private int userId;
    private Timestamp joinedAt;
    private String membershipStatus; // JOINED, LEFT, REMOVED

    // Joined fields
    private String memberName;
    private String memberEmail;
    private String groupName;

    public SupportGroupMember() {}

    public int getMembershipId() { return membershipId; }
    public void setMembershipId(int membershipId) { this.membershipId = membershipId; }

    public int getGroupId() { return groupId; }
    public void setGroupId(int groupId) { this.groupId = groupId; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public Timestamp getJoinedAt() { return joinedAt; }
    public void setJoinedAt(Timestamp joinedAt) { this.joinedAt = joinedAt; }

    public String getMembershipStatus() { return membershipStatus; }
    public void setMembershipStatus(String membershipStatus) { this.membershipStatus = membershipStatus; }

    public String getMemberName() { return memberName; }
    public void setMemberName(String memberName) { this.memberName = memberName; }

    public String getMemberEmail() { return memberEmail; }
    public void setMemberEmail(String memberEmail) { this.memberEmail = memberEmail; }

    public String getGroupName() { return groupName; }
    public void setGroupName(String groupName) { this.groupName = groupName; }
}
