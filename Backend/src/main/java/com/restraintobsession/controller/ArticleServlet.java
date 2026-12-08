package com.restraintobsession.controller;

import com.restraintobsession.dao.ArticleDAO;
import com.restraintobsession.dao.AuditLogDAO;
import com.restraintobsession.model.Article;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "ArticleServlet", urlPatterns = {"/api/articles/*"})
public class ArticleServlet extends BaseServlet {

    private final ArticleDAO articleDAO = new ArticleDAO();
    private final AuditLogDAO auditLogDAO = new AuditLogDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String path = request.getPathInfo();
        if (path == null) path = "";
        String role = getSessionUserRole(request);
        boolean isAdmin = "ADMIN".equalsIgnoreCase(role);

        if (path.isEmpty() || "/".equals(path)) {
            String requestedStatus = request.getParameter("status");
            String status = isAdmin
                ? (requestedStatus == null || requestedStatus.trim().isEmpty() ? "ALL" : requestedStatus)
                : "PUBLISHED";
            String category = request.getParameter("category");
            String search = request.getParameter("search");

            int page = parsePositiveInt(request.getParameter("page"), 1);
            int limit = Math.min(100, parsePositiveInt(request.getParameter("limit"), 50));
            int offset = (page - 1) * limit;

            try {
                List<Article> articles = articleDAO.listArticlesOrThrow(status, category, search, limit, offset);
                int total = articleDAO.countArticlesOrThrow(status, category, search);
                List<String> categories = articleDAO.listCategoriesOrThrow(isAdmin ? "ALL" : "PUBLISHED");

                Map<String, Object> data = new HashMap<>();
                data.put("articles", articles);
                data.put("total", total);
                data.put("page", page);
                data.put("limit", limit);
                data.put("categories", categories);
                sendSuccess(response, "Articles retrieved", data);
            } catch (java.sql.SQLException e) {
                getServletContext().log("Database error loading articles", e);
                sendError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Unable to load articles from database.");
            }
            return;
        }

        if (path.matches("^/\\d+$")) {
            long id = Long.parseLong(path.substring(1));
            Article article = articleDAO.findById(id);
            if (article == null || (!isAdmin && !"PUBLISHED".equalsIgnoreCase(article.getStatus()))) {
                sendError(response, HttpServletResponse.SC_NOT_FOUND, "Article not found");
                return;
            }
            sendSuccess(response, "Article retrieved", article);
            return;
        }

        sendError(response, HttpServletResponse.SC_NOT_FOUND, "Endpoint not found: " + path);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!checkSessionRole(request, response, "ADMIN")) {
            return;
        }
        Long adminId = getSessionUserId(request);
        Map<String, Object> body = readJsonBody(request);

        String title = getTrimmed(body, "title");
        String category = getTrimmed(body, "category");
        String tags = getTrimmed(body, "tags");
        String summary = getTrimmed(body, "summary");
        String content = getTrimmed(body, "content");
        String featuredImage = getTrimmed(body, "featuredImage");
        String readingTime = getTrimmed(body, "readingTime");
        String status = getTrimmed(body, "status");

        if (title.isEmpty() || category.isEmpty() || content.isEmpty()) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Title, category, and content are required.");
            return;
        }
        String normalizedStatus = status.toUpperCase();
        if (!"DRAFT".equals(normalizedStatus) && !"PUBLISHED".equals(normalizedStatus) && !"ARCHIVED".equals(normalizedStatus)) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Valid status (DRAFT, PUBLISHED, or ARCHIVED) is required.");
            return;
        }
        if (articleDAO.existsByTitle(title)) {
            sendError(response, HttpServletResponse.SC_CONFLICT, "An article with this title already exists.");
            return;
        }

        Article a = new Article();
        a.setTitle(title);
        a.setCategory(category);
        a.setTags(tags.isEmpty() ? null : tags);
        a.setSummary(summary.isEmpty() ? buildSummary(content) : summary);
        a.setContent(content);
        a.setFeaturedImage(featuredImage.isEmpty() ? null : featuredImage);
        a.setReadingTime(readingTime.isEmpty() ? ArticleDAO.computeReadingTime(content) : readingTime);
        a.setAuthorId(adminId);
        a.setStatus(normalizedStatus);

        long id = articleDAO.create(a);
        if (id > 0) {
            auditLogDAO.log(adminId, "CREATE_ARTICLE", "awareness_articles", id, "Created article: " + title, getClientIp(request));
            sendSuccess(response, "Article saved to database", articleDAO.findById(id));
        } else {
            sendError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Failed to save article");
        }
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!checkSessionRole(request, response, "ADMIN")) {
            return;
        }
        Long adminId = getSessionUserId(request);
        String path = request.getPathInfo();
        if (path == null) path = "";

        if (path.matches("^/\\d+/status$")) {
            long id = Long.parseLong(path.split("/")[1]);
            Map<String, Object> body = readJsonBody(request);
            String status = getTrimmed(body, "status").toUpperCase();
            if (!"DRAFT".equals(status) && !"PUBLISHED".equals(status) && !"ARCHIVED".equals(status)) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Valid status (DRAFT, PUBLISHED, or ARCHIVED) is required");
                return;
            }
            if (articleDAO.updateStatus(id, status)) {
                auditLogDAO.log(adminId, "UPDATE_ARTICLE_STATUS", "awareness_articles", id, "Updated status to " + status, getClientIp(request));
                sendSuccess(response, "Article status updated", articleDAO.findById(id));
            } else {
                sendError(response, HttpServletResponse.SC_NOT_FOUND, "Article not found");
            }
            return;
        }

        if (path.matches("^/\\d+$")) {
            long id = Long.parseLong(path.substring(1));
            Article existing = articleDAO.findById(id);
            if (existing == null) {
                sendError(response, HttpServletResponse.SC_NOT_FOUND, "Article not found");
                return;
            }
            Map<String, Object> body = readJsonBody(request);
            String title = getTrimmed(body, "title");
            String category = getTrimmed(body, "category");
            String tags = getTrimmed(body, "tags");
            String summary = getTrimmed(body, "summary");
            String content = getTrimmed(body, "content");
            String featuredImage = getTrimmed(body, "featuredImage");
            String readingTime = getTrimmed(body, "readingTime");
            String status = getTrimmed(body, "status");

            if (title.isEmpty() || category.isEmpty() || content.isEmpty()) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Title, category, and content are required.");
                return;
            }
            if (body.containsKey("status")) {
                String normalizedStatus = status.toUpperCase();
                if (!"DRAFT".equals(normalizedStatus) && !"PUBLISHED".equals(normalizedStatus) && !"ARCHIVED".equals(normalizedStatus)) {
                    sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Valid status (DRAFT, PUBLISHED, or ARCHIVED) is required.");
                    return;
                }
                existing.setStatus(normalizedStatus);
            }

            existing.setTitle(title);
            existing.setCategory(category);
            existing.setTags(tags.isEmpty() ? null : tags);
            existing.setSummary(summary.isEmpty() ? buildSummary(content) : summary);
            existing.setContent(content);
            existing.setFeaturedImage(featuredImage.isEmpty() ? null : featuredImage);
            existing.setReadingTime(readingTime.isEmpty() ? ArticleDAO.computeReadingTime(content) : readingTime);

            if (articleDAO.update(existing)) {
                auditLogDAO.log(adminId, "UPDATE_ARTICLE", "awareness_articles", id, "Updated article: " + title, getClientIp(request));
                sendSuccess(response, "Article updated successfully", articleDAO.findById(id));
            } else {
                sendError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Failed to update article");
            }
            return;
        }

        sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid article ID");
    }

    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!checkSessionRole(request, response, "ADMIN")) {
            return;
        }
        Long adminId = getSessionUserId(request);
        String path = request.getPathInfo();
        if (path != null && path.matches("^/\\d+$")) {
            long id = Long.parseLong(path.substring(1));
            if (articleDAO.delete(id)) {
                auditLogDAO.log(adminId, "DELETE_ARTICLE", "awareness_articles", id, "Deleted article #" + id, getClientIp(request));
                sendSuccess(response, "Article deleted", null);
            } else {
                sendError(response, HttpServletResponse.SC_NOT_FOUND, "Article not found");
            }
        } else {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid article ID");
        }
    }

    private String getTrimmed(Map<String, Object> body, String key) {
        if (body == null || body.get(key) == null) return "";
        return body.get(key).toString().trim();
    }

    private String buildSummary(String content) {
        String clean = content.replaceAll("\\s+", " ").trim();
        return clean.length() > 180 ? clean.substring(0, 177) + "..." : clean;
    }

    private int parsePositiveInt(String val, int fallback) {
        if (val == null || val.trim().isEmpty()) return fallback;
        try {
            int n = Integer.parseInt(val.trim());
            return n > 0 ? n : fallback;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
