package com.restraint.model;

import java.io.Serializable;
import java.sql.Timestamp;

public class AddictionType implements Serializable {
    private static final long serialVersionUID = 1L;

    private int addictionId;
    private String addictionName;
    private String shortDescription;
    private String fullDescription;
    private String symptoms;
    private String causes;
    private String preventionTips;
    private String imagePath;
    private String status; // ACTIVE, INACTIVE
    private Integer createdBy;
    private Timestamp createdAt;
    private Timestamp updatedAt;

    public AddictionType() {}

    public int getAddictionId() { return addictionId; }
    public void setAddictionId(int addictionId) { this.addictionId = addictionId; }

    public String getAddictionName() { return addictionName; }
    public void setAddictionName(String addictionName) { this.addictionName = addictionName; }

    public String getShortDescription() { return shortDescription; }
    public void setShortDescription(String shortDescription) { this.shortDescription = shortDescription; }

    public String getFullDescription() { return fullDescription; }
    public void setFullDescription(String fullDescription) { this.fullDescription = fullDescription; }

    public String getSymptoms() { return symptoms; }
    public void setSymptoms(String symptoms) { this.symptoms = symptoms; }

    public String getCauses() { return causes; }
    public void setCauses(String causes) { this.causes = causes; }

    public String getPreventionTips() { return preventionTips; }
    public void setPreventionTips(String preventionTips) { this.preventionTips = preventionTips; }

    public String getImagePath() { return imagePath; }
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Integer getCreatedBy() { return createdBy; }
    public void setCreatedBy(Integer createdBy) { this.createdBy = createdBy; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    public Timestamp getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Timestamp updatedAt) { this.updatedAt = updatedAt; }

    public boolean isActive() { return "ACTIVE".equalsIgnoreCase(status); }
}
