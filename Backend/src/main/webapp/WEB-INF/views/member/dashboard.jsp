<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="Member Dashboard - Restraint Obsession" />
</jsp:include>

<div class="dashboard-container">
    <jsp:include page="/WEB-INF/views/common/sidebar.jsp" />

    <div class="dashboard-main">
        <!-- Top Welcome Header -->
        <div class="d-flex flex-wrap justify-content-between align-items-center mb-4 gap-3">
            <div>
                <h2 class="fw-bold mb-1"><c:out value="${greeting != null ? greeting : 'Hello, ' += (sessionScope.LOGGED_IN_USER != null ? sessionScope.LOGGED_IN_USER.fullName : sessionScope.loggedInUserName)}"/></h2>
                <p class="text-muted mb-0">Welcome to your confidential recovery &amp; wellness portal. Real-time statistics and personalized resources.</p>
            </div>
            <div>
                <a href="${pageContext.request.contextPath}/member/request-counseling" class="btn btn-primary">
                    <i class="bi bi-calendar-plus me-1"></i> Request Counseling
                </a>
            </div>
        </div>

        <!-- Real Database Stat Cards -->
        <div class="row g-3 mb-4">
            <div class="col-sm-6 col-xl-3">
                <div class="stat-card">
                    <div class="stat-icon bg-primary-subtle text-primary">
                        <i class="bi bi-calendar-check"></i>
                    </div>
                    <div>
                        <div class="stat-value"><c:out value="${upcomingAppointments != null ? upcomingAppointments : 0}"/></div>
                        <div class="stat-label">Upcoming Sessions (<c:out value="${totalAppointments != null ? totalAppointments : 0}"/> Total)</div>
                    </div>
                </div>
            </div>

            <div class="col-sm-6 col-xl-3">
                <div class="stat-card">
                    <div class="stat-icon bg-warning-subtle text-warning">
                        <i class="bi bi-hourglass-split"></i>
                    </div>
                    <div>
                        <div class="stat-value"><c:out value="${pendingRequests != null ? pendingRequests : 0}"/></div>
                        <div class="stat-label">Pending Bookings (<c:out value="${totalBookings != null ? totalBookings : 0}"/> Total)</div>
                    </div>
                </div>
            </div>

            <div class="col-sm-6 col-xl-3">
                <div class="stat-card">
                    <div class="stat-icon bg-success-subtle text-success">
                        <i class="bi bi-patch-check"></i>
                    </div>
                    <div>
                        <div class="stat-value"><c:out value="${completedAppointments != null ? completedAppointments : 0}"/></div>
                        <div class="stat-label">Completed Consults</div>
                    </div>
                </div>
            </div>

            <div class="col-sm-6 col-xl-3">
                <div class="stat-card">
                    <div class="stat-icon bg-info-subtle text-info">
                        <i class="bi bi-people"></i>
                    </div>
                    <div>
                        <div class="stat-value"><c:out value="${availableGroups != null ? availableGroups : 0}"/></div>
                        <div class="stat-label">Active Support Groups</div>
                    </div>
                </div>
            </div>
        </div>

        <!-- Next Session Highlight Banner (if scheduled) -->
        <c:if test="${not empty nextSession}">
            <div class="alert alert-success border-success-subtle shadow-sm mb-4 p-3 d-flex flex-wrap align-items-center justify-content-between gap-3">
                <div class="d-flex align-items-center gap-3">
                    <div class="rounded-circle bg-success text-white d-flex align-items-center justify-content-center" style="width: 44px; height: 44px; font-size: 1.25rem;">
                        <i class="bi bi-calendar-event"></i>
                    </div>
                    <div>
                        <strong class="d-block text-dark">Upcoming Consultation: <c:out value="${nextSession.counselorName != null ? nextSession.counselorName : 'Assigned Counselor'}"/></strong>
                        <small class="text-secondary">
                            <i class="bi bi-clock me-1"></i><c:out value="${nextSession.appointmentDate}"/> at <c:out value="${nextSession.appointmentTime}"/>
                            &bull; Format: <c:out value="${nextSession.counselingType}"/>
                        </small>
                    </div>
                </div>
                <div>
                    <a href="${pageContext.request.contextPath}/member/appointment-detail?id=${nextSession.appointmentId}" class="btn btn-sm btn-success rounded-pill px-3">
                        <i class="bi bi-box-arrow-up-right me-1"></i> Session Room
                    </a>
                </div>
            </div>
        </c:if>

        <!-- Shortcuts Banner -->
        <div class="row g-3 mb-4">
            <div class="col-md-3 col-6">
                <a href="${pageContext.request.contextPath}/member/support-groups" class="card card-custom p-3 text-center text-decoration-none">
                    <i class="bi bi-chat-heart text-primary fs-3 mb-2"></i>
                    <h6 class="fw-bold text-dark mb-0">Support Groups</h6>
                    <small class="text-muted">Join peer circles</small>
                </a>
            </div>
            <div class="col-md-3 col-6">
                <a href="${pageContext.request.contextPath}/rehab-centers" class="card card-custom p-3 text-center text-decoration-none">
                    <i class="bi bi-hospital text-success fs-3 mb-2"></i>
                    <h6 class="fw-bold text-dark mb-0">Rehab Centers</h6>
                    <small class="text-muted">Explore clinics</small>
                </a>
            </div>
            <div class="col-md-3 col-6">
                <a href="${pageContext.request.contextPath}/articles" class="card card-custom p-3 text-center text-decoration-none">
                    <i class="bi bi-book text-info fs-3 mb-2"></i>
                    <h6 class="fw-bold text-dark mb-0">Awareness Hub</h6>
                    <small class="text-muted">Read coping guides</small>
                </a>
            </div>
            <div class="col-md-3 col-6">
                <a href="${pageContext.request.contextPath}/member/profile" class="card card-custom p-3 text-center text-decoration-none">
                    <i class="bi bi-person-gear text-secondary fs-3 mb-2"></i>
                    <h6 class="fw-bold text-dark mb-0">My Profile</h6>
                    <small class="text-muted">Update details</small>
                </a>
            </div>
        </div>

        <div class="row g-4">
            <!-- Recent Appointments -->
            <div class="col-lg-8">
                <div class="card card-custom p-4 bg-white h-100">
                    <div class="d-flex justify-content-between align-items-center mb-3">
                        <h5 class="fw-bold mb-0"><i class="bi bi-calendar3 text-primary me-2"></i>My Recent Appointments</h5>
                        <a href="${pageContext.request.contextPath}/member/appointments" class="btn btn-outline-primary btn-sm">
                            View All
                        </a>
                    </div>

                    <c:choose>
                        <c:when test="${not empty recentAppointments}">
                            <div class="table-responsive">
                                <table class="table table-hover align-middle mb-0">
                                    <thead class="table-light">
                                        <tr>
                                            <th style="width: 50px;">S.No</th>
                                            <th>Date &amp; Time</th>
                                            <th>Counselor</th>
                                            <th>Type</th>
                                            <th>Status</th>
                                            <th class="text-end">Action</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <c:forEach var="a" items="${recentAppointments}" varStatus="status">
                                            <tr>
                                                <td class="fw-semibold text-secondary"><c:out value="${status.count}"/></td>
                                                <td>
                                                    <div class="fw-semibold"><c:out value="${a.appointmentDate}"/></div>
                                                    <small class="text-muted"><c:out value="${a.appointmentTime}"/></small>
                                                </td>
                                                <td>
                                                    <div class="fw-semibold"><c:out value="${a.counselorName != null ? a.counselorName : 'Unassigned / Any'}"/></div>
                                                    <small class="text-muted"><c:out value="${a.counselorSpecialization}"/></small>
                                                </td>
                                                <td>
                                                    <span class="badge ${a.counselingType == 'ONLINE' ? 'badge-online' : 'badge-inperson'}">
                                                        <c:out value="${a.counselingType}"/>
                                                    </span>
                                                </td>
                                                <td>
                                                    <span class="badge badge-status badge-${a.status.toLowerCase()}">
                                                        <c:out value="${a.status}"/>
                                                    </span>
                                                </td>
                                                <td class="text-end">
                                                    <a href="${pageContext.request.contextPath}/member/appointment-detail?id=${a.appointmentId}" 
                                                       class="btn btn-outline-secondary btn-sm">
                                                        Details
                                                    </a>
                                                </td>
                                            </tr>
                                        </c:forEach>
                                    </tbody>
                                </table>
                            </div>
                        </c:when>
                        <c:otherwise>
                            <div class="empty-state py-4 my-2">
                                <div class="empty-state-icon text-muted" style="font-size:2.5rem;">
                                    <i class="bi bi-calendar2-x"></i>
                                </div>
                                <h6 class="empty-state-title">No Appointments Yet</h6>
                                <p class="empty-state-text small mb-3">You haven't booked any counseling sessions yet. Take the first step by requesting an appointment.</p>
                                <a href="${pageContext.request.contextPath}/member/request-counseling" class="btn btn-primary btn-sm">
                                    Request Your First Session
                                </a>
                            </div>
                        </c:otherwise>
                    </c:choose>
                </div>

                <!-- Recent Counseling Bookings / Requests -->
                <div class="card card-custom p-4 bg-white mt-4">
                    <div class="d-flex justify-content-between align-items-center mb-3">
                        <h5 class="fw-bold mb-0"><i class="bi bi-send-check text-success me-2"></i>My Counseling Bookings</h5>
                        <a href="${pageContext.request.contextPath}/member/request-counseling" class="btn btn-outline-success btn-sm">
                            New Request
                        </a>
                    </div>

                    <c:choose>
                        <c:when test="${not empty recentBookings}">
                            <div class="table-responsive">
                                <table class="table table-hover align-middle mb-0">
                                    <thead class="table-light">
                                        <tr>
                                            <th style="width: 50px;">S.No</th>
                                            <th>Subject &amp; Preferred Date</th>
                                            <th>Counselor</th>
                                            <th>Status</th>
                                            <th>Response</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <c:forEach var="b" items="${recentBookings}" varStatus="status">
                                            <tr>
                                                <td class="fw-semibold text-secondary"><c:out value="${status.count}"/></td>
                                                <td>
                                                    <div class="fw-semibold text-dark"><c:out value="${b.subject}"/></div>
                                                    <small class="text-muted">
                                                        <i class="bi bi-calendar-event me-1"></i><c:out value="${b.preferredDate != null ? b.preferredDate : 'Flexible'}"/>
                                                    </small>
                                                </td>
                                                <td>
                                                    <div class="small fw-semibold"><c:out value="${b.counselorName != null ? b.counselorName : 'Assigned by Clinic'}"/></div>
                                                </td>
                                                <td>
                                                    <span class="badge ${b.status == 'PENDING' ? 'bg-warning text-dark' : b.status == 'ACCEPTED' ? 'bg-success' : 'bg-secondary'}">
                                                        <c:out value="${b.status}"/>
                                                    </span>
                                                </td>
                                                <td>
                                                    <small class="text-secondary"><c:out value="${b.counselorResponse != null ? b.counselorResponse : 'Pending review'}"/></small>
                                                </td>
                                            </tr>
                                        </c:forEach>
                                    </tbody>
                                </table>
                            </div>
                        </c:when>
                        <c:otherwise>
                            <div class="empty-state py-4 my-2 text-center">
                                <div class="empty-state-icon text-muted" style="font-size:2rem;">
                                    <i class="bi bi-inbox"></i>
                                </div>
                                <h6 class="empty-state-title">No Counseling Bookings Yet</h6>
                                <p class="empty-state-text small mb-2 text-muted">You haven't submitted any counseling intake requests yet.</p>
                            </div>
                        </c:otherwise>
                    </c:choose>
                </div>
            </div>

            <!-- Notifications & Helpline Widget -->
            <div class="col-lg-4">
                <!-- Notifications Card -->
                <div class="card card-custom p-4 bg-white mb-4">
                    <div class="d-flex justify-content-between align-items-center mb-3">
                        <h5 class="fw-bold mb-0"><i class="bi bi-bell text-warning me-2"></i>Notifications</h5>
                        <c:if test="${unreadNotifications > 0}">
                            <span class="badge bg-danger rounded-pill"><c:out value="${unreadNotifications}"/> New</span>
                        </c:if>
                    </div>

                    <c:choose>
                        <c:when test="${not empty recentNotifications}">
                            <div class="d-flex flex-column gap-2">
                                <c:forEach var="n" items="${recentNotifications}">
                                    <div class="p-2 rounded border small ${n.read ? 'bg-light' : 'bg-primary-subtle border-primary-subtle'}">
                                        <div class="fw-bold text-dark"><c:out value="${n.title}"/></div>
                                        <div class="text-secondary"><c:out value="${n.message}"/></div>
                                    </div>
                                </c:forEach>
                            </div>
                            <div class="text-center mt-3 pt-2 border-top">
                                <a href="${pageContext.request.contextPath}/member/notifications" class="small fw-semibold">
                                    View All Notifications <i class="bi bi-arrow-right"></i>
                                </a>
                            </div>
                        </c:when>
                        <c:otherwise>
                            <p class="text-muted small mb-0">No notifications at this time.</p>
                        </c:otherwise>
                    </c:choose>
                </div>

                <!-- Support Reminder -->
                <div class="card card-custom p-4 bg-light border-dashed">
                    <h6 class="fw-bold text-dark mb-2"><i class="bi bi-shield-check text-primary me-2"></i>Recovery Principle</h6>
                    <p class="small text-secondary mb-0 leading-relaxed">
                        <em>"Recovery is not about perfection, it is about progress. Every conscious decision to seek guidance is a victory in itself."</em>
                    </p>
                </div>
            </div>
        </div>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
