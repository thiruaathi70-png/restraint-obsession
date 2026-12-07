package com.restraintobsession.model;

import java.io.Serializable;
import java.sql.Timestamp;

public class User implements Serializable {
    private static final long serialVersionUID = 1L;

    private long userId;
    private String fullName;
    private String email;
    private String phone;
    private String passwordHash;
    private String role; // ADMIN, COUNSELOR, MEMBER
    private String accountStatus; // ACTIVE, PENDING, SUSPENDED, INACTIVE
    private boolean emailVerified;
    private boolean mustChangePassword;
    private Timestamp passwordChangedAt;
    private Timestamp lastLogin;
    private Timestamp createdAt;
    private Timestamp updatedAt;

    // Additional transient fields for profile joins
    private String counselorApprovalStatus; // PENDING, APPROVED, REJECTED
    private String qualification;
    private String specialization;
    private String registrationNumber;

    public User() {}

    public long getUserId() { return userId; }
    public void setUserId(long userId) { this.userId = userId; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public String getAccountStatus() { return accountStatus; }
    public void setAccountStatus(String accountStatus) { this.accountStatus = accountStatus; }

    public boolean isEmailVerified() { return emailVerified; }
    public void setEmailVerified(boolean emailVerified) { this.emailVerified = emailVerified; }

    public boolean isMustChangePassword() { return mustChangePassword; }
    public void setMustChangePassword(boolean mustChangePassword) { this.mustChangePassword = mustChangePassword; }

    public Timestamp getPasswordChangedAt() { return passwordChangedAt; }
    public void setPasswordChangedAt(Timestamp passwordChangedAt) { this.passwordChangedAt = passwordChangedAt; }

    public Timestamp getLastLogin() { return lastLogin; }
    public void setLastLogin(Timestamp lastLogin) { this.lastLogin = lastLogin; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    public Timestamp getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Timestamp updatedAt) { this.updatedAt = updatedAt; }

    public String getCounselorApprovalStatus() { return counselorApprovalStatus; }
    public void setCounselorApprovalStatus(String status) { this.counselorApprovalStatus = status; }

    public String getQualification() { return qualification; }
    public void setQualification(String qualification) { this.qualification = qualification; }

    public String getSpecialization() { return specialization; }
    public void setSpecialization(String specialization) { this.specialization = specialization; }

    public String getRegistrationNumber() { return registrationNumber; }
    public void setRegistrationNumber(String regNo) { this.registrationNumber = regNo; }
}
