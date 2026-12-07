<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="Manage Appointment #${appointment.appointmentId} - Restraint Obsession" />
</jsp:include>

<div class="dashboard-container">
    <jsp:include page="/WEB-INF/views/common/sidebar.jsp" />

    <div class="dashboard-main">
        <div class="d-flex align-items-center justify-content-between mb-4">
            <div>
                <a href="${pageContext.request.contextPath}/counselor/appointments" class="btn btn-outline-secondary btn-sm mb-2">
                    <i class="bi bi-arrow-left me-1"></i> Back to Appointments
                </a>
                <h2 class="fw-bold mb-0">Manage Session #<c:out value="${appointment.appointmentId}"/></h2>
            </div>
            <div class="d-flex align-items-center gap-2">
                <span class="badge badge-status badge-${appointment.status.toLowerCase()} fs-6 px-3 py-2">
                    <c:out value="${appointment.status}"/>
                </span>
                <c:if test="${appointment.approved}">
                    <form action="${pageContext.request.contextPath}/counselor/complete-appointment" method="post" class="d-inline">
                        <input type="hidden" name="appointmentId" value="${appointment.appointmentId}">
                        <button type="submit" class="btn btn-success btn-sm" data-confirm="Mark this session as COMPLETED?">
                            <i class="bi bi-check-circle me-1"></i> Mark as Completed
                        </button>
                    </form>
                </c:if>
            </div>
        </div>

        <div class="row g-4">
            <div class="col-lg-7">
                <!-- Member Details & Session Info -->
                <div class="card card-custom p-4 bg-white mb-4">
                    <h5 class="fw-bold mb-3 text-primary"><i class="bi bi-person-lines-fill me-2"></i>Member &amp; Session Info</h5>

                    <div class="row g-3 mb-3">
                        <div class="col-sm-6">
                            <small class="text-muted d-block">Member Name:</small>
                            <span class="fw-bold fs-6 text-dark"><c:out value="${appointment.memberName}"/></span>
                        </div>
                        <div class="col-sm-6">
                            <small class="text-muted d-block">Member Contact:</small>
                            <span class="small"><c:out value="${appointment.memberEmail}"/></span>
                            <c:if test="${not empty appointment.memberPhone}">
                                <div class="small text-muted"><c:out value="${appointment.memberPhone}"/></div>
                            </c:if>
                        </div>
                        <div class="col-sm-6">
                            <small class="text-muted d-block">Scheduled Date:</small>
                            <span class="fw-bold"><c:out value="${appointment.appointmentDate}"/></span>
                        </div>
                        <div class="col-sm-6">
                            <small class="text-muted d-block">Scheduled Time:</small>
                            <span class="fw-bold"><c:out value="${appointment.appointmentTime}"/></span>
                        </div>
                    </div>

                    <div class="mb-3">
                        <small class="text-muted d-block">Member's Stated Reason / Symptoms:</small>
                        <div class="p-3 bg-light rounded border text-secondary mt-1">
                            <em>"<c:out value="${appointment.reason}"/>"</em>
                        </div>
                    </div>

                    <!-- Meeting Link Update Form -->
                    <div class="p-3 bg-light rounded border mt-3">
                        <h6 class="fw-bold mb-2"><i class="bi bi-link-45deg text-primary me-1"></i>Session Link / Location Details</h6>
                        <form action="${pageContext.request.contextPath}/counselor/update-meeting-link" method="post" class="d-flex gap-2">
                            <input type="hidden" name="appointmentId" value="${appointment.appointmentId}">
                            <input type="url" name="meetingLink" class="form-control form-control-sm" 
                                   value="<c:out value='${appointment.meetingLink}'/>" placeholder="https://meet.google.com/..." required>
                            <button type="submit" class="btn btn-outline-primary btn-sm flex-shrink-0">
                                Save Link
                            </button>
                        </form>
                    </div>
                </div>

                <!-- Session Record Summary Box -->
                <div class="card card-custom p-4 bg-white mb-4">
                    <div class="d-flex justify-content-between align-items-center mb-3">
                        <h5 class="fw-bold mb-0 text-primary"><i class="bi bi-journal-medical me-2"></i>Clinical Session Record</h5>
                        <c:if test="${appointment.completed}">
                            <a href="${pageContext.request.contextPath}/counselor/record-form?appointmentId=${appointment.appointmentId}" 
                               class="btn btn-primary btn-sm">
                                <i class="bi bi-pencil-square me-1"></i> <c:out value="${record != null ? 'Edit Summary' : 'Add Summary'}"/>
                            </a>
                        </c:if>
                    </div>

                    <c:choose>
                        <c:when test="${record != null}">
                            <div class="mb-3">
                                <small class="text-muted d-block fw-semibold">Session Summary:</small>
                                <div class="p-3 bg-light rounded border text-secondary mt-1" style="white-space: pre-line;">
                                    <c:out value="${record.sessionSummary}"/>
                                </div>
                            </div>
                            <c:if test="${not empty record.recommendations}">
                                <div class="mb-3">
                                    <small class="text-muted d-block fw-semibold">Recommendations &amp; Action Plan:</small>
                                    <div class="p-3 bg-light rounded border text-secondary mt-1" style="white-space: pre-line;">
                                        <c:out value="${record.recommendations}"/>
                                    </div>
                                </div>
                            </c:if>
                            <c:if test="${record.followUpRequired}">
                                <div class="alert alert-info py-2 px-3 small mb-0">
                                    <i class="bi bi-calendar-event me-1"></i>
                                    <strong>Follow-up Scheduled:</strong>
                                    <c:out value="${record.followUpDate != null ? record.followUpDate : 'As advised'}"/>
                                </div>
                            </c:if>
                        </c:when>
                        <c:otherwise>
                            <p class="text-muted small mb-0">
                                <c:choose>
                                    <c:when test="${appointment.completed}">
                                        Session has been marked as completed. Click "Add Summary" to document your clinical session notes.
                                    </c:when>
                                    <c:otherwise>
                                        Clinical notes and recommendations can be created once the appointment is marked as COMPLETED.
                                    </c:otherwise>
                                </c:choose>
                            </p>
                        </c:otherwise>
                    </c:choose>
                </div>
            </div>

            <!-- Messages Thread -->
            <div class="col-lg-5">
                <div class="card card-custom p-4 bg-white h-100 d-flex flex-column">
                    <h5 class="fw-bold mb-3"><i class="bi bi-chat-dots text-primary me-2"></i>Direct Session Messages</h5>
                    <p class="text-muted small mb-3">Communicate securely with the member regarding preparation, questions, or follow-ups.</p>

                    <div class="flex-grow-1 overflow-auto p-2 bg-light rounded border mb-3" style="max-height: 380px;">
                        <c:choose>
                            <c:when test="${not empty comments}">
                                <c:forEach var="c" items="${comments}">
                                    <div class="mb-3 p-2 rounded bg-white border ${c.senderId == sessionScope.LOGGED_IN_USER.userId ? 'border-primary-subtle' : ''}">
                                        <div class="d-flex justify-content-between align-items-center mb-1">
                                            <span class="fw-bold small text-dark">
                                                <c:out value="${c.senderName}"/>
                                                <c:if test="${c.senderRole == 'MEMBER'}">
                                                    <span class="badge bg-secondary-subtle text-secondary" style="font-size:0.6rem;">Member</span>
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
                                    No messages yet. Send a message below to the member.
                                </div>
                            </c:otherwise>
                        </c:choose>
                    </div>

                    <form action="${pageContext.request.contextPath}/appointment-comment" method="post">
                        <input type="hidden" name="appointmentId" value="${appointment.appointmentId}">
                        <div class="input-group">
                            <input type="text" name="commentText" class="form-control" placeholder="Type a message to member..." required>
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
