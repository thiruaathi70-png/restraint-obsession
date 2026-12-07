package com.restraint.util;

import java.sql.Date;
import java.sql.Time;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;

/**
 * Utility for date, time, and timestamp formatting.
 */
public class DateTimeUtil {

    private static final String DATE_FORMAT = "dd MMM yyyy";
    private static final String TIME_FORMAT = "hh:mm a";
    private static final String DATE_TIME_FORMAT = "dd MMM yyyy, hh:mm a";

    public static String formatDate(Date date) {
        if (date == null) return "-";
        return new SimpleDateFormat(DATE_FORMAT).format(date);
    }

    public static String formatTime(Time time) {
        if (time == null) return "-";
        return new SimpleDateFormat(TIME_FORMAT).format(time);
    }

    public static String formatTimestamp(Timestamp ts) {
        if (ts == null) return "-";
        return new SimpleDateFormat(DATE_TIME_FORMAT).format(ts);
    }

    public static Date parseDate(String dateStr) {
        if (dateStr == null || dateStr.trim().isEmpty()) return null;
        try {
            return Date.valueOf(dateStr.trim());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public static Time parseTime(String timeStr) {
        if (timeStr == null || timeStr.trim().isEmpty()) return null;
        try {
            String trimmed = timeStr.trim();
            if (trimmed.length() == 5) {
                trimmed += ":00";
            }
            return Time.valueOf(trimmed);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
