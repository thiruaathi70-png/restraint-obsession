package com.restraint.dao;

import com.restraint.config.DBConnection;
import com.restraint.model.MemberProfile;
import java.sql.*;
import java.util.logging.Level;
import java.util.logging.Logger;

public class MemberProfileDAO {

    private static final Logger LOGGER = Logger.getLogger(MemberProfileDAO.class.getName());

    public MemberProfile findByUserId(int userId) {
        String sql = "SELECT mp.*, u.full_name, u.email, u.phone "
                   + "FROM member_profiles mp "
                   + "JOIN users u ON mp.user_id = u.user_id "
                   + "WHERE mp.user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    MemberProfile p = new MemberProfile();
                    p.setProfileId(rs.getInt("profile_id"));
                    p.setUserId(rs.getInt("user_id"));
                    try { p.setDateOfBirth(rs.getDate("date_of_birth")); } catch (SQLException ignored) {}
                    try { p.setGender(rs.getString("gender")); } catch (SQLException ignored) {}
                    try { p.setAddress(rs.getString("address")); } catch (SQLException ignored) {}
                    try { p.setCity(rs.getString("city")); } catch (SQLException ignored) {}
                    try { p.setState(rs.getString("state")); } catch (SQLException ignored) {}
                    try { p.setPincode(rs.getString("pincode")); } catch (SQLException ignored) {}
                    String photo = null;
                    try { photo = rs.getString("profile_image"); } catch (SQLException ignored) {}
                    if (photo == null) {
                        try { photo = rs.getString("profile_photo"); } catch (SQLException ignored) {}
                    }
                    p.setProfilePhoto(photo);
                    p.setCreatedAt(rs.getTimestamp("created_at"));
                    p.setUpdatedAt(rs.getTimestamp("updated_at"));
                    p.setFullName(rs.getString("full_name"));
                    p.setEmail(rs.getString("email"));
                    p.setPhone(rs.getString("phone"));
                    return p;
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error finding member profile for user: " + userId, e);
        }
        return null;
    }

    public boolean createOrUpdate(MemberProfile profile) {
        String sql = "INSERT INTO member_profiles (user_id, date_of_birth, gender, address, city, state, pincode) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?) "
                   + "ON DUPLICATE KEY UPDATE date_of_birth = VALUES(date_of_birth), "
                   + "gender = VALUES(gender), address = VALUES(address), city = VALUES(city), "
                   + "state = VALUES(state), pincode = VALUES(pincode)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, profile.getUserId());
            ps.setDate(2, profile.getDateOfBirth());
            ps.setString(3, profile.getGender());
            ps.setString(4, profile.getAddress());
            ps.setString(5, profile.getCity());
            ps.setString(6, profile.getState());
            ps.setString(7, profile.getPincode());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            // Fallback for minimal schema without city/state/pincode
            String fallbackSql = "INSERT INTO member_profiles (user_id, date_of_birth, gender, address) "
                               + "VALUES (?, ?, ?, ?) "
                               + "ON DUPLICATE KEY UPDATE date_of_birth = VALUES(date_of_birth), "
                               + "gender = VALUES(gender), address = VALUES(address)";
            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(fallbackSql)) {
                ps.setInt(1, profile.getUserId());
                ps.setDate(2, profile.getDateOfBirth());
                ps.setString(3, profile.getGender());
                ps.setString(4, profile.getAddress());
                return ps.executeUpdate() > 0;
            } catch (SQLException ex) {
                LOGGER.log(Level.SEVERE, "Error creating or updating member profile fallback: " + profile.getUserId(), ex);
            }
            LOGGER.log(Level.SEVERE, "Error creating or updating member profile: " + profile.getUserId(), e);
            return false;
        }
    }

    public boolean updateProfileImage(int userId, String photoPath) {
        return updatePhoto(userId, photoPath);
    }

    public boolean updatePhoto(int userId, String photoPath) {
        String sql = "UPDATE member_profiles SET profile_image = ?, updated_at = NOW() WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, photoPath);
            ps.setInt(2, userId);
            int rows = ps.executeUpdate();
            if (rows > 0) return true;
        } catch (SQLException ignored) {}

        String fallbackSql = "INSERT INTO member_profiles (user_id, profile_image) VALUES (?, ?) "
                           + "ON DUPLICATE KEY UPDATE profile_image = VALUES(profile_image)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(fallbackSql)) {
            ps.setInt(1, userId);
            ps.setString(2, photoPath);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error updating profile photo for user: " + userId, e);
            return false;
        }
    }
}
