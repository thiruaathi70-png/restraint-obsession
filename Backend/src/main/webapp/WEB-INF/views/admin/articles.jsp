<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="Manage Awareness Content - Restraint Obsession" />
</jsp:include>

<div class="dashboard-container">
    <jsp:include page="/WEB-INF/views/common/sidebar.jsp" />

    <div class="dashboard-main">
        <div class="d-flex flex-wrap align-items-center justify-content-between mb-4">
            <div>
                <h2 class="fw-bold mb-1">Awareness &amp; Educational Articles</h2>
                <p class="text-muted mb-0">Publish recovery guides, substance education, mental health articles, and coping tips.</p>
            </div>
            <div class="d-flex gap-2 mt-3 mt-md-0">
                <a href="${pageContext.request.contextPath}/admin/article-form" class="btn btn-primary">
                    <i class="bi bi-plus-circle me-1"></i> Write New Article
                </a>
            </div>
        </div>

        <!-- Filter Bar -->
        <div class="card card-custom p-3 bg-white mb-4">
            <form action="${pageContext.request.contextPath}/admin/articles" method="get" class="row g-2 align-items-center">
                <div class="col-md-5">
                    <div class="input-group">
                        <span class="input-group-text bg-light"><i class="bi bi-search"></i></span>
                        <input type="text" class="form-control" name="q" placeholder="Search by title, category, tags, summary..." value="<c:out value='${searchQuery}'/>">
                    </div>
                </div>
                <div class="col-md-3">
                    <select class="form-select" name="category">
                        <option value="ALL">All Categories</option>
                        <c:forEach var="cat" items="${categories}">
                            <option value="<c:out value='${cat}'/>" ${selectedCategory == cat ? 'selected' : ''}>
                                <c:out value="${cat}"/>
                            </option>
                        </c:forEach>
                    </select>
                </div>
                <div class="col-md-2">
                    <select class="form-select" name="status">
                        <option value="">All Statuses</option>
                        <option value="PUBLISHED" ${selectedStatus == 'PUBLISHED' ? 'selected' : ''}>Published</option>
                        <option value="DRAFT" ${selectedStatus == 'DRAFT' ? 'selected' : ''}>Draft</option>
                        <option value="ARCHIVED" ${selectedStatus == 'ARCHIVED' ? 'selected' : ''}>Archived</option>
                    </select>
                </div>
                <div class="col-md-2 d-flex gap-2">
                    <button type="submit" class="btn btn-primary w-100">Filter</button>
                    <a href="${pageContext.request.contextPath}/admin/articles" class="btn btn-outline-secondary" title="Reset">
                        <i class="bi bi-arrow-counterclockwise"></i>
                    </a>
                </div>
            </form>
        </div>

        <!-- Articles Table -->
        <div class="card card-custom p-4 bg-white">
            <c:choose>
                <c:when test="${empty articles}">
                    <div class="empty-state py-5 text-center">
                        <i class="bi bi-journal-x text-muted display-4 mb-3 d-block"></i>
                        <h5 class="fw-bold">No articles found</h5>
                        <p class="text-muted mb-3">Publish informative articles to empower members and raise community awareness.</p>
                        <a href="${pageContext.request.contextPath}/admin/article-form" class="btn btn-outline-primary btn-sm">
                            <i class="bi bi-plus-circle me-1"></i> Create First Article
                        </a>
                    </div>
                </c:when>
                <c:otherwise>
                    <div class="table-responsive">
                        <table class="table table-hover align-middle">
                            <thead class="table-light">
                                <tr>
                                    <th style="width: 60px;">S.No</th>
                                    <th>Article</th>
                                    <th>Category</th>
                                    <th>Read Time</th>
                                    <th>Status</th>
                                    <th>Author</th>
                                    <th>Date</th>
                                    <th class="text-end">Actions</th>
                                </tr>
                            </thead>
                            <tbody>
                                <c:forEach var="a" items="${articles}" varStatus="status">
                                    <tr>
                                        <td class="fw-semibold text-secondary">
                                            <c:choose>
                                                <c:when test="${not empty currentPage && currentPage > 1}">
                                                    <c:out value="${((currentPage - 1) * (empty pageSize ? 10 : pageSize)) + status.count}"/>
                                                </c:when>
                                                <c:otherwise>
                                                    <c:out value="${status.count}"/>
                                                </c:otherwise>
                                            </c:choose>
                                        </td>
                                        <td>
                                            <div class="fw-bold"><c:out value="${a.title}"/></div>
                                            <div class="small text-muted text-truncate" style="max-width: 320px;">
                                                <c:out value="${a.summary}"/>
                                            </div>
                                        </td>
                                        <td>
                                            <span class="badge bg-secondary-subtle text-secondary border">
                                                <c:out value="${a.category}"/>
                                            </span>
                                        </td>
                                        <td class="small text-muted"><c:out value="${a.readingTime}"/></td>
                                        <td>
                                            <span class="badge ${a.status == 'PUBLISHED' ? 'bg-success' : (a.status == 'DRAFT' ? 'bg-warning text-dark' : 'bg-secondary')}">
                                                <c:out value="${a.status}"/>
                                            </span>
                                        </td>
                                        <td class="small text-muted"><c:out value="${a.authorName != null ? a.authorName : 'System Administrator'}"/></td>
                                        <td class="small text-muted"><c:out value="${a.createdAt}"/></td>
                                        <td class="text-end">
                                            <div class="d-flex justify-content-end gap-1">
                                                <a href="${pageContext.request.contextPath}/article-detail?id=${a.articleId}" target="_blank" class="btn btn-sm btn-outline-secondary" title="View Public Page">
                                                    <i class="bi bi-box-arrow-up-right"></i>
                                                </a>
                                                <a href="${pageContext.request.contextPath}/admin/article-form?id=${a.articleId}" class="btn btn-sm btn-outline-primary" title="Edit Article">
                                                    <i class="bi bi-pencil"></i>
                                                </a>
                                                <form action="${pageContext.request.contextPath}/admin/article-status" method="post" class="d-inline">
                                                    <input type="hidden" name="articleId" value="${a.articleId}">
                                                    <input type="hidden" name="status" value="${a.status == 'PUBLISHED' ? 'DRAFT' : 'PUBLISHED'}">
                                                    <button type="submit" class="btn btn-sm ${a.status == 'PUBLISHED' ? 'btn-outline-warning' : 'btn-outline-success'}" title="${a.status == 'PUBLISHED' ? 'Unpublish' : 'Publish'}">
                                                        <i class="bi ${a.status == 'PUBLISHED' ? 'bi-eye-slash' : 'bi-check2-circle'}"></i>
                                                    </button>
                                                </form>
                                                <form action="${pageContext.request.contextPath}/admin/article-delete" method="post" class="d-inline" onsubmit="return confirm('Permanently delete article: ${a.title}?');">
                                                    <input type="hidden" name="articleId" value="${a.articleId}">
                                                    <button type="submit" class="btn btn-sm btn-outline-danger" title="Delete">
                                                        <i class="bi bi-trash"></i>
                                                    </button>
                                                </form>
                                            </div>
                                        </td>
                                    </tr>
                                </c:forEach>
                            </tbody>
                        </table>
                    </div>

                    <!-- Pagination -->
                    <c:if test="${totalPages > 1}">
                        <nav aria-label="Articles pagination" class="mt-4">
                            <ul class="pagination justify-content-center mb-0">
                                <li class="page-item ${currentPage <= 1 ? 'disabled' : ''}">
                                    <a class="page-link" href="${pageContext.request.contextPath}/admin/articles?page=${currentPage - 1}&q=${searchQuery}&status=${selectedStatus}&category=${selectedCategory}">Previous</a>
                                </li>
                                <c:forEach begin="1" end="${totalPages}" var="p">
                                    <li class="page-item ${p == currentPage ? 'active' : ''}">
                                        <a class="page-link" href="${pageContext.request.contextPath}/admin/articles?page=${p}&q=${searchQuery}&status=${selectedStatus}&category=${selectedCategory}"><c:out value="${p}"/></a>
                                    </li>
                                </c:forEach>
                                <li class="page-item ${currentPage >= totalPages ? 'disabled' : ''}">
                                    <a class="page-link" href="${pageContext.request.contextPath}/admin/articles?page=${currentPage + 1}&q=${searchQuery}&status=${selectedStatus}&category=${selectedCategory}">Next</a>
                                </li>
                            </ul>
                        </nav>
                    </c:if>
                </c:otherwise>
            </c:choose>
        </div>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
