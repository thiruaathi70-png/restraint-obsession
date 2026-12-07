package com.restraint.controller;

import com.restraint.dao.AddictionTypeDAO;
import com.restraint.dao.AwarenessArticleDAO;
import com.restraint.dao.RehabilitationCenterDAO;
import com.restraint.dao.SupportGroupDAO;
import com.restraint.model.AddictionType;
import com.restraint.model.AwarenessArticle;
import com.restraint.model.RehabilitationCenter;
import com.restraint.model.SupportGroup;
import java.io.IOException;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "HomeServlet", urlPatterns = {"", "/home"})
public class HomeServlet extends BaseServlet {

    private AddictionTypeDAO addictionDAO = new AddictionTypeDAO();
    private AwarenessArticleDAO articleDAO = new AwarenessArticleDAO();
    private RehabilitationCenterDAO rehabDAO = new RehabilitationCenterDAO();
    private SupportGroupDAO groupDAO = new SupportGroupDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        List<AddictionType> featuredAddictions = addictionDAO.listActive();
        if (featuredAddictions.size() > 6) {
            featuredAddictions = featuredAddictions.subList(0, 6);
        }

        List<AwarenessArticle> recentArticles = articleDAO.listPublished(null, null, 0, 3);
        List<RehabilitationCenter> featuredCenters = rehabDAO.listActive(null, null);
        if (featuredCenters.size() > 3) {
            featuredCenters = featuredCenters.subList(0, 3);
        }

        List<SupportGroup> featuredGroups = groupDAO.listActive(null, null, null);
        if (featuredGroups.size() > 3) {
            featuredGroups = featuredGroups.subList(0, 3);
        }

        request.setAttribute("featuredAddictions", featuredAddictions);
        request.setAttribute("recentArticles", recentArticles);
        request.setAttribute("featuredCenters", featuredCenters);
        request.setAttribute("featuredGroups", featuredGroups);

        forward(request, response, "/WEB-INF/views/visitor/home.jsp");
    }
}
