<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="Connected Members - Restraint Obsession" />
</jsp:include>

<div class="dashboard-container">
    <jsp:include page="/WEB-INF/views/common/sidebar.jsp" />

    <div class="dashboard-main">
        <div class="d-flex align-items-center justify-content-between mb-4">
            <div>
                <h2 class="fw-bold mb-1">My Connected Members</h2>
                <p class="text-muted mb-0">Members who have scheduled or completed counseling consultations with you.</p>
            </div>
        </div>

        <c:choose>
            <c:when test="${not empty connectedMembers}">
                <div class="row g-4">
                    <c:forEach var="m" items="${connectedMembers}">
                        <div class="col-md-6 col-lg-4">
                            <div class="card card-custom p-4 bg-white h-100">
                                <div class="d-flex align-items-center gap-3 mb-3">
                                    <div class="rounded-circle bg-primary-subtle text-primary d-flex align-items-center justify-content-center" style="width: 48px; height: 48px; font-weight: bold; font-size: 1.25rem;">
                                        <c:out value="${m.memberName.substring(0, 1).toUpperCase()}"/>
                                    </div>
                                    <div>
                                        <h5 class="fw-bold mb-0 text-dark"><c:out value="${m.memberName}"/></h5>
                                        <small class="text-muted"><c:out value="${m.memberEmail}"/></small>
                                    </div>
                                </div>
                                <div class="p-3 bg-light rounded-3 small border mb-3">
                                    <div class="mb-1"><strong>Phone:</strong> <c:out value="${m.memberPhone != null ? m.memberPhone : 'Not provided'}"/></div>
                                    <div><strong>Latest Session Date:</strong> <c:out value="${m.appointmentDate}"/></div>
                                </div>
                                <a href="${pageContext.request.contextPath}/counselor/appointment-detail?id=${m.appointmentId}" 
                                   class="btn btn-outline-primary btn-sm w-100 mt-auto">
                                    View Session History
                                </a>
                            </div>
                        </div>
                    </c:forEach>
                </div>
            </c:when>
            <c:otherwise>
                <div class="empty-state">
                    <div class="empty-state-icon">
                        <i class="bi bi-people"></i>
                    </div>
                    <h4 class="empty-state-title">No Connected Members Yet</h4>
                    <p class="empty-state-text">
                        Members who book appointments with you will automatically appear here.
                    </p>
                </div>
            </c:otherwise>
        </c:choose>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
