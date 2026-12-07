<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="Admin Dashboard - Restraint Obsession" />
</jsp:include>

<div class="dashboard-container">
    <jsp:include page="/WEB-INF/views/common/sidebar.jsp" />

    <div class="dashboard-main">
        <div class="d-flex flex-wrap align-items-center justify-content-between mb-4">
            <div>
                <h2 class="fw-bold mb-1">Administrative Overview</h2>
                <p class="text-muted mb-0">Platform health, pending approvals, recovery metrics, and recent activity logs.</p>
            </div>
            <div class="d-flex gap-2 mt-3 mt-md-0">
                <a href="${pageContext.request.contextPath}/admin/reports" class="btn btn-outline-primary btn-sm">
                    <i class="bi bi-graph-up me-1"></i> System Reports
                </a>
                <a href="${pageContext.request.contextPath}/admin/reports-export" class="btn btn-primary btn-sm">
                    <i class="bi bi-download me-1"></i> Export Metrics CSV
                </a>
            </div>
        </div>

        <!-- Metric Cards -->
        <div class="row g-3 mb-4">
            <div class="col-6 col-lg-3">
                <div class="card card-custom p-3 bg-white h-100">
                    <div class="d-flex align-items-center">
                        <div class="rounded-circle bg-primary-subtle text-primary p-3 me-3">
                            <i class="bi bi-people fs-4"></i>
                        </div>
                        <div>
                            <div class="fs-4 fw-bold"><c:out value="${totalUsers}"/></div>
                            <div class="text-muted small">Total Registered</div>
                            <div class="text-success small"><i class="bi bi-person-check me-1"></i><c:out value="${activeMembers}"/> Active Members</div>
                        </div>
                    </div>
                </div>
            </div>

            <div class="col-6 col-lg-3">
                <div class="card card-custom p-3 bg-white h-100">
                    <div class="d-flex align-items-center">
                        <div class="rounded-circle bg-warning-subtle text-warning p-3 me-3">
                            <i class="bi bi-clipboard2-check fs-4"></i>
                        </div>
                        <div>
                            <div class="fs-4 fw-bold"><c:out value="${pendingCounselors}"/></div>
                            <div class="text-muted small">Pending Counselors</div>
                            <a href="${pageContext.request.contextPath}/admin/counselors?status=PENDING" class="small text-warning fw-semibold text-decoration-none">
                                Review Queue <i class="bi bi-arrow-right"></i>
                            </a>
                        </div>
                    </div>
                </div>
            </div>

            <div class="col-6 col-lg-3">
                <div class="card card-custom p-3 bg-white h-100">
                    <div class="d-flex align-items-center">
                        <div class="rounded-circle bg-info-subtle text-info p-3 me-3">
                            <i class="bi bi-calendar-check fs-4"></i>
                        </div>
                        <div>
                            <div class="fs-4 fw-bold"><c:out value="${totalAppointments}"/></div>
                            <div class="text-muted small">Total Bookings</div>
                            <div class="text-info small"><c:out value="${pendingAppointments}"/> Awaiting Confirmation</div>
                        </div>
                    </div>
                </div>
            </div>

            <div class="col-6 col-lg-3">
                <div class="card card-custom p-3 bg-white h-100">
                    <div class="d-flex align-items-center">
                        <div class="rounded-circle bg-success-subtle text-success p-3 me-3">
                            <i class="bi bi-chat-heart fs-4"></i>
                        </div>
                        <div>
                            <div class="fs-4 fw-bold"><c:out value="${activeGroups}"/></div>
                            <div class="text-muted small">Support Groups</div>
                            <div class="text-muted small"><c:out value="${activeCenters}"/> Active Centers</div>
                        </div>
                    </div>
                </div>
            </div>
        </div>

        <!-- Pending Counselors & Inquiries Quick Alerts -->
        <div class="row g-4 mb-4">
            <!-- Pending Counselors -->
            <div class="col-lg-6">
                <div class="card card-custom p-4 bg-white h-100">
                    <div class="d-flex align-items-center justify-content-between mb-3">
                        <h5 class="fw-bold mb-0">
                            <i class="bi bi-person-badge text-warning me-2"></i>Counselor Applications
                        </h5>
                        <a href="${pageContext.request.contextPath}/admin/counselors" class="small text-primary text-decoration-none">View All</a>
                    </div>

                    <c:choose>
                        <c:when test="${empty pendingCounselorList}">
                            <div class="text-center py-4 text-muted">
                                <i class="bi bi-check2-circle text-success fs-1 d-block mb-2"></i>
                                <p class="mb-0">No pending counselor approvals. All applications are reviewed.</p>
                            </div>
                        </c:when>
                        <c:otherwise>
                            <div class="list-group list-group-flush">
                                <c:forEach var="c" items="${pendingCounselorList}">
                                    <div class="list-group-item px-0 py-3 d-flex align-items-center justify-content-between">
                                        <div>
                                            <div class="fw-bold"><c:out value="${c.fullName}"/></div>
                                            <div class="small text-muted">
                                                <c:out value="${c.qualification}"/> &bull; <c:out value="${c.specialization}"/> (<c:out value="${c.experienceYears}"/> yrs)
                                            </div>
                                            <div class="small text-secondary"><c:out value="${c.email}"/></div>
                                        </div>
                                        <div class="d-flex gap-1">
                                            <form action="${pageContext.request.contextPath}/admin/counselor-action" method="post" class="d-inline">
                                                <input type="hidden" name="userId" value="${c.userId}">
                                                <input type="hidden" name="action" value="APPROVE">
                                                <button type="submit" class="btn btn-sm btn-success" title="Approve">
                                                    <i class="bi bi-check-lg"></i>
                                                </button>
                                            </form>
                                            <a href="${pageContext.request.contextPath}/admin/counselors?q=${c.email}" class="btn btn-sm btn-outline-secondary" title="Details">
                                                <i class="bi bi-eye"></i>
                                            </a>
                                        </div>
                                    </div>
                                </c:forEach>
                            </div>
                        </c:otherwise>
                    </c:choose>
                </div>
            </div>

            <!-- Recent Appointments -->
            <div class="col-lg-6">
                <div class="card card-custom p-4 bg-white h-100">
                    <div class="d-flex align-items-center justify-content-between mb-3">
                        <h5 class="fw-bold mb-0">
                            <i class="bi bi-calendar3 text-primary me-2"></i>Recent Appointments
                        </h5>
                        <a href="${pageContext.request.contextPath}/admin/reports" class="small text-primary text-decoration-none">Reports</a>
                    </div>

                    <c:choose>
                        <c:when test="${empty recentAppointments}">
                            <div class="text-center py-4 text-muted">
                                <i class="bi bi-calendar-x fs-1 d-block mb-2"></i>
                                <p class="mb-0">No counseling appointments recorded yet.</p>
                            </div>
                        </c:when>
                        <c:otherwise>
                            <div class="table-responsive">
                                <table class="table table-hover align-middle small mb-0">
                                    <thead class="table-light">
                                        <tr>
                                            <th style="width: 50px;">S.No</th>
                                            <th>Member</th>
                                            <th>Counselor</th>
                                            <th>Date &amp; Time</th>
                                            <th>Status</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <c:forEach var="apt" items="${recentAppointments}" varStatus="status">
                                            <tr>
                                                <td class="fw-semibold text-secondary"><c:out value="${status.count}"/></td>
                                                <td class="fw-semibold"><c:out value="${apt.memberName}"/></td>
                                                <td><c:out value="${apt.counselorName}"/></td>
                                                <td><c:out value="${apt.appointmentDate}"/> <c:out value="${apt.appointmentTime}"/></td>
                                                <td>
                                                    <span class="badge ${apt.status == 'CONFIRMED' ? 'bg-success' : (apt.status == 'PENDING' ? 'bg-warning text-dark' : (apt.status == 'COMPLETED' ? 'bg-info text-dark' : 'bg-secondary'))}">
                                                        <c:out value="${apt.status}"/>
                                                    </span>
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

        <!-- Recent Audit Logs -->
        <div class="card card-custom p-4 bg-white">
            <div class="d-flex align-items-center justify-content-between mb-3">
                <h5 class="fw-bold mb-0">
                    <i class="bi bi-shield-lock text-secondary me-2"></i>Recent Audit Trails
                </h5>
                <a href="${pageContext.request.contextPath}/admin/audit-logs" class="small text-primary text-decoration-none">Full Audit Log</a>
            </div>

            <c:choose>
                <c:when test="${empty recentLogs}">
                    <div class="text-center py-3 text-muted">No audit logs recorded yet.</div>
                </c:when>
                <c:otherwise>
                    <div class="table-responsive">
                        <table class="table table-sm table-hover align-middle small mb-0">
                            <thead class="table-light">
                                <tr>
                                    <th style="width: 50px;">S.No</th>
                                    <th>Timestamp</th>
                                    <th>User</th>
                                    <th>Action</th>
                                    <th>Entity</th>
                                    <th>Details</th>
                                    <th>IP Address</th>
                                </tr>
                            </thead>
                            <tbody>
                                <c:forEach var="log" items="${recentLogs}" varStatus="status">
                                    <tr>
                                        <td class="fw-semibold text-secondary"><c:out value="${status.count}"/></td>
                                        <td class="text-muted"><c:out value="${log.createdAt}"/></td>
                                        <td class="fw-semibold"><c:out value="${log.userFullName != null ? log.userFullName : 'System'}"/></td>
                                        <td><span class="badge bg-secondary-subtle text-secondary border font-monospace"><c:out value="${log.action}"/></span></td>
                                        <td><c:out value="${log.entityType}"/> #<c:out value="${log.entityId}"/></td>
                                        <td class="text-truncate" style="max-width: 250px;"><c:out value="${log.details}"/></td>
                                        <td class="text-muted font-monospace"><c:out value="${log.ipAddress}"/></td>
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
