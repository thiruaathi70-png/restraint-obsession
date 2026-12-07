package com.restraintobsession.model;

import java.io.Serializable;
import java.sql.Timestamp;

public class GroupMember implements Serializable {
    private static final long serialVersionUID = 1L;

    private long membershipId;
    private long groupId;
    private long userId;
    private String fullName;
    private String email;
    private String role; // System role: MEMBER, COUNSELOR, ADMIN
    private String memberRole; // Group role: MEMBER, COUNSELOR, ADMIN
    private String membershipStatus; // ACTIVE, REMOVED, LEFT
    private Timestamp joinedAt;

    public GroupMember() {}

    public long getMembershipId() { return membershipId; }
    public void setMembershipId(long membershipId) { this.membershipId = membershipId; }

    public long getGroupId() { return groupId; }
    public void setGroupId(long groupId) { this.groupId = groupId; }

    public long getUserId() { return userId; }
    public void setUserId(long userId) { this.userId = userId; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public String getMemberRole() { return memberRole; }
    public void setMemberRole(String memberRole) { this.memberRole = memberRole; }

    public String getMembershipStatus() { return membershipStatus; }
    public void setMembershipStatus(String membershipStatus) { this.membershipStatus = membershipStatus; }

    public Timestamp getJoinedAt() { return joinedAt; }
    public void setJoinedAt(Timestamp joinedAt) { this.joinedAt = joinedAt; }
}
