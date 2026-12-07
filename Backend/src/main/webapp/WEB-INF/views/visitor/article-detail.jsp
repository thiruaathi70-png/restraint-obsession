<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="${article.title} - Restraint Obsession" />
</jsp:include>

<div class="py-5 bg-light border-bottom">
    <div class="container">
        <a href="${pageContext.request.contextPath}/articles" class="btn btn-outline-secondary btn-sm mb-3">
            <i class="bi bi-arrow-left me-1"></i> Back to Articles
        </a>
        <div class="d-flex flex-wrap align-items-center gap-2 mb-2">
            <span class="badge bg-primary-subtle text-primary">
                <c:out value="${article.category}"/>
            </span>
            <c:if test="${not empty article.readingTime}">
                <span class="text-muted small">&bull;</span>
                <small class="text-muted"><i class="bi bi-clock me-1"></i><c:out value="${article.readingTime}"/></small>
            </c:if>
            <span class="text-muted small">&bull;</span>
            <small class="text-muted">
                <i class="bi bi-calendar3 me-1"></i>Published: <c:out value="${article.publishedAt != null ? article.publishedAt.toString().substring(0, 10) : ''}"/>
            </small>
            <span class="text-muted small">&bull;</span>
            <small class="text-muted">
                By <c:out value="${article.authorName != null ? article.authorName : 'System Administrator'}"/>
            </small>
        </div>
        <h1 class="fw-bold mb-2"><c:out value="${article.title}"/></h1>
        <c:if test="${not empty article.summary}">
            <p class="text-secondary lead mb-2"><c:out value="${article.summary}"/></p>
        </c:if>
        <c:if test="${not empty article.tags}">
            <div class="text-muted small"><i class="bi bi-tags me-1"></i>Tags: <c:out value="${article.tags}"/></div>
        </c:if>
    </div>
</div>

<div class="container py-5">
    <div class="row g-4">
        <!-- Main Article Content -->
        <div class="col-lg-8">
            <div class="card card-custom p-4 p-md-5 bg-white mb-4">
                <c:if test="${not empty article.featuredImage}">
                    <img src="${pageContext.request.contextPath}/${article.featuredImage}" alt="<c:out value='${article.title}'/>" class="img-fluid rounded-3 mb-4 w-100" style="max-height: 360px; object-fit: cover;">
                </c:if>
                <div class="article-body text-secondary leading-relaxed" style="font-size: 1.05rem; line-height: 1.8; white-space: pre-line;">
                    <c:out value="${article.content}"/>
                </div>
            </div>

            <!-- Share / Return -->
            <div class="d-flex justify-content-between align-items-center p-3 bg-light rounded-3 border">
                <span class="text-muted small">Category: <strong><c:out value="${article.category}"/></strong></span>
                <a href="${pageContext.request.contextPath}/articles" class="btn btn-outline-primary btn-sm">
                    <i class="bi bi-journal-text me-1"></i> More Articles
                </a>
            </div>
        </div>

        <!-- Sidebar -->
        <div class="col-lg-4">
            <!-- Counseling Request Box -->
            <div class="card card-custom p-4 mb-4 text-center bg-white">
                <div class="card-icon-wrapper card-icon-mint mx-auto">
                    <i class="bi bi-chat-heart"></i>
                </div>
                <h5 class="fw-bold">Discuss with a Counselor</h5>
                <p class="text-muted small mb-3">
                    Have questions about this article or seeking confidential guidance for yourself or a loved one?
                </p>
                <c:choose>
                    <c:when test="${not empty sessionScope.LOGGED_IN_USER}">
                        <a href="${pageContext.request.contextPath}/member/request-counseling" class="btn btn-primary w-100">
                            <i class="bi bi-calendar-check me-1"></i> Book Counseling Session
                        </a>
                    </c:when>
                    <c:otherwise>
                        <a href="${pageContext.request.contextPath}/register" class="btn btn-primary w-100 mb-2">
                            <i class="bi bi-person-plus me-1"></i> Register as Member
                        </a>
                        <a href="${pageContext.request.contextPath}/login" class="btn btn-outline-primary w-100 btn-sm">
                            Log In
                        </a>
                    </c:otherwise>
                </c:choose>
            </div>

            <!-- Related Articles -->
            <c:if test="${not empty relatedArticles}">
                <div class="card card-custom p-4 bg-white">
                    <h5 class="fw-bold mb-3"><i class="bi bi-collection text-primary me-2"></i>More in <c:out value="${article.category}"/></h5>
                    <ul class="list-unstyled mb-0">
                        <c:forEach var="rel" items="${relatedArticles}">
                            <c:if test="${rel.articleId != article.articleId}">
                                <li class="mb-3 pb-2 border-bottom">
                                    <a href="${pageContext.request.contextPath}/article-detail?id=${rel.articleId}" class="fw-bold text-dark d-block">
                                        <c:out value="${rel.title}"/>
                                    </a>
                                    <small class="text-muted"><c:out value="${rel.publishedAt != null ? rel.publishedAt.toString().substring(0, 10) : ''}"/></small>
                                </li>
                            </c:if>
                        </c:forEach>
                    </ul>
                </div>
            </c:if>
        </div>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
