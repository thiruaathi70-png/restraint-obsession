<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="Manage Addiction Types - Restraint Obsession" />
</jsp:include>

<div class="dashboard-container">
    <jsp:include page="/WEB-INF/views/common/sidebar.jsp" />

    <div class="dashboard-main">
        <div class="d-flex flex-wrap align-items-center justify-content-between mb-4">
            <div>
                <h2 class="fw-bold mb-1">Addiction Categories &amp; Education</h2>
                <p class="text-muted mb-0">Manage knowledge bases on substances, behaviors, symptoms, causes, and prevention tips.</p>
            </div>
            <div class="d-flex gap-2 mt-3 mt-md-0">
                <a href="${pageContext.request.contextPath}/admin/addiction-form" class="btn btn-primary">
                    <i class="bi bi-plus-circle me-1"></i> Add New Addiction Type
                </a>
            </div>
        </div>

        <!-- Filter Bar -->
        <div class="card card-custom p-3 bg-white mb-4">
            <form action="${pageContext.request.contextPath}/admin/addictions" method="get" class="row g-2 align-items-center">
                <div class="col-md-6">
                    <div class="input-group">
                        <span class="input-group-text bg-light"><i class="bi bi-search"></i></span>
                        <input type="text" class="form-control" name="q" placeholder="Search addiction types, symptoms, causes..." value="<c:out value='${searchQuery}'/>">
                    </div>
                </div>
                <div class="col-md-3">
                    <select class="form-select" name="status">
                        <option value="">All Statuses</option>
                        <option value="ACTIVE" ${selectedStatus == 'ACTIVE' ? 'selected' : ''}>Active</option>
                        <option value="INACTIVE" ${selectedStatus == 'INACTIVE' ? 'selected' : ''}>Inactive</option>
                    </select>
                </div>
                <div class="col-md-3 d-flex gap-2">
                    <button type="submit" class="btn btn-primary w-100">Filter</button>
                    <a href="${pageContext.request.contextPath}/admin/addictions" class="btn btn-outline-secondary" title="Reset">
                        <i class="bi bi-arrow-counterclockwise"></i>
                    </a>
                </div>
            </form>
        </div>

        <!-- Addictions Table -->
        <div class="card card-custom p-4 bg-white">
            <c:choose>
                <c:when test="${empty addictions}">
                    <div class="empty-state py-5 text-center">
                        <i class="bi bi-tag-fill text-muted display-4 mb-3 d-block"></i>
                        <h5 class="fw-bold">No addiction categories configured</h5>
                        <p class="text-muted mb-3">Add structured addiction types to display comprehensive guides to recovery seekers.</p>
                        <a href="${pageContext.request.contextPath}/admin/addiction-form" class="btn btn-outline-primary btn-sm">
                            <i class="bi bi-plus-circle me-1"></i> Add Addiction Type
                        </a>
                    </div>
                </c:when>
                <c:otherwise>
                    <div class="table-responsive">
                        <table class="table table-hover align-middle">
                            <thead class="table-light">
                                <tr>
                                    <th style="width: 60px;">S.No</th>
                                    <th>Category Name</th>
                                    <th>Overview</th>
                                    <th>Status</th>
                                    <th>Created On</th>
                                    <th class="text-end">Actions</th>
                                </tr>
                            </thead>
                            <tbody>
                                <c:forEach var="a" items="${addictions}" varStatus="status">
                                    <tr>
                                        <td class="fw-semibold text-secondary"><c:out value="${status.count}"/></td>
                                        <td>
                                            <div class="fw-bold"><c:out value="${a.addictionName}"/></div>
                                            <div class="small text-muted">ID: #<c:out value="${a.addictionId}"/></div>
                                        </td>
                                        <td>
                                            <div class="small text-muted text-truncate" style="max-width: 380px;">
                                                <c:out value="${a.shortDescription}"/>
                                            </div>
                                        </td>
                                        <td>
                                            <span class="badge ${a.status == 'ACTIVE' ? 'bg-success' : 'bg-secondary'}">
                                                <c:out value="${a.status}"/>
                                            </span>
                                        </td>
                                        <td class="small text-muted"><c:out value="${a.createdAt}"/></td>
                                        <td class="text-end">
                                            <div class="d-flex justify-content-end gap-1">
                                                <a href="${pageContext.request.contextPath}/addiction-detail?id=${a.addictionId}" target="_blank" class="btn btn-sm btn-outline-secondary" title="View Public Page">
                                                    <i class="bi bi-box-arrow-up-right"></i>
                                                </a>
                                                <a href="${pageContext.request.contextPath}/admin/addiction-form?id=${a.addictionId}" class="btn btn-sm btn-outline-primary" title="Edit">
                                                    <i class="bi bi-pencil"></i>
                                                </a>
                                                <c:choose>
                                                    <c:when test="${a.status == 'ACTIVE'}">
                                                        <form action="${pageContext.request.contextPath}/admin/addiction-status" method="post" class="d-inline" onsubmit="return confirm('Deactivate ${a.addictionName}?');">
                                                            <input type="hidden" name="addictionId" value="${a.addictionId}">
                                                            <input type="hidden" name="status" value="INACTIVE">
                                                            <button type="submit" class="btn btn-sm btn-outline-warning" title="Deactivate">
                                                                <i class="bi bi-pause-circle"></i>
                                                            </button>
                                                        </form>
                                                    </c:when>
                                                    <c:otherwise>
                                                        <form action="${pageContext.request.contextPath}/admin/addiction-status" method="post" class="d-inline" onsubmit="return confirm('Activate ${a.addictionName}?');">
                                                            <input type="hidden" name="addictionId" value="${a.addictionId}">
                                                            <input type="hidden" name="status" value="ACTIVE">
                                                            <button type="submit" class="btn btn-sm btn-outline-success" title="Activate">
                                                                <i class="bi bi-play-circle"></i>
                                                            </button>
                                                        </form>
                                                    </c:otherwise>
                                                </c:choose>
                                                <form action="${pageContext.request.contextPath}/admin/addiction-delete" method="post" class="d-inline" onsubmit="return confirm('Permanently delete ${a.addictionName}?');">
                                                    <input type="hidden" name="addictionId" value="${a.addictionId}">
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
                </c:otherwise>
            </c:choose>
        </div>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
