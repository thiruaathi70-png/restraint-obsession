<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="Counseling Requests - Restraint Obsession" />
</jsp:include>

<div class="dashboard-container">
    <jsp:include page="/WEB-INF/views/common/sidebar.jsp" />

    <div class="dashboard-main">
        <div class="d-flex align-items-center justify-content-between mb-4">
            <div>
                <h2 class="fw-bold mb-1">Incoming Counseling Requests</h2>
                <p class="text-muted mb-0">Review pending member appointment requests, accept appointments, and issue meeting links.</p>
            </div>
            <a href="${pageContext.request.contextPath}/counselor/dashboard" class="btn btn-outline-secondary btn-sm">
                <i class="bi bi-arrow-left me-1"></i> Dashboard
            </a>
        </div>

        <c:choose>
            <c:when test="${not empty requests}">
                <div class="row g-4">
                    <c:forEach var="req" items="${requests}">
                        <div class="col-lg-6">
                            <div class="card card-custom p-4 bg-white border-warning-subtle h-100 d-flex flex-column">
                                <div class="d-flex justify-content-between align-items-start mb-3">
                                    <div>
                                        <span class="badge badge-status badge-pending mb-1">PENDING REVIEW</span>
                                        <h5 class="fw-bold mb-0 text-dark">
                                            <i class="bi bi-person-circle text-primary me-1"></i>
                                            <c:out value="${req.memberName}"/>
                                        </h5>
                                        <small class="text-muted"><c:out value="${req.memberEmail}"/> &bull; <c:out value="${req.memberPhone}"/></small>
                                    </div>
                                    <span class="badge ${req.counselingType == 'ONLINE' ? 'badge-online' : 'badge-inperson'}">
                                        <c:out value="${req.counselingType}"/>
                                    </span>
                                </div>

                                <div class="p-3 bg-light rounded-3 border mb-3 small">
                                    <div class="row g-2">
                                        <div class="col-6">
                                            <strong class="d-block text-muted">Requested Date:</strong>
                                            <span class="fw-bold text-dark"><c:out value="${req.appointmentDate}"/></span>
                                        </div>
                                        <div class="col-6">
                                            <strong class="d-block text-muted">Requested Time:</strong>
                                            <span class="fw-bold text-dark"><c:out value="${req.appointmentTime}"/></span>
                                        </div>
                                    </div>
                                </div>

                                <div class="mb-4 flex-grow-1">
                                    <strong class="d-block small text-muted mb-1">Member's Stated Reason / Symptoms:</strong>
                                    <div class="p-3 bg-light rounded border text-secondary small">
                                        <em>"<c:out value="${req.reason}"/>"</em>
                                    </div>
                                </div>

                                <!-- Action Form -->
                                <div class="pt-3 border-top">
                                    <!-- Accept Accordion / Collapse -->
                                    <button class="btn btn-success btn-sm me-2" type="button" data-bs-toggle="collapse" 
                                            data-bs-target="#acceptForm-${req.appointmentId}">
                                        <i class="bi bi-check-circle me-1"></i> Accept &amp; Schedule
                                    </button>
                                    <button class="btn btn-outline-danger btn-sm" type="button" data-bs-toggle="collapse" 
                                            data-bs-target="#rejectForm-${req.appointmentId}">
                                        <i class="bi bi-x-circle me-1"></i> Decline
                                    </button>
                                    <a href="${pageContext.request.contextPath}/counselor/appointment-detail?id=${req.appointmentId}" 
                                       class="btn btn-outline-secondary btn-sm float-end">
                                        View Full
                                    </a>

                                    <!-- Accept Form Collapse -->
                                    <div class="collapse mt-3" id="acceptForm-${req.appointmentId}">
                                        <div class="p-3 bg-light rounded border">
                                            <h6 class="fw-bold text-success mb-2">Accept Appointment</h6>
                                            <form action="${pageContext.request.contextPath}/counselor/request-action" method="post">
                                                <input type="hidden" name="appointmentId" value="${req.appointmentId}">
                                                <input type="hidden" name="action" value="APPROVE">

                                                <c:if test="${req.counselingType == 'ONLINE'}">
                                                    <div class="mb-2">
                                                        <label class="form-label small fw-semibold">Video / Meeting Link (Google Meet, Zoom, etc.):</label>
                                                        <input type="url" name="meetingLink" class="form-control form-control-sm" 
                                                               placeholder="https://meet.google.com/..." required>
                                                    </div>
                                                </c:if>

                                                <div class="mb-3">
                                                    <label class="form-label small fw-semibold">Preparation Notes for Member (Optional):</label>
                                                    <input type="text" name="counselorNotes" class="form-control form-control-sm" 
                                                           placeholder="e.g. Please join 5 mins before session">
                                                </div>

                                                <button type="submit" class="btn btn-success btn-sm">Confirm Approval</button>
                                            </form>
                                        </div>
                                    </div>

                                    <!-- Decline Form Collapse -->
                                    <div class="collapse mt-3" id="rejectForm-${req.appointmentId}">
                                        <div class="p-3 bg-light rounded border">
                                            <h6 class="fw-bold text-danger mb-2">Decline Appointment</h6>
                                            <form action="${pageContext.request.contextPath}/counselor/request-action" method="post">
                                                <input type="hidden" name="appointmentId" value="${req.appointmentId}">
                                                <input type="hidden" name="action" value="REJECT">

                                                <div class="mb-3">
                                                    <label class="form-label small fw-semibold">Reason for Declining:</label>
                                                    <input type="text" name="counselorNotes" class="form-control form-control-sm" 
                                                           placeholder="e.g. Schedule conflict, please reschedule..." required>
                                                </div>

                                                <button type="submit" class="btn btn-danger btn-sm">Confirm Rejection</button>
                                            </form>
                                        </div>
                                    </div>
                                </div>
                            </div>
                        </div>
                    </c:forEach>
                </div>
            </c:when>
            <c:otherwise>
                <div class="empty-state">
                    <div class="empty-state-icon">
                        <i class="bi bi-inbox"></i>
                    </div>
                    <h4 class="empty-state-title">No Pending Requests</h4>
                    <p class="empty-state-text">You have reviewed all incoming appointment requests. Check back later or review your upcoming sessions.</p>
                    <a href="${pageContext.request.contextPath}/counselor/appointments" class="btn btn-outline-primary btn-sm">
                        View Scheduled Appointments
                    </a>
                </div>
            </c:otherwise>
        </c:choose>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
