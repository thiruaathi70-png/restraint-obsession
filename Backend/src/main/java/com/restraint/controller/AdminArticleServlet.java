package com.restraint.controller;

import com.restraint.dao.AwarenessArticleDAO;
import com.restraint.model.AwarenessArticle;
import com.restraint.model.User;
import com.restraint.util.ValidationUtil;
import java.io.IOException;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "AdminArticleServlet", urlPatterns = {
    "/admin/articles",
    "/admin/article-form",
    "/admin/article-save",
    "/admin/article-status",
    "/admin/article-delete"
})
public class AdminArticleServlet extends BaseServlet {

    private AwarenessArticleDAO articleDAO = new AwarenessArticleDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User admin = requireRole(request, response, "ADMIN");
        if (admin == null) {
            return;
        }
        String path = request.getServletPath();

        if ("/admin/article-form".equals(path)) {
            int articleId = ValidationUtil.parseInt(request.getParameter("id"), 0);
            AwarenessArticle article = null;
            if (articleId > 0) {
                article = articleDAO.findById(articleId);
            }
            request.setAttribute("article", article);
            forward(request, response, "/WEB-INF/views/admin/article-form.jsp");

        } else {
            String search = request.getParameter("q");
            String status = request.getParameter("status");
            String category = request.getParameter("category");
            int page = ValidationUtil.parseInt(request.getParameter("page"), 1);
            int pageSize = 15;
            int offset = (page - 1) * pageSize;

            List<AwarenessArticle> articles = articleDAO.listAll(search, status, category, offset, pageSize);
            int total = articleDAO.countAll(search, status, category);
            int totalPages = (int) Math.ceil((double) total / pageSize);
            List<String> categories = articleDAO.getCategories();

            request.setAttribute("articles", articles);
            request.setAttribute("categories", categories);
            request.setAttribute("searchQuery", search);
            request.setAttribute("selectedStatus", status);
            request.setAttribute("selectedCategory", category);
            request.setAttribute("currentPage", page);
            request.setAttribute("pageSize", pageSize);
            request.setAttribute("totalPages", totalPages);
            request.setAttribute("totalArticles", total);

            forward(request, response, "/WEB-INF/views/admin/articles.jsp");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String path = request.getServletPath();
        User admin = requireRole(request, response, "ADMIN");
        if (admin == null) {
            return;
        }

        if ("/admin/article-delete".equals(path)) {
            int articleId = ValidationUtil.parseInt(request.getParameter("articleId"), 0);
            if (articleId > 0) {
                articleDAO.delete(articleId);
                logAudit(request, "DELETE_ARTICLE", "awareness_articles", articleId, "Deleted article #" + articleId);
                setSuccess(request, "Article deleted successfully.");
            }
            response.sendRedirect(request.getContextPath() + "/admin/articles");
            return;
        }

        if ("/admin/article-status".equals(path)) {
            int articleId = ValidationUtil.parseInt(request.getParameter("articleId"), 0);
            String newStatus = request.getParameter("status");
            if (articleId > 0 && !ValidationUtil.isEmpty(newStatus)) {
                articleDAO.updateStatus(articleId, newStatus);
                logAudit(request, "UPDATE_ARTICLE_STATUS", "awareness_articles", articleId, "Status set to " + newStatus.toUpperCase());
                setSuccess(request, "Article status updated to " + newStatus.toUpperCase() + ".");
            }
            response.sendRedirect(request.getContextPath() + "/admin/articles");
            return;
        }

        // Article save (create or update)
        int articleId = ValidationUtil.parseInt(request.getParameter("articleId"), 0);
        String title = request.getParameter("title");
        String category = request.getParameter("category");
        String tags = request.getParameter("tags");
        String summary = request.getParameter("summary");
        String content = request.getParameter("content");
        String featuredImage = request.getParameter("featuredImage");
        String readingTime = request.getParameter("readingTime");
        String status = request.getParameter("status"); // DRAFT, PUBLISHED, ARCHIVED

        String normalizedStatus = status != null ? status.trim().toUpperCase() : "";
        boolean validStatus = "DRAFT".equals(normalizedStatus) || "PUBLISHED".equals(normalizedStatus) || "ARCHIVED".equals(normalizedStatus);

        if (ValidationUtil.isEmpty(title) || ValidationUtil.isEmpty(category) || ValidationUtil.isEmpty(content) || !validStatus) {
            request.setAttribute("error", !validStatus ? "Please select a valid publication status (DRAFT, PUBLISHED, or ARCHIVED)." : "Title, category, and content are required.");
            AwarenessArticle a = new AwarenessArticle();
            a.setArticleId(articleId);
            a.setTitle(title);
            a.setCategory(category);
            a.setTags(tags);
            a.setSummary(summary);
            a.setContent(content);
            a.setFeaturedImage(featuredImage);
            a.setReadingTime(readingTime);
            a.setStatus(validStatus ? normalizedStatus : "");
            request.setAttribute("article", a);
            forward(request, response, "/WEB-INF/views/admin/article-form.jsp");
            return;
        }

        AwarenessArticle a = new AwarenessArticle();
        a.setArticleId(articleId);
        a.setTitle(title.trim());
        a.setCategory(category.trim());
        a.setTags(tags != null ? tags.trim() : null);
        a.setSummary(summary != null ? summary.trim() : null);
        a.setContent(content.trim());
        a.setFeaturedImage(featuredImage != null ? featuredImage.trim() : null);
        a.setReadingTime(readingTime != null ? readingTime.trim() : null);
        a.setStatus(normalizedStatus);
        a.setAuthorId(admin.getUserId());

        if (articleId > 0) {
            articleDAO.update(a);
            logAudit(request, "UPDATE_ARTICLE", "awareness_articles", articleId, "Updated article: " + title);
            setSuccess(request, "Article updated successfully.");
        } else {
            int newId = articleDAO.create(a);
            logAudit(request, "CREATE_ARTICLE", "awareness_articles", newId, "Created article: " + title);
            setSuccess(request, "Article created successfully.");
        }

        response.sendRedirect(request.getContextPath() + "/admin/articles");
    }
}
