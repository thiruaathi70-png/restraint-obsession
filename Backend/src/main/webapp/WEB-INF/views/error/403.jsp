<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="Access Forbidden - Restraint Obsession" />
</jsp:include>

<div class="container py-5 my-5 text-center">
    <div class="empty-state">
        <div class="empty-state-icon text-danger">
            <i class="bi bi-shield-lock"></i>
        </div>
        <h1 class="display-4 fw-bold text-dark">403</h1>
        <h3 class="empty-state-title">Access Denied</h3>
        <p class="empty-state-text text-secondary mb-4">
            You do not have permission to view or access this portal page.
            <c:if test="${not empty sessionScope.loggedInUserRole || not empty sessionScope.userRole}">
                <br>Your active account is signed in with <strong><c:out value="${not empty sessionScope.loggedInUserRole ? sessionScope.loggedInUserRole : sessionScope.userRole}"/></strong> privileges.
            </c:if>
        </p>
        <div class="mt-4 d-flex justify-content-center gap-2 flex-wrap">
            <c:choose>
                <c:when test="${sessionScope.loggedInUserRole == 'MEMBER' || sessionScope.userRole == 'MEMBER'}">
                    <a href="${pageContext.request.contextPath}/member/dashboard.html" class="btn btn-success px-4">
                        <i class="bi bi-speedometer2 me-1"></i> Return to Member Dashboard
                    </a>
                </c:when>
                <c:when test="${sessionScope.loggedInUserRole == 'COUNSELOR' || sessionScope.userRole == 'COUNSELOR'}">
                    <a href="${pageContext.request.contextPath}/counselor/dashboard.html" class="btn btn-success px-4">
                        <i class="bi bi-speedometer2 me-1"></i> Return to Counselor Dashboard
                    </a>
                </c:when>
                <c:when test="${sessionScope.loggedInUserRole == 'ADMIN' || sessionScope.userRole == 'ADMIN'}">
                    <a href="${pageContext.request.contextPath}/admin/dashboard.html" class="btn btn-success px-4">
                        <i class="bi bi-speedometer2 me-1"></i> Return to Admin Dashboard
                    </a>
                </c:when>
                <c:otherwise>
                    <a href="${pageContext.request.contextPath}/login.html" class="btn btn-success px-4">
                        <i class="bi bi-box-arrow-in-right me-1"></i> Sign In to Portal
                    </a>
                </c:otherwise>
            </c:choose>
            <a href="${pageContext.request.contextPath}/home" class="btn btn-outline-secondary px-4">
                <i class="bi bi-house me-1"></i> Public Home
            </a>
        </div>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
