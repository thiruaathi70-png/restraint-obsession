<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="Manage Support Groups - Restraint Obsession" />
</jsp:include>

<div class="dashboard-container">
    <jsp:include page="/WEB-INF/views/common/sidebar.jsp" />

    <div class="dashboard-main">
        <div class="d-flex flex-wrap align-items-center justify-content-between mb-4">
            <div>
                <h2 class="fw-bold mb-1">Peer Support Groups</h2>
                <p class="text-muted mb-0">Oversee recovery circles, meetings, member rosters, and participation capacity.</p>
            </div>
            <div class="d-flex gap-2 mt-3 mt-md-0">
                <a href="${pageContext.request.contextPath}/admin/group-form" class="btn btn-primary">
                    <i class="bi bi-plus-circle me-1"></i> Create Support Group
                </a>
            </div>
        </div>

        <!-- Filter Bar -->
        <div class="card card-custom p-3 bg-white mb-4">
            <form action="${pageContext.request.contextPath}/admin/support-groups" method="get" class="row g-2 align-items-center">
                <div class="col-md-6">
                    <div class="input-group">
                        <span class="input-group-text bg-light"><i class="bi bi-search"></i></span>
                        <input type="text" class="form-control" name="q" placeholder="Search groups by name, category, or meeting type..." value="<c:out value='${searchQuery}'/>">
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
                    <a href="${pageContext.request.contextPath}/admin/support-groups" class="btn btn-outline-secondary" title="Reset">
                        <i class="bi bi-arrow-counterclockwise"></i>
                    </a>
                </div>
            </form>
        </div>

        <!-- Groups Table -->
        <div class="card card-custom p-4 bg-white">
            <c:choose>
                <c:when test="${empty groups}">
                    <div class="empty-state py-5 text-center">
                        <i class="bi bi-people text-muted display-4 mb-3 d-block"></i>
                        <h5 class="fw-bold">No support groups found</h5>
                        <p class="text-muted mb-3">Create peer-led recovery groups to connect members fighting similar challenges.</p>
                        <a href="${pageContext.request.contextPath}/admin/group-form" class="btn btn-outline-primary btn-sm">
                            <i class="bi bi-plus-circle me-1"></i> Create Group
                        </a>
                    </div>
                </c:when>
                <c:otherwise>
                    <div class="table-responsive">
                        <table class="table table-hover align-middle">
                            <thead class="table-light">
                                <tr>
                                    <th style="width: 60px;">S.No</th>
                                    <th>Group Name</th>
                                    <th>Category &amp; Format</th>
                                    <th>Members / Cap</th>
                                    <th>Status</th>
                                    <th>Created On</th>
                                    <th class="text-end">Actions</th>
                                </tr>
                            </thead>
                            <tbody>
                                <c:forEach var="g" items="${groups}" varStatus="status">
                                    <tr>
                                        <td class="fw-semibold text-secondary"><c:out value="${status.count}"/></td>
                                        <td>
                                            <div class="fw-bold"><c:out value="${g.groupName}"/></div>
                                            <div class="small text-muted text-truncate" style="max-width: 320px;">
                                                <c:out value="${g.description}"/>
                                            </div>
                                        </td>
                                        <td>
                                            <span class="badge bg-secondary-subtle text-secondary border me-1"><c:out value="${g.category}"/></span>
                                            <span class="badge bg-light text-dark border"><c:out value="${g.meetingType}"/></span>
                                            <c:if test="${g.meetingDetails != null}">
                                                <div class="small text-muted mt-1"><c:out value="${g.meetingDetails}"/></div>
                                            </c:if>
                                        </td>
                                        <td>
                                            <a href="${pageContext.request.contextPath}/admin/group-members?id=${g.groupId}" class="fw-semibold text-decoration-none">
                                                <i class="bi bi-people me-1"></i> <c:out value="${g.memberCount}"/> / <c:out value="${g.maxMembers}"/>
                                            </a>
                                        </td>
                                        <td>
                                            <span class="badge ${g.status == 'ACTIVE' ? 'bg-success' : 'bg-secondary'}">
                                                <c:out value="${g.status}"/>
                                            </span>
                                        </td>
                                        <td class="small text-muted"><c:out value="${g.createdAt}"/></td>
                                        <td class="text-end">
                                            <div class="d-flex justify-content-end gap-1">
                                                <a href="${pageContext.request.contextPath}/admin/group-members?id=${g.groupId}" class="btn btn-sm btn-outline-info" title="View Members Roster">
                                                    <i class="bi bi-people"></i>
                                                </a>
                                                <a href="${pageContext.request.contextPath}/admin/group-form?id=${g.groupId}" class="btn btn-sm btn-outline-primary" title="Edit Group">
                                                    <i class="bi bi-pencil"></i>
                                                </a>
                                                <c:choose>
                                                    <c:when test="${g.status == 'ACTIVE'}">
                                                        <form action="${pageContext.request.contextPath}/admin/group-status" method="post" class="d-inline" onsubmit="return confirm('Deactivate group: ${g.groupName}?');">
                                                            <input type="hidden" name="groupId" value="${g.groupId}">
                                                            <input type="hidden" name="status" value="INACTIVE">
                                                            <button type="submit" class="btn btn-sm btn-outline-warning" title="Deactivate">
                                                                <i class="bi bi-pause-circle"></i>
                                                            </button>
                                                        </form>
                                                    </c:when>
                                                    <c:otherwise>
                                                        <form action="${pageContext.request.contextPath}/admin/group-status" method="post" class="d-inline" onsubmit="return confirm('Activate group: ${g.groupName}?');">
                                                            <input type="hidden" name="groupId" value="${g.groupId}">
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
