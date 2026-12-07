package com.restraintobsession.model;

import java.sql.Timestamp;

public class DiscussionComment {
    private long commentId;
    private long discussionId;
    private long userId;
    private String authorName;
    private String authorRole;
    private String commentText;
    private String status; // ACTIVE, HIDDEN
    private boolean officialAnswer;
    private Timestamp createdAt;
    private Timestamp updatedAt;

    public DiscussionComment() {}

    public long getCommentId() { return commentId; }
    public void setCommentId(long commentId) { this.commentId = commentId; }

    public long getDiscussionId() { return discussionId; }
    public void setDiscussionId(long discussionId) { this.discussionId = discussionId; }

    public long getUserId() { return userId; }
    public void setUserId(long userId) { this.userId = userId; }

    public String getAuthorName() { return authorName; }
    public void setAuthorName(String authorName) { this.authorName = authorName; }

    public String getAuthorRole() { return authorRole; }
    public void setAuthorRole(String authorRole) { this.authorRole = authorRole; }

    public String getCommentText() { return commentText; }
    public void setCommentText(String commentText) { this.commentText = commentText; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public boolean isOfficialAnswer() { return officialAnswer; }
    public void setOfficialAnswer(boolean officialAnswer) { this.officialAnswer = officialAnswer; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    public Timestamp getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Timestamp updatedAt) { this.updatedAt = updatedAt; }
}
