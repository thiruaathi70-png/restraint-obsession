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
                <p class="text-muted mb-0">Overview of all assigned sessions, active appointments, and completed clinical meetings.</p>
            </div>
            <!-- Filter Dropdown -->
            <div>
                <form action="${pageContext.request.contextPath}/counselor/appointments" method="get" class="d-flex gap-2">
                    <select name="status" class="form-select form-select-sm" onchange="this.form.submit()">
                        <option value="ALL" ${selectedStatus == 'ALL' || selectedStatus == null ? 'selected' : ''}>All Statuses</option>
                        <option value="APPROVED" ${selectedStatus == 'APPROVED' ? 'selected' : ''}>Approved &amp; Scheduled</option>
                        <option value="PENDING" ${selectedStatus == 'PENDING' ? 'selected' : ''}>Pending</option>
                        <option value="COMPLETED" ${selectedStatus == 'COMPLETED' ? 'selected' : ''}>Completed</option>
                        <option value="CANCELLED" ${selectedStatus == 'CANCELLED' ? 'selected' : ''}>Cancelled</option>
                    </select>
                </form>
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
                                    <th>Member Name</th>
                                    <th>Date &amp; Time</th>
                                    <th>Format</th>
                                    <th>Status</th>
                                    <th>Meeting Link</th>
                                    <th class="text-end">Actions</th>
                                </tr>
                            </thead>
                            <tbody>
                                <c:forEach var="a" items="${appointments}" varStatus="status">
                                    <tr>
                                        <td class="fw-semibold text-secondary"><c:out value="${status.count}"/></td>
                                        <td class="fw-bold text-muted">#<c:out value="${a.appointmentId}"/></td>
                                        <td>
                                            <div class="fw-bold text-dark"><c:out value="${a.memberName}"/></div>
                                            <small class="text-muted"><c:out value="${a.memberEmail}"/></small>
                                        </td>
                                        <td>
                                            <div class="fw-semibold"><c:out value="${a.appointmentDate}"/></div>
                                            <small class="text-muted"><c:out value="${a.appointmentTime}"/></small>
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
                                        <td>
                                            <c:choose>
                                                <c:when test="${not empty a.meetingLink}">
                                                    <a href="${a.meetingLink}" target="_blank" rel="noopener noreferrer" class="btn btn-sm btn-outline-success">
                                                        <i class="bi bi-camera-video me-1"></i> Open Link
                                                    </a>
                                                </c:when>
                                                <c:otherwise>
                                                    <span class="text-muted small">None</span>
                                                </c:otherwise>
                                            </c:choose>
                                        </td>
                                        <td class="text-end">
                                            <div class="d-flex justify-content-end gap-1">
                                                <a href="${pageContext.request.contextPath}/counselor/appointment-detail?id=${a.appointmentId}" 
                                                   class="btn btn-sm btn-outline-primary">
                                                    Manage
                                                </a>
                                                <c:if test="${a.approved}">
                                                    <form action="${pageContext.request.contextPath}/counselor/complete-appointment" method="post" class="d-inline">
                                                        <input type="hidden" name="appointmentId" value="${a.appointmentId}">
                                                        <button type="submit" class="btn btn-sm btn-outline-success" 
                                                                data-confirm="Mark session as completed and proceed to record summary?">
                                                            <i class="bi bi-check-lg"></i> Complete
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
                        <i class="bi bi-calendar-x"></i>
                    </div>
                    <h4 class="empty-state-title">No Appointments Found</h4>
                    <p class="empty-state-text">No counseling sessions match your current filter.</p>
                </div>
            </c:otherwise>
        </c:choose>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
