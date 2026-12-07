<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="Reports &amp; Analytics - Restraint Obsession" />
</jsp:include>

<div class="dashboard-container">
    <jsp:include page="/WEB-INF/views/common/sidebar.jsp" />

    <div class="dashboard-main">
        <div class="d-flex flex-wrap align-items-center justify-content-between mb-4">
            <div>
                <h2 class="fw-bold mb-1">Reports &amp; Recovery Analytics</h2>
                <p class="text-muted mb-0">System performance metrics, counseling utilization, and community engagement statistics.</p>
            </div>
            <a href="${pageContext.request.contextPath}/admin/reports-export" class="btn btn-primary">
                <i class="bi bi-download me-1"></i> Export Metrics CSV
            </a>
        </div>

        <!-- Quick Summary Cards -->
        <div class="row g-3 mb-4">
            <div class="col-md-6 col-lg-3">
                <div class="card card-custom p-4 bg-white text-center">
                    <div class="display-6 fw-bold text-primary mb-1"><c:out value="${publishedArticles}"/></div>
                    <div class="text-muted fw-semibold">Published Articles</div>
                </div>
            </div>
            <div class="col-md-6 col-lg-3">
                <div class="card card-custom p-4 bg-white text-center">
                    <div class="display-6 fw-bold text-success mb-1"><c:out value="${totalGroupMemberships}"/></div>
                    <div class="text-muted fw-semibold">Support Group Joins</div>
                </div>
            </div>
            <div class="col-md-6 col-lg-3">
                <div class="card card-custom p-4 bg-white text-center">
                    <div class="display-6 fw-bold text-info mb-1"><c:out value="${usersByRole['MEMBER'] != null ? usersByRole['MEMBER'] : 0}"/></div>
                    <div class="text-muted fw-semibold">Recovery Members</div>
                </div>
            </div>
            <div class="col-md-6 col-lg-3">
                <div class="card card-custom p-4 bg-white text-center">
                    <div class="display-6 fw-bold text-warning mb-1"><c:out value="${counselorApproval['APPROVED'] != null ? counselorApproval['APPROVED'] : 0}"/></div>
                    <div class="text-muted fw-semibold">Verified Counselors</div>
                </div>
            </div>
        </div>

        <div class="row g-4">
            <!-- Appointment Status Breakdown -->
            <div class="col-lg-6">
                <div class="card card-custom p-4 bg-white h-100">
                    <h5 class="fw-bold mb-3"><i class="bi bi-calendar-check text-primary me-2"></i>Appointments by Status</h5>
                    <div class="table-responsive">
                        <table class="table table-hover align-middle mb-0">
                            <thead class="table-light">
                                <tr>
                                    <th style="width: 50px;">S.No</th>
                                    <th>Status</th>
                                    <th class="text-end">Total Sessions</th>
                                </tr>
                            </thead>
                            <tbody>
                                <c:choose>
                                    <c:when test="${empty appointmentStatus}">
                                        <tr><td colspan="3" class="text-center text-muted py-3">No appointment data yet.</td></tr>
                                    </c:when>
                                    <c:otherwise>
                                        <c:forEach var="entry" items="${appointmentStatus}" varStatus="status">
                                            <tr>
                                                <td class="fw-semibold text-secondary"><c:out value="${status.count}"/></td>
                                                <td>
                                                    <span class="badge ${entry.key == 'COMPLETED' ? 'bg-success' : (entry.key == 'CONFIRMED' ? 'bg-primary' : (entry.key == 'PENDING' ? 'bg-warning text-dark' : 'bg-secondary'))}">
                                                        <c:out value="${entry.key}"/>
                                                    </span>
                                                </td>
                                                <td class="text-end fw-bold"><c:out value="${entry.value}"/></td>
                                            </tr>
                                        </c:forEach>
                                    </c:otherwise>
                                </c:choose>
                            </tbody>
                        </table>
                    </div>
                </div>
            </div>

            <!-- Counselors Review Breakdown -->
            <div class="col-lg-6">
                <div class="card card-custom p-4 bg-white h-100">
                    <h5 class="fw-bold mb-3"><i class="bi bi-person-badge text-warning me-2"></i>Counselor Application Status</h5>
                    <div class="table-responsive">
                        <table class="table table-hover align-middle mb-0">
                            <thead class="table-light">
                                <tr>
                                    <th style="width: 50px;">S.No</th>
                                    <th>Application Decision</th>
                                    <th class="text-end">Applicants</th>
                                </tr>
                            </thead>
                            <tbody>
                                <c:choose>
                                    <c:when test="${empty counselorApproval}">
                                        <tr><td colspan="3" class="text-center text-muted py-3">No counselor applications yet.</td></tr>
                                    </c:when>
                                    <c:otherwise>
                                        <c:forEach var="entry" items="${counselorApproval}" varStatus="status">
                                            <tr>
                                                <td class="fw-semibold text-secondary"><c:out value="${status.count}"/></td>
                                                <td>
                                                    <span class="badge ${entry.key == 'APPROVED' ? 'bg-success' : (entry.key == 'PENDING' ? 'bg-warning text-dark' : 'bg-danger')}">
                                                        <c:out value="${entry.key}"/>
                                                    </span>
                                                </td>
                                                <td class="text-end fw-bold"><c:out value="${entry.value}"/></td>
                                            </tr>
                                        </c:forEach>
                                    </c:otherwise>
                                </c:choose>
                            </tbody>
                        </table>
                    </div>
                </div>
            </div>

            <!-- Appointments By Month Timeline -->
            <div class="col-lg-6">
                <div class="card card-custom p-4 bg-white h-100">
                    <h5 class="fw-bold mb-3"><i class="bi bi-graph-up-arrow text-success me-2"></i>Monthly Booking Trends</h5>
                    <div class="table-responsive">
                        <table class="table table-hover align-middle mb-0">
                            <thead class="table-light">
                                <tr>
                                    <th style="width: 50px;">S.No</th>
                                    <th>Month (YYYY-MM)</th>
                                    <th class="text-end">Appointments Requested</th>
                                </tr>
                            </thead>
                            <tbody>
                                <c:choose>
                                    <c:when test="${empty appointmentsByMonth}">
                                        <tr><td colspan="3" class="text-center text-muted py-3">No booking history available.</td></tr>
                                    </c:when>
                                    <c:otherwise>
                                        <c:forEach var="entry" items="${appointmentsByMonth}" varStatus="status">
                                            <tr>
                                                <td class="fw-semibold text-secondary"><c:out value="${status.count}"/></td>
                                                <td class="fw-semibold"><i class="bi bi-calendar3 me-1 text-muted"></i> <c:out value="${entry.key}"/></td>
                                                <td class="text-end fw-bold text-primary"><c:out value="${entry.value}"/></td>
                                            </tr>
                                        </c:forEach>
                                    </c:otherwise>
                                </c:choose>
                            </tbody>
                        </table>
                    </div>
                </div>
            </div>

            <!-- User Feedback & Inquiries Summary -->
            <div class="col-lg-6">
                <div class="card card-custom p-4 bg-white h-100">
                    <h5 class="fw-bold mb-3"><i class="bi bi-star-half text-info me-2"></i>User Feedback Moderation Status</h5>
                    <div class="table-responsive">
                        <table class="table table-hover align-middle mb-0">
                            <thead class="table-light">
                                <tr>
                                    <th style="width: 50px;">S.No</th>
                                    <th>Resolution Status</th>
                                    <th class="text-end">Count</th>
                                </tr>
                            </thead>
                            <tbody>
                                <c:choose>
                                    <c:when test="${empty feedbackStatus}">
                                        <tr><td colspan="3" class="text-center text-muted py-3">No feedback submissions received yet.</td></tr>
                                    </c:when>
                                    <c:otherwise>
                                        <c:forEach var="entry" items="${feedbackStatus}" varStatus="status">
                                            <tr>
                                                <td class="fw-semibold text-secondary"><c:out value="${status.count}"/></td>
                                                <td>
                                                    <span class="badge ${entry.key == 'RESOLVED' ? 'bg-success' : (entry.key == 'NEW' ? 'bg-warning text-dark' : 'bg-info text-dark')}">
                                                        <c:out value="${entry.key}"/>
                                                    </span>
                                                </td>
                                                <td class="text-end fw-bold"><c:out value="${entry.value}"/></td>
                                            </tr>
                                        </c:forEach>
                                    </c:otherwise>
                                </c:choose>
                            </tbody>
                        </table>
                    </div>
                </div>
            </div>
        </div>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
