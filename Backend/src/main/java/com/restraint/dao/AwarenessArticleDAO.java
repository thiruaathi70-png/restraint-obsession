package com.restraint.dao;

import com.restraint.config.DBConnection;
import com.restraint.model.AwarenessArticle;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class AwarenessArticleDAO {

    private static final Logger LOGGER = Logger.getLogger(AwarenessArticleDAO.class.getName());

    public AwarenessArticle findById(int articleId) {
        String sql = "SELECT a.*, u.full_name AS author_name "
                   + "FROM awareness_articles a "
                   + "LEFT JOIN users u ON a.author_id = u.user_id "
                   + "WHERE a.article_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, articleId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapArticle(rs);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error finding article by id: " + articleId, e);
        }
        return null;
    }

    public int create(AwarenessArticle a) {
        String sql = "INSERT INTO awareness_articles (title, category, tags, summary, content, featured_image, reading_time, "
                   + "author_id, status, published_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, a.getTitle());
            ps.setString(2, a.getCategory());
            ps.setString(3, a.getTags());
            ps.setString(4, a.getSummary());
            ps.setString(5, a.getContent());
            ps.setString(6, a.getFeaturedImage());
            ps.setString(7, resolveReadingTime(a.getReadingTime(), a.getContent()));
            if (a.getAuthorId() != null) {
                ps.setInt(8, a.getAuthorId());
            } else {
                ps.setNull(8, Types.INTEGER);
            }
            ps.setString(9, a.getStatus());
            if ("PUBLISHED".equalsIgnoreCase(a.getStatus())) {
                ps.setTimestamp(10, new Timestamp(System.currentTimeMillis()));
            } else {
                ps.setNull(10, Types.TIMESTAMP);
            }

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        int id = rs.getInt(1);
                        a.setArticleId(id);
                        return id;
                    }
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error creating awareness article", e);
        }
        return -1;
    }

    public boolean update(AwarenessArticle a) {
        String sql = "UPDATE awareness_articles SET title = ?, category = ?, tags = ?, summary = ?, "
                   + "content = ?, featured_image = ?, reading_time = ?, status = ?, "
                   + "published_at = CASE WHEN ? = 'PUBLISHED' THEN COALESCE(published_at, NOW()) WHEN ? = 'DRAFT' THEN NULL ELSE published_at END "
                   + "WHERE article_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, a.getTitle());
            ps.setString(2, a.getCategory());
            ps.setString(3, a.getTags());
            ps.setString(4, a.getSummary());
            ps.setString(5, a.getContent());
            ps.setString(6, a.getFeaturedImage());
            ps.setString(7, resolveReadingTime(a.getReadingTime(), a.getContent()));
            ps.setString(8, a.getStatus());
            ps.setString(9, a.getStatus());
            ps.setString(10, a.getStatus());
            ps.setInt(11, a.getArticleId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error updating awareness article: " + a.getArticleId(), e);
            return false;
        }
    }

    public boolean updateStatus(int articleId, String status) {
        String normalized = (status == null || status.trim().isEmpty()) ? "DRAFT" : status.trim().toUpperCase();
        String sql = "UPDATE awareness_articles SET status = ?, "
                   + "published_at = CASE WHEN ? = 'PUBLISHED' THEN COALESCE(published_at, NOW()) WHEN ? = 'DRAFT' THEN NULL ELSE published_at END "
                   + "WHERE article_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, normalized);
            ps.setString(2, normalized);
            ps.setString(3, normalized);
            ps.setInt(4, articleId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error updating article status: " + articleId, e);
            return false;
        }
    }

    public boolean delete(int articleId) {
        String sql = "DELETE FROM awareness_articles WHERE article_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, articleId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error deleting article: " + articleId, e);
            return false;
        }
    }

    public List<AwarenessArticle> listPublished(String search, String category, int offset, int limit) {
        List<AwarenessArticle> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT a.*, u.full_name AS author_name ")
                .append("FROM awareness_articles a ")
                .append("LEFT JOIN users u ON a.author_id = u.user_id ")
                .append("WHERE a.status = 'PUBLISHED' ");

        List<Object> params = new ArrayList<>();

        if (search != null && !search.trim().isEmpty()) {
            sql.append("AND (a.title LIKE ? OR a.summary LIKE ? OR a.content LIKE ?) ");
            String term = "%" + search.trim() + "%";
            params.add(term);
            params.add(term);
            params.add(term);
        }
        if (category != null && !category.trim().isEmpty() && !"ALL".equalsIgnoreCase(category)) {
            sql.append("AND a.category = ? ");
            params.add(category.trim());
        }

        sql.append("ORDER BY a.published_at DESC LIMIT ? OFFSET ?");
        params.add(limit > 0 ? limit : 12);
        params.add(offset >= 0 ? offset : 0);

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapArticle(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing published articles", e);
        }
        return list;
    }

    public int countPublished(String search, String category) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM awareness_articles a WHERE a.status = 'PUBLISHED' ");
        List<Object> params = new ArrayList<>();

        if (search != null && !search.trim().isEmpty()) {
            sql.append("AND (a.title LIKE ? OR a.summary LIKE ? OR a.content LIKE ?) ");
            String term = "%" + search.trim() + "%";
            params.add(term);
            params.add(term);
            params.add(term);
        }
        if (category != null && !category.trim().isEmpty() && !"ALL".equalsIgnoreCase(category)) {
            sql.append("AND a.category = ? ");
            params.add(category.trim());
        }

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error counting published articles", e);
        }
        return 0;
    }

    public List<AwarenessArticle> listAll(String search, String status, String category, int offset, int limit) {
        List<AwarenessArticle> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT a.*, u.full_name AS author_name ")
                .append("FROM awareness_articles a ")
                .append("LEFT JOIN users u ON a.author_id = u.user_id WHERE 1=1 ");

        List<Object> params = new ArrayList<>();

        if (search != null && !search.trim().isEmpty()) {
            sql.append("AND (a.title LIKE ? OR a.summary LIKE ? OR a.category LIKE ? OR COALESCE(a.tags,'') LIKE ?) ");
            String term = "%" + search.trim() + "%";
            params.add(term);
            params.add(term);
            params.add(term);
            params.add(term);
        }
        if (status != null && !status.trim().isEmpty() && !"ALL".equalsIgnoreCase(status)) {
            sql.append("AND a.status = ? ");
            params.add(status.trim());
        }
        if (category != null && !category.trim().isEmpty() && !"ALL".equalsIgnoreCase(category)) {
            sql.append("AND a.category = ? ");
            params.add(category.trim());
        }

        sql.append("ORDER BY a.created_at DESC, a.article_id DESC LIMIT ? OFFSET ?");
        params.add(limit > 0 ? limit : 20);
        params.add(offset >= 0 ? offset : 0);

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapArticle(rs));
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing all articles", e);
        }
        return list;
    }

    public List<AwarenessArticle> listAll(String search, String status, int offset, int limit) {
        return listAll(search, status, null, offset, limit);
    }

    public int countAll(String search, String status, String category) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM awareness_articles a WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        if (search != null && !search.trim().isEmpty()) {
            sql.append("AND (a.title LIKE ? OR a.summary LIKE ? OR a.category LIKE ? OR COALESCE(a.tags,'') LIKE ?) ");
            String term = "%" + search.trim() + "%";
            params.add(term);
            params.add(term);
            params.add(term);
            params.add(term);
        }
        if (status != null && !status.trim().isEmpty() && !"ALL".equalsIgnoreCase(status)) {
            sql.append("AND a.status = ? ");
            params.add(status.trim());
        }
        if (category != null && !category.trim().isEmpty() && !"ALL".equalsIgnoreCase(category)) {
            sql.append("AND a.category = ? ");
            params.add(category.trim());
        }

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error counting all articles", e);
        }
        return 0;
    }

    public int countAll(String search, String status) {
        return countAll(search, status, null);
    }

    public List<String> getCategories() {
        List<String> list = new ArrayList<>();
        String sql = "SELECT DISTINCT category FROM awareness_articles WHERE category IS NOT NULL ORDER BY category ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(rs.getString("category"));
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error fetching article categories", e);
        }
        return list;
    }

    private String resolveReadingTime(String readingTime, String content) {
        if (readingTime != null && !readingTime.trim().isEmpty()) {
            return readingTime.trim();
        }
        if (content == null || content.trim().isEmpty()) {
            return "1 min read";
        }
        int words = content.trim().split("\\s+").length;
        int mins = Math.max(1, (int) Math.ceil(words / 200.0));
        return mins + " min read";
    }

    private AwarenessArticle mapArticle(ResultSet rs) throws SQLException {
        AwarenessArticle a = new AwarenessArticle();
        a.setArticleId(rs.getInt("article_id"));
        a.setTitle(rs.getString("title"));
        a.setCategory(rs.getString("category"));
        try { a.setTags(rs.getString("tags")); } catch (SQLException ignored) {}
        a.setSummary(rs.getString("summary"));
        a.setContent(rs.getString("content"));
        a.setFeaturedImage(rs.getString("featured_image"));
        String rt = null;
        try { rt = rs.getString("reading_time"); } catch (SQLException ignored) {}
        a.setReadingTime((rt != null && !rt.trim().isEmpty()) ? rt.trim() : resolveReadingTime(null, a.getContent()));

        int authorId = rs.getInt("author_id");
        if (!rs.wasNull()) {
            a.setAuthorId(authorId);
        }
        a.setStatus(rs.getString("status"));
        a.setPublishedAt(rs.getTimestamp("published_at"));
        a.setCreatedAt(rs.getTimestamp("created_at"));
        a.setUpdatedAt(rs.getTimestamp("updated_at"));

        try {
            a.setAuthorName(rs.getString("author_name"));
        } catch (SQLException ignored) {}
        return a;
    }
}
