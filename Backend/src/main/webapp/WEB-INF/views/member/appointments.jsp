<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="My Appointments - Restraint Obsession" />
</jsp:include>

<div class="dashboard-container">
    <jsp:include page="/WEB-INF/views/common/sidebar.jsp" />

    <div class="dashboard-main">
        <div class="d-flex flex-wrap justify-content-between align-items-center mb-4 gap-3">
            <div>
                <h2 class="fw-bold mb-1">My Counseling Appointments</h2>
                <p class="text-muted mb-0">Track your past sessions, upcoming appointments, and pending consultation requests.</p>
            </div>
            <div>
                <a href="${pageContext.request.contextPath}/member/request-counseling" class="btn btn-primary">
                    <i class="bi bi-calendar-plus me-1"></i> Request New Session
                </a>
            </div>
        </div>

        <c:choose>
            <c:when test="${not empty appointments}">
                <div class="card card-custom bg-white">
                    <div class="table-responsive">
                        <table class="table table-hover align-middle mb-0">
                            <thead class="table-light">
                                <tr>
                                    <th style="width: 50px;">S.No</th>
                                    <th>#ID</th>
                                    <th>Date &amp; Time</th>
                                    <th>Counselor</th>
                                    <th>Type</th>
                                    <th>Reason</th>
                                    <th>Status</th>
                                    <th>Meeting Link</th>
                                    <th class="text-end">Actions</th>
                                </tr>
                            </thead>
                            <tbody>
                                <c:forEach var="appt" items="${appointments}" varStatus="status">
                                    <tr>
                                        <td class="fw-semibold text-secondary"><c:out value="${status.count}"/></td>
                                        <td class="text-muted fw-bold">#<c:out value="${appt.appointmentId}"/></td>
                                        <td>
                                            <div class="fw-bold text-dark"><c:out value="${appt.appointmentDate}"/></div>
                                            <small class="text-muted"><c:out value="${appt.appointmentTime}"/></small>
                                        </td>
                                        <td>
                                            <div class="fw-bold"><c:out value="${appt.counselorName != null ? appt.counselorName : 'Unassigned'}"/></div>
                                            <small class="text-muted"><c:out value="${appt.counselorSpecialization}"/></small>
                                        </td>
                                        <td>
                                            <span class="badge ${appt.counselingType == 'ONLINE' ? 'badge-online' : 'badge-inperson'}">
                                                <c:out value="${appt.counselingType}"/>
                                            </span>
                                        </td>
                                        <td style="max-width: 220px;">
                                            <span class="text-truncate d-block small" title="<c:out value='${appt.reason}'/>">
                                                <c:out value="${appt.reason}"/>
                                            </span>
                                        </td>
                                        <td>
                                            <span class="badge badge-status badge-${appt.status.toLowerCase()}">
                                                <c:out value="${appt.status}"/>
                                            </span>
                                        </td>
                                        <td>
                                            <c:choose>
                                                <c:when test="${not empty appt.meetingLink && appt.approved}">
                                                    <a href="${appt.meetingLink}" target="_blank" rel="noopener noreferrer" class="btn btn-sm btn-outline-success">
                                                        <i class="bi bi-camera-video me-1"></i> Join Meeting
                                                    </a>
                                                </c:when>
                                                <c:when test="${appt.inPerson}">
                                                    <span class="badge bg-light text-dark border">In-Person Consultation</span>
                                                </c:when>
                                                <c:otherwise>
                                                    <span class="text-muted small">Pending approval</span>
                                                </c:otherwise>
                                            </c:choose>
                                        </td>
                                        <td class="text-end">
                                            <div class="d-flex justify-content-end gap-1">
                                                <a href="${pageContext.request.contextPath}/member/appointment-detail?id=${appt.appointmentId}" 
                                                   class="btn btn-sm btn-outline-primary">
                                                    View
                                                </a>
                                                <c:if test="${appt.pending || appt.approved}">
                                                    <form action="${pageContext.request.contextPath}/member/cancel-appointment" method="post" class="d-inline">
                                                        <input type="hidden" name="appointmentId" value="${appt.appointmentId}">
                                                        <button type="submit" class="btn btn-sm btn-outline-danger" 
                                                                data-confirm="Are you sure you want to cancel this appointment?">
                                                            Cancel
                                                        </button>
                                                    </form>
                                                </c:if>
                                            </div>
                                        </td>
                                    </tr>
                                </c:forEach>
                            </tbody>
                        </table>
                    </div>
                </div>
            </c:when>
            <c:otherwise>
                <div class="empty-state">
                    <div class="empty-state-icon">
                        <i class="bi bi-calendar2-x"></i>
                    </div>
                    <h4 class="empty-state-title">No Appointments Yet</h4>
                    <p class="empty-state-text">
                        You have not requested any counseling appointments. Start by scheduling a session with an accredited counselor.
                    </p>
                    <a href="${pageContext.request.contextPath}/member/request-counseling" class="btn btn-primary">
                        <i class="bi bi-calendar-plus me-1"></i> Request Counseling
                    </a>
                </div>
            </c:otherwise>
        </c:choose>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
