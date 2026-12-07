<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true"%>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="System Error - Restraint Obsession" />
</jsp:include>

<div class="container py-5 my-5 text-center">
    <div class="empty-state">
        <div class="empty-state-icon text-danger">
            <i class="bi bi-cpu"></i>
        </div>
        <h1 class="display-4 fw-bold text-dark">500</h1>
        <h3 class="empty-state-title">Something Went Wrong</h3>
        <p class="empty-state-text">
            An unexpected error occurred while processing your request. Please rest assured our technical team has been notified.
        </p>
        <div class="mt-4">
            <a href="${pageContext.request.contextPath}/home" class="btn btn-primary px-4 me-2">
                <i class="bi bi-house me-1"></i> Return Home
            </a>
            <a href="${pageContext.request.contextPath}/contact" class="btn btn-outline-primary px-4">
                <i class="bi bi-envelope me-1"></i> Contact Support
            </a>
        </div>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
