package com.restraintobsession.model;

import java.sql.Timestamp;

public class CounselingRequest {
    private long counselingRequestId;
    private Long requestId; // Alias for JSON serialization
    private long memberId;
    private Long counselorId;
    private String consultationType; // VIDEO, AUDIO, CHAT
    private String subject;
    private String message;
    private String requestMessage; // Alias
    private Timestamp preferredDate;
    private Timestamp preferredEndDate;
    private Integer sessionDurationMinutes;
    private Timestamp requestedAt; // Alias
    private String status; // PENDING, ACCEPTED, REJECTED, COMPLETED, CANCELLED
    private String requestStatus; // Alias
    private String counselorResponse;
    private Timestamp acceptedAt;
    private Timestamp rejectedAt;
    private String sessionId;
    private String sessionStatus; // NOT_STARTED, ACTIVE, COMPLETED, CANCELLED
    private Timestamp sessionStartedAt;
    private Timestamp sessionEndedAt;
    private Timestamp createdAt;
    private Timestamp updatedAt;

    // Joined member details
    private String memberName;
    private String memberEmail;
    private String memberPhone;
    private String memberGender;
    private String memberBio;

    // Joined counselor details
    private String counselorName;
    private String counselorEmail;
    private String counselorQualification;
    private String counselorSpecialization;
    private int counselorExperienceYears;

    public CounselingRequest() {}

    public long getCounselingRequestId() { return counselingRequestId; }
    public void setCounselingRequestId(long id) {
        this.counselingRequestId = id;
        this.requestId = id;
    }

    public Long getRequestId() { return requestId != null ? requestId : counselingRequestId; }
    public void setRequestId(Long id) {
        this.requestId = id;
        if (id != null) this.counselingRequestId = id;
    }

    public long getMemberId() { return memberId; }
    public void setMemberId(long memberId) { this.memberId = memberId; }

    public Long getCounselorId() { return counselorId; }
    public void setCounselorId(Long counselorId) { this.counselorId = counselorId; }

    public String getConsultationType() { return consultationType != null ? consultationType : "VIDEO"; }
    public void setConsultationType(String consultationType) { this.consultationType = consultationType; }

    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }

    public String getMessage() { return message; }
    public void setMessage(String message) {
        this.message = message;
        this.requestMessage = message;
    }

    public String getRequestMessage() { return requestMessage != null ? requestMessage : message; }
    public void setRequestMessage(String msg) {
        this.requestMessage = msg;
        this.message = msg;
    }

    public Timestamp getPreferredDate() { return preferredDate; }
    public void setPreferredDate(Timestamp preferredDate) {
        this.preferredDate = preferredDate;
        this.requestedAt = preferredDate;
    }

    public Timestamp getPreferredEndDate() { return preferredEndDate; }
    public void setPreferredEndDate(Timestamp preferredEndDate) { this.preferredEndDate = preferredEndDate; }

    public Integer getSessionDurationMinutes() { return sessionDurationMinutes; }
    public void setSessionDurationMinutes(Integer sessionDurationMinutes) { this.sessionDurationMinutes = sessionDurationMinutes; }

    public Timestamp getRequestedAt() { return requestedAt != null ? requestedAt : preferredDate; }
    public void setRequestedAt(Timestamp requestedAt) {
        this.requestedAt = requestedAt;
        this.preferredDate = requestedAt;
    }

    public String getStatus() { return status; }
    public void setStatus(String status) {
        this.status = status;
        this.requestStatus = status;
    }

    public String getRequestStatus() { return requestStatus != null ? requestStatus : status; }
    public void setRequestStatus(String status) {
        this.requestStatus = status;
        this.status = status;
    }

    public String getCounselorResponse() { return counselorResponse; }
    public void setCounselorResponse(String counselorResponse) { this.counselorResponse = counselorResponse; }

    public Timestamp getAcceptedAt() { return acceptedAt; }
    public void setAcceptedAt(Timestamp acceptedAt) { this.acceptedAt = acceptedAt; }

    public Timestamp getRejectedAt() { return rejectedAt; }
    public void setRejectedAt(Timestamp rejectedAt) { this.rejectedAt = rejectedAt; }

    public String getSessionId() { return sessionId; }
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }

    public String getSessionStatus() { return sessionStatus != null ? sessionStatus : "NOT_STARTED"; }
    public void setSessionStatus(String sessionStatus) { this.sessionStatus = sessionStatus; }

    public Timestamp getSessionStartedAt() { return sessionStartedAt; }
    public void setSessionStartedAt(Timestamp sessionStartedAt) { this.sessionStartedAt = sessionStartedAt; }

    public Timestamp getSessionEndedAt() { return sessionEndedAt; }
    public void setSessionEndedAt(Timestamp sessionEndedAt) { this.sessionEndedAt = sessionEndedAt; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    public Timestamp getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Timestamp updatedAt) { this.updatedAt = updatedAt; }

    public String getMemberName() { return memberName; }
    public void setMemberName(String memberName) { this.memberName = memberName; }

    public String getMemberEmail() { return memberEmail; }
    public void setMemberEmail(String memberEmail) { this.memberEmail = memberEmail; }

    public String getMemberPhone() { return memberPhone; }
    public void setMemberPhone(String memberPhone) { this.memberPhone = memberPhone; }

    public String getMemberGender() { return memberGender; }
    public void setMemberGender(String memberGender) { this.memberGender = memberGender; }

    public String getMemberBio() { return memberBio; }
    public void setMemberBio(String memberBio) { this.memberBio = memberBio; }

    public String getCounselorName() { return counselorName; }
    public void setCounselorName(String counselorName) { this.counselorName = counselorName; }

    public String getCounselorEmail() { return counselorEmail; }
    public void setCounselorEmail(String counselorEmail) { this.counselorEmail = counselorEmail; }

    public String getCounselorQualification() { return counselorQualification; }
    public void setCounselorQualification(String q) { this.counselorQualification = q; }

    public String getCounselorSpecialization() { return counselorSpecialization; }
    public void setCounselorSpecialization(String s) { this.counselorSpecialization = s; }

    public int getCounselorExperienceYears() { return counselorExperienceYears; }
    public void setCounselorExperienceYears(int exp) { this.counselorExperienceYears = exp; }
}
