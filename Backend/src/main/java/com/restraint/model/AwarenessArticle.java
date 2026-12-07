package com.restraint.model;

import java.io.Serializable;
import java.sql.Timestamp;

public class AwarenessArticle implements Serializable {
    private static final long serialVersionUID = 1L;

    private int articleId;
    private String title;
    private String category;
    private String tags;
    private String summary;
    private String content;
    private String featuredImage;
    private String readingTime;
    private Integer authorId;
    private String status; // DRAFT, PUBLISHED, ARCHIVED
    private Timestamp publishedAt;
    private Timestamp createdAt;
    private Timestamp updatedAt;

    // Joined author
    private String authorName;

    public AwarenessArticle() {}

    public int getArticleId() { return articleId; }
    public void setArticleId(int articleId) { this.articleId = articleId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getTags() { return tags; }
    public void setTags(String tags) { this.tags = tags; }

    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getFeaturedImage() { return featuredImage; }
    public void setFeaturedImage(String featuredImage) { this.featuredImage = featuredImage; }

    public String getReadingTime() { return readingTime; }
    public void setReadingTime(String readingTime) { this.readingTime = readingTime; }

    public Integer getAuthorId() { return authorId; }
    public void setAuthorId(Integer authorId) { this.authorId = authorId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Timestamp getPublishedAt() { return publishedAt; }
    public void setPublishedAt(Timestamp publishedAt) { this.publishedAt = publishedAt; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    public Timestamp getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Timestamp updatedAt) { this.updatedAt = updatedAt; }

    public String getAuthorName() { return authorName; }
    public void setAuthorName(String authorName) { this.authorName = authorName; }

    public boolean isPublished() { return "PUBLISHED".equalsIgnoreCase(status); }
    public boolean isDraft() { return "DRAFT".equalsIgnoreCase(status); }
    public boolean isArchived() { return "ARCHIVED".equalsIgnoreCase(status); }
}
