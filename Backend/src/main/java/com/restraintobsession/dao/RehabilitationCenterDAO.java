package com.restraintobsession.dao;

import com.restraintobsession.config.DBConfig;
import com.restraintobsession.model.RehabilitationCenter;
import com.restraintobsession.util.LocationUtil;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class RehabilitationCenterDAO {

    private static final Logger LOGGER = Logger.getLogger(RehabilitationCenterDAO.class.getName());

    public List<RehabilitationCenter> listActive(String search, String cityFilter) {
        return listActiveFiltered(search, null, cityFilter, null);
    }

    public List<RehabilitationCenter> listActiveFiltered(String search, String districtFilter,
                                                           String cityFilter, String categoryFilter) {
        try {
            return listActiveFilteredOrThrow(search, districtFilter, cityFilter, categoryFilter);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing active filtered rehab centers", e);
            return new ArrayList<>();
        }
    }

    public List<RehabilitationCenter> listActiveFilteredOrThrow(String search, String districtFilter,
                                                                  String cityFilter, String categoryFilter) throws SQLException {
        List<RehabilitationCenter> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT * FROM rehabilitation_centers WHERE status = 'ACTIVE' ");
        List<Object> params = new ArrayList<>();

        if (search != null && !search.trim().isEmpty()) {
            sql.append("AND (LOWER(center_name) LIKE ? OR LOWER(services_offered) LIKE ? "
                     + "OR LOWER(city) LIKE ? OR LOWER(COALESCE(district,'')) LIKE ? "
                     + "OR LOWER(COALESCE(area,'')) LIKE ? OR LOWER(COALESCE(address,'')) LIKE ?) ");
            String t = "%" + search.trim().toLowerCase() + "%";
            params.add(t);
            params.add(t);
            params.add(t);
            params.add(t);
            params.add(t);
            params.add(t);
        }
        if (districtFilter != null && !districtFilter.trim().isEmpty() && !"all".equalsIgnoreCase(districtFilter)) {
            String normalizedDist = LocationUtil.normalizeDistrict(districtFilter);
            sql.append("AND (LOWER(TRIM(COALESCE(district, ''))) = ? OR LOWER(TRIM(COALESCE(city, ''))) = ?) ");
            params.add(normalizedDist);
            params.add(normalizedDist);
        }
        if (cityFilter != null && !cityFilter.trim().isEmpty() && !"all".equalsIgnoreCase(cityFilter)) {
            sql.append("AND LOWER(TRIM(COALESCE(city, ''))) = ? ");
            params.add(cityFilter.trim().toLowerCase());
        }
        if (categoryFilter != null && !categoryFilter.trim().isEmpty() && !"all".equalsIgnoreCase(categoryFilter)) {
            sql.append("AND LOWER(TRIM(COALESCE(category, ''))) = ? ");
            params.add(categoryFilter.trim().toLowerCase());
        }
        sql.append("ORDER BY center_name ASC");

        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapCenter(rs));
                }
            }
        }
        return list;
    }

    public List<String> listDistinctDistricts() {
        try {
            return listDistinctDistrictsOrThrow();
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing distinct rehab districts", e);
            return new ArrayList<>();
        }
    }

    public List<String> listDistinctDistrictsOrThrow() throws SQLException {
        List<String> list = new ArrayList<>();
        String sql = "SELECT DISTINCT TRIM(district) AS val FROM rehabilitation_centers "
                   + "WHERE status = 'ACTIVE' AND district IS NOT NULL AND TRIM(district) <> '' "
                   + "ORDER BY val ASC";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(rs.getString("val"));
            }
        }
        return list;
    }

    public List<String> listDistinctCities() {
        try {
            return listDistinctCitiesOrThrow();
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing distinct rehab cities", e);
            return new ArrayList<>();
        }
    }

    public List<String> listDistinctCitiesOrThrow() throws SQLException {
        List<String> list = new ArrayList<>();
        String sql = "SELECT DISTINCT TRIM(city) AS val FROM rehabilitation_centers "
                   + "WHERE status = 'ACTIVE' AND city IS NOT NULL AND TRIM(city) <> '' "
                   + "ORDER BY val ASC";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(rs.getString("val"));
            }
        }
        return list;
    }

    public List<RehabilitationCenter> listAll(String search, String status) {
        try {
            return listAllOrThrow(search, status);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing all rehab centers for admin", e);
            return new ArrayList<>();
        }
    }

    public List<RehabilitationCenter> listAllOrThrow(String search, String status) throws SQLException {
        List<RehabilitationCenter> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT * FROM rehabilitation_centers WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        if (search != null && !search.trim().isEmpty()) {
            sql.append("AND (LOWER(center_name) LIKE ? OR LOWER(city) LIKE ? OR LOWER(COALESCE(district,'')) LIKE ? OR LOWER(state) LIKE ?) ");
            String t = "%" + search.trim().toLowerCase() + "%";
            params.add(t);
            params.add(t);
            params.add(t);
            params.add(t);
        }
        if (status != null && !status.trim().isEmpty() && !"all".equalsIgnoreCase(status)) {
            sql.append("AND status = ? ");
            params.add(status.toUpperCase());
        }
        sql.append("ORDER BY created_at DESC");

        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapCenter(rs));
                }
            }
        }
        return list;
    }

    public RehabilitationCenter getById(long centerId) {
        String sql = "SELECT * FROM rehabilitation_centers WHERE center_id = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, centerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapCenter(rs);
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error retrieving rehab center: " + centerId, e);
        }
        return null;
    }

    public long create(RehabilitationCenter c, long adminUserId) {
        String sql = "INSERT INTO rehabilitation_centers "
                   + "(center_name, description, address, city, district, area, category, state, postal_code, "
                   + "latitude, longitude, contact_number, contact_person, email, website, services_offered, "
                   + "facilities, treatment_programs, operating_hours, image_url, gallery_images, status, created_by, updated_by) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            int idx = bindCenterFields(ps, c, true);
            ps.setLong(idx++, adminUserId);
            ps.setLong(idx, adminUserId);

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        long genId = rs.getLong(1);
                        c.setCenterId(genId);
                        return genId;
                    }
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error inserting rehab center: " + c.getCenterName(), e);
        }
        return -1;
    }

    public boolean update(RehabilitationCenter c, long adminUserId) {
        String sql = "UPDATE rehabilitation_centers SET "
                   + "center_name = ?, description = ?, address = ?, city = ?, district = ?, area = ?, category = ?, "
                   + "state = ?, postal_code = ?, latitude = ?, longitude = ?, contact_number = ?, contact_person = ?, "
                   + "email = ?, website = ?, services_offered = ?, facilities = ?, treatment_programs = ?, "
                   + "operating_hours = ?, image_url = ?, gallery_images = ?, status = ?, updated_by = ? "
                   + "WHERE center_id = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            int idx = bindCenterFields(ps, c, false);
            ps.setLong(idx++, adminUserId);
            ps.setLong(idx, c.getCenterId());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error updating rehab center: " + c.getCenterId(), e);
            return false;
        }
    }

    private int bindCenterFields(PreparedStatement ps, RehabilitationCenter c, boolean defaultActiveStatus) throws SQLException {
        int i = 1;
        ps.setString(i++, c.getCenterName());
        ps.setString(i++, c.getDescription());
        ps.setString(i++, c.getAddress());
        ps.setString(i++, c.getCity());
        ps.setString(i++, c.getDistrict());
        ps.setString(i++, c.getArea());
        ps.setString(i++, c.getCategory());
        ps.setString(i++, c.getState());
        ps.setString(i++, c.getPostalCode());
        if (c.getLatitude() != null) ps.setDouble(i++, c.getLatitude());
        else ps.setNull(i++, Types.DOUBLE);
        if (c.getLongitude() != null) ps.setDouble(i++, c.getLongitude());
        else ps.setNull(i++, Types.DOUBLE);
        ps.setString(i++, c.getContactNumber());
        ps.setString(i++, c.getContactPerson());
        ps.setString(i++, c.getEmail());
        ps.setString(i++, c.getWebsite());
        ps.setString(i++, c.getServicesOffered());
        ps.setString(i++, c.getFacilities());
        ps.setString(i++, c.getTreatmentPrograms());
        ps.setString(i++, c.getOperatingHours());
        ps.setString(i++, c.getImageUrl());
        ps.setString(i++, c.getGalleryImages());
        String st = c.getStatus();
        if ((st == null || st.trim().isEmpty()) && defaultActiveStatus) {
            st = "ACTIVE";
        }
        ps.setString(i++, st);
        return i;
    }

    public boolean delete(long centerId) {
        String sql = "DELETE FROM rehabilitation_centers WHERE center_id = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, centerId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error deleting rehab center: " + centerId, e);
            return false;
        }
    }

    public int countActive() {
        String sql = "SELECT COUNT(*) FROM rehabilitation_centers WHERE status = 'ACTIVE'";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error counting active rehab centers", e);
        }
        return 0;
    }

    private RehabilitationCenter mapCenter(ResultSet rs) throws SQLException {
        RehabilitationCenter c = new RehabilitationCenter();
        c.setCenterId(rs.getLong("center_id"));
        c.setCenterName(rs.getString("center_name"));
        c.setDescription(rs.getString("description"));
        c.setAddress(rs.getString("address"));
        c.setCity(rs.getString("city"));
        c.setDistrict(rs.getString("district"));
        c.setArea(rs.getString("area"));
        c.setCategory(rs.getString("category"));
        c.setState(rs.getString("state"));
        c.setPostalCode(rs.getString("postal_code"));
        c.setLatitude(getNullableDouble(rs, "latitude"));
        c.setLongitude(getNullableDouble(rs, "longitude"));
        c.setContactNumber(rs.getString("contact_number"));
        c.setContactPerson(rs.getString("contact_person"));
        c.setEmail(rs.getString("email"));
        c.setWebsite(rs.getString("website"));
        c.setServicesOffered(rs.getString("services_offered"));
        c.setFacilities(rs.getString("facilities"));
        c.setTreatmentPrograms(rs.getString("treatment_programs"));
        c.setOperatingHours(rs.getString("operating_hours"));
        c.setImageUrl(rs.getString("image_url"));
        c.setGalleryImages(rs.getString("gallery_images"));
        c.setStatus(rs.getString("status"));
        c.setCreatedBy(rs.getObject("created_by") != null ? rs.getLong("created_by") : null);
        c.setUpdatedBy(rs.getObject("updated_by") != null ? rs.getLong("updated_by") : null);
        c.setCreatedAt(rs.getTimestamp("created_at"));
        c.setUpdatedAt(rs.getTimestamp("updated_at"));

        String telUri = LocationUtil.formatTelUri(c.getContactNumber());
        c.setTelUri(telUri);
        c.setHasValidPhone(telUri != null);
        return c;
    }

    private Double getNullableDouble(ResultSet rs, String column) throws SQLException {
        Object val = rs.getObject(column);
        if (val == null) return null;
        return ((Number) val).doubleValue();
    }
}
