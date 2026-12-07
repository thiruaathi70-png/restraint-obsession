package com.restraintobsession.model;

import java.sql.Timestamp;

public class Discussion {
    private long discussionId;
    private long userId;
    private String authorName;
    private String authorRole;
    private String title;
    private String category;
    private String content;
    private String status; // OPEN, ANSWERED, CLOSED, HIDDEN, ACTIVE
    private String visibilityScope; // PUBLIC, PRIVATE
    private Long assignedCounselorId;
    private String assignedCounselorName;
    private Long moderatedBy;
    private Timestamp moderatedAt;
    private Long answeredBy;
    private String answeredByName;
    private Timestamp answeredAt;
    private Timestamp createdAt;
    private Timestamp updatedAt;
    private int repliesCount;

    public Discussion() {}

    public long getDiscussionId() { return discussionId; }
    public void setDiscussionId(long discussionId) { this.discussionId = discussionId; }

    public long getUserId() { return userId; }
    public void setUserId(long userId) { this.userId = userId; }

    public String getAuthorName() { return authorName; }
    public void setAuthorName(String authorName) { this.authorName = authorName; }

    public String getAuthorRole() { return authorRole; }
    public void setAuthorRole(String authorRole) { this.authorRole = authorRole; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getVisibilityScope() { return visibilityScope; }
    public void setVisibilityScope(String visibilityScope) { this.visibilityScope = visibilityScope; }

    public Long getAssignedCounselorId() { return assignedCounselorId; }
    public void setAssignedCounselorId(Long assignedCounselorId) { this.assignedCounselorId = assignedCounselorId; }

    public String getAssignedCounselorName() { return assignedCounselorName; }
    public void setAssignedCounselorName(String assignedCounselorName) { this.assignedCounselorName = assignedCounselorName; }

    public Long getModeratedBy() { return moderatedBy; }
    public void setModeratedBy(Long moderatedBy) { this.moderatedBy = moderatedBy; }

    public Timestamp getModeratedAt() { return moderatedAt; }
    public void setModeratedAt(Timestamp moderatedAt) { this.moderatedAt = moderatedAt; }

    public Long getAnsweredBy() { return answeredBy; }
    public void setAnsweredBy(Long answeredBy) { this.answeredBy = answeredBy; }

    public String getAnsweredByName() { return answeredByName; }
    public void setAnsweredByName(String answeredByName) { this.answeredByName = answeredByName; }

    public Timestamp getAnsweredAt() { return answeredAt; }
    public void setAnsweredAt(Timestamp answeredAt) { this.answeredAt = answeredAt; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    public Timestamp getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Timestamp updatedAt) { this.updatedAt = updatedAt; }

    public int getRepliesCount() { return repliesCount; }
    public void setRepliesCount(int repliesCount) { this.repliesCount = repliesCount; }
}
