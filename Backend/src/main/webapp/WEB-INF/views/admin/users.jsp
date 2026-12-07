<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="User Management - Restraint Obsession" />
</jsp:include>

<div class="dashboard-container">
    <jsp:include page="/WEB-INF/views/common/sidebar.jsp" />

    <div class="dashboard-main">
        <div class="d-flex flex-wrap align-items-center justify-content-between mb-4">
            <div>
                <h2 class="fw-bold mb-1">User Management</h2>
                <p class="text-muted mb-0">Browse registered accounts, filter by role or status, and manage active access.</p>
            </div>
            <div class="text-muted">
                Total Accounts: <strong class="text-dark"><c:out value="${totalUsers}"/></strong>
            </div>
        </div>

        <!-- Filter Form -->
        <div class="card card-custom p-3 bg-white mb-4">
            <form action="${pageContext.request.contextPath}/admin/users" method="get" class="row g-2 align-items-center">
                <div class="col-md-5">
                    <div class="input-group">
                        <span class="input-group-text bg-light"><i class="bi bi-search"></i></span>
                        <input type="text" class="form-control" name="q" placeholder="Search by name, email, or phone..." value="<c:out value='${searchQuery}'/>">
                    </div>
                </div>
                <div class="col-md-3">
                    <select class="form-select" name="role">
                        <option value="">All Roles</option>
                        <option value="MEMBER" ${selectedRole == 'MEMBER' ? 'selected' : ''}>Members</option>
                        <option value="COUNSELOR" ${selectedRole == 'COUNSELOR' ? 'selected' : ''}>Counselors</option>
                        <option value="ADMIN" ${selectedRole == 'ADMIN' ? 'selected' : ''}>Administrators</option>
                    </select>
                </div>
                <div class="col-md-2">
                    <select class="form-select" name="status">
                        <option value="">All Statuses</option>
                        <option value="ACTIVE" ${selectedStatus == 'ACTIVE' ? 'selected' : ''}>Active</option>
                        <option value="PENDING" ${selectedStatus == 'PENDING' ? 'selected' : ''}>Pending</option>
                        <option value="BLOCKED" ${selectedStatus == 'BLOCKED' ? 'selected' : ''}>Blocked</option>
                    </select>
                </div>
                <div class="col-md-2 d-flex gap-2">
                    <button type="submit" class="btn btn-primary w-100">Filter</button>
                    <a href="${pageContext.request.contextPath}/admin/users" class="btn btn-outline-secondary" title="Reset">
                        <i class="bi bi-arrow-counterclockwise"></i>
                    </a>
                </div>
            </form>
        </div>

        <!-- Users Table -->
        <div class="card card-custom p-4 bg-white">
            <c:choose>
                <c:when test="${empty users}">
                    <div class="empty-state py-5 text-center">
                        <i class="bi bi-people-fill text-muted display-4 mb-3 d-block"></i>
                        <h5 class="fw-bold">No users found</h5>
                        <p class="text-muted mb-0">Try adjusting your search criteria or filter options.</p>
                    </div>
                </c:when>
                <c:otherwise>
                    <div class="table-responsive">
                        <table class="table table-hover align-middle">
                            <thead class="table-light">
                                <tr>
                                    <th style="width: 60px;">S.No</th>
                                    <th>ID</th>
                                    <th>User</th>
                                    <th>Contact</th>
                                    <th>Role</th>
                                    <th>Status</th>
                                    <th>Joined</th>
                                    <th class="text-end">Action</th>
                                </tr>
                            </thead>
                            <tbody>
                                <c:forEach var="u" items="${users}" varStatus="status">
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
                                        <td>#<c:out value="${u.userId}"/></td>
                                        <td>
                                            <div class="fw-bold"><c:out value="${u.fullName}"/></div>
                                            <div class="small text-muted"><c:out value="${u.email}"/></div>
                                        </td>
                                        <td>
                                            <c:choose>
                                                <c:when test="${u.phone != null && !empty u.phone}">
                                                    <i class="bi bi-telephone me-1 text-muted"></i> <c:out value="${u.phone}"/>
                                                </c:when>
                                                <c:otherwise>
                                                    <span class="text-muted small">Not provided</span>
                                                </c:otherwise>
                                            </c:choose>
                                        </td>
                                        <td>
                                            <span class="badge ${u.role == 'ADMIN' ? 'bg-danger' : (u.role == 'COUNSELOR' ? 'bg-primary' : 'bg-info text-dark')}">
                                                <c:out value="${u.role}"/>
                                            </span>
                                        </td>
                                        <td>
                                            <span class="badge ${u.accountStatus == 'ACTIVE' ? 'bg-success' : (u.accountStatus == 'PENDING' ? 'bg-warning text-dark' : 'bg-danger')}">
                                                <c:out value="${u.accountStatus}"/>
                                            </span>
                                        </td>
                                        <td class="small text-muted"><c:out value="${u.createdAt}"/></td>
                                        <td class="text-end">
                                            <c:if test="${u.role == 'MEMBER' || u.role == 'COUNSELOR'}">
                                                <form action="${pageContext.request.contextPath}/admin/user-status" method="post" class="d-inline" onsubmit="return confirm('Generate a temporary password and reset login credentials for ${u.fullName}?');">
                                                    <input type="hidden" name="userId" value="${u.userId}">
                                                    <input type="hidden" name="action" value="RESET_PASSWORD">
                                                    <button type="submit" class="btn btn-sm btn-outline-primary me-1" title="Reset Password (Force change on next login)">
                                                        <i class="bi bi-key-fill"></i> Reset
                                                    </button>
                                                </form>
                                            </c:if>
                                            <c:choose>
                                                <c:when test="${u.userId == sessionScope.LOGGED_IN_USER.userId}">
                                                    <span class="badge bg-light text-muted border">Current User</span>
                                                </c:when>
                                                <c:when test="${u.accountStatus == 'BLOCKED'}">
                                                    <form action="${pageContext.request.contextPath}/admin/user-status" method="post" class="d-inline" onsubmit="return confirm('Unblock user ${u.fullName}?');">
                                                        <input type="hidden" name="userId" value="${u.userId}">
                                                        <input type="hidden" name="action" value="UNBLOCK">
                                                        <button type="submit" class="btn btn-sm btn-outline-success">
                                                            <i class="bi bi-unlock me-1"></i> Unblock
                                                        </button>
                                                    </form>
                                                </c:when>
                                                <c:otherwise>
                                                    <form action="${pageContext.request.contextPath}/admin/user-status" method="post" class="d-inline" onsubmit="return confirm('Block user ${u.fullName}? This will prevent them from logging in.');">
                                                        <input type="hidden" name="userId" value="${u.userId}">
                                                        <input type="hidden" name="action" value="BLOCK">
                                                        <button type="submit" class="btn btn-sm btn-outline-danger">
                                                            <i class="bi bi-slash-circle me-1"></i> Block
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

                    <!-- Pagination -->
                    <c:if test="${totalPages > 1}">
                        <nav aria-label="Page navigation" class="mt-4">
                            <ul class="pagination justify-content-center mb-0">
                                <li class="page-item ${currentPage <= 1 ? 'disabled' : ''}">
                                    <a class="page-link" href="${pageContext.request.contextPath}/admin/users?page=${currentPage - 1}&q=${searchQuery}&role=${selectedRole}&status=${selectedStatus}">Previous</a>
                                </li>
                                <c:forEach begin="1" end="${totalPages}" var="p">
                                    <li class="page-item ${p == currentPage ? 'active' : ''}">
                                        <a class="page-link" href="${pageContext.request.contextPath}/admin/users?page=${p}&q=${searchQuery}&role=${selectedRole}&status=${selectedStatus}"><c:out value="${p}"/></a>
                                    </li>
                                </c:forEach>
                                <li class="page-item ${currentPage >= totalPages ? 'disabled' : ''}">
                                    <a class="page-link" href="${pageContext.request.contextPath}/admin/users?page=${currentPage + 1}&q=${searchQuery}&role=${selectedRole}&status=${selectedStatus}">Next</a>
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
