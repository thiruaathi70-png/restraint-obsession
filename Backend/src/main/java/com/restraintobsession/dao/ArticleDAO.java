package com.restraintobsession.dao;

import com.restraintobsession.config.DBConfig;
import com.restraintobsession.model.Article;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * DAO for Awareness & Recovery Articles backed by `awareness_articles`.
 */
public class ArticleDAO {

    private static final Logger LOGGER = Logger.getLogger(ArticleDAO.class.getName());

    private static final String BASE_SELECT =
        "SELECT a.*, COALESCE(u.full_name, 'Editorial Team') AS author_name "
      + "FROM awareness_articles a "
      + "LEFT JOIN users u ON a.author_id = u.user_id ";

    public Article findById(long articleId) {
        String sql = BASE_SELECT + "WHERE a.article_id = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, articleId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error finding article id: " + articleId, e);
        }
        return null;
    }

    public List<Article> listArticles(String statusFilter, String categoryFilter, String search, int limit, int offset) {
        try {
            return listArticlesOrThrow(statusFilter, categoryFilter, search, limit, offset);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing awareness articles", e);
            return new ArrayList<>();
        }
    }

    public List<Article> listArticlesOrThrow(String statusFilter, String categoryFilter, String search, int limit, int offset) throws SQLException {
        List<Article> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder(BASE_SELECT + "WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        appendFilters(sql, params, statusFilter, categoryFilter, search);
        sql.append("ORDER BY COALESCE(a.published_at, a.created_at) DESC, a.article_id DESC ");
        if (limit > 0) {
            sql.append("LIMIT ? OFFSET ?");
            params.add(limit);
            params.add(Math.max(0, offset));
        }

        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public int countArticles(String statusFilter, String categoryFilter, String search) {
        try {
            return countArticlesOrThrow(statusFilter, categoryFilter, search);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error counting awareness articles", e);
            return 0;
        }
    }

    public int countArticlesOrThrow(String statusFilter, String categoryFilter, String search) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM awareness_articles a WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        appendFilters(sql, params, statusFilter, categoryFilter, search);
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        return 0;
    }

    public List<String> listCategories(String statusFilter) {
        try {
            return listCategoriesOrThrow(statusFilter);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error listing article categories", e);
            return new ArrayList<>();
        }
    }

    public List<String> listCategoriesOrThrow(String statusFilter) throws SQLException {
        List<String> cats = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
            "SELECT DISTINCT TRIM(category) AS cat FROM awareness_articles WHERE category IS NOT NULL AND TRIM(category) <> '' ");
        List<Object> params = new ArrayList<>();
        if (statusFilter != null && !statusFilter.trim().isEmpty() && !"ALL".equalsIgnoreCase(statusFilter)) {
            sql.append("AND status = ? ");
            params.add(statusFilter.trim().toUpperCase());
        }
        sql.append("ORDER BY cat ASC");
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    cats.add(rs.getString("cat"));
                }
            }
        }
        return cats;
    }

    public long create(Article a) {
        String sql = "INSERT INTO awareness_articles (title, category, tags, summary, content, featured_image, reading_time, author_id, status, published_at) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        String normalizedStatus = normalizeStatus(a.getStatus(), "PUBLISHED");
        String readingTime = normalizeReadingTime(a.getReadingTime(), a.getContent());
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, a.getTitle());
            ps.setString(2, a.getCategory());
            ps.setString(3, a.getTags());
            ps.setString(4, a.getSummary());
            ps.setString(5, a.getContent());
            ps.setString(6, a.getFeaturedImage());
            ps.setString(7, readingTime);
            if (a.getAuthorId() != null) ps.setLong(8, a.getAuthorId());
            else ps.setNull(8, Types.BIGINT);
            ps.setString(9, normalizedStatus);
            if ("PUBLISHED".equals(normalizedStatus)) {
                ps.setTimestamp(10, new Timestamp(System.currentTimeMillis()));
            } else {
                ps.setNull(10, Types.TIMESTAMP);
            }
            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        long id = rs.getLong(1);
                        a.setArticleId(id);
                        return id;
                    }
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error creating article", e);
        }
        return -1;
    }

    public boolean existsByTitle(String title) {
        if (title == null || title.trim().isEmpty()) return false;
        String sql = "SELECT COUNT(*) FROM awareness_articles WHERE LOWER(TRIM(title)) = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, title.trim().toLowerCase());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error checking duplicate article title", e);
        }
        return false;
    }

    public boolean update(Article a) {
        String sql = "UPDATE awareness_articles SET title = ?, category = ?, tags = ?, summary = ?, content = ?, featured_image = ?, reading_time = ?, "
                   + "status = ?, published_at = CASE WHEN ? = 'PUBLISHED' THEN COALESCE(published_at, NOW()) WHEN ? = 'DRAFT' THEN NULL ELSE published_at END "
                   + "WHERE article_id = ?";
        String normalizedStatus = normalizeStatus(a.getStatus(), "PUBLISHED");
        String readingTime = normalizeReadingTime(a.getReadingTime(), a.getContent());
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, a.getTitle());
            ps.setString(2, a.getCategory());
            ps.setString(3, a.getTags());
            ps.setString(4, a.getSummary());
            ps.setString(5, a.getContent());
            ps.setString(6, a.getFeaturedImage());
            ps.setString(7, readingTime);
            ps.setString(8, normalizedStatus);
            ps.setString(9, normalizedStatus);
            ps.setString(10, normalizedStatus);
            ps.setLong(11, a.getArticleId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error updating article id: " + a.getArticleId(), e);
            return false;
        }
    }

    public boolean updateStatus(long articleId, String status) {
        String normalized = normalizeStatus(status, "PUBLISHED");
        String sql = "UPDATE awareness_articles SET status = ?, "
                   + "published_at = CASE WHEN ? = 'PUBLISHED' THEN COALESCE(published_at, NOW()) WHEN ? = 'DRAFT' THEN NULL ELSE published_at END "
                   + "WHERE article_id = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, normalized);
            ps.setString(2, normalized);
            ps.setString(3, normalized);
            ps.setLong(4, articleId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error updating article status: " + articleId, e);
            return false;
        }
    }

    public boolean delete(long articleId) {
        String sql = "DELETE FROM awareness_articles WHERE article_id = ?";
        try (Connection conn = DBConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, articleId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error deleting article id: " + articleId, e);
            return false;
        }
    }

    private void appendFilters(StringBuilder sql, List<Object> params,
                               String statusFilter, String categoryFilter, String search) {
        if (statusFilter != null && !statusFilter.trim().isEmpty() && !"ALL".equalsIgnoreCase(statusFilter)) {
            sql.append("AND a.status = ? ");
            params.add(statusFilter.trim().toUpperCase());
        }
        if (categoryFilter != null && !categoryFilter.trim().isEmpty() && !"ALL".equalsIgnoreCase(categoryFilter)) {
            sql.append("AND LOWER(TRIM(a.category)) = ? ");
            params.add(categoryFilter.trim().toLowerCase());
        }
        if (search != null && !search.trim().isEmpty()) {
            sql.append("AND (LOWER(a.title) LIKE ? OR LOWER(COALESCE(a.summary,'')) LIKE ? OR LOWER(a.content) LIKE ? OR LOWER(a.category) LIKE ? OR LOWER(COALESCE(a.tags,'')) LIKE ?) ");
            String term = "%" + search.trim().toLowerCase() + "%";
            params.add(term);
            params.add(term);
            params.add(term);
            params.add(term);
            params.add(term);
        }
    }

    public static String computeReadingTime(String content) {
        if (content == null || content.trim().isEmpty()) return "1 min read";
        int words = content.trim().split("\\s+").length;
        int minutes = Math.max(1, (int) Math.ceil(words / 200.0));
        return minutes + " min read";
    }

    private String normalizeReadingTime(String readingTime, String content) {
        if (readingTime != null && !readingTime.trim().isEmpty()) {
            return readingTime.trim();
        }
        return computeReadingTime(content);
    }

    private String normalizeStatus(String status, String fallback) {
        if (status == null || status.trim().isEmpty()) return fallback;
        String upper = status.trim().toUpperCase();
        if ("DRAFT".equals(upper) || "PUBLISHED".equals(upper) || "ARCHIVED".equals(upper)) {
            return upper;
        }
        return fallback;
    }

    private Article mapRow(ResultSet rs) throws SQLException {
        Article a = new Article();
        a.setArticleId(rs.getLong("article_id"));
        a.setTitle(rs.getString("title"));
        a.setCategory(rs.getString("category"));
        try { a.setTags(rs.getString("tags")); } catch (SQLException ignored) {}
        a.setSummary(rs.getString("summary"));
        a.setContent(rs.getString("content"));
        a.setFeaturedImage(rs.getString("featured_image"));
        String rt = null;
        try { rt = rs.getString("reading_time"); } catch (SQLException ignored) {}
        a.setReadingTime((rt != null && !rt.trim().isEmpty()) ? rt.trim() : computeReadingTime(a.getContent()));
        a.setAuthorId(rs.getObject("author_id") != null ? rs.getLong("author_id") : null);
        try { a.setAuthorName(rs.getString("author_name")); } catch (SQLException ignored) {}
        a.setStatus(rs.getString("status"));
        a.setPublishedAt(rs.getTimestamp("published_at"));
        a.setCreatedAt(rs.getTimestamp("created_at"));
        a.setUpdatedAt(rs.getTimestamp("updated_at"));
        return a;
    }
}
