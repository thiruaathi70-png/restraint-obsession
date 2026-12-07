<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="Moderate Reviews - Restraint Obsession" />
</jsp:include>

<div class="dashboard-container">
    <jsp:include page="/WEB-INF/views/common/sidebar.jsp" />

    <div class="dashboard-main">
        <div class="d-flex align-items-center justify-content-between mb-4">
            <div>
                <h2 class="fw-bold mb-1">Rehabilitation Center Reviews</h2>
                <p class="text-muted mb-0">Moderate user reviews, verify feedback authenticity, and manage public visibility.</p>
            </div>
            <a href="${pageContext.request.contextPath}/admin/rehab-centers" class="btn btn-outline-secondary btn-sm">
                <i class="bi bi-hospital me-1"></i> Back to Centers
            </a>
        </div>

        <!-- Filter Bar -->
        <div class="card card-custom p-3 bg-white mb-4">
            <form action="${pageContext.request.contextPath}/admin/rehab-reviews" method="get" class="row g-2 align-items-center">
                <div class="col-md-4">
                    <select class="form-select" name="status">
                        <option value="">All Review Statuses</option>
                        <option value="PUBLISHED" ${selectedStatus == 'PUBLISHED' ? 'selected' : ''}>Published (Visible)</option>
                        <option value="HIDDEN" ${selectedStatus == 'HIDDEN' ? 'selected' : ''}>Hidden / Moderated</option>
                    </select>
                </div>
                <div class="col-md-2">
                    <button type="submit" class="btn btn-primary w-100">Filter</button>
                </div>
            </form>
        </div>

        <!-- Reviews Table -->
        <div class="card card-custom p-4 bg-white">
            <c:choose>
                <c:when test="${empty reviews}">
                    <div class="empty-state py-5 text-center">
                        <i class="bi bi-star text-muted display-4 mb-3 d-block"></i>
                        <h5 class="fw-bold">No reviews found</h5>
                        <p class="text-muted mb-0">Member reviews for rehabilitation centers will appear here for administrative moderation.</p>
                    </div>
                </c:when>
                <c:otherwise>
                    <div class="table-responsive">
                        <table class="table table-hover align-middle">
                            <thead class="table-light">
                                <tr>
                                    <th style="width: 50px;">S.No</th>
                                    <th>Center</th>
                                    <th>Reviewer</th>
                                    <th>Rating</th>
                                    <th>Review Text</th>
                                    <th>Date</th>
                                    <th>Status</th>
                                    <th class="text-end">Moderation</th>
                                </tr>
                            </thead>
                            <tbody>
                                <c:forEach var="r" items="${reviews}" varStatus="status">
                                    <tr>
                                        <td class="fw-semibold text-secondary"><c:out value="${status.count}"/></td>
                                        <td>
                                            <a href="${pageContext.request.contextPath}/rehab-detail?id=${r.centerId}" target="_blank" class="fw-bold text-decoration-none">
                                                <c:out value="${r.centerName}"/>
                                            </a>
                                        </td>
                                        <td>
                                            <div class="fw-semibold"><c:out value="${r.userName}"/></div>
                                            <div class="small text-muted">ID: #<c:out value="${r.userId}"/></div>
                                        </td>
                                        <td>
                                            <div class="text-warning">
                                                <c:forEach begin="1" end="${r.rating}">
                                                    <i class="bi bi-star-fill"></i>
                                                </c:forEach>
                                                <c:forEach begin="${r.rating + 1}" end="5">
                                                    <i class="bi bi-star"></i>
                                                </c:forEach>
                                            </div>
                                        </td>
                                        <td>
                                            <div class="small text-muted" style="max-width: 320px;">
                                                <c:out value="${r.reviewText}"/>
                                            </div>
                                        </td>
                                        <td class="small text-muted"><c:out value="${r.createdAt}"/></td>
                                        <td>
                                            <span class="badge ${r.status == 'PUBLISHED' ? 'bg-success' : 'bg-warning text-dark'}">
                                                <c:out value="${r.status}"/>
                                            </span>
                                        </td>
                                        <td class="text-end">
                                            <c:choose>
                                                <c:when test="${r.status == 'PUBLISHED'}">
                                                    <form action="${pageContext.request.contextPath}/admin/review-status" method="post" class="d-inline" onsubmit="return confirm('Hide this review from public display?');">
                                                        <input type="hidden" name="reviewId" value="${r.reviewId}">
                                                        <input type="hidden" name="status" value="HIDDEN">
                                                        <button type="submit" class="btn btn-sm btn-outline-warning">
                                                            <i class="bi bi-eye-slash me-1"></i> Hide
                                                        </button>
                                                    </form>
                                                </c:when>
                                                <c:otherwise>
                                                    <form action="${pageContext.request.contextPath}/admin/review-status" method="post" class="d-inline" onsubmit="return confirm('Publish this review to the public center page?');">
                                                        <input type="hidden" name="reviewId" value="${r.reviewId}">
                                                        <input type="hidden" name="status" value="PUBLISHED">
                                                        <button type="submit" class="btn btn-sm btn-outline-success">
                                                            <i class="bi bi-eye me-1"></i> Publish
                                                        </button>
                                                    </form>
                                                </c:otherwise>
                                            </c:choose>
                                        </td>
                                    </tr>
                                </c:forEach>
                            </tbody>
                        </table>
                    </div>
                </c:otherwise>
            </c:choose>
        </div>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
