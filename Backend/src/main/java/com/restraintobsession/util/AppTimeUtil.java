package com.restraintobsession.util;

import java.io.InputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.logging.Logger;

/**
 * Central application date/time utility anchored to the configured application timezone
 * (defaults to Asia/Kolkata for IST +05:30).
 */
public final class AppTimeUtil {

    private static final Logger LOGGER = Logger.getLogger(AppTimeUtil.class.getName());
    private static final ZoneId APP_ZONE = resolveZoneId();
    private static final DateTimeFormatter LABEL_FMT = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy", Locale.ENGLISH);

    private AppTimeUtil() {}

    private static ZoneId resolveZoneId() {
        String tz = System.getenv("APP_TIMEZONE");
        if (tz == null || tz.trim().isEmpty()) {
            Properties props = new Properties();
            try (InputStream in = AppTimeUtil.class.getClassLoader().getResourceAsStream("db.properties")) {
                if (in != null) {
                    props.load(in);
                    tz = props.getProperty("app.timezone");
                }
            } catch (Exception ignored) {}
        }
        if (tz != null && !tz.trim().isEmpty()) {
            try {
                return ZoneId.of(tz.trim());
            } catch (Exception e) {
                LOGGER.warning("Invalid app.timezone '" + tz + "', falling back to Asia/Kolkata");
            }
        }
        return ZoneId.of("Asia/Kolkata");
    }

    public static ZoneId getAppZoneId() {
        return APP_ZONE;
    }

    public static LocalDate today() {
        return LocalDate.now(APP_ZONE);
    }

    public static LocalTime nowTime() {
        return LocalTime.now(APP_ZONE);
    }

    public static LocalDateTime nowDateTime() {
        return LocalDateTime.now(APP_ZONE);
    }

    /**
     * Booking is strictly allowed for today, tomorrow, and the day after tomorrow (3 calendar days).
     */
    public static boolean isWithinBookingWindow(LocalDate date) {
        if (date == null) return false;
        LocalDate today = today();
        LocalDate maxDate = today.plusDays(2);
        return !date.isBefore(today) && !date.isAfter(maxDate);
    }

    /**
     * Checks whether a given date+time is strictly in the future relative to server time in APP_ZONE.
     */
    public static boolean isFutureSlot(LocalDate date, LocalTime time) {
        if (date == null || time == null) return false;
        LocalDate today = today();
        if (date.isAfter(today)) {
            return true;
        }
        if (date.isBefore(today)) {
            return false;
        }
        return time.isAfter(nowTime());
    }

    public static List<Map<String, Object>> getBookingWindowMetadata() {
        LocalDate today = today();
        List<Map<String, Object>> dates = new ArrayList<>();
        String[] relLabels = {"Today", "Tomorrow", "Day After Tomorrow"};
        for (int i = 0; i <= 2; i++) {
            LocalDate d = today.plusDays(i);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("date", d.toString());
            item.put("relativeLabel", relLabels[i]);
            item.put("displayLabel", relLabels[i] + " (" + d.format(LABEL_FMT) + ")");
            item.put("dayOfWeek", d.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH).toUpperCase(Locale.ENGLISH));
            dates.add(item);
        }
        return dates;
    }
}
