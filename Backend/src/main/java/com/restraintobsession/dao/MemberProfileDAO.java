package com.restraintobsession.dao;

import com.restraintobsession.config.DBConfig;
import com.restraintobsession.model.MemberProfile;
import java.sql.*;
import java.util.logging.Level;
import java.util.logging.Logger;

public class MemberProfileDAO {

    private static final Logger LOGGER = Logger.getLogger(MemberProfileDAO.class.getName());

    public MemberProfile getByUserId(long userId) {
        String sql = "SELECT mp.*, u.full_name, u.email, u.phone, "
                   + "(SELECT COUNT(*) FROM member_goals mg WHERE mg.member_id = mp.user_id) AS goals_count "
                   + "FROM member_profiles mp "
                   + "JOIN users u ON mp.user_id = u.user_id "
                   + "WHERE mp.user_id = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    MemberProfile p = new MemberProfile();
                    p.setProfileId(rs.getLong("profile_id"));
                    p.setUserId(rs.getLong("user_id"));
                    p.setGender(rs.getString("gender"));
                    p.setDateOfBirth(rs.getDate("date_of_birth"));
                    p.setAddress(rs.getString("address"));
                    try { p.setState(rs.getString("state")); } catch (SQLException ignored) {}
                    try { p.setDistrict(rs.getString("district")); } catch (SQLException ignored) {}
                    try { p.setCity(rs.getString("city")); } catch (SQLException ignored) {}
                    try { p.setArea(rs.getString("area")); } catch (SQLException ignored) {}
                    try { p.setPincode(rs.getString("pincode")); } catch (SQLException ignored) {}
                    try {
                        Object latObj = rs.getObject("latitude");
                        if (latObj instanceof Number) p.setLatitude(((Number) latObj).doubleValue());
                    } catch (SQLException ignored) {}
                    try {
                        Object lonObj = rs.getObject("longitude");
                        if (lonObj instanceof Number) p.setLongitude(((Number) lonObj).doubleValue());
                    } catch (SQLException ignored) {}
                    p.setEmergencyContactName(rs.getString("emergency_contact_name"));
                    p.setEmergencyContactPhone(rs.getString("emergency_contact_phone"));
                    String photo = null;
                    try { photo = rs.getString("profile_image"); } catch (SQLException ignored) {}
                    if (photo == null) {
                        try { photo = rs.getString("profile_photo"); } catch (SQLException ignored) {}
                    }
                    p.setProfileImage(photo);
                    p.setCreatedAt(rs.getTimestamp("created_at"));
                    p.setUpdatedAt(rs.getTimestamp("updated_at"));

                    p.setFullName(rs.getString("full_name"));
                    p.setEmail(rs.getString("email"));
                    p.setPhone(rs.getString("phone"));
                    p.setGoalsCount(rs.getInt("goals_count"));
                    return p;
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error getting member profile for user: " + userId, e);
        }
        return null;
    }

    public boolean create(MemberProfile profile, Connection externalConn) throws SQLException {
        String sql = "INSERT INTO member_profiles (user_id, gender, date_of_birth, address, state, district, city, area, pincode, latitude, longitude, emergency_contact_name, emergency_contact_phone) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        boolean isLocalConn = (externalConn == null);
        Connection conn = isLocalConn ? DBConfig.getConnection() : externalConn;

        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, profile.getUserId());
            ps.setString(2, profile.getGender());
            ps.setDate(3, profile.getDateOfBirth());
            ps.setString(4, profile.getAddress());
            ps.setString(5, blankToNull(profile.getState()));
            ps.setString(6, blankToNull(profile.getDistrict()));
            ps.setString(7, blankToNull(profile.getCity()));
            ps.setString(8, blankToNull(profile.getArea()));
            ps.setString(9, blankToNull(profile.getPincode()));
            if (profile.getLatitude() != null) ps.setDouble(10, profile.getLatitude());
            else ps.setNull(10, Types.DECIMAL);
            if (profile.getLongitude() != null) ps.setDouble(11, profile.getLongitude());
            else ps.setNull(11, Types.DECIMAL);
            ps.setString(12, profile.getEmergencyContactName());
            ps.setString(13, profile.getEmergencyContactPhone());

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) profile.setProfileId(rs.getLong(1));
                }
                return true;
            }
        } finally {
            if (isLocalConn && conn != null) {
                try { conn.close(); } catch (SQLException ignored) {}
            }
        }
        return false;
    }

    /**
     * Updates permitted profile fields only.
     * Enforces that full_name and email are read-only and immutable.
     * Never overwrites existing location fields with empty values.
     */
    public boolean updateProfile(MemberProfile profile, String updatedPhone) {
        MemberProfile existing = getByUserId(profile.getUserId());
        if (existing != null) {
            if (isBlank(profile.getState())) profile.setState(existing.getState());
            if (isBlank(profile.getDistrict())) profile.setDistrict(existing.getDistrict());
            if (isBlank(profile.getCity())) profile.setCity(existing.getCity());
            if (isBlank(profile.getArea())) profile.setArea(existing.getArea());
            if (isBlank(profile.getPincode())) profile.setPincode(existing.getPincode());
            if (isBlank(profile.getAddress())) profile.setAddress(existing.getAddress());
            if (profile.getLatitude() == null) profile.setLatitude(existing.getLatitude());
            if (profile.getLongitude() == null) profile.setLongitude(existing.getLongitude());
            if (isBlank(profile.getGender())) profile.setGender(existing.getGender());
            if (profile.getDateOfBirth() == null) profile.setDateOfBirth(existing.getDateOfBirth());
        }

        String updateProfileSql = "UPDATE member_profiles SET gender = ?, date_of_birth = ?, address = ?, "
                                + "state = ?, district = ?, city = ?, area = ?, pincode = ?, latitude = ?, longitude = ?, "
                                + "emergency_contact_name = ?, emergency_contact_phone = ? WHERE user_id = ?";
        String updateUserPhoneSql = "UPDATE users SET phone = ? WHERE user_id = ?";

        Connection conn = null;
        try {
            conn = DBConfig.getConnection();
            conn.setAutoCommit(false);

            if (existing == null) {
                create(profile, conn);
            } else {
                try (PreparedStatement ps1 = conn.prepareStatement(updateProfileSql)) {
                    ps1.setString(1, profile.getGender());
                    ps1.setDate(2, profile.getDateOfBirth());
                    ps1.setString(3, profile.getAddress());
                    ps1.setString(4, blankToNull(profile.getState()));
                    ps1.setString(5, blankToNull(profile.getDistrict()));
                    ps1.setString(6, blankToNull(profile.getCity()));
                    ps1.setString(7, blankToNull(profile.getArea()));
                    ps1.setString(8, blankToNull(profile.getPincode()));
                    if (profile.getLatitude() != null) ps1.setDouble(9, profile.getLatitude());
                    else ps1.setNull(9, Types.DECIMAL);
                    if (profile.getLongitude() != null) ps1.setDouble(10, profile.getLongitude());
                    else ps1.setNull(10, Types.DECIMAL);
                    ps1.setString(11, profile.getEmergencyContactName());
                    ps1.setString(12, profile.getEmergencyContactPhone());
                    ps1.setLong(13, profile.getUserId());
                    ps1.executeUpdate();
                }
            }

            if (updatedPhone != null && !updatedPhone.trim().isEmpty()) {
                try (PreparedStatement ps2 = conn.prepareStatement(updateUserPhoneSql)) {
                    ps2.setString(1, updatedPhone.trim());
                    ps2.setLong(2, profile.getUserId());
                    ps2.executeUpdate();
                }
            }

            conn.commit();
            return true;
        } catch (SQLException e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ignored) {}
            }
            LOGGER.log(Level.SEVERE, "Error updating member profile for user: " + profile.getUserId(), e);
            return false;
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); conn.close(); } catch (SQLException ignored) {}
            }
        }
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    private static String blankToNull(String s) {
        return (s == null || s.trim().isEmpty()) ? null : s.trim();
    }

    public boolean updateProfileImage(long userId, String imagePath) {
        String sql = "UPDATE member_profiles SET profile_image = ?, updated_at = NOW() WHERE user_id = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, imagePath);
            ps.setLong(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error updating member profile image for user: " + userId, e);
            return false;
        }
    }
}
