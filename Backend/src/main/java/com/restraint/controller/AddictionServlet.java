package com.restraint.controller;

import com.restraint.dao.AddictionTypeDAO;
import com.restraint.dao.AwarenessArticleDAO;
import com.restraint.model.AddictionType;
import com.restraint.model.AwarenessArticle;
import com.restraint.util.ValidationUtil;
import java.io.IOException;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "AddictionServlet", urlPatterns = {"/addictions", "/addiction-detail"})
public class AddictionServlet extends BaseServlet {

    private AddictionTypeDAO addictionDAO = new AddictionTypeDAO();
    private AwarenessArticleDAO articleDAO = new AwarenessArticleDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String servletPath = request.getServletPath();

        if ("/addiction-detail".equals(servletPath)) {
            int id = ValidationUtil.parseInt(request.getParameter("id"), 0);
            AddictionType addiction = addictionDAO.findById(id);

            if (addiction == null || !addiction.isActive()) {
                response.sendRedirect(request.getContextPath() + "/addictions");
                return;
            }

            // Find related articles by matching category or search
            List<AwarenessArticle> relatedArticles = articleDAO.listPublished(addiction.getAddictionName(), null, 0, 4);

            request.setAttribute("addiction", addiction);
            request.setAttribute("relatedArticles", relatedArticles);
            forward(request, response, "/WEB-INF/views/visitor/addiction-detail.jsp");
        } else {
            List<AddictionType> list = addictionDAO.listActive();
            request.setAttribute("addictions", list);
            forward(request, response, "/WEB-INF/views/visitor/addictions.jsp");
        }
    }
}
