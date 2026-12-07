package com.restraintobsession.dao;

import com.restraintobsession.config.DBConfig;
import com.restraintobsession.model.CounselorRequest;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class CounselorRequestDAO {

    private static final Logger LOGGER = Logger.getLogger(CounselorRequestDAO.class.getName());

    public List<CounselorRequest> listAll(String statusFilter) {
        List<CounselorRequest> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT * FROM counselor_requests WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        if (statusFilter != null && !statusFilter.trim().isEmpty() && !"all".equalsIgnoreCase(statusFilter)) {
            sql.append("AND status = ? ");
            params.add(statusFilter.toUpperCase());
        }
        sql.append("ORDER BY created_at DESC");

        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    CounselorRequest cr = new CounselorRequest();
                    cr.setRequestId(rs.getLong("request_id"));
                    cr.setFullName(rs.getString("full_name"));
                    cr.setEmail(rs.getString("email"));
                    cr.setPhone(rs.getString("phone"));
                    cr.setQualification(rs.getString("qualification"));
                    cr.setSpecialization(rs.getString("specialization"));
                    cr.setProfessionalRegistrationNumber(rs.getString("professional_registration_number"));
                    cr.setExperienceYears(rs.getInt("experience_years"));
                    cr.setRequestMessage(rs.getString("request_message"));
                    cr.setStatus(rs.getString("status"));
                    cr.setReviewedBy(rs.getObject("reviewed_by") != null ? rs.getLong("reviewed_by") : null);
                    cr.setReviewedAt(rs.getTimestamp("reviewed_at"));
                    cr.setReviewReason(rs.getString("review_reason"));
                    cr.setCreatedAt(rs.getTimestamp("created_at"));
                    cr.setUpdatedAt(rs.getTimestamp("updated_at"));
                    list.add(cr);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing counselor requests", e);
        }
        return list;
    }

    public long create(CounselorRequest req) {
        String sql = "INSERT INTO counselor_requests "
                   + "(full_name, email, phone, qualification, specialization, professional_registration_number, experience_years, request_message, status) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'PENDING')";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, req.getFullName());
            ps.setString(2, req.getEmail().trim().toLowerCase());
            ps.setString(3, req.getPhone());
            ps.setString(4, req.getQualification());
            ps.setString(5, req.getSpecialization());
            ps.setString(6, req.getProfessionalRegistrationNumber());
            ps.setInt(7, req.getExperienceYears());
            ps.setString(8, req.getRequestMessage());

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        long genId = rs.getLong(1);
                        req.setRequestId(genId);
                        return genId;
                    }
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error creating counselor recruitment request", e);
        }
        return -1;
    }

    public boolean review(long requestId, String decision, long adminUserId, String reason) {
        String sql = "UPDATE counselor_requests SET status = ?, reviewed_by = ?, reviewed_at = NOW(), review_reason = ? WHERE request_id = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, decision.toUpperCase());
            ps.setLong(2, adminUserId);
            ps.setString(3, reason);
            ps.setLong(4, requestId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error reviewing counselor request: " + requestId, e);
            return false;
        }
    }
}
