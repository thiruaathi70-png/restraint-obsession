package com.restraint.model;

import java.io.Serializable;
import java.sql.Timestamp;

public class CounselorProfile implements Serializable {
    private static final long serialVersionUID = 1L;

    private int counselorId;
    private int userId;
    private String qualification;
    private String specialization;
    private int experienceYears;
    private String licenseNumber;
    private String bio;
    private String documentPath;
    private String profileImage;
    private String approvalStatus; // PENDING, APPROVED, REJECTED
    private Integer approvedBy;
    private Timestamp approvedAt;
    private String rejectionReason;
    private String emailDeliveryStatus;
    private String emailLastError;
    private Timestamp emailLastAttemptAt;
    private Timestamp createdAt;
    private Timestamp updatedAt;

    // Joined user fields
    private String fullName;
    private String email;
    private String phone;
    private String accountStatus;

    public CounselorProfile() {}

    public int getCounselorId() { return counselorId; }
    public void setCounselorId(int counselorId) { this.counselorId = counselorId; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public String getQualification() { return qualification; }
    public void setQualification(String qualification) { this.qualification = qualification; }

    public String getSpecialization() { return specialization; }
    public void setSpecialization(String specialization) { this.specialization = specialization; }

    public int getExperienceYears() { return experienceYears; }
    public void setExperienceYears(int experienceYears) { this.experienceYears = experienceYears; }

    public String getLicenseNumber() { return licenseNumber; }
    public void setLicenseNumber(String licenseNumber) { this.licenseNumber = licenseNumber; }

    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }

    public String getDocumentPath() { return documentPath; }
    public void setDocumentPath(String documentPath) { this.documentPath = documentPath; }

    public String getProfileImage() { return profileImage; }
    public void setProfileImage(String profileImage) { this.profileImage = profileImage; }

    public String getApprovalStatus() { return approvalStatus; }
    public void setApprovalStatus(String approvalStatus) { this.approvalStatus = approvalStatus; }

    public Integer getApprovedBy() { return approvedBy; }
    public void setApprovedBy(Integer approvedBy) { this.approvedBy = approvedBy; }

    public Timestamp getApprovedAt() { return approvedAt; }
    public void setApprovedAt(Timestamp approvedAt) { this.approvedAt = approvedAt; }

    public String getRejectionReason() { return rejectionReason; }
    public void setRejectionReason(String rejectionReason) { this.rejectionReason = rejectionReason; }

    public String getEmailDeliveryStatus() { return emailDeliveryStatus; }
    public void setEmailDeliveryStatus(String emailDeliveryStatus) { this.emailDeliveryStatus = emailDeliveryStatus; }

    public String getEmailLastError() { return emailLastError; }
    public void setEmailLastError(String emailLastError) { this.emailLastError = emailLastError; }

    public Timestamp getEmailLastAttemptAt() { return emailLastAttemptAt; }
    public void setEmailLastAttemptAt(Timestamp emailLastAttemptAt) { this.emailLastAttemptAt = emailLastAttemptAt; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    public Timestamp getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Timestamp updatedAt) { this.updatedAt = updatedAt; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getAccountStatus() { return accountStatus; }
    public void setAccountStatus(String accountStatus) { this.accountStatus = accountStatus; }

    public boolean isApproved() { return "APPROVED".equalsIgnoreCase(approvalStatus); }
    public boolean isPending() { return "PENDING".equalsIgnoreCase(approvalStatus); }
    public boolean isRejected() { return "REJECTED".equalsIgnoreCase(approvalStatus); }
}
