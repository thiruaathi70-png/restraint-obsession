<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="Counselor Dashboard - Restraint Obsession" />
</jsp:include>

<div class="dashboard-container">
    <jsp:include page="/WEB-INF/views/common/sidebar.jsp" />

    <div class="dashboard-main">
        <div class="d-flex flex-wrap justify-content-between align-items-center mb-4 gap-3">
            <div>
                <h2 class="fw-bold mb-1">Welcome, Counselor <c:out value="${sessionScope.LOGGED_IN_USER.fullName}"/></h2>
                <p class="text-muted mb-0">Manage incoming consultation requests, appointments, and member session records.</p>
            </div>
            <div>
                <a href="${pageContext.request.contextPath}/counselor/availability" class="btn btn-outline-primary btn-sm me-2">
                    <i class="bi bi-clock me-1"></i> My Availability
                </a>
                <a href="${pageContext.request.contextPath}/counselor/requests" class="btn btn-primary btn-sm">
                    <i class="bi bi-inbox me-1"></i> Review Requests (<c:out value="${pendingRequests}"/>)
                </a>
            </div>
        </div>

        <!-- Real Database Stat Cards -->
        <div class="row g-3 mb-4">
            <div class="col-sm-6 col-xl-3">
                <div class="stat-card">
                    <div class="stat-icon bg-warning-subtle text-warning">
                        <i class="bi bi-inbox"></i>
                    </div>
                    <div>
                        <div class="stat-value"><c:out value="${pendingRequests}"/></div>
                        <div class="stat-label">Pending Requests</div>
                    </div>
                </div>
            </div>

            <div class="col-sm-6 col-xl-3">
                <div class="stat-card">
                    <div class="stat-icon bg-primary-subtle text-primary">
                        <i class="bi bi-calendar-event"></i>
                    </div>
                    <div>
                        <div class="stat-value"><c:out value="${upcomingAppointments}"/></div>
                        <div class="stat-label">Upcoming Sessions</div>
                    </div>
                </div>
            </div>

            <div class="col-sm-6 col-xl-3">
                <div class="stat-card">
                    <div class="stat-icon bg-success-subtle text-success">
                        <i class="bi bi-check2-circle"></i>
                    </div>
                    <div>
                        <div class="stat-value"><c:out value="${completedAppointments}"/></div>
                        <div class="stat-label">Completed Sessions</div>
                    </div>
                </div>
            </div>

            <div class="col-sm-6 col-xl-3">
                <div class="stat-card">
                    <div class="stat-icon bg-info-subtle text-info">
                        <i class="bi bi-bell"></i>
                    </div>
                    <div>
                        <div class="stat-value"><c:out value="${unreadNotifications}"/></div>
                        <div class="stat-label">Notifications</div>
                    </div>
                </div>
            </div>
        </div>

        <div class="row g-4">
            <!-- Pending Requests Quick Review -->
            <div class="col-lg-7">
                <div class="card card-custom p-4 bg-white mb-4">
                    <div class="d-flex justify-content-between align-items-center mb-3">
                        <h5 class="fw-bold mb-0"><i class="bi bi-hourglass text-warning me-2"></i>Pending Session Requests</h5>
                        <a href="${pageContext.request.contextPath}/counselor/requests" class="btn btn-outline-primary btn-sm">
                            Manage All
                        </a>
                    </div>

                    <c:choose>
                        <c:when test="${not empty pendingList}">
                            <div class="d-flex flex-column gap-3">
                                <c:forEach var="req" items="${pendingList}">
                                    <div class="p-3 bg-light rounded-3 border">
                                        <div class="d-flex justify-content-between align-items-start mb-2">
                                            <div>
                                                <h6 class="fw-bold text-dark mb-1">
                                                    <i class="bi bi-person me-1 text-primary"></i><c:out value="${req.memberName}"/>
                                                </h6>
                                                <small class="text-muted">
                                                    <i class="bi bi-calendar-event me-1"></i><c:out value="${req.appointmentDate}"/> at <c:out value="${req.appointmentTime}"/>
                                                    &bull; <span class="badge ${req.counselingType == 'ONLINE' ? 'badge-online' : 'badge-inperson'}"><c:out value="${req.counselingType}"/></span>
                                                </small>
                                            </div>
                                            <span class="badge badge-status badge-pending">PENDING</span>
                                        </div>
                                        <p class="text-secondary small mb-3">
                                            <em>"<c:out value="${req.reason}"/>"</em>
                                        </p>
                                        <div class="d-flex gap-2">
                                            <form action="${pageContext.request.contextPath}/counselor/request-action" method="post" class="d-inline">
                                                <input type="hidden" name="appointmentId" value="${req.appointmentId}">
                                                <input type="hidden" name="action" value="APPROVE">
                                                <button type="submit" class="btn btn-success btn-sm">
                                                    <i class="bi bi-check-lg me-1"></i> Accept Request
                                                </button>
                                            </form>
                                            <a href="${pageContext.request.contextPath}/counselor/appointment-detail?id=${req.appointmentId}" class="btn btn-outline-secondary btn-sm">
                                                Review Details
                                            </a>
                                        </div>
                                    </div>
                                </c:forEach>
                            </div>
                        </c:when>
                        <c:otherwise>
                            <p class="text-muted small mb-0 py-3 text-center">No pending counseling requests currently waiting for your review.</p>
                        </c:otherwise>
                    </c:choose>
                </div>

                <!-- Upcoming Appointments -->
                <div class="card card-custom p-4 bg-white">
                    <div class="d-flex justify-content-between align-items-center mb-3">
                        <h5 class="fw-bold mb-0"><i class="bi bi-calendar-check text-primary me-2"></i>Approved Upcoming Sessions</h5>
                        <a href="${pageContext.request.contextPath}/counselor/appointments" class="btn btn-outline-primary btn-sm">
                            View Calendar
                        </a>
                    </div>

                    <c:choose>
                        <c:when test="${not empty upcomingList}">
                            <div class="table-responsive">
                                <table class="table table-hover align-middle mb-0">
                                    <thead class="table-light">
                                        <tr>
                                            <th style="width: 50px;">S.No</th>
                                            <th>Member</th>
                                            <th>Date &amp; Time</th>
                                            <th>Format</th>
                                            <th class="text-end">Action</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <c:forEach var="u" items="${upcomingList}" varStatus="status">
                                            <tr>
                                                <td class="fw-semibold text-secondary"><c:out value="${status.count}"/></td>
                                                <td class="fw-semibold"><c:out value="${u.memberName}"/></td>
                                                <td><c:out value="${u.appointmentDate}"/> (<c:out value="${u.appointmentTime}"/>)</td>
                                                <td><span class="badge ${u.counselingType == 'ONLINE' ? 'badge-online' : 'badge-inperson'}"><c:out value="${u.counselingType}"/></span></td>
                                                <td class="text-end">
                                                    <a href="${pageContext.request.contextPath}/counselor/appointment-detail?id=${u.appointmentId}" class="btn btn-sm btn-outline-primary">
                                                        Manage
                                                    </a>
                                                </td>
                                            </tr>
                                        </c:forEach>
                                    </tbody>
                                </table>
                            </div>
                        </c:when>
                        <c:otherwise>
                            <p class="text-muted small mb-0 py-3 text-center">No upcoming sessions scheduled right now.</p>
                        </c:otherwise>
                    </c:choose>
                </div>
            </div>

            <!-- Availability & Notifications Sidebar -->
            <div class="col-lg-5">
                <!-- My Availability Summary -->
                <div class="card card-custom p-4 bg-white mb-4">
                    <div class="d-flex justify-content-between align-items-center mb-3">
                        <h5 class="fw-bold mb-0"><i class="bi bi-clock text-info me-2"></i>Weekly Schedule</h5>
                        <a href="${pageContext.request.contextPath}/counselor/availability" class="btn btn-outline-primary btn-sm">
                            Edit Slots
                        </a>
                    </div>
                    <c:choose>
                        <c:when test="${not empty availabilityList}">
                            <div class="d-flex flex-column gap-2">
                                <c:forEach var="slot" items="${availabilityList}">
                                    <div class="d-flex justify-content-between p-2 bg-light rounded small">
                                        <strong class="text-dark"><c:out value="${slot.dayOfWeek}"/></strong>
                                        <span class="text-secondary"><c:out value="${slot.startTime}"/> - <c:out value="${slot.endTime}"/> (<c:out value="${slot.sessionDurationMinutes}"/>m)</span>
                                    </div>
                                </c:forEach>
                            </div>
                        </c:when>
                        <c:otherwise>
                            <div class="text-center py-3">
                                <p class="text-muted small mb-2">No availability slots set yet.</p>
                                <a href="${pageContext.request.contextPath}/counselor/availability" class="btn btn-sm btn-outline-primary">
                                    <i class="bi bi-plus-circle me-1"></i> Set Available Days &amp; Hours
                                </a>
                            </div>
                        </c:otherwise>
                    </c:choose>
                </div>

                <!-- Notifications -->
                <div class="card card-custom p-4 bg-white">
                    <h5 class="fw-bold mb-3"><i class="bi bi-bell text-warning me-2"></i>Recent Notifications</h5>
                    <c:choose>
                        <c:when test="${not empty notifications}">
                            <div class="d-flex flex-column gap-2">
                                <c:forEach var="n" items="${notifications}">
                                    <div class="p-2 rounded border small ${n.read ? 'bg-light' : 'bg-primary-subtle border-primary-subtle'}">
                                        <div class="fw-bold text-dark"><c:out value="${n.title}"/></div>
                                        <div class="text-secondary"><c:out value="${n.message}"/></div>
                                    </div>
                                </c:forEach>
                            </div>
                        </c:when>
                        <c:otherwise>
                            <p class="text-muted small mb-0">No notifications.</p>
                        </c:otherwise>
                    </c:choose>
                </div>
            </div>
        </div>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
