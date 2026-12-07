package com.restraint.controller;

import com.restraint.dao.AwarenessArticleDAO;
import com.restraint.model.AwarenessArticle;
import com.restraint.util.ValidationUtil;
import java.io.IOException;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "ArticlePublicServlet", urlPatterns = {"/articles", "/article-detail"})
public class ArticlePublicServlet extends BaseServlet {

    private AwarenessArticleDAO articleDAO = new AwarenessArticleDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String servletPath = request.getServletPath();

        if ("/article-detail".equals(servletPath)) {
            int articleId = ValidationUtil.parseInt(request.getParameter("id"), 0);
            AwarenessArticle article = articleDAO.findById(articleId);

            if (article == null || !article.isPublished()) {
                response.sendRedirect(request.getContextPath() + "/articles");
                return;
            }

            List<AwarenessArticle> related = articleDAO.listPublished(null, article.getCategory(), 0, 4);

            request.setAttribute("article", article);
            request.setAttribute("relatedArticles", related);
            forward(request, response, "/WEB-INF/views/visitor/article-detail.jsp");
        } else {
            String search = request.getParameter("q");
            String category = request.getParameter("category");
            int page = ValidationUtil.parseInt(request.getParameter("page"), 1);
            int pageSize = 9;
            int offset = (page - 1) * pageSize;

            List<AwarenessArticle> articles = articleDAO.listPublished(search, category, offset, pageSize);
            int total = articleDAO.countPublished(search, category);
            int totalPages = (int) Math.ceil((double) total / pageSize);
            List<String> categories = articleDAO.getCategories();

            request.setAttribute("articles", articles);
            request.setAttribute("categories", categories);
            request.setAttribute("currentPage", page);
            request.setAttribute("totalPages", totalPages);
            request.setAttribute("searchQuery", search);
            request.setAttribute("selectedCategory", category);

            forward(request, response, "/WEB-INF/views/visitor/articles.jsp");
        }
    }
}
