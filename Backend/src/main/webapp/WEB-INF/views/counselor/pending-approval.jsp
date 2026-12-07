<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="Application Status - Restraint Obsession" />
</jsp:include>

<div class="container py-5 my-md-4 text-center">
    <div class="row justify-content-center">
        <div class="col-md-8 col-lg-6">
            <div class="card card-custom p-4 p-md-5 bg-white">
                <c:choose>
                    <c:when test="${profile != null && profile.rejected}">
                        <div class="empty-state-icon text-danger mb-3">
                            <i class="bi bi-x-circle"></i>
                        </div>
                        <h3 class="fw-bold text-danger mb-2">Application Not Approved</h3>
                        <p class="text-secondary mb-3">
                            We regret to inform you that your counselor application has not been approved at this time.
                        </p>
                        <c:if test="${not empty profile.rejectionReason}">
                            <div class="alert alert-light border text-start small mb-4">
                                <strong class="d-block text-danger mb-1"><i class="bi bi-info-circle me-1"></i>Reason Provided:</strong>
                                <c:out value="${profile.rejectionReason}"/>
                            </div>
                        </c:if>
                        <p class="text-muted small">
                            If you believe this was in error or you have updated documentation to provide, please contact our administrative support team.
                        </p>
                    </c:when>

                    <c:otherwise>
                        <div class="card-icon-wrapper card-icon-mint mx-auto mb-3" style="width: 4.5rem; height: 4.5rem; font-size: 2.2rem;">
                            <i class="bi bi-hourglass-split text-warning"></i>
                        </div>
                        <span class="badge badge-status badge-pending mb-2">Review In Progress</span>
                        <h3 class="fw-bold mb-2">Application Pending Approval</h3>
                        <p class="text-secondary mb-4 leading-relaxed">
                            Thank you, <strong><c:out value="${sessionScope.LOGGED_IN_USER.fullName}"/></strong>. Your application to join our counselor network is currently under review by our administrative team.
                        </p>

                        <div class="p-3 bg-light rounded-3 text-start small border mb-4">
                            <div class="mb-2"><strong>Specialization:</strong> <c:out value="${profile.specialization}"/></div>
                            <div class="mb-2"><strong>Qualification:</strong> <c:out value="${profile.qualification}"/></div>
                            <div><strong>License / Reg:</strong> <c:out value="${profile.licenseNumber != null ? profile.licenseNumber : 'Not provided'}"/></div>
                        </div>

                        <p class="text-muted small mb-4">
                            Once your credentials are confirmed by an administrator, full access to session scheduling, counseling requests, and member records will be unlocked automatically.
                        </p>
                    </c:otherwise>
                </c:choose>

                <div class="d-flex justify-content-center gap-3">
                    <a href="${pageContext.request.contextPath}/contact" class="btn btn-outline-primary btn-sm px-3">
                        <i class="bi bi-envelope me-1"></i> Contact Administrator
                    </a>
                    <form action="${pageContext.request.contextPath}/logout" method="post" class="d-inline">
                        <button type="submit" class="btn btn-outline-danger btn-sm px-3">
                            <i class="bi bi-box-arrow-right me-1"></i> Sign Out
                        </button>
                    </form>
                </div>
            </div>
        </div>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
