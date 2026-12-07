package com.restraint.model;

import java.io.Serializable;
import java.sql.Date;
import java.sql.Time;
import java.sql.Timestamp;

public class CounselingAppointment implements Serializable {
    private static final long serialVersionUID = 1L;

    private int appointmentId;
    private int memberId;
    private Integer counselorId;
    private Date appointmentDate;
    private Time appointmentTime;
    private String counselingType; // ONLINE, IN_PERSON
    private String reason;
    private String meetingLink;
    private String counselorNotes;
    private String status; // PENDING, APPROVED, REJECTED, COMPLETED, CANCELLED
    private Timestamp createdAt;
    private Timestamp updatedAt;

    // Joined member fields
    private String memberName;
    private String memberEmail;
    private String memberPhone;

    // Joined counselor fields
    private String counselorName;
    private String counselorEmail;
    private String counselorSpecialization;

    public CounselingAppointment() {}

    public int getAppointmentId() { return appointmentId; }
    public void setAppointmentId(int appointmentId) { this.appointmentId = appointmentId; }

    public int getMemberId() { return memberId; }
    public void setMemberId(int memberId) { this.memberId = memberId; }

    public Integer getCounselorId() { return counselorId; }
    public void setCounselorId(Integer counselorId) { this.counselorId = counselorId; }

    public Date getAppointmentDate() { return appointmentDate; }
    public void setAppointmentDate(Date appointmentDate) { this.appointmentDate = appointmentDate; }

    public Time getAppointmentTime() { return appointmentTime; }
    public void setAppointmentTime(Time appointmentTime) { this.appointmentTime = appointmentTime; }

    public String getCounselingType() { return counselingType; }
    public void setCounselingType(String counselingType) { this.counselingType = counselingType; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getMeetingLink() { return meetingLink; }
    public void setMeetingLink(String meetingLink) { this.meetingLink = meetingLink; }

    public String getCounselorNotes() { return counselorNotes; }
    public void setCounselorNotes(String counselorNotes) { this.counselorNotes = counselorNotes; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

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

    public String getCounselorName() { return counselorName; }
    public void setCounselorName(String counselorName) { this.counselorName = counselorName; }

    public String getCounselorEmail() { return counselorEmail; }
    public void setCounselorEmail(String counselorEmail) { this.counselorEmail = counselorEmail; }

    public String getCounselorSpecialization() { return counselorSpecialization; }
    public void setCounselorSpecialization(String counselorSpecialization) { this.counselorSpecialization = counselorSpecialization; }

    public boolean isPending() { return "PENDING".equalsIgnoreCase(status); }
    public boolean isApproved() { return "APPROVED".equalsIgnoreCase(status); }
    public boolean isRejected() { return "REJECTED".equalsIgnoreCase(status); }
    public boolean isCompleted() { return "COMPLETED".equalsIgnoreCase(status); }
    public boolean isCancelled() { return "CANCELLED".equalsIgnoreCase(status); }
}
