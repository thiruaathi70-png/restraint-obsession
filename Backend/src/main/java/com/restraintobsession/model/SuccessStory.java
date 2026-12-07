package com.restraintobsession.model;

import java.sql.Timestamp;

/**
 * Domain model for moderated recovery Success Stories backed by `success_stories`.
 */
public class SuccessStory {
    private long storyId;
    private Long userId;
    private String authorDisplayName;
    private String addictionFocus;
    private String recoveryMilestone;
    private String title;
    private String storySummary;
    private String storyContent;
    private String status; // PENDING, APPROVED, REJECTED
    private Long moderatedBy;
    private String moderatorName;
    private Timestamp moderatedAt;
    private String moderationNotes;
    private Timestamp createdAt;
    private Timestamp updatedAt;

    public long getStoryId() { return storyId; }
    public void setStoryId(long storyId) { this.storyId = storyId; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getAuthorDisplayName() { return authorDisplayName; }
    public void setAuthorDisplayName(String authorDisplayName) { this.authorDisplayName = authorDisplayName; }

    public String getAddictionFocus() { return addictionFocus; }
    public void setAddictionFocus(String addictionFocus) { this.addictionFocus = addictionFocus; }

    public String getRecoveryMilestone() { return recoveryMilestone; }
    public void setRecoveryMilestone(String recoveryMilestone) { this.recoveryMilestone = recoveryMilestone; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getStorySummary() { return storySummary; }
    public void setStorySummary(String storySummary) { this.storySummary = storySummary; }

    public String getStoryContent() { return storyContent; }
    public void setStoryContent(String storyContent) { this.storyContent = storyContent; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Long getModeratedBy() { return moderatedBy; }
    public void setModeratedBy(Long moderatedBy) { this.moderatedBy = moderatedBy; }

    public String getModeratorName() { return moderatorName; }
    public void setModeratorName(String moderatorName) { this.moderatorName = moderatorName; }

    public Timestamp getModeratedAt() { return moderatedAt; }
    public void setModeratedAt(Timestamp moderatedAt) { this.moderatedAt = moderatedAt; }

    public String getModerationNotes() { return moderationNotes; }
    public void setModerationNotes(String moderationNotes) { this.moderationNotes = moderationNotes; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    public Timestamp getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Timestamp updatedAt) { this.updatedAt = updatedAt; }
}
