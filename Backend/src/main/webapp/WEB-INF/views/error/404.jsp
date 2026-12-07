<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="Page Not Found - Restraint Obsession" />
</jsp:include>

<div class="container py-5 my-5 text-center">
    <div class="empty-state">
        <div class="empty-state-icon text-warning">
            <i class="bi bi-compass"></i>
        </div>
        <h1 class="display-4 fw-bold text-dark">404</h1>
        <h3 class="empty-state-title">Page Not Found</h3>
        <p class="empty-state-text">
            The page or resource you are looking for may have been moved, renamed, or is temporarily unavailable.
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
