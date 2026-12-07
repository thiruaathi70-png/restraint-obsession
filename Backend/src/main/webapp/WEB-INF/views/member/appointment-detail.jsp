<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="Appointment #${appointment.appointmentId} - Restraint Obsession" />
</jsp:include>

<div class="dashboard-container">
    <jsp:include page="/WEB-INF/views/common/sidebar.jsp" />

    <div class="dashboard-main">
        <div class="d-flex align-items-center justify-content-between mb-4">
            <div>
                <a href="${pageContext.request.contextPath}/member/appointments" class="btn btn-outline-secondary btn-sm mb-2">
                    <i class="bi bi-arrow-left me-1"></i> Back to Appointments
                </a>
                <h2 class="fw-bold mb-0">Appointment #<c:out value="${appointment.appointmentId}"/></h2>
            </div>
            <div>
                <span class="badge badge-status badge-${appointment.status.toLowerCase()} fs-6 px-3 py-2">
                    <c:out value="${appointment.status}"/>
                </span>
            </div>
        </div>

        <div class="row g-4">
            <!-- Appointment Details -->
            <div class="col-lg-7">
                <div class="card card-custom p-4 bg-white mb-4">
                    <h5 class="fw-bold mb-3 text-primary"><i class="bi bi-info-circle me-2"></i>Session Details</h5>

                    <div class="row g-3 mb-3">
                        <div class="col-sm-6">
                            <small class="text-muted d-block">Scheduled Date:</small>
                            <span class="fw-bold fs-6"><c:out value="${appointment.appointmentDate}"/></span>
                        </div>
                        <div class="col-sm-6">
                            <small class="text-muted d-block">Scheduled Time:</small>
                            <span class="fw-bold fs-6"><c:out value="${appointment.appointmentTime}"/></span>
                        </div>
                        <div class="col-sm-6">
                            <small class="text-muted d-block">Consultation Format:</small>
                            <span class="badge ${appointment.counselingType == 'ONLINE' ? 'badge-online' : 'badge-inperson'}">
                                <c:out value="${appointment.counselingType}"/>
                            </span>
                        </div>
                        <div class="col-sm-6">
                            <small class="text-muted d-block">Counselor Assigned:</small>
                            <span class="fw-bold text-dark"><c:out value="${appointment.counselorName != null ? appointment.counselorName : 'Unassigned'}"/></span>
                            <small class="text-muted d-block"><c:out value="${appointment.counselorSpecialization}"/></small>
                        </div>
                    </div>

                    <div class="mb-3">
                        <small class="text-muted d-block">Reason Stated at Booking:</small>
                        <div class="p-3 bg-light rounded border text-secondary mt-1">
                            <c:out value="${appointment.reason}"/>
                        </div>
                    </div>

                    <c:if test="${not empty appointment.counselorNotes}">
                        <div class="mb-3">
                            <small class="text-muted d-block">Counselor Notes / Instructions:</small>
                            <div class="p-3 bg-light rounded border border-warning-subtle text-secondary mt-1">
                                <c:out value="${appointment.counselorNotes}"/>
                            </div>
                        </div>
                    </c:if>

                    <c:if test="${not empty appointment.meetingLink && appointment.approved}">
                        <div class="p-3 bg-success-subtle rounded border border-success-subtle mt-3 d-flex justify-content-between align-items-center">
                            <div>
                                <strong class="text-success d-block"><i class="bi bi-camera-video-fill me-1"></i> Meeting Link Ready</strong>
                                <small class="text-muted"><c:out value="${appointment.meetingLink}"/></small>
                            </div>
                            <a href="${appointment.meetingLink}" target="_blank" rel="noopener noreferrer" class="btn btn-success btn-sm">
                                Join Session
                            </a>
                        </div>
                    </c:if>
                </div>

                <!-- Session Record / Clinical Summary (Visible if completed) -->
                <c:if test="${record != null}">
                    <div class="card card-custom p-4 bg-white border-primary-subtle mb-4">
                        <h5 class="fw-bold mb-3 text-primary"><i class="bi bi-clipboard2-pulse me-2"></i>Post-Session Summary &amp; Recommendations</h5>

                        <div class="mb-3">
                            <small class="text-muted d-block fw-semibold">Counselor's Session Summary:</small>
                            <div class="p-3 bg-light rounded border text-secondary mt-1" style="white-space: pre-line;">
                                <c:out value="${record.sessionSummary}"/>
                            </div>
                        </div>

                        <c:if test="${not empty record.recommendations}">
                            <div class="mb-3">
                                <small class="text-muted d-block fw-semibold">Action Plan &amp; Recommendations:</small>
                                <div class="p-3 bg-light rounded border text-secondary mt-1" style="white-space: pre-line;">
                                    <c:out value="${record.recommendations}"/>
                                </div>
                            </div>
                        </c:if>

                        <c:if test="${record.followUpRequired}">
                            <div class="alert alert-info py-2 px-3 small mb-0">
                                <i class="bi bi-calendar-event me-1"></i>
                                <strong>Follow-up Scheduled:</strong>
                                <c:out value="${record.followUpDate != null ? record.followUpDate : 'As advised by counselor'}"/>
                            </div>
                        </c:if>
                    </div>
                </c:if>
            </div>

            <!-- Comments / Secure Discussion -->
            <div class="col-lg-5">
                <div class="card card-custom p-4 bg-white h-100 d-flex flex-column">
                    <h5 class="fw-bold mb-3"><i class="bi bi-chat-dots text-primary me-2"></i>Session Messages</h5>
                    <p class="text-muted small mb-3">Communicate securely with your counselor before or after this session.</p>

                    <!-- Comments Thread -->
                    <div class="flex-grow-1 overflow-auto p-2 bg-light rounded border mb-3" style="max-height: 380px;">
                        <c:choose>
                            <c:when test="${not empty comments}">
                                <c:forEach var="c" items="${comments}">
                                    <div class="mb-3 p-2 rounded bg-white border ${c.senderId == sessionScope.LOGGED_IN_USER.userId ? 'border-primary-subtle' : ''}">
                                        <div class="d-flex justify-content-between align-items-center mb-1">
                                            <span class="fw-bold small text-dark">
                                                <c:out value="${c.senderName}"/>
                                                <c:if test="${c.senderRole == 'COUNSELOR'}">
                                                    <span class="badge bg-mint text-white" style="font-size:0.6rem;">Counselor</span>
                                                </c:if>
                                            </span>
                                            <small class="text-muted" style="font-size: 0.7rem;">
                                                <c:out value="${c.createdAt != null ? c.createdAt.toString().substring(0, 16) : ''}"/>
                                            </small>
                                        </div>
                                        <div class="text-secondary small" style="white-space: pre-line;">
                                            <c:out value="${c.commentText}"/>
                                        </div>
                                    </div>
                                </c:forEach>
                            </c:when>
                            <c:otherwise>
                                <div class="text-center text-muted py-4 small">
                                    No messages yet. Send a message below to your counselor.
                                </div>
                            </c:otherwise>
                        </c:choose>
                    </div>

                    <!-- Post Comment Form -->
                    <form action="${pageContext.request.contextPath}/appointment-comment" method="post">
                        <input type="hidden" name="appointmentId" value="${appointment.appointmentId}">
                        <div class="input-group">
                            <input type="text" name="commentText" class="form-control" placeholder="Type a message or question..." required>
                            <button type="submit" class="btn btn-primary">
                                <i class="bi bi-send"></i>
                            </button>
                        </div>
                    </form>
                </div>
            </div>
        </div>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
