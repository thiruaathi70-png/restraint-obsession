<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="Awareness Articles - Restraint Obsession" />
</jsp:include>

<div class="py-5 bg-light border-bottom">
    <div class="container text-center">
        <span class="badge bg-primary-subtle text-primary fw-bold px-3 py-2 rounded-pill text-uppercase">Knowledge Hub</span>
        <h1 class="fw-bold mt-2 mb-2">Addiction Awareness &amp; Recovery Articles</h1>
        <p class="text-muted lead mx-auto" style="max-width: 650px;">
            Evidence-informed articles, practical recovery guidelines, and mental wellness strategies written by specialists and community advocates.
        </p>

        <!-- Search & Filter Form -->
        <div class="row justify-content-center mt-4">
            <div class="col-md-8 col-lg-6">
                <form action="${pageContext.request.contextPath}/articles" method="get" class="d-flex gap-2">
                    <input type="text" name="q" class="form-control" placeholder="Search articles by title or keyword..." 
                           value="<c:out value='${searchQuery}'/>">
                    <select name="category" class="form-select" style="max-width: 180px;">
                        <option value="ALL">All Categories</option>
                        <c:forEach var="cat" items="${categories}">
                            <option value="<c:out value='${cat}'/>" ${selectedCategory == cat ? 'selected' : ''}>
                                <c:out value="${cat}"/>
                            </option>
                        </c:forEach>
                    </select>
                    <button type="submit" class="btn btn-primary px-3">
                        <i class="bi bi-search"></i>
                    </button>
                </form>
            </div>
        </div>
    </div>
</div>

<div class="container py-5">
    <c:choose>
        <c:when test="${not empty articles}">
            <div class="row g-4">
                <c:forEach var="art" items="${articles}">
                    <div class="col-lg-4 col-md-6">
                        <div class="card card-custom h-100 d-flex flex-column overflow-hidden">
                            <c:if test="${not empty art.featuredImage}">
                                <img src="${pageContext.request.contextPath}/${art.featuredImage}" alt="<c:out value='${art.title}'/>" class="w-100" style="height: 180px; object-fit: cover;">
                            </c:if>
                            <div class="p-4 flex-grow-1 d-flex flex-column">
                                <div class="d-flex justify-content-between align-items-center mb-2">
                                    <span class="badge bg-primary-subtle text-primary">
                                        <c:out value="${art.category}"/>
                                    </span>
                                    <small class="text-muted">
                                        <i class="bi bi-clock me-1"></i>
                                        <c:out value="${art.readingTime}"/>
                                    </small>
                                </div>
                                <h5 class="fw-bold mt-2">
                                    <a href="${pageContext.request.contextPath}/article-detail?id=${art.articleId}" class="text-dark">
                                        <c:out value="${art.title}"/>
                                    </a>
                                </h5>
                                <p class="text-secondary small flex-grow-1">
                                    <c:out value="${art.summary != null ? art.summary : art.content.substring(0, 120)}"/>...
                                </p>
                                <div class="pt-3 border-top mt-3 d-flex justify-content-between align-items-center">
                                    <small class="text-muted">By <c:out value="${art.authorName != null ? art.authorName : 'System Administrator'}"/></small>
                                    <a href="${pageContext.request.contextPath}/article-detail?id=${art.articleId}" class="fw-bold small text-primary">
                                        View More <i class="bi bi-arrow-right"></i>
                                    </a>
                                </div>
                            </div>
                        </div>
                    </div>
                </c:forEach>
            </div>

            <!-- Pagination -->
            <c:if test="${totalPages > 1}">
                <nav class="mt-5" aria-label="Article navigation">
                    <ul class="pagination justify-content-center">
                        <c:forEach begin="1" end="${totalPages}" var="p">
                            <li class="page-item ${p == currentPage ? 'active' : ''}">
                                <a class="page-link" href="${pageContext.request.contextPath}/articles?page=${p}&q=<c:out value='${searchQuery}'/>&category=<c:out value='${selectedCategory}'/>">
                                    <c:out value="${p}"/>
                                </a>
                            </li>
                        </c:forEach>
                    </ul>
                </nav>
            </c:if>
        </c:when>
        <c:otherwise>
            <div class="empty-state">
                <div class="empty-state-icon">
                    <i class="bi bi-file-earmark-text"></i>
                </div>
                <h4 class="empty-state-title">No Articles Found</h4>
                <p class="empty-state-text">
                    <c:choose>
                        <c:when test="${not empty searchQuery || not empty selectedCategory}">
                            No published articles match your current search criteria. Try clearing the filter or search term.
                        </c:when>
                        <c:otherwise>
                            Our editorial team is preparing awareness articles. They will appear here once published by an administrator.
                        </c:otherwise>
                    </c:choose>
                </p>
                <c:if test="${not empty searchQuery || not empty selectedCategory}">
                    <a href="${pageContext.request.contextPath}/articles" class="btn btn-outline-primary btn-sm">
                        Clear Search &amp; Filter
                    </a>
                </c:if>
                <c:if test="${sessionScope.LOGGED_IN_USER.admin}">
                    <a href="${pageContext.request.contextPath}/admin/article-form" class="btn btn-primary btn-sm ms-2">
                        <i class="bi bi-plus-circle me-1"></i> Create Article
                    </a>
                </c:if>
            </div>
        </c:otherwise>
    </c:choose>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
