<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="Manage Rehabilitation Centers - Restraint Obsession" />
</jsp:include>

<div class="dashboard-container">
    <jsp:include page="/WEB-INF/views/common/sidebar.jsp" />

    <div class="dashboard-main">
        <div class="d-flex flex-wrap align-items-center justify-content-between mb-4">
            <div>
                <h2 class="fw-bold mb-1">Rehabilitation Centers</h2>
                <p class="text-muted mb-0">Manage verified addiction treatment clinics, residential rehab centers, and detox facilities.</p>
            </div>
            <div class="d-flex gap-2 mt-3 mt-md-0">
                <a href="${pageContext.request.contextPath}/admin/rehab-reviews" class="btn btn-outline-primary">
                    <i class="bi bi-star-half me-1"></i> Moderate Reviews
                </a>
                <a href="${pageContext.request.contextPath}/admin/rehab-form" class="btn btn-primary">
                    <i class="bi bi-plus-circle me-1"></i> Add Rehab Center
                </a>
            </div>
        </div>

        <!-- Filter Bar -->
        <div class="card card-custom p-3 bg-white mb-4">
            <form action="${pageContext.request.contextPath}/admin/rehab-centers" method="get" class="row g-2 align-items-center">
                <div class="col-md-6">
                    <div class="input-group">
                        <span class="input-group-text bg-light"><i class="bi bi-search"></i></span>
                        <input type="text" class="form-control" name="q" placeholder="Search centers by name, city, state, or services..." value="<c:out value='${searchQuery}'/>">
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
                    <a href="${pageContext.request.contextPath}/admin/rehab-centers" class="btn btn-outline-secondary" title="Reset">
                        <i class="bi bi-arrow-counterclockwise"></i>
                    </a>
                </div>
            </form>
        </div>

        <!-- Centers Table -->
        <div class="card card-custom p-4 bg-white">
            <c:choose>
                <c:when test="${empty centers}">
                    <div class="empty-state py-5 text-center">
                        <i class="bi bi-hospital text-muted display-4 mb-3 d-block"></i>
                        <h5 class="fw-bold">No rehabilitation centers found</h5>
                        <p class="text-muted mb-3">Add licensed clinics and rehabilitation centers to help members find local recovery support.</p>
                        <a href="${pageContext.request.contextPath}/admin/rehab-form" class="btn btn-outline-primary btn-sm">
                            <i class="bi bi-plus-circle me-1"></i> Add Facility
                        </a>
                    </div>
                </c:when>
                <c:otherwise>
                    <div class="table-responsive">
                        <table class="table table-hover align-middle">
                            <thead class="table-light">
                                <tr>
                                    <th style="width: 60px;">S.No</th>
                                    <th>Center Name</th>
                                    <th>Location</th>
                                    <th>Contact</th>
                                    <th>Rating</th>
                                    <th>Status</th>
                                    <th class="text-end">Actions</th>
                                </tr>
                            </thead>
                            <tbody>
                                <c:forEach var="c" items="${centers}" varStatus="status">
                                    <tr>
                                        <td class="fw-semibold text-secondary"><c:out value="${status.count}"/></td>
                                        <td>
                                            <div class="fw-bold"><c:out value="${c.centerName}"/></div>
                                            <div class="small text-muted text-truncate" style="max-width: 280px;">
                                                <c:out value="${c.services}"/>
                                            </div>
                                        </td>
                                        <td>
                                            <div><i class="bi bi-geo-alt me-1 text-danger"></i><c:out value="${c.city}"/>, <c:out value="${c.state}"/></div>
                                            <div class="small text-muted"><c:out value="${c.pincode}"/></div>
                                        </td>
                                        <td class="small">
                                            <c:if test="${c.phone != null}"><div><i class="bi bi-telephone me-1"></i><c:out value="${c.phone}"/></div></c:if>
                                            <c:if test="${c.email != null}"><div class="text-muted"><i class="bi bi-envelope me-1"></i><c:out value="${c.email}"/></div></c:if>
                                        </td>
                                        <td>
                                            <div class="text-warning fw-semibold">
                                                <i class="bi bi-star-fill"></i> <c:out value="${c.averageRating}"/> 
                                                <span class="text-muted small fw-normal">(<c:out value="${c.reviewCount}"/>)</span>
                                            </div>
                                        </td>
                                        <td>
                                            <span class="badge ${c.status == 'ACTIVE' ? 'bg-success' : 'bg-secondary'}">
                                                <c:out value="${c.status}"/>
                                            </span>
                                        </td>
                                        <td class="text-end">
                                            <div class="d-flex justify-content-end gap-1">
                                                <a href="${pageContext.request.contextPath}/rehab-detail?id=${c.centerId}" target="_blank" class="btn btn-sm btn-outline-secondary" title="View Public Page">
                                                    <i class="bi bi-box-arrow-up-right"></i>
                                                </a>
                                                <a href="${pageContext.request.contextPath}/admin/rehab-form?id=${c.centerId}" class="btn btn-sm btn-outline-primary" title="Edit Facility">
                                                    <i class="bi bi-pencil"></i>
                                                </a>
                                                <c:choose>
                                                    <c:when test="${c.status == 'ACTIVE'}">
                                                        <form action="${pageContext.request.contextPath}/admin/rehab-status" method="post" class="d-inline" onsubmit="return confirm('Deactivate ${c.centerName}?');">
                                                            <input type="hidden" name="centerId" value="${c.centerId}">
                                                            <input type="hidden" name="status" value="INACTIVE">
                                                            <button type="submit" class="btn btn-sm btn-outline-warning" title="Deactivate">
                                                                <i class="bi bi-pause-circle"></i>
                                                            </button>
                                                        </form>
                                                    </c:when>
                                                    <c:otherwise>
                                                        <form action="${pageContext.request.contextPath}/admin/rehab-status" method="post" class="d-inline" onsubmit="return confirm('Activate ${c.centerName}?');">
                                                            <input type="hidden" name="centerId" value="${c.centerId}">
                                                            <input type="hidden" name="status" value="ACTIVE">
                                                            <button type="submit" class="btn btn-sm btn-outline-success" title="Activate">
                                                                <i class="bi bi-play-circle"></i>
                                                            </button>
                                                        </form>
                                                    </c:otherwise>
                                                </c:choose>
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
