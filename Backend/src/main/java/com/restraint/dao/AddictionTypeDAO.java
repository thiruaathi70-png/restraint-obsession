package com.restraint.dao;

import com.restraint.config.DBConnection;
import com.restraint.model.AddictionType;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class AddictionTypeDAO {

    private static final Logger LOGGER = Logger.getLogger(AddictionTypeDAO.class.getName());

    public AddictionType findById(int id) {
        String sql = "SELECT * FROM addiction_types WHERE addiction_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapAddiction(rs);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error finding addiction type by id: " + id, e);
        }
        return null;
    }

    public List<AddictionType> listActive() {
        List<AddictionType> list = new ArrayList<>();
        String sql = "SELECT * FROM addiction_types WHERE status = 'ACTIVE' ORDER BY addiction_name ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapAddiction(rs));
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing active addiction types", e);
        }
        return list;
    }

    public List<AddictionType> listAll(String search, String status) {
        List<AddictionType> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT * FROM addiction_types WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        if (search != null && !search.trim().isEmpty()) {
            sql.append("AND (addiction_name LIKE ? OR short_description LIKE ?) ");
            String term = "%" + search.trim() + "%";
            params.add(term);
            params.add(term);
        }
        if (status != null && !status.trim().isEmpty() && !"ALL".equalsIgnoreCase(status)) {
            sql.append("AND status = ? ");
            params.add(status.trim());
        }

        sql.append("ORDER BY addiction_name ASC");

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapAddiction(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing all addiction types", e);
        }
        return list;
    }

    public int create(AddictionType t) {
        String sql = "INSERT INTO addiction_types (addiction_name, short_description, full_description, "
                   + "symptoms, causes, prevention_tips, image_path, status, created_by) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, t.getAddictionName());
            ps.setString(2, t.getShortDescription());
            ps.setString(3, t.getFullDescription());
            ps.setString(4, t.getSymptoms());
            ps.setString(5, t.getCauses());
            ps.setString(6, t.getPreventionTips());
            ps.setString(7, t.getImagePath());
            ps.setString(8, t.getStatus() != null ? t.getStatus() : "ACTIVE");
            if (t.getCreatedBy() != null) {
                ps.setInt(9, t.getCreatedBy());
            } else {
                ps.setNull(9, Types.INTEGER);
            }

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        int id = rs.getInt(1);
                        t.setAddictionId(id);
                        return id;
                    }
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error creating addiction type", e);
        }
        return -1;
    }

    public boolean update(AddictionType t) {
        String sql = "UPDATE addiction_types SET addiction_name = ?, short_description = ?, "
                   + "full_description = ?, symptoms = ?, causes = ?, prevention_tips = ?, "
                   + "image_path = ?, status = ? WHERE addiction_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, t.getAddictionName());
            ps.setString(2, t.getShortDescription());
            ps.setString(3, t.getFullDescription());
            ps.setString(4, t.getSymptoms());
            ps.setString(5, t.getCauses());
            ps.setString(6, t.getPreventionTips());
            ps.setString(7, t.getImagePath());
            ps.setString(8, t.getStatus());
            ps.setInt(9, t.getAddictionId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error updating addiction type: " + t.getAddictionId(), e);
            return false;
        }
    }

    public boolean updateStatus(int id, String status) {
        String sql = "UPDATE addiction_types SET status = ? WHERE addiction_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error updating addiction status: " + id, e);
            return false;
        }
    }

    public boolean delete(int id) {
        String sql = "DELETE FROM addiction_types WHERE addiction_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error deleting addiction type: " + id, e);
            return false;
        }
    }

    public int countActive() {
        String sql = "SELECT COUNT(*) FROM addiction_types WHERE status = 'ACTIVE'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error counting active addiction types", e);
        }
        return 0;
    }

    private AddictionType mapAddiction(ResultSet rs) throws SQLException {
        AddictionType t = new AddictionType();
        t.setAddictionId(rs.getInt("addiction_id"));
        t.setAddictionName(rs.getString("addiction_name"));
        t.setShortDescription(rs.getString("short_description"));
        t.setFullDescription(rs.getString("full_description"));
        t.setSymptoms(rs.getString("symptoms"));
        t.setCauses(rs.getString("causes"));
        t.setPreventionTips(rs.getString("prevention_tips"));
        t.setImagePath(rs.getString("image_path"));
        t.setStatus(rs.getString("status"));

        int createdBy = rs.getInt("created_by");
        if (!rs.wasNull()) {
            t.setCreatedBy(createdBy);
        }
        t.setCreatedAt(rs.getTimestamp("created_at"));
        t.setUpdatedAt(rs.getTimestamp("updated_at"));
        return t;
    }
}
