package com.restraintobsession.model;

import java.sql.Timestamp;

public class CounselorProfile {
    private long counselorProfileId;
    private long userId;
    private String qualification;
    private String specialization;
    private String professionalRegistrationNumber;
    private int experienceYears;
    private String bio;
    private String documentPath;
    private String profileImage;
    private String verificationStatus; // PENDING, APPROVED, REJECTED
    private Long reviewedBy;
    private Timestamp reviewedAt;
    private String reviewNotes;
    private String emailDeliveryStatus; // NOT_SENT, SENT, MOCK_SENT, FAILED
    private String emailLastError;
    private Timestamp emailLastAttemptAt;
    private Timestamp createdAt;
    private Timestamp updatedAt;

    // Joined user details
    private String fullName;
    private String email;
    private String phone;
    private String accountStatus;
    private String reviewerName;

    public CounselorProfile() {}

    public long getCounselorProfileId() { return counselorProfileId; }
    public void setCounselorProfileId(long id) { this.counselorProfileId = id; }

    public long getUserId() { return userId; }
    public void setUserId(long userId) { this.userId = userId; }

    public String getQualification() { return qualification; }
    public void setQualification(String qualification) { this.qualification = qualification; }

    public String getSpecialization() { return specialization; }
    public void setSpecialization(String specialization) { this.specialization = specialization; }

    public String getProfessionalRegistrationNumber() { return professionalRegistrationNumber; }
    public void setProfessionalRegistrationNumber(String regNo) { this.professionalRegistrationNumber = regNo; }

    public int getExperienceYears() { return experienceYears; }
    public void setExperienceYears(int experienceYears) { this.experienceYears = experienceYears; }

    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }

    public String getDocumentPath() { return documentPath; }
    public void setDocumentPath(String documentPath) { this.documentPath = documentPath; }

    public String getProfileImage() { return profileImage; }
    public void setProfileImage(String profileImage) { this.profileImage = profileImage; }

    public String getVerificationStatus() { return verificationStatus; }
    public void setVerificationStatus(String status) { this.verificationStatus = status; }

    public Long getReviewedBy() { return reviewedBy; }
    public void setReviewedBy(Long reviewedBy) { this.reviewedBy = reviewedBy; }

    public Timestamp getReviewedAt() { return reviewedAt; }
    public void setReviewedAt(Timestamp reviewedAt) { this.reviewedAt = reviewedAt; }

    public String getReviewNotes() { return reviewNotes; }
    public void setReviewNotes(String reviewNotes) { this.reviewNotes = reviewNotes; }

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

    public String getReviewerName() { return reviewerName; }
    public void setReviewerName(String reviewerName) { this.reviewerName = reviewerName; }
}
