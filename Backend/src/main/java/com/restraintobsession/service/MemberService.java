package com.restraintobsession.service;

import com.restraintobsession.dao.MemberGoalDAO;
import com.restraintobsession.dao.MemberProfileDAO;
import com.restraintobsession.model.MemberGoal;
import com.restraintobsession.model.MemberProfile;
import java.sql.Date;
import java.util.List;

public class MemberService {

    private final MemberProfileDAO memberProfileDAO = new MemberProfileDAO();
    private final MemberGoalDAO memberGoalDAO = new MemberGoalDAO();

    public MemberProfile getMemberProfile(long userId) {
        return memberProfileDAO.getByUserId(userId);
    }

    /**
     * Updates permitted profile fields only.
     * Name, email, role, and verification status are strictly protected and immutable.
     */
    public boolean updateMemberProfile(long userId, String phone, String gender, String dobStr,
                                       String address, String emergencyName, String emergencyPhone) {
        return updateMemberProfile(userId, phone, gender, dobStr, address, emergencyName, emergencyPhone,
                null, null, null, null, null, null, null);
    }

    public boolean updateMemberProfile(long userId, String phone, String gender, String dobStr,
                                       String address, String emergencyName, String emergencyPhone,
                                       String state, String district, String city, String area,
                                       String pincode, Double latitude, Double longitude) {
        MemberProfile profile = new MemberProfile();
        profile.setUserId(userId);
        profile.setGender(gender != null ? gender.trim() : null);
        if (dobStr != null && !dobStr.trim().isEmpty()) {
            try { profile.setDateOfBirth(Date.valueOf(dobStr.trim())); } catch (Exception ignored) {}
        }
        profile.setAddress(address != null ? address.trim() : null);
        profile.setState(state != null ? state.trim() : null);
        profile.setDistrict(district != null ? district.trim() : null);
        profile.setCity(city != null ? city.trim() : null);
        profile.setArea(area != null ? area.trim() : null);
        profile.setPincode(pincode != null ? pincode.trim() : null);
        profile.setLatitude(latitude);
        profile.setLongitude(longitude);
        profile.setEmergencyContactName(emergencyName != null ? emergencyName.trim() : null);
        profile.setEmergencyContactPhone(emergencyPhone != null ? emergencyPhone.trim() : null);

        return memberProfileDAO.updateProfile(profile, phone != null ? phone.trim() : null);
    }

    public List<MemberGoal> listMemberGoals(long memberId) {
        return memberGoalDAO.listByMemberId(memberId);
    }

    public MemberGoal getMemberGoal(long goalId, long memberId) {
        return memberGoalDAO.getByIdAndMemberId(goalId, memberId);
    }

    public long addGoal(long memberId, String title, String description, String targetDateStr, String status, int progress) {
        if (title == null || title.trim().isEmpty()) {
            throw new IllegalArgumentException("Goal title is required");
        }
        MemberGoal goal = new MemberGoal();
        goal.setMemberId(memberId);
        goal.setGoalTitle(title.trim());
        goal.setDescription(description != null ? description.trim() : null);
        if (targetDateStr != null && !targetDateStr.trim().isEmpty()) {
            try { goal.setTargetDate(Date.valueOf(targetDateStr.trim())); } catch (Exception ignored) {}
        }
        goal.setStatus(status != null ? status.toUpperCase() : "IN_PROGRESS");
        goal.setProgressPercentage(Math.max(0, Math.min(100, progress)));

        return memberGoalDAO.create(goal);
    }

    public boolean updateGoal(long memberId, long goalId, String title, String description, String targetDateStr, String status, int progress) {
        // Enforce member ownership
        MemberGoal existing = memberGoalDAO.getByIdAndMemberId(goalId, memberId);
        if (existing == null) {
            return false;
        }

        if (title != null && !title.trim().isEmpty()) existing.setGoalTitle(title.trim());
        if (description != null) existing.setDescription(description.trim());
        if (targetDateStr != null && !targetDateStr.trim().isEmpty()) {
            try { existing.setTargetDate(Date.valueOf(targetDateStr.trim())); } catch (Exception ignored) {}
        }
        if (status != null && !status.trim().isEmpty()) existing.setStatus(status.toUpperCase());
        existing.setProgressPercentage(Math.max(0, Math.min(100, progress)));

        return memberGoalDAO.update(existing);
    }

    public boolean deleteGoal(long memberId, long goalId) {
        return memberGoalDAO.delete(goalId, memberId);
    }
}
