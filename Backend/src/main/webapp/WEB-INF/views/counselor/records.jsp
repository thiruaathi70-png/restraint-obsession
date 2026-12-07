<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="Clinical Records - Restraint Obsession" />
</jsp:include>

<div class="dashboard-container">
    <jsp:include page="/WEB-INF/views/common/sidebar.jsp" />

    <div class="dashboard-main">
        <div class="d-flex flex-wrap justify-content-between align-items-center mb-4 gap-3">
            <div>
                <h2 class="fw-bold mb-1">Clinical Session Records</h2>
                <p class="text-muted mb-0">Confidential clinical documentation and therapeutic follow-up plans for completed sessions.</p>
            </div>
        </div>

        <c:choose>
            <c:when test="${not empty records}">
                <div class="row g-4">
                    <c:forEach var="rec" items="${records}">
                        <div class="col-lg-6">
                            <div class="card card-custom p-4 bg-white h-100 d-flex flex-column">
                                <div class="d-flex justify-content-between align-items-start mb-2">
                                    <div>
                                        <h5 class="fw-bold mb-0 text-dark">
                                            <i class="bi bi-person me-1 text-primary"></i>
                                            <c:out value="${rec.memberName}"/>
                                        </h5>
                                        <small class="text-muted">
                                            Session Date: <c:out value="${rec.appointmentDate}"/> &bull; Record #<c:out value="${rec.recordId}"/>
                                        </small>
                                    </div>
                                    <c:if test="${rec.followUpRequired}">
                                        <span class="badge bg-warning-subtle text-warning border">
                                            <i class="bi bi-calendar-event me-1"></i> Follow-up
                                        </span>
                                    </c:if>
                                </div>

                                <div class="mb-3 flex-grow-1">
                                    <strong class="d-block small text-muted mb-1">Session Summary:</strong>
                                    <p class="text-secondary small mb-2" style="white-space: pre-line;">
                                        <c:out value="${rec.sessionSummary}"/>
                                    </p>

                                    <c:if test="${not empty rec.recommendations}">
                                        <strong class="d-block small text-muted mb-1">Recommendations:</strong>
                                        <p class="text-secondary small mb-0" style="white-space: pre-line;">
                                            <c:out value="${rec.recommendations}"/>
                                        </p>
                                    </c:if>
                                </div>

                                <c:if test="${rec.followUpRequired}">
                                    <div class="p-2 bg-light rounded border small mb-3">
                                        <strong>Follow-up Scheduled:</strong>
                                        <c:out value="${rec.followUpDate != null ? rec.followUpDate : 'As advised'}"/>
                                    </div>
                                </c:if>

                                <div class="pt-3 border-top mt-auto d-flex justify-content-between align-items-center">
                                    <small class="text-muted">Logged: <c:out value="${rec.createdAt != null ? rec.createdAt.toString().substring(0, 10) : ''}"/></small>
                                    <a href="${pageContext.request.contextPath}/counselor/record-form?appointmentId=${rec.appointmentId}" 
                                       class="btn btn-outline-primary btn-sm">
                                        <i class="bi bi-pencil-square me-1"></i> Edit Record
                                    </a>
                                </div>
                            </div>
                        </div>
                    </c:forEach>
                </div>
            </c:when>
            <c:otherwise>
                <div class="empty-state">
                    <div class="empty-state-icon">
                        <i class="bi bi-clipboard2-x"></i>
                    </div>
                    <h4 class="empty-state-title">No Session Records Yet</h4>
                    <p class="empty-state-text">
                        Session records are documented after completing appointments. Once an appointment is marked as COMPLETED, you will be able to log session summaries and recovery recommendations here.
                    </p>
                    <a href="${pageContext.request.contextPath}/counselor/appointments" class="btn btn-outline-primary btn-sm">
                        View Scheduled Appointments
                    </a>
                </div>
            </c:otherwise>
        </c:choose>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
