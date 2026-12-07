package com.restraint.model;

import java.io.Serializable;
import java.sql.Timestamp;

public class RehabilitationCenterReview implements Serializable {
    private static final long serialVersionUID = 1L;

    private int reviewId;
    private int centerId;
    private int userId;
    private int rating;
    private String reviewText;
    private String status; // PENDING, PUBLISHED, HIDDEN
    private Integer reviewedBy;
    private Timestamp reviewedAt;
    private Timestamp createdAt;
    private Timestamp updatedAt;

    // Joined fields
    private String userName;
    private String centerName;

    public RehabilitationCenterReview() {}

    public int getReviewId() { return reviewId; }
    public void setReviewId(int reviewId) { this.reviewId = reviewId; }

    public int getCenterId() { return centerId; }
    public void setCenterId(int centerId) { this.centerId = centerId; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public int getRating() { return rating; }
    public void setRating(int rating) { this.rating = rating; }

    public String getReviewText() { return reviewText; }
    public void setReviewText(String reviewText) { this.reviewText = reviewText; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Integer getReviewedBy() { return reviewedBy; }
    public void setReviewedBy(Integer reviewedBy) { this.reviewedBy = reviewedBy; }

    public Timestamp getReviewedAt() { return reviewedAt; }
    public void setReviewedAt(Timestamp reviewedAt) { this.reviewedAt = reviewedAt; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    public Timestamp getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Timestamp updatedAt) { this.updatedAt = updatedAt; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public String getCenterName() { return centerName; }
    public void setCenterName(String centerName) { this.centerName = centerName; }

    public boolean isPublished() { return "PUBLISHED".equalsIgnoreCase(status); }
    public boolean isPending() { return "PENDING".equalsIgnoreCase(status); }
    public boolean isHidden() { return "HIDDEN".equalsIgnoreCase(status); }
}
