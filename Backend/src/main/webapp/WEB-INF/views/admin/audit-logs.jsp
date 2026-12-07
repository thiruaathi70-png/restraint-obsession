<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="Audit Trails - Restraint Obsession" />
</jsp:include>

<div class="dashboard-container">
    <jsp:include page="/WEB-INF/views/common/sidebar.jsp" />

    <div class="dashboard-main">
        <div class="d-flex align-items-center justify-content-between mb-4">
            <div>
                <h2 class="fw-bold mb-1">System Security Audit Trail</h2>
                <p class="text-muted mb-0">Immutable tracking of logins, role approvals, moderation, password changes, and records access.</p>
            </div>
            <a href="${pageContext.request.contextPath}/admin/dashboard" class="btn btn-outline-secondary btn-sm">
                <i class="bi bi-arrow-left me-1"></i> Back to Dashboard
            </a>
        </div>

        <div class="card card-custom p-4 bg-white">
            <c:choose>
                <c:when test="${empty logs}">
                    <div class="empty-state py-5 text-center">
                        <i class="bi bi-shield-lock text-muted display-4 mb-3 d-block"></i>
                        <h5 class="fw-bold">No audit entries recorded yet</h5>
                        <p class="text-muted mb-0">System events, login attempts, and administrative actions will appear here automatically.</p>
                    </div>
                </c:when>
                <c:otherwise>
                    <div class="table-responsive">
                        <table class="table table-hover align-middle small">
                            <thead class="table-light">
                                <tr>
                                    <th style="width: 50px;">S.No</th>
                                    <th>ID</th>
                                    <th>Timestamp</th>
                                    <th>User</th>
                                    <th>Action Type</th>
                                    <th>Target Entity</th>
                                    <th>Activity Details</th>
                                    <th>Client IP</th>
                                </tr>
                            </thead>
                            <tbody>
                                <c:forEach var="l" items="${logs}" varStatus="status">
                                    <tr>
                                        <td class="fw-semibold text-secondary"><c:out value="${status.count}"/></td>
                                        <td>#<c:out value="${l.logId}"/></td>
                                        <td class="text-muted"><c:out value="${l.createdAt}"/></td>
                                        <td>
                                            <c:choose>
                                                <c:when test="${l.userFullName != null}">
                                                    <span class="fw-semibold"><c:out value="${l.userFullName}"/></span>
                                                    <div class="text-muted" style="font-size: 0.75rem;">ID: #<c:out value="${l.userId}"/></div>
                                                </c:when>
                                                <c:otherwise>
                                                    <span class="text-muted font-monospace">System/Visitor</span>
                                                </c:otherwise>
                                            </c:choose>
                                        </td>
                                        <td>
                                            <span class="badge bg-secondary-subtle text-secondary border font-monospace">
                                                <c:out value="${l.action}"/>
                                            </span>
                                        </td>
                                        <td>
                                            <span class="font-monospace"><c:out value="${l.entityType}"/> #<c:out value="${l.entityId}"/></span>
                                        </td>
                                        <td><c:out value="${l.details}"/></td>
                                        <td class="text-muted font-monospace"><c:out value="${l.ipAddress}"/></td>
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
