package com.restraint.model;

import java.io.Serializable;
import java.sql.Timestamp;

public class User implements Serializable {
    private static final long serialVersionUID = 1L;

    private int userId;
    private String fullName;
    private String email;
    private String phone;
    private String passwordHash;
    private String role; // ADMIN, MEMBER, COUNSELOR
    private String accountStatus; // PENDING, ACTIVE, BLOCKED
    private boolean mustChangePassword;
    private Timestamp passwordChangedAt;
    private Timestamp createdAt;
    private Timestamp updatedAt;

    // Additional helper fields from joined tables
    private String counselorApprovalStatus; // for counselors: PENDING, APPROVED, REJECTED

    public User() {}

    public User(int userId, String fullName, String email, String phone, String passwordHash, String role, String accountStatus) {
        this.userId = userId;
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.passwordHash = passwordHash;
        this.role = role;
        this.accountStatus = accountStatus;
    }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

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

    public boolean isMustChangePassword() { return mustChangePassword; }
    public void setMustChangePassword(boolean mustChangePassword) { this.mustChangePassword = mustChangePassword; }

    public Timestamp getPasswordChangedAt() { return passwordChangedAt; }
    public void setPasswordChangedAt(Timestamp passwordChangedAt) { this.passwordChangedAt = passwordChangedAt; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    public Timestamp getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Timestamp updatedAt) { this.updatedAt = updatedAt; }

    public String getCounselorApprovalStatus() { return counselorApprovalStatus; }
    public void setCounselorApprovalStatus(String counselorApprovalStatus) { this.counselorApprovalStatus = counselorApprovalStatus; }

    public boolean isAdmin() { return "ADMIN".equalsIgnoreCase(role); }
    public boolean isMember() { return "MEMBER".equalsIgnoreCase(role); }
    public boolean isCounselor() { return "COUNSELOR".equalsIgnoreCase(role); }
    public boolean isActive() { return "ACTIVE".equalsIgnoreCase(accountStatus); }
    public boolean isBlocked() { return "BLOCKED".equalsIgnoreCase(accountStatus); }
}
