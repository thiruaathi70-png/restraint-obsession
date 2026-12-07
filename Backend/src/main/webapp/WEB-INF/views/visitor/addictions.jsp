<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="Addiction Types - Restraint Obsession" />
</jsp:include>

<div class="py-5 bg-light border-bottom">
    <div class="container text-center">
        <span class="badge bg-secondary-subtle text-secondary fw-bold px-3 py-2 rounded-pill text-uppercase">Education</span>
        <h1 class="fw-bold mt-2 mb-2">Understand Addiction Types</h1>
        <p class="text-muted lead mx-auto" style="max-width: 650px;">
            Explore common substance-related and behavioral addictions, recognize early warning signs, and learn evidence-informed coping and prevention measures.
        </p>
    </div>
</div>

<div class="container py-5">
    <c:choose>
        <c:when test="${not empty addictions}">
            <div class="row g-4">
                <c:forEach var="item" items="${addictions}">
                    <div class="col-lg-4 col-md-6">
                        <div class="card card-custom h-100 p-4 d-flex flex-column">
                            <div class="d-flex align-items-center gap-3 mb-3">
                                <div class="card-icon-wrapper mb-0">
                                    <i class="bi bi-shield-exclamation"></i>
                                </div>
                                <h5 class="fw-bold mb-0 text-dark"><c:out value="${item.addictionName}"/></h5>
                            </div>
                            <p class="text-secondary small flex-grow-1">
                                <c:out value="${item.shortDescription}"/>
                            </p>
                            <div class="mt-4 pt-3 border-top">
                                <a href="${pageContext.request.contextPath}/addiction-detail?id=${item.addictionId}" 
                                   class="btn btn-outline-primary btn-sm w-100">
                                    <i class="bi bi-info-circle me-1"></i> Learn More &amp; Symptoms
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
                    <i class="bi bi-journal-x"></i>
                </div>
                <h4 class="empty-state-title">No Addiction Categories Configured Yet</h4>
                <p class="empty-state-text">
                    The database does not currently contain active addiction entries. As an administrator, you can configure addiction types through the Admin Dashboard.
                </p>
                <c:if test="${sessionScope.LOGGED_IN_USER.admin}">
                    <a href="${pageContext.request.contextPath}/admin/addiction-form" class="btn btn-primary btn-sm">
                        <i class="bi bi-plus-circle me-1"></i> Add Addiction Type
                    </a>
                </c:if>
            </div>
        </c:otherwise>
    </c:choose>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
