package com.restraintobsession.dao;

import com.restraintobsession.config.DBConfig;
import com.restraintobsession.model.CounselingRequest;
import com.restraintobsession.model.CounselorAvailability;
import com.restraintobsession.util.AppTimeUtil;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

public class CounselingRequestDAO {

    public static final int EARLY_ENTRY_GRACE_MINUTES = 5;
    public static final int DEFAULT_SESSION_DURATION_MINUTES = 60;

    public static class SessionAccessResult {
        public final boolean allowed;
        public final int httpStatus;
        public final String message;
        public final LocalDateTime windowStart;
        public final LocalDateTime windowEnd;

        public SessionAccessResult(boolean allowed, int httpStatus, String message,
                                   LocalDateTime windowStart, LocalDateTime windowEnd) {
            this.allowed = allowed;
            this.httpStatus = httpStatus;
            this.message = message;
            this.windowStart = windowStart;
            this.windowEnd = windowEnd;
        }
    }

    public SessionAccessResult validateSessionAccess(CounselingRequest cr, long userId) {
        if (cr == null) {
            return new SessionAccessResult(false, 404, "Consultation booking not found.", null, null);
        }

        boolean isMember = (cr.getMemberId() == userId);
        boolean isCounselor = (cr.getCounselorId() != null && cr.getCounselorId().longValue() == userId);
        if (!isMember && !isCounselor) {
            return new SessionAccessResult(false, 403,
                    "Access denied: You are not an authorized participant for this private consultation session.", null, null);
        }

        String status = cr.getStatus() != null ? cr.getStatus().trim().toUpperCase() : "PENDING";
        String sessionStatus = cr.getSessionStatus() != null ? cr.getSessionStatus().trim().toUpperCase() : "NOT_STARTED";

        if ("PENDING".equals(status)) {
            return new SessionAccessResult(false, 403,
                    "Consultation request is pending approval. You cannot enter until the counselor accepts.", null, null);
        }
        if ("REJECTED".equals(status)) {
            return new SessionAccessResult(false, 403,
                    "Consultation request was declined. Room access is prohibited.", null, null);
        }
        if ("CANCELLED".equals(status) || "CANCELLED".equals(sessionStatus)) {
            return new SessionAccessResult(false, 403,
                    "This consultation booking was cancelled. Access is prohibited.", null, null);
        }
        if ("COMPLETED".equals(status) || "COMPLETED".equals(sessionStatus)) {
            return new SessionAccessResult(false, 403,
                    "This consultation session has already ended.", null, null);
        }
        if (!"ACCEPTED".equals(status)) {
            return new SessionAccessResult(false, 403,
                    "Consultation access is only permitted for accepted bookings.", null, null);
        }

        if (cr.getPreferredDate() == null) {
            return new SessionAccessResult(false, 403,
                    "This booking does not have a valid scheduled time window.", null, null);
        }

        LocalDateTime scheduledStart = cr.getPreferredDate().toLocalDateTime().withSecond(0).withNano(0);
        int durationMinutes = DEFAULT_SESSION_DURATION_MINUTES;
        if (cr.getCounselorId() != null) {
            CounselorAvailabilityDAO availDAO = new CounselorAvailabilityDAO();
            try {
                List<CounselorAvailability> rules = availDAO.listActiveByCounselorAndDay(
                        cr.getCounselorId(), scheduledStart.getDayOfWeek().name(), null);
                for (CounselorAvailability r : rules) {
                    if (r.isAvailable() && r.getSessionDurationMinutes() > 0) {
                        durationMinutes = r.getSessionDurationMinutes();
                        break;
                    }
                }
            } catch (SQLException ignored) {}
        }

        LocalDateTime windowStart = scheduledStart.minusMinutes(EARLY_ENTRY_GRACE_MINUTES);
        LocalDateTime windowEnd = scheduledStart.plusMinutes(durationMinutes);
        LocalDateTime now = LocalDateTime.now(AppTimeUtil.getAppZoneId());

        if (now.isBefore(windowStart)) {
            return new SessionAccessResult(false, 403,
                    "Session has not started yet. Scheduled for " + scheduledStart.toLocalDate() + " at " + scheduledStart.toLocalTime()
                    + " (entry opens " + EARLY_ENTRY_GRACE_MINUTES + " minutes prior).",
                    windowStart, windowEnd);
        }
        if (!now.isBefore(windowEnd)) {
            return new SessionAccessResult(false, 403,
                    "Session time window has expired (ended at " + windowEnd.toLocalTime() + "). Access is closed.",
                    windowStart, windowEnd);
        }

        return new SessionAccessResult(true, 200, "Authorized", windowStart, windowEnd);
    }

    public static class BookingResult {
        public final boolean success;
        public final long requestId;
        public final int httpStatus;
        public final String errorMessage;
        public final List<long[]> autoRejectedMemberRequests = new ArrayList<>();

        public BookingResult(boolean success, long requestId, int httpStatus, String errorMessage) {
            this.success = success;
            this.requestId = requestId;
            this.httpStatus = httpStatus;
            this.errorMessage = errorMessage;
        }
    }

    private static final Logger LOGGER = Logger.getLogger(CounselingRequestDAO.class.getName());

    private static final String BASE_SELECT =
        "SELECT cr.*, "
      + "u.full_name AS member_name, u.email AS member_email, u.phone AS member_phone, "
      + "mp.gender AS member_gender, "
      + "c.full_name AS counselor_name, c.email AS counselor_email, "
      + "cp.qualification AS counselor_qualification, cp.specialization AS counselor_specialization, "
      + "cp.experience_years AS counselor_experience_years "
      + "FROM counseling_requests cr "
      + "JOIN users u ON cr.member_id = u.user_id "
      + "LEFT JOIN member_profiles mp ON u.user_id = mp.user_id "
      + "LEFT JOIN users c ON cr.counselor_id = c.user_id "
      + "LEFT JOIN counselor_profiles cp ON c.user_id = cp.user_id ";

    public CounselingRequest findById(long requestId) {
        String sql = BASE_SELECT + "WHERE cr.counseling_request_id = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, requestId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRequest(rs);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error finding counseling request by id: " + requestId, e);
        }
        return null;
    }

    public CounselingRequest findBySessionId(String sessionId) {
        if (sessionId == null || sessionId.trim().isEmpty()) return null;
        String sql = BASE_SELECT + "WHERE cr.session_id = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, sessionId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRequest(rs);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error finding counseling request by session_id: " + sessionId, e);
        }
        return null;
    }

    public List<CounselingRequest> listByMember(long memberId) {
        try {
            return listByMemberOrThrow(memberId);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing counseling requests for member: " + memberId, e);
            return new ArrayList<>();
        }
    }

    /**
     * Lists all consultation requests owned by the authenticated member and propagates SQL errors
     * so API servlets can return HTTP 500 JSON instead of silently returning an empty list.
     */
    public List<CounselingRequest> listByMemberOrThrow(long memberId) throws SQLException {
        List<CounselingRequest> list = new ArrayList<>();
        String sql = BASE_SELECT + "WHERE cr.member_id = ? ORDER BY cr.created_at DESC";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRequest(rs));
                }
            }
            populateScheduleDurations(conn, list);
        }
        return list;
    }

    private void populateScheduleDurations(Connection conn, List<CounselingRequest> list) {
        if (list == null || list.isEmpty()) return;
        Map<String, Integer> durationCache = new HashMap<>();
        String durSql = "SELECT session_duration_minutes FROM counselor_availability "
                      + "WHERE counselor_id = ? AND day_of_week = ? AND is_available = 1 "
                      + "ORDER BY availability_id ASC LIMIT 1";
        for (CounselingRequest r : list) {
            if (r.getPreferredDate() == null) continue;
            LocalDateTime start = r.getPreferredDate().toLocalDateTime().withSecond(0).withNano(0);
            int duration = DEFAULT_SESSION_DURATION_MINUTES;
            if (r.getCounselorId() != null && r.getCounselorId() > 0) {
                String dayName = start.getDayOfWeek().name();
                String cacheKey = r.getCounselorId() + ":" + dayName;
                Integer cached = durationCache.get(cacheKey);
                if (cached == null) {
                    try (PreparedStatement ps = conn.prepareStatement(durSql)) {
                        ps.setLong(1, r.getCounselorId());
                        ps.setString(2, dayName);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next()) {
                                int d = rs.getInt("session_duration_minutes");
                                if (d > 0) cached = d;
                            }
                        }
                    } catch (SQLException ignored) {}
                    if (cached == null) cached = DEFAULT_SESSION_DURATION_MINUTES;
                    durationCache.put(cacheKey, cached);
                }
                duration = cached;
            }
            r.setSessionDurationMinutes(duration);
            r.setPreferredEndDate(Timestamp.valueOf(start.plusMinutes(duration)));
        }
    }

    public List<CounselingRequest> listByCounselor(long counselorId) {
        List<CounselingRequest> list = new ArrayList<>();
        String sql;
        if (counselorId > 0) {
            sql = BASE_SELECT + "WHERE cr.counselor_id = ? OR (cr.counselor_id IS NULL AND cr.status = 'PENDING') "
                + "ORDER BY cr.created_at DESC";
        } else {
            // Admin query - list all
            sql = BASE_SELECT + "ORDER BY cr.created_at DESC";
        }

        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (counselorId > 0) {
                ps.setLong(1, counselorId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRequest(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing counseling requests for counselor: " + counselorId, e);
        }
        return list;
    }

    public Set<LocalTime> getBookedTimesForCounselorAndDate(long counselorId, LocalDate date, Connection externalConn) throws SQLException {
        Set<LocalTime> booked = new HashSet<>();
        String sql = "SELECT preferred_date AS slot_ts FROM counseling_requests "
                   + "WHERE counselor_id = ? AND preferred_date IS NOT NULL "
                   + "AND DATE(preferred_date) = ? AND status IN ('PENDING', 'ACCEPTED') "
                   + "UNION "
                   + "SELECT slot_start AS slot_ts FROM counseling_slot_locks "
                   + "WHERE counselor_id = ? AND DATE(slot_start) = ?";
        boolean isLocal = (externalConn == null);
        Connection conn = isLocal ? DBConfig.getConnection() : externalConn;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, counselorId);
            ps.setDate(2, java.sql.Date.valueOf(date));
            ps.setLong(3, counselorId);
            ps.setDate(4, java.sql.Date.valueOf(date));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp ts = rs.getTimestamp("slot_ts");
                    if (ts != null) {
                        booked.add(ts.toLocalDateTime().toLocalTime().withSecond(0).withNano(0));
                    }
                }
            }
        } finally {
            if (isLocal && conn != null) {
                try { conn.close(); } catch (SQLException ignored) {}
            }
        }
        return booked;
    }

    /**
     * Atomically validates date window, future time, counselor active/approved status,
     * configured availability slot, and double-booking prevention inside a single DB transaction.
     */
    public BookingResult createWithSlotValidation(CounselingRequest req, LocalDate date, LocalTime time) {
        if (req.getCounselorId() == null || req.getCounselorId() <= 0) {
            return new BookingResult(false, -1, 400, "Please select an active available counselor.");
        }
        if (date == null || time == null) {
            return new BookingResult(false, -1, 400, "Both consultation date and time slot are required.");
        }

        LocalTime normalizedTime = time.withSecond(0).withNano(0);
        LocalDate serverToday = AppTimeUtil.today();
        LocalTime serverNowTime = AppTimeUtil.nowTime();
        LocalDate maxAllowedDate = serverToday.plusDays(2);

        if (date.isBefore(serverToday)) {
            return new BookingResult(false, -1, 400,
                "Past dates are not allowed. Booking is permitted only from " + serverToday + " to " + maxAllowedDate + ".");
        }
        if (date.isAfter(maxAllowedDate)) {
            return new BookingResult(false, -1, 400,
                "Bookings are allowed only for today and the next two days (" + serverToday + " to " + maxAllowedDate + ").");
        }
        if (date.equals(serverToday) && !normalizedTime.isAfter(serverNowTime)) {
            return new BookingResult(false, -1, 400,
                "Past time slots cannot be booked for today. Please choose a future available time slot.");
        }

        Timestamp slotTimestamp = Timestamp.valueOf(LocalDateTime.of(date, normalizedTime));
        req.setPreferredDate(slotTimestamp);

        String lockCounselorSql = "SELECT u.account_status, cp.verification_status "
                                + "FROM users u JOIN counselor_profiles cp ON u.user_id = cp.user_id "
                                + "WHERE u.user_id = ? AND u.role = 'COUNSELOR' FOR UPDATE";

        String conflictSql = "SELECT COUNT(*) FROM counseling_requests "
                           + "WHERE counselor_id = ? AND preferred_date IS NOT NULL "
                           + "AND status IN ('PENDING', 'ACCEPTED') "
                           + "AND preferred_date < ? AND DATE_ADD(preferred_date, INTERVAL 60 MINUTE) > ? FOR UPDATE";

        String lockCheckSql = "SELECT COUNT(*) FROM counseling_slot_locks "
                            + "WHERE counselor_id = ? AND slot_start < ? AND slot_end > ? FOR UPDATE";

        String memberDupSql = "SELECT COUNT(*) FROM counseling_requests "
                            + "WHERE member_id = ? AND preferred_date = ? AND status IN ('PENDING', 'ACCEPTED') FOR UPDATE";

        String insertSql = "INSERT INTO counseling_requests ("
                         + "member_id, counselor_id, consultation_type, subject, message, preferred_date, status"
                         + ") VALUES (?, ?, ?, ?, ?, ?, 'PENDING')";

        Connection conn = null;
        try {
            conn = DBConfig.getConnection();
            conn.setAutoCommit(false);

            // 1. Lock counselor profile to serialize concurrent bookings for this counselor
            try (PreparedStatement psLock = conn.prepareStatement(lockCounselorSql)) {
                psLock.setLong(1, req.getCounselorId());
                try (ResultSet rs = psLock.executeQuery()) {
                    if (!rs.next()) {
                        conn.rollback();
                        return new BookingResult(false, -1, 404, "Selected counselor does not exist.");
                    }
                    String accStatus = rs.getString("account_status");
                    String verStatus = rs.getString("verification_status");
                    if (!"ACTIVE".equalsIgnoreCase(accStatus) || !"APPROVED".equalsIgnoreCase(verStatus)) {
                        conn.rollback();
                        return new BookingResult(false, -1, 400, "Selected counselor is not currently active or verified for bookings.");
                    }
                }
            }

            // 2. Verify counselor availability for day of week and exact slot
            CounselorAvailabilityDAO availDAO = new CounselorAvailabilityDAO();
            String dayOfWeek = date.getDayOfWeek().name();
            List<CounselorAvailability> rules = availDAO.listActiveByCounselorAndDay(req.getCounselorId(), dayOfWeek, conn);
            Set<LocalTime> validSlots = availDAO.generateValidSlotTimes(rules);
            if (!validSlots.contains(normalizedTime)) {
                conn.rollback();
                return new BookingResult(false, -1, 400,
                    "The selected time slot (" + normalizedTime + ") is outside the counselor's configured availability on " + dayOfWeek + ".");
            }

            int slotDuration = 60;
            for (CounselorAvailability rule : rules) {
                if (rule.isAvailable() && rule.getSessionDurationMinutes() > 0) {
                    slotDuration = rule.getSessionDurationMinutes();
                    break;
                }
            }
            Timestamp slotEndTimestamp = Timestamp.valueOf(LocalDateTime.of(date, normalizedTime).plusMinutes(slotDuration));

            // 3. Re-check overlapping bookings & slot locks for the counselor + date + time
            try (PreparedStatement psConflict = conn.prepareStatement(conflictSql)) {
                psConflict.setLong(1, req.getCounselorId());
                psConflict.setTimestamp(2, slotEndTimestamp);
                psConflict.setTimestamp(3, slotTimestamp);
                try (ResultSet rs = psConflict.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        conn.rollback();
                        return new BookingResult(false, -1, 409,
                            "This counselor time slot is already booked. Please choose another available time slot.");
                    }
                }
            }
            try (PreparedStatement psSlotLock = conn.prepareStatement(lockCheckSql)) {
                psSlotLock.setLong(1, req.getCounselorId());
                psSlotLock.setTimestamp(2, slotEndTimestamp);
                psSlotLock.setTimestamp(3, slotTimestamp);
                try (ResultSet rs = psSlotLock.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        conn.rollback();
                        return new BookingResult(false, -1, 409,
                            "This counselor time slot is locked by an accepted booking. Please choose another available time slot.");
                    }
                }
            }

            // 4. Prevent same member double booking at the same timestamp
            try (PreparedStatement psMemberDup = conn.prepareStatement(memberDupSql)) {
                psMemberDup.setLong(1, req.getMemberId());
                psMemberDup.setTimestamp(2, slotTimestamp);
                try (ResultSet rs = psMemberDup.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        conn.rollback();
                        return new BookingResult(false, -1, 409,
                            "You already have an active consultation request scheduled at this date and time.");
                    }
                }
            }

            // 5. Insert booking
            long generatedId = -1;
            try (PreparedStatement psIns = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                psIns.setLong(1, req.getMemberId());
                psIns.setLong(2, req.getCounselorId());
                String cType = req.getConsultationType();
                if (cType == null || (!cType.equalsIgnoreCase("AUDIO") && !cType.equalsIgnoreCase("CHAT"))) {
                    cType = "VIDEO";
                }
                psIns.setString(3, cType.toUpperCase());
                psIns.setString(4, req.getSubject());
                psIns.setString(5, req.getMessage());
                psIns.setTimestamp(6, slotTimestamp);

                if (psIns.executeUpdate() > 0) {
                    try (ResultSet rs = psIns.getGeneratedKeys()) {
                        if (rs.next()) {
                            generatedId = rs.getLong(1);
                            req.setCounselingRequestId(generatedId);
                        }
                    }
                }
            }

            if (generatedId <= 0) {
                conn.rollback();
                return new BookingResult(false, -1, 500, "Failed to create consultation booking.");
            }

            // 6. Notify counselor
            String notifySql = "INSERT INTO notifications (user_id, title, message, notification_type, related_id, action_url) "
                             + "VALUES (?, ?, ?, 'CONSULTATION_REQUEST', ?, 'counseling-requests.html')";
            try (PreparedStatement psNotify = conn.prepareStatement(notifySql)) {
                psNotify.setLong(1, req.getCounselorId());
                psNotify.setString(2, "New Consultation Request (" + req.getConsultationType() + ")");
                psNotify.setString(3, "A member requested a " + req.getConsultationType() + " consultation for " + date + " at " + normalizedTime + ": \"" + req.getSubject() + "\"");
                psNotify.setLong(4, generatedId);
                psNotify.executeUpdate();
            }

            // 7. Audit log
            String auditSql = "INSERT INTO audit_logs (actor_user_id, action, entity_type, entity_id, details) "
                            + "VALUES (?, 'CREATE_CONSULTATION_REQUEST', 'counseling_requests', ?, ?)";
            try (PreparedStatement psAudit = conn.prepareStatement(auditSql)) {
                psAudit.setLong(1, req.getMemberId());
                psAudit.setLong(2, generatedId);
                psAudit.setString(3, "Consultation booked for " + date + " " + normalizedTime + " (" + req.getConsultationType() + ")");
                psAudit.executeUpdate();
            }

            conn.commit();
            return new BookingResult(true, generatedId, 201, null);

        } catch (SQLException e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ignored) {}
            }
            LOGGER.log(Level.SEVERE, "Error creating validated counseling request", e);
            return new BookingResult(false, -1, 500, "Database error while creating consultation request.");
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); conn.close(); } catch (SQLException ignored) {}
            }
        }
    }

    public long create(CounselingRequest req) {
        String sql = "INSERT INTO counseling_requests ("
                   + "member_id, counselor_id, consultation_type, subject, message, preferred_date, status"
                   + ") VALUES (?, ?, ?, ?, ?, ?, 'PENDING')";

        Connection conn = null;
        try {
            conn = DBConfig.getConnection();
            conn.setAutoCommit(false);

            long generatedId = -1;
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setLong(1, req.getMemberId());
                if (req.getCounselorId() != null && req.getCounselorId() > 0) {
                    ps.setLong(2, req.getCounselorId());
                } else {
                    ps.setNull(2, Types.BIGINT);
                }
                String cType = req.getConsultationType();
                if (cType == null || (!cType.equalsIgnoreCase("AUDIO") && !cType.equalsIgnoreCase("CHAT"))) {
                    cType = "VIDEO";
                }
                ps.setString(3, cType.toUpperCase());
                ps.setString(4, req.getSubject());
                ps.setString(5, req.getMessage());
                ps.setTimestamp(6, req.getPreferredDate());

                int affected = ps.executeUpdate();
                if (affected > 0) {
                    try (ResultSet rs = ps.getGeneratedKeys()) {
                        if (rs.next()) {
                            generatedId = rs.getLong(1);
                            req.setCounselingRequestId(generatedId);
                        }
                    }
                }
            }

            if (generatedId > 0) {
                // If counselor assigned, create notification for counselor
                if (req.getCounselorId() != null && req.getCounselorId() > 0) {
                    String notifySql = "INSERT INTO notifications (user_id, title, message, notification_type, related_id, action_url) "
                                     + "VALUES (?, ?, ?, 'CONSULTATION_REQUEST', ?, 'counseling-requests.html')";
                    try (PreparedStatement psNotify = conn.prepareStatement(notifySql)) {
                        psNotify.setLong(1, req.getCounselorId());
                        psNotify.setString(2, "New Consultation Request (" + req.getConsultationType() + ")");
                        psNotify.setString(3, "A member has requested a " + req.getConsultationType() + " consultation: \"" + req.getSubject() + "\"");
                        psNotify.setLong(4, generatedId);
                        psNotify.executeUpdate();
                    }
                }

                // Log audit
                String auditSql = "INSERT INTO audit_logs (actor_user_id, action, entity_type, entity_id, details) "
                                + "VALUES (?, 'CREATE_CONSULTATION_REQUEST', 'counseling_requests', ?, ?)";
                try (PreparedStatement psAudit = conn.prepareStatement(auditSql)) {
                    psAudit.setLong(1, req.getMemberId());
                    psAudit.setLong(2, generatedId);
                    psAudit.setString(3, "Consultation request created. Type: " + req.getConsultationType());
                    psAudit.executeUpdate();
                }

                conn.commit();
                return generatedId;
            } else {
                conn.rollback();
                return -1;
            }
        } catch (SQLException e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ignored) {}
            }
            LOGGER.log(Level.SEVERE, "Error creating counseling request", e);
            return -1;
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); conn.close(); } catch (SQLException ignored) {}
            }
        }
    }

    public boolean updateStatusAndResponse(long requestId, long counselorId, String status, String counselorResponse) {
        String sql = "UPDATE counseling_requests SET status = ?, counselor_id = IF(? > 0, ?, counselor_id), counselor_response = ? WHERE counseling_request_id = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status != null ? status.toUpperCase() : "PENDING");
            ps.setLong(2, counselorId);
            ps.setLong(3, counselorId);
            ps.setString(4, counselorResponse != null ? counselorResponse : "");
            ps.setLong(5, requestId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error updating status and response for request " + requestId, e);
            return false;
        }
    }

    public boolean acceptRequest(long requestId, long counselorId, String responseNote) {
        return acceptRequestWithLocking(requestId, counselorId, responseNote).success;
    }

    public BookingResult acceptRequestWithLocking(long requestId, long counselorId, String responseNote) {
        String lockCounselorSql = "SELECT user_id FROM users WHERE user_id = ? FOR UPDATE";
        String selectSql = "SELECT cr.counseling_request_id, cr.member_id, cr.counselor_id, cr.consultation_type, cr.subject, cr.preferred_date, cr.status, "
                         + "c.full_name AS counselor_name "
                         + "FROM counseling_requests cr "
                         + "LEFT JOIN users c ON c.user_id = ? "
                         + "WHERE cr.counseling_request_id = ? FOR UPDATE";

        String overlapAcceptedSql = "SELECT COUNT(*) FROM counseling_requests "
                                  + "WHERE counselor_id = ? AND counseling_request_id <> ? AND status = 'ACCEPTED' "
                                  + "AND preferred_date IS NOT NULL "
                                  + "AND preferred_date < ? AND DATE_ADD(preferred_date, INTERVAL 60 MINUTE) > ? FOR UPDATE";

        String overlapLockSql = "SELECT COUNT(*) FROM counseling_slot_locks "
                              + "WHERE counselor_id = ? AND slot_start < ? AND slot_end > ? FOR UPDATE";

        String insertLockSql = "INSERT INTO counseling_slot_locks (counselor_id, slot_start, slot_end, counseling_request_id) VALUES (?, ?, ?, ?)";

        String updateSql = "UPDATE counseling_requests SET "
                         + "status = 'ACCEPTED', "
                         + "counselor_id = ?, "
                         + "counselor_response = ?, "
                         + "accepted_at = NOW(), "
                         + "session_id = ?, "
                         + "session_status = 'NOT_STARTED' "
                         + "WHERE counseling_request_id = ? AND status = 'PENDING'";

        String findConflictingPendingSql = "SELECT counseling_request_id, member_id, subject FROM counseling_requests "
                                         + "WHERE counselor_id = ? AND counseling_request_id <> ? AND status = 'PENDING' "
                                         + "AND preferred_date IS NOT NULL "
                                         + "AND preferred_date < ? AND DATE_ADD(preferred_date, INTERVAL 60 MINUTE) > ? FOR UPDATE";

        String rejectConflictingSql = "UPDATE counseling_requests SET status = 'REJECTED', rejected_at = NOW(), "
                                    + "counselor_response = ? WHERE counseling_request_id = ? AND status = 'PENDING'";

        String notifySql = "INSERT INTO notifications (user_id, title, message, notification_type, related_id, action_url) "
                         + "VALUES (?, ?, ?, 'CONSULTATION_ACCEPTED', ?, 'sessions.html')";

        String notifyConflictSql = "INSERT INTO notifications (user_id, title, message, notification_type, related_id, action_url) "
                                 + "VALUES (?, ?, ?, 'CONSULTATION_REJECTED', ?, 'counseling-requests.html')";

        String auditSql = "INSERT INTO audit_logs (actor_user_id, action, entity_type, entity_id, details) "
                        + "VALUES (?, 'ACCEPT_CONSULTATION_REQUEST', 'counseling_requests', ?, ?)";

        Connection conn = null;
        try {
            conn = DBConfig.getConnection();
            conn.setAutoCommit(false);

            // 1. Serialize concurrent accepts for the same counselor
            try (PreparedStatement psLockC = conn.prepareStatement(lockCounselorSql)) {
                psLockC.setLong(1, counselorId);
                psLockC.executeQuery();
            }

            long memberId = 0;
            String consultationType = "VIDEO";
            String counselorName = "Counselor";
            String subject = "Consultation";
            Timestamp preferredTs = null;

            try (PreparedStatement psSelect = conn.prepareStatement(selectSql)) {
                psSelect.setLong(1, counselorId);
                psSelect.setLong(2, requestId);
                try (ResultSet rs = psSelect.executeQuery()) {
                    if (!rs.next()) {
                        conn.rollback();
                        return new BookingResult(false, requestId, 404, "Consultation request not found.");
                    }
                    String currentStatus = rs.getString("status");
                    if (!"PENDING".equalsIgnoreCase(currentStatus)) {
                        conn.rollback();
                        return new BookingResult(false, requestId, 409, "Request is already " + currentStatus + ".");
                    }
                    Long assignedCounselor = rs.getObject("counselor_id") != null ? rs.getLong("counselor_id") : null;
                    if (assignedCounselor != null && assignedCounselor != 0 && assignedCounselor != counselorId) {
                        conn.rollback();
                        return new BookingResult(false, requestId, 403, "This request is assigned to another counselor.");
                    }

                    memberId = rs.getLong("member_id");
                    consultationType = rs.getString("consultation_type");
                    if (consultationType == null) consultationType = "VIDEO";
                    counselorName = rs.getString("counselor_name");
                    if (counselorName == null) counselorName = "Your Counselor";
                    subject = rs.getString("subject");
                    preferredTs = rs.getTimestamp("preferred_date");
                }
            }

            if (preferredTs == null) {
                conn.rollback();
                return new BookingResult(false, requestId, 400, "Cannot accept a booking without a scheduled date and time.");
            }

            LocalDateTime slotStartDt = preferredTs.toLocalDateTime().withSecond(0).withNano(0);
            LocalDate slotDate = slotStartDt.toLocalDate();
            LocalTime slotTime = slotStartDt.toLocalTime();

            // 2. Verify counselor weekly consultation hours for this day & time
            CounselorAvailabilityDAO availDAO = new CounselorAvailabilityDAO();
            List<CounselorAvailability> rules = availDAO.listActiveByCounselorAndDay(counselorId, slotDate.getDayOfWeek().name(), conn);
            Set<LocalTime> validSlots = availDAO.generateValidSlotTimes(rules);
            if (!validSlots.contains(slotTime)) {
                conn.rollback();
                return new BookingResult(false, requestId, 400,
                    "Cannot accept booking outside your configured weekly consultation hours (" + slotDate.getDayOfWeek() + " at " + slotTime + ").");
            }

            int duration = 60;
            for (CounselorAvailability rule : rules) {
                if (rule.isAvailable() && rule.getSessionDurationMinutes() > 0) {
                    duration = rule.getSessionDurationMinutes();
                    break;
                }
            }
            Timestamp slotStartTs = Timestamp.valueOf(slotStartDt);
            Timestamp slotEndTs = Timestamp.valueOf(slotStartDt.plusMinutes(duration));

            // 3. Check overlapping accepted bookings and slot locks
            try (PreparedStatement psOverlap = conn.prepareStatement(overlapAcceptedSql)) {
                psOverlap.setLong(1, counselorId);
                psOverlap.setLong(2, requestId);
                psOverlap.setTimestamp(3, slotEndTs);
                psOverlap.setTimestamp(4, slotStartTs);
                try (ResultSet rs = psOverlap.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        conn.rollback();
                        return new BookingResult(false, requestId, 409,
                            "This time slot overlaps with an already accepted booking and cannot be accepted.");
                    }
                }
            }
            try (PreparedStatement psLockChk = conn.prepareStatement(overlapLockSql)) {
                psLockChk.setLong(1, counselorId);
                psLockChk.setTimestamp(2, slotEndTs);
                psLockChk.setTimestamp(3, slotStartTs);
                try (ResultSet rs = psLockChk.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        conn.rollback();
                        return new BookingResult(false, requestId, 409,
                            "This time slot is already locked by another confirmed consultation.");
                    }
                }
            }

            // 4. Lock the slot in counseling_slot_locks (enforced by UNIQUE KEY uq_counselor_slot_start)
            try (PreparedStatement psInsLock = conn.prepareStatement(insertLockSql)) {
                psInsLock.setLong(1, counselorId);
                psInsLock.setTimestamp(2, slotStartTs);
                psInsLock.setTimestamp(3, slotEndTs);
                psInsLock.setLong(4, requestId);
                psInsLock.executeUpdate();
            }

            // 5. Accept the request and generate clean session room ID
            String sessionId = "ROOM-RO-" + requestId + "-" + UUID.randomUUID().toString().substring(0, 8);
            try (PreparedStatement psUpdate = conn.prepareStatement(updateSql)) {
                psUpdate.setLong(1, counselorId);
                psUpdate.setString(2, responseNote != null && !responseNote.trim().isEmpty() ? responseNote.trim() : "Consultation request accepted. Your private session is ready.");
                psUpdate.setString(3, sessionId);
                psUpdate.setLong(4, requestId);
                int affected = psUpdate.executeUpdate();
                if (affected <= 0) {
                    conn.rollback();
                    return new BookingResult(false, requestId, 409, "Request could not be accepted (status changed).");
                }
            }

            // 6. Auto-reject any other overlapping PENDING requests for this counselor & notify affected members
            BookingResult result = new BookingResult(true, requestId, 200, null);
            String conflictReason = "This time slot is no longer available because another booking was confirmed for " + slotDate + " at " + slotTime + ".";
            List<Long> conflictReqIds = new ArrayList<>();
            List<Long> conflictMemberIds = new ArrayList<>();
            List<String> conflictSubjects = new ArrayList<>();

            try (PreparedStatement psFindConf = conn.prepareStatement(findConflictingPendingSql)) {
                psFindConf.setLong(1, counselorId);
                psFindConf.setLong(2, requestId);
                psFindConf.setTimestamp(3, slotEndTs);
                psFindConf.setTimestamp(4, slotStartTs);
                try (ResultSet rs = psFindConf.executeQuery()) {
                    while (rs.next()) {
                        conflictReqIds.add(rs.getLong("counseling_request_id"));
                        conflictMemberIds.add(rs.getLong("member_id"));
                        conflictSubjects.add(rs.getString("subject"));
                    }
                }
            }

            if (!conflictReqIds.isEmpty()) {
                try (PreparedStatement psRejConf = conn.prepareStatement(rejectConflictingSql);
                     PreparedStatement psNotifConf = conn.prepareStatement(notifyConflictSql)) {
                    for (int i = 0; i < conflictReqIds.size(); i++) {
                        long cReqId = conflictReqIds.get(i);
                        long cMemId = conflictMemberIds.get(i);
                        String cSubj = conflictSubjects.get(i);

                        psRejConf.setString(1, conflictReason);
                        psRejConf.setLong(2, cReqId);
                        psRejConf.addBatch();

                        psNotifConf.setLong(1, cMemId);
                        psNotifConf.setString(2, "Time Slot Unavailable");
                        psNotifConf.setString(3, "Your request for \"" + (cSubj != null ? cSubj : "Consultation") + "\" on " + slotDate + " at " + slotTime + " could not be confirmed because that slot was booked by another member.");
                        psNotifConf.setLong(4, cReqId);
                        psNotifConf.addBatch();

                        result.autoRejectedMemberRequests.add(new long[]{cReqId, cMemId});
                    }
                    psRejConf.executeBatch();
                    psNotifConf.executeBatch();
                }
            }

            // 7. Notify accepted member
            try (PreparedStatement psNotify = conn.prepareStatement(notifySql)) {
                psNotify.setLong(1, memberId);
                psNotify.setString(2, "Consultation Accepted (" + consultationType + ")");
                psNotify.setString(3, counselorName + " accepted your consultation request for \"" + subject + "\".");
                psNotify.setLong(4, requestId);
                psNotify.executeUpdate();
            }

            // 8. Audit log
            try (PreparedStatement psAudit = conn.prepareStatement(auditSql)) {
                psAudit.setLong(1, counselorId);
                psAudit.setLong(2, requestId);
                psAudit.setString(3, "Counselor accepted request with session " + sessionId + " and locked slot " + slotStartDt);
                psAudit.executeUpdate();
            }

            conn.commit();
            return result;
        } catch (SQLIntegrityConstraintViolationException dup) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ignored) {}
            }
            return new BookingResult(false, requestId, 409, "This time slot was just locked by another concurrent booking.");
        } catch (SQLException e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ignored) {}
            }
            LOGGER.log(Level.SEVERE, "Error accepting counseling request: " + requestId, e);
            return new BookingResult(false, requestId, 500, "Database error while accepting consultation request.");
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); conn.close(); } catch (SQLException ignored) {}
            }
        }
    }

    public boolean rejectRequest(long requestId, long counselorId, String rejectionReason) {
        String selectSql = "SELECT cr.counseling_request_id, cr.member_id, cr.counselor_id, cr.subject, cr.status, "
                         + "c.full_name AS counselor_name "
                         + "FROM counseling_requests cr "
                         + "LEFT JOIN users c ON c.user_id = ? "
                         + "WHERE cr.counseling_request_id = ? FOR UPDATE";

        String updateSql = "UPDATE counseling_requests SET "
                         + "status = 'REJECTED', "
                         + "counselor_id = ?, "
                         + "counselor_response = ?, "
                         + "rejected_at = NOW() "
                         + "WHERE counseling_request_id = ? AND status = 'PENDING'";

        String notifySql = "INSERT INTO notifications (user_id, title, message, notification_type, related_id, action_url) "
                         + "VALUES (?, ?, ?, 'CONSULTATION_REJECTED', ?, 'counseling-requests.html')";

        String auditSql = "INSERT INTO audit_logs (actor_user_id, action, entity_type, entity_id, details) "
                        + "VALUES (?, 'REJECT_CONSULTATION_REQUEST', 'counseling_requests', ?, ?)";

        Connection conn = null;
        try {
            conn = DBConfig.getConnection();
            conn.setAutoCommit(false);

            long memberId = 0;
            String counselorName = "Counselor";
            String subject = "Consultation";

            try (PreparedStatement psSelect = conn.prepareStatement(selectSql)) {
                psSelect.setLong(1, counselorId);
                psSelect.setLong(2, requestId);
                try (ResultSet rs = psSelect.executeQuery()) {
                    if (!rs.next()) {
                        conn.rollback();
                        return false;
                    }
                    String currentStatus = rs.getString("status");
                    if (!"PENDING".equalsIgnoreCase(currentStatus)) {
                        conn.rollback();
                        return false; // Prevent conflicting update
                    }
                    Long assignedCounselor = rs.getObject("counselor_id") != null ? rs.getLong("counselor_id") : null;
                    if (assignedCounselor != null && assignedCounselor != 0 && assignedCounselor != counselorId) {
                        conn.rollback();
                        return false; // Security: Only assigned counselor can reject
                    }

                    memberId = rs.getLong("member_id");
                    counselorName = rs.getString("counselor_name");
                    if (counselorName == null) counselorName = "Counselor";
                    subject = rs.getString("subject");
                }
            }

            String reason = rejectionReason != null && !rejectionReason.trim().isEmpty()
                ? rejectionReason.trim()
                : "Unable to schedule at this requested time. You may submit a new request with alternative dates.";

            try (PreparedStatement psUpdate = conn.prepareStatement(updateSql)) {
                psUpdate.setLong(1, counselorId);
                psUpdate.setString(2, reason);
                psUpdate.setLong(3, requestId);
                int affected = psUpdate.executeUpdate();
                if (affected <= 0) {
                    conn.rollback();
                    return false;
                }
            }

            // Notify member
            try (PreparedStatement psNotify = conn.prepareStatement(notifySql)) {
                psNotify.setLong(1, memberId);
                psNotify.setString(2, "Consultation Request Declined");
                psNotify.setString(3, counselorName + " was unable to accept your request for \"" + subject + "\". Note: " + reason);
                psNotify.setLong(4, requestId);
                psNotify.executeUpdate();
            }

            // Audit log
            try (PreparedStatement psAudit = conn.prepareStatement(auditSql)) {
                psAudit.setLong(1, counselorId);
                psAudit.setLong(2, requestId);
                psAudit.setString(3, "Counselor declined request. Reason: " + reason);
                psAudit.executeUpdate();
            }

            conn.commit();
            return true;
        } catch (SQLException e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ignored) {}
            }
            LOGGER.log(Level.SEVERE, "Error rejecting counseling request: " + requestId, e);
            return false;
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); conn.close(); } catch (SQLException ignored) {}
            }
        }
    }

    /**
     * Allows the owning member to cancel a PENDING (or unstarted ACCEPTED) consultation request.
     * Releases any slot lock and logs an audit entry atomically.
     */
    public BookingResult cancelRequestByMember(long requestId, long memberId) {
        String selectSql = "SELECT member_id, counselor_id, status, session_status "
                         + "FROM counseling_requests WHERE counseling_request_id = ? FOR UPDATE";
        String updateSql = "UPDATE counseling_requests SET status = 'CANCELLED', session_status = 'CANCELLED' "
                         + "WHERE counseling_request_id = ? AND member_id = ?";
        String unlockSql = "DELETE FROM counseling_slot_locks WHERE counseling_request_id = ?";
        String auditSql = "INSERT INTO audit_logs (actor_user_id, action, entity_type, entity_id, details) "
                        + "VALUES (?, 'CANCEL_CONSULTATION_REQUEST', 'counseling_requests', ?, ?)";

        Connection conn = null;
        try {
            conn = DBConfig.getConnection();
            conn.setAutoCommit(false);

            String currentStatus;
            String sessionStatus;
            try (PreparedStatement ps = conn.prepareStatement(selectSql)) {
                ps.setLong(1, requestId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        conn.rollback();
                        return new BookingResult(false, requestId, 404, "Consultation request not found.");
                    }
                    long ownerId = rs.getLong("member_id");
                    if (ownerId != memberId) {
                        conn.rollback();
                        return new BookingResult(false, requestId, 403, "Access denied: you can only cancel your own requests.");
                    }
                    currentStatus = rs.getString("status") != null ? rs.getString("status").trim().toUpperCase() : "PENDING";
                    sessionStatus = rs.getString("session_status") != null ? rs.getString("session_status").trim().toUpperCase() : "NOT_STARTED";
                }
            }

            if ("CANCELLED".equals(currentStatus)) {
                conn.rollback();
                return new BookingResult(false, requestId, 409, "This consultation request is already cancelled.");
            }
            if ("COMPLETED".equals(currentStatus) || "REJECTED".equals(currentStatus)) {
                conn.rollback();
                return new BookingResult(false, requestId, 409, "Cannot cancel a request that is already " + currentStatus.toLowerCase() + ".");
            }
            if ("ACCEPTED".equals(currentStatus) && !"NOT_STARTED".equals(sessionStatus)) {
                conn.rollback();
                return new BookingResult(false, requestId, 409, "Cannot cancel a consultation session that has already started.");
            }

            try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                ps.setLong(1, requestId);
                ps.setLong(2, memberId);
                ps.executeUpdate();
            }

            try (PreparedStatement ps = conn.prepareStatement(unlockSql)) {
                ps.setLong(1, requestId);
                ps.executeUpdate();
            } catch (SQLException ignored) {}

            try (PreparedStatement ps = conn.prepareStatement(auditSql)) {
                ps.setLong(1, memberId);
                ps.setLong(2, requestId);
                ps.setString(3, "Member cancelled consultation request #" + requestId + " (was " + currentStatus + ")");
                ps.executeUpdate();
            } catch (SQLException ignored) {}

            conn.commit();
            return new BookingResult(true, requestId, 200, null);
        } catch (SQLException e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ignored) {}
            }
            LOGGER.log(Level.SEVERE, "Database error cancelling request #" + requestId + " for member " + memberId, e);
            return new BookingResult(false, requestId, 500, "Database error while cancelling consultation request.");
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); conn.close(); } catch (SQLException ignored) {}
            }
        }
    }

    public boolean startSession(long requestId, long counselorId) {
        String sql = "UPDATE counseling_requests SET session_status = 'ACTIVE', session_started_at = NOW() "
                   + "WHERE counseling_request_id = ? AND counselor_id = ? AND status = 'ACCEPTED'";
        String notifySql = "INSERT INTO notifications (user_id, title, message, notification_type, related_id, action_url) "
                         + "SELECT member_id, 'Consultation Room Started', 'Your counselor is in the room. You may now join.', 'SESSION_ACTIVE', ?, 'sessions.html' "
                         + "FROM counseling_requests WHERE counseling_request_id = ?";
        try (Connection conn = DBConfig.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, requestId);
                ps.setLong(2, counselorId);
                boolean ok = ps.executeUpdate() > 0;
                if (ok) {
                    try (PreparedStatement psN = conn.prepareStatement(notifySql)) {
                        psN.setLong(1, requestId);
                        psN.setLong(2, requestId);
                        psN.executeUpdate();
                    }
                }
                return ok;
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error starting session for request: " + requestId, e);
            return false;
        }
    }

    public boolean endSession(long requestId, long userId) {
        String sql = "UPDATE counseling_requests SET session_status = 'COMPLETED', session_ended_at = NOW(), status = 'COMPLETED' "
                   + "WHERE counseling_request_id = ? AND (member_id = ? OR counselor_id = ?)";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, requestId);
            ps.setLong(2, userId);
            ps.setLong(3, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error ending session for request: " + requestId, e);
            return false;
        }
    }

    public int countPendingRequests() {
        String sql = "SELECT COUNT(*) FROM counseling_requests WHERE status = 'PENDING'";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error counting pending counseling requests", e);
        }
        return 0;
    }

    public int countTotalByMember(long memberId) {
        String sql = "SELECT COUNT(*) FROM counseling_requests WHERE member_id = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error counting total member requests", e);
        }
        return 0;
    }

    public int countPendingByMember(long memberId) {
        String sql = "SELECT COUNT(*) FROM counseling_requests WHERE member_id = ? AND status = 'PENDING'";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error counting pending member requests", e);
        }
        return 0;
    }

    public int countAcceptedByMember(long memberId) {
        String sql = "SELECT COUNT(*) FROM counseling_requests WHERE member_id = ? AND status = 'ACCEPTED'";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error counting accepted member requests", e);
        }
        return 0;
    }

    public int countCompletedByMember(long memberId) {
        String sql = "SELECT COUNT(*) FROM counseling_requests WHERE member_id = ? AND status = 'COMPLETED'";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error counting completed member requests", e);
        }
        return 0;
    }

    public List<Map<String, Object>> getMonthlyStats(int months) {
        List<Map<String, Object>> result = new ArrayList<>();
        String sql = "SELECT DATE_FORMAT(created_at, '%b') AS month_label, "
                   + "DATE_FORMAT(created_at, '%Y-%m') AS month_key, "
                   + "COUNT(*) AS total_count "
                   + "FROM counseling_requests "
                   + "WHERE created_at >= DATE_SUB(NOW(), INTERVAL ? MONTH) "
                   + "GROUP BY month_key, month_label "
                   + "ORDER BY month_key ASC";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, months);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> m = new HashMap<>();
                    m.put("label", rs.getString("month_label"));
                    m.put("count", rs.getInt("total_count"));
                    result.add(m);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error retrieving monthly counseling request stats", e);
        }
        return result;
    }

    private CounselingRequest mapRequest(ResultSet rs) throws SQLException {
        CounselingRequest r = new CounselingRequest();
        r.setCounselingRequestId(rs.getLong("counseling_request_id"));
        r.setMemberId(rs.getLong("member_id"));
        r.setCounselorId(rs.getObject("counselor_id") != null ? rs.getLong("counselor_id") : null);

        try { r.setConsultationType(rs.getString("consultation_type")); } catch (SQLException ignored) {}
        r.setSubject(rs.getString("subject"));
        r.setMessage(rs.getString("message"));
        r.setPreferredDate(rs.getTimestamp("preferred_date"));
        r.setStatus(rs.getString("status"));
        r.setCounselorResponse(rs.getString("counselor_response"));

        try { r.setAcceptedAt(rs.getTimestamp("accepted_at")); } catch (SQLException ignored) {}
        try { r.setRejectedAt(rs.getTimestamp("rejected_at")); } catch (SQLException ignored) {}
        try { r.setSessionId(rs.getString("session_id")); } catch (SQLException ignored) {}
        try { r.setSessionStatus(rs.getString("session_status")); } catch (SQLException ignored) {}
        try { r.setSessionStartedAt(rs.getTimestamp("session_started_at")); } catch (SQLException ignored) {}
        try { r.setSessionEndedAt(rs.getTimestamp("session_ended_at")); } catch (SQLException ignored) {}

        r.setCreatedAt(rs.getTimestamp("created_at"));
        r.setUpdatedAt(rs.getTimestamp("updated_at"));

        // Joined fields
        try { r.setMemberName(rs.getString("member_name")); } catch (SQLException ignored) {}
        try { r.setMemberEmail(rs.getString("member_email")); } catch (SQLException ignored) {}
        try { r.setMemberPhone(rs.getString("member_phone")); } catch (SQLException ignored) {}
        try { r.setMemberGender(rs.getString("member_gender")); } catch (SQLException ignored) {}

        try { r.setCounselorName(rs.getString("counselor_name")); } catch (SQLException ignored) {}
        try { r.setCounselorEmail(rs.getString("counselor_email")); } catch (SQLException ignored) {}
        try { r.setCounselorQualification(rs.getString("counselor_qualification")); } catch (SQLException ignored) {}
        try { r.setCounselorSpecialization(rs.getString("counselor_specialization")); } catch (SQLException ignored) {}
        try { r.setCounselorExperienceYears(rs.getInt("counselor_experience_years")); } catch (SQLException ignored) {}

        return r;
    }
}
