<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="User Feedback - Restraint Obsession" />
</jsp:include>

<div class="dashboard-container">
    <jsp:include page="/WEB-INF/views/common/sidebar.jsp" />

    <div class="dashboard-main">
        <div class="d-flex align-items-center justify-content-between mb-4">
            <div>
                <h2 class="fw-bold mb-1">Platform Feedback &amp; Member Ratings</h2>
                <p class="text-muted mb-0">Review suggestions, satisfaction ratings, and experience reports from members.</p>
            </div>
            <a href="${pageContext.request.contextPath}/admin/messages" class="btn btn-outline-secondary btn-sm">
                <i class="bi bi-envelope me-1"></i> Contact Inquiries
            </a>
        </div>

        <!-- Filter Bar -->
        <div class="card card-custom p-3 bg-white mb-4">
            <form action="${pageContext.request.contextPath}/admin/feedback" method="get" class="row g-2 align-items-center">
                <div class="col-md-4">
                    <select class="form-select" name="status">
                        <option value="">All Feedback Statuses</option>
                        <option value="NEW" ${selectedStatus == 'NEW' ? 'selected' : ''}>New / Unreviewed</option>
                        <option value="REVIEWED" ${selectedStatus == 'REVIEWED' ? 'selected' : ''}>Reviewed</option>
                        <option value="RESOLVED" ${selectedStatus == 'RESOLVED' ? 'selected' : ''}>Resolved</option>
                    </select>
                </div>
                <div class="col-md-2">
                    <button type="submit" class="btn btn-primary w-100">Filter</button>
                </div>
            </form>
        </div>

        <!-- Feedback List -->
        <div class="card card-custom p-4 bg-white">
            <c:choose>
                <c:when test="${empty feedbackList}">
                    <div class="empty-state py-5 text-center">
                        <i class="bi bi-star-half text-muted display-4 mb-3 d-block"></i>
                        <h5 class="fw-bold">No feedback submissions found</h5>
                        <p class="text-muted mb-0">Ratings and suggestions submitted by logged-in members will appear here.</p>
                    </div>
                </c:when>
                <c:otherwise>
                    <div class="list-group list-group-flush">
                        <c:forEach var="fb" items="${feedbackList}">
                            <div class="list-group-item px-0 py-4 border-bottom">
                                <div class="d-flex flex-wrap align-items-center justify-content-between mb-2">
                                    <div class="d-flex align-items-center gap-2">
                                        <span class="badge ${fb.status == 'NEW' ? 'bg-danger' : (fb.status == 'REVIEWED' ? 'bg-info text-dark' : 'bg-success')}">
                                            <c:out value="${fb.status}"/>
                                        </span>
                                        <h6 class="fw-bold mb-0"><c:out value="${fb.subject}"/></h6>
                                    </div>
                                    <div class="text-muted small">
                                        <c:out value="${fb.createdAt}"/>
                                    </div>
                                </div>

                                <div class="mb-2">
                                    <span class="text-warning me-2">
                                        <c:forEach begin="1" end="${fb.rating}">
                                            <i class="bi bi-star-fill"></i>
                                        </c:forEach>
                                        <c:forEach begin="${fb.rating + 1}" end="5">
                                            <i class="bi bi-star"></i>
                                        </c:forEach>
                                    </span>
                                    <span class="text-muted small">&bull; Submitted by: <strong><c:out value="${fb.userName != null ? fb.userName : 'Member'}"/></strong> (<c:out value="${fb.userEmail}"/>)</span>
                                </div>

                                <p class="text-secondary mb-3" style="white-space: pre-wrap;"><c:out value="${fb.message}"/></p>

                                <c:if test="${fb.adminResponse != null && !empty fb.adminResponse}">
                                    <div class="alert alert-light border border-success-subtle mb-3">
                                        <div class="d-flex justify-content-between small text-muted mb-1">
                                            <strong class="text-success"><i class="bi bi-check-circle-fill me-1"></i>Admin Response</strong>
                                            <span><c:out value="${fb.reviewedAt}"/></span>
                                        </div>
                                        <p class="mb-0 small"><c:out value="${fb.adminResponse}"/></p>
                                    </div>
                                </c:if>

                                <!-- Response Form -->
                                <button class="btn btn-sm btn-outline-primary" type="button" data-bs-toggle="collapse" data-bs-target="#feedbackForm${fb.feedbackId}">
                                    <i class="bi bi-reply me-1"></i> Record Response
                                </button>

                                <div class="collapse mt-3" id="feedbackForm${fb.feedbackId}">
                                    <div class="card card-body bg-light">
                                        <form action="${pageContext.request.contextPath}/admin/feedback-reply" method="post">
                                            <input type="hidden" name="feedbackId" value="${fb.feedbackId}">
                                            <div class="row g-2 mb-2">
                                                <div class="col-md-9">
                                                    <textarea class="form-control" name="adminResponse" rows="2" placeholder="Record internal or user note..."><c:out value="${fb.adminResponse}"/></textarea>
                                                </div>
                                                <div class="col-md-3">
                                                    <select class="form-select mb-2" name="status" required>
                                                        <option value="" ${fb.status != 'RESOLVED' && fb.status != 'REVIEWED' ? 'selected' : ''} disabled>Select Status</option>
                                                        <option value="RESOLVED" ${fb.status == 'RESOLVED' ? 'selected' : ''}>Resolved</option>
                                                        <option value="REVIEWED" ${fb.status == 'REVIEWED' ? 'selected' : ''}>Reviewed</option>
                                                    </select>
                                                    <button type="submit" class="btn btn-sm btn-primary w-100">Save</button>
                                                </div>
                                            </div>
                                        </form>
                                    </div>
                                </div>
                            </div>
                        </c:forEach>
                    </div>
                </c:otherwise>
            </c:choose>
        </div>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
