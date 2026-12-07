package com.restraintobsession.model;

import java.sql.Time;
import java.sql.Timestamp;

public class CounselorAvailability {
    private long availabilityId;
    private long counselorId;
    private String dayOfWeek; // MONDAY .. SUNDAY
    private Time startTime;
    private Time endTime;
    private int sessionDurationMinutes;
    private boolean available;
    private Timestamp createdAt;
    private Timestamp updatedAt;

    public CounselorAvailability() {}

    public long getAvailabilityId() { return availabilityId; }
    public void setAvailabilityId(long availabilityId) { this.availabilityId = availabilityId; }

    public long getCounselorId() { return counselorId; }
    public void setCounselorId(long counselorId) { this.counselorId = counselorId; }

    public String getDayOfWeek() { return dayOfWeek; }
    public void setDayOfWeek(String dayOfWeek) { this.dayOfWeek = dayOfWeek; }

    public Time getStartTime() { return startTime; }
    public void setStartTime(Time startTime) { this.startTime = startTime; }

    public Time getEndTime() { return endTime; }
    public void setEndTime(Time endTime) { this.endTime = endTime; }

    public int getSessionDurationMinutes() { return sessionDurationMinutes; }
    public void setSessionDurationMinutes(int sessionDurationMinutes) { this.sessionDurationMinutes = sessionDurationMinutes; }

    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    public Timestamp getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Timestamp updatedAt) { this.updatedAt = updatedAt; }
}
