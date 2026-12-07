package com.restraint.dao;

import com.restraint.config.DBConnection;
import com.restraint.model.RehabilitationCenter;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class RehabilitationCenterDAO {

    private static final Logger LOGGER = Logger.getLogger(RehabilitationCenterDAO.class.getName());

    public RehabilitationCenter findById(int centerId) {
        String sql = "SELECT rc.*, "
                   + "COALESCE((SELECT AVG(rating) FROM rehabilitation_center_reviews rcr WHERE rcr.center_id = rc.center_id AND rcr.status = 'PUBLISHED'), 0.0) AS avg_rating, "
                   + "(SELECT COUNT(*) FROM rehabilitation_center_reviews rcr WHERE rcr.center_id = rc.center_id AND rcr.status = 'PUBLISHED') AS review_count "
                   + "FROM rehabilitation_centers rc "
                   + "WHERE rc.center_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, centerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapCenter(rs);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error finding rehab center by id: " + centerId, e);
        }
        return null;
    }

    public List<RehabilitationCenter> listActive(String search, String city) {
        List<RehabilitationCenter> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT rc.*, ")
                .append("COALESCE((SELECT AVG(rating) FROM rehabilitation_center_reviews rcr WHERE rcr.center_id = rc.center_id AND rcr.status = 'PUBLISHED'), 0.0) AS avg_rating, ")
                .append("(SELECT COUNT(*) FROM rehabilitation_center_reviews rcr WHERE rcr.center_id = rc.center_id AND rcr.status = 'PUBLISHED') AS review_count ")
                .append("FROM rehabilitation_centers rc ")
                .append("WHERE rc.status = 'ACTIVE' ");

        List<Object> params = new ArrayList<>();

        if (search != null && !search.trim().isEmpty()) {
            sql.append("AND (rc.center_name LIKE ? OR rc.address LIKE ? OR rc.services LIKE ?) ");
            String term = "%" + search.trim() + "%";
            params.add(term);
            params.add(term);
            params.add(term);
        }
        if (city != null && !city.trim().isEmpty() && !"ALL".equalsIgnoreCase(city)) {
            sql.append("AND rc.city = ? ");
            params.add(city.trim());
        }

        sql.append("ORDER BY rc.center_name ASC");

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapCenter(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing active rehab centers", e);
        }
        return list;
    }

    public List<RehabilitationCenter> listAll(String search, String status) {
        List<RehabilitationCenter> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT rc.*, ")
                .append("COALESCE((SELECT AVG(rating) FROM rehabilitation_center_reviews rcr WHERE rcr.center_id = rc.center_id AND rcr.status = 'PUBLISHED'), 0.0) AS avg_rating, ")
                .append("(SELECT COUNT(*) FROM rehabilitation_center_reviews rcr WHERE rcr.center_id = rc.center_id AND rcr.status = 'PUBLISHED') AS review_count ")
                .append("FROM rehabilitation_centers rc WHERE 1=1 ");

        List<Object> params = new ArrayList<>();

        if (search != null && !search.trim().isEmpty()) {
            sql.append("AND (rc.center_name LIKE ? OR rc.city LIKE ?) ");
            String term = "%" + search.trim() + "%";
            params.add(term);
            params.add(term);
        }
        if (status != null && !status.trim().isEmpty() && !"ALL".equalsIgnoreCase(status)) {
            sql.append("AND rc.status = ? ");
            params.add(status.trim());
        }

        sql.append("ORDER BY rc.created_at DESC");

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapCenter(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing all rehab centers", e);
        }
        return list;
    }

    public int create(RehabilitationCenter rc) {
        String sql = "INSERT INTO rehabilitation_centers (center_name, description, address, city, state, "
                   + "pincode, phone, email, website, services, image_path, created_by, status) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, rc.getCenterName());
            ps.setString(2, rc.getDescription());
            ps.setString(3, rc.getAddress());
            ps.setString(4, rc.getCity());
            ps.setString(5, rc.getState());
            ps.setString(6, rc.getPincode());
            ps.setString(7, rc.getPhone());
            ps.setString(8, rc.getEmail());
            ps.setString(9, rc.getWebsite());
            ps.setString(10, rc.getServices());
            ps.setString(11, rc.getImagePath());
            if (rc.getCreatedBy() != null) {
                ps.setInt(12, rc.getCreatedBy());
            } else {
                ps.setNull(12, Types.INTEGER);
            }
            ps.setString(13, rc.getStatus());

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        int id = rs.getInt(1);
                        rc.setCenterId(id);
                        return id;
                    }
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error creating rehab center", e);
        }
        return -1;
    }

    public boolean update(RehabilitationCenter rc) {
        String sql = "UPDATE rehabilitation_centers SET center_name = ?, description = ?, address = ?, "
                   + "city = ?, state = ?, pincode = ?, phone = ?, email = ?, website = ?, "
                   + "services = ?, image_path = ?, status = ? WHERE center_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, rc.getCenterName());
            ps.setString(2, rc.getDescription());
            ps.setString(3, rc.getAddress());
            ps.setString(4, rc.getCity());
            ps.setString(5, rc.getState());
            ps.setString(6, rc.getPincode());
            ps.setString(7, rc.getPhone());
            ps.setString(8, rc.getEmail());
            ps.setString(9, rc.getWebsite());
            ps.setString(10, rc.getServices());
            ps.setString(11, rc.getImagePath());
            ps.setString(12, rc.getStatus());
            ps.setInt(13, rc.getCenterId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error updating rehab center: " + rc.getCenterId(), e);
            return false;
        }
    }

    public boolean updateStatus(int id, String status) {
        String sql = "UPDATE rehabilitation_centers SET status = ? WHERE center_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error updating rehab center status: " + id, e);
            return false;
        }
    }

    public List<String> getCities() {
        List<String> list = new ArrayList<>();
        String sql = "SELECT DISTINCT city FROM rehabilitation_centers WHERE city IS NOT NULL AND status = 'ACTIVE' ORDER BY city ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(rs.getString("city"));
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error fetching cities", e);
        }
        return list;
    }

    public int countActiveCenters() {
        String sql = "SELECT COUNT(*) FROM rehabilitation_centers WHERE status = 'ACTIVE'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error counting active rehab centers", e);
        }
        return 0;
    }

    private RehabilitationCenter mapCenter(ResultSet rs) throws SQLException {
        RehabilitationCenter rc = new RehabilitationCenter();
        rc.setCenterId(rs.getInt("center_id"));
        rc.setCenterName(rs.getString("center_name"));
        rc.setDescription(rs.getString("description"));
        rc.setAddress(rs.getString("address"));
        rc.setCity(rs.getString("city"));
        rc.setState(rs.getString("state"));

        String pin = null;
        try { pin = rs.getString("pincode"); } catch (SQLException e) {
            try { pin = rs.getString("postal_code"); } catch (SQLException ignored) {}
        }
        if (pin == null) {
            try { pin = rs.getString("postal_code"); } catch (SQLException ignored) {}
        }
        rc.setPincode(pin);

        String ph = null;
        try { ph = rs.getString("phone"); } catch (SQLException e) {
            try { ph = rs.getString("contact_number"); } catch (SQLException ignored) {}
        }
        if (ph == null) {
            try { ph = rs.getString("contact_number"); } catch (SQLException ignored) {}
        }
        rc.setPhone(ph);

        rc.setEmail(rs.getString("email"));
        rc.setWebsite(rs.getString("website"));

        String serv = null;
        try { serv = rs.getString("services"); } catch (SQLException e) {
            try { serv = rs.getString("services_offered"); } catch (SQLException ignored) {}
        }
        if (serv == null) {
            try { serv = rs.getString("services_offered"); } catch (SQLException ignored) {}
        }
        rc.setServices(serv);

        try { rc.setImagePath(rs.getString("image_path")); } catch (SQLException ignored) {}

        int createdBy = rs.getInt("created_by");
        if (!rs.wasNull()) {
            rc.setCreatedBy(createdBy);
        }
        rc.setStatus(rs.getString("status"));
        rc.setCreatedAt(rs.getTimestamp("created_at"));
        rc.setUpdatedAt(rs.getTimestamp("updated_at"));

        try {
            rc.setAverageRating(rs.getDouble("avg_rating"));
            rc.setReviewCount(rs.getInt("review_count"));
        } catch (SQLException ignored) {}

        return rc;
    }
}
