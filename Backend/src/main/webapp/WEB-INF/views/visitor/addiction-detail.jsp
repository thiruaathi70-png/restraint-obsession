<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="${addiction.addictionName} - Restraint Obsession" />
</jsp:include>

<div class="py-5 bg-light border-bottom">
    <div class="container">
        <a href="${pageContext.request.contextPath}/addictions" class="btn btn-outline-secondary btn-sm mb-3">
            <i class="bi bi-arrow-left me-1"></i> Back to All Addiction Types
        </a>
        <div class="d-flex align-items-center gap-3">
            <div class="card-icon-wrapper mb-0">
                <i class="bi bi-shield-exclamation"></i>
            </div>
            <div>
                <h1 class="fw-bold mb-1"><c:out value="${addiction.addictionName}"/></h1>
                <p class="text-muted lead mb-0"><c:out value="${addiction.shortDescription}"/></p>
            </div>
        </div>
    </div>
</div>

<div class="container py-5">
    <div class="row g-4">
        <!-- Main Content -->
        <div class="col-lg-8">
            <!-- Full Description Card -->
            <div class="card card-custom p-4 mb-4">
                <h4 class="fw-bold text-dark mb-3"><i class="bi bi-book text-primary me-2"></i>Understanding <c:out value="${addiction.addictionName}"/></h4>
                <div class="text-secondary leading-relaxed" style="white-space: pre-line;">
                    <c:out value="${addiction.fullDescription}"/>
                </div>
            </div>

            <!-- Symptoms & Signs -->
            <c:if test="${not empty addiction.symptoms}">
                <div class="card card-custom p-4 mb-4 border-start border-4 border-warning">
                    <h4 class="fw-bold text-dark mb-3"><i class="bi bi-exclamation-triangle text-warning me-2"></i>Common Signs &amp; Symptoms</h4>
                    <div class="text-secondary leading-relaxed" style="white-space: pre-line;">
                        <c:out value="${addiction.symptoms}"/>
                    </div>
                </div>
            </c:if>

            <!-- Causes & Factors -->
            <c:if test="${not empty addiction.causes}">
                <div class="card card-custom p-4 mb-4 border-start border-4 border-info">
                    <h4 class="fw-bold text-dark mb-3"><i class="bi bi-diagram-3 text-info me-2"></i>Contributing Causes &amp; Triggers</h4>
                    <div class="text-secondary leading-relaxed" style="white-space: pre-line;">
                        <c:out value="${addiction.causes}"/>
                    </div>
                </div>
            </c:if>

            <!-- Prevention & Coping Tips -->
            <c:if test="${not empty addiction.preventionTips}">
                <div class="card card-custom p-4 mb-4 border-start border-4 border-success">
                    <h4 class="fw-bold text-dark mb-3"><i class="bi bi-shield-check text-success me-2"></i>Prevention, Restraint &amp; Coping Strategies</h4>
                    <div class="text-secondary leading-relaxed" style="white-space: pre-line;">
                        <c:out value="${addiction.preventionTips}"/>
                    </div>
                </div>
            </c:if>

            <!-- Medical Disclaimer Card -->
            <div class="alert alert-light border p-3 rounded-3 small text-muted">
                <i class="bi bi-info-circle me-1"></i>
                <strong>Note:</strong> This information is prepared for education and general awareness. It is not intended to substitute clinical medical diagnosis or prescription. Always consult certified medical practitioners or addiction psychiatrists for tailored intervention.
            </div>
        </div>

        <!-- Sidebar Actions & Related Articles -->
        <div class="col-lg-4">
            <!-- Counseling Callout Card -->
            <div class="card card-custom p-4 mb-4 text-center" style="background: linear-gradient(135deg, #f0fdf4 0%, #e0f2fe 100%);">
                <div class="card-icon-wrapper card-icon-mint mx-auto">
                    <i class="bi bi-heart-pulse"></i>
                </div>
                <h5 class="fw-bold">Need Guidance?</h5>
                <p class="text-muted small mb-3">
                    Connect privately with accredited counselors who specialize in addiction recovery and psychological restraint.
                </p>
                <c:choose>
                    <c:when test="${not empty sessionScope.LOGGED_IN_USER}">
                        <a href="${pageContext.request.contextPath}/member/request-counseling" class="btn btn-primary w-100">
                            <i class="bi bi-calendar-check me-1"></i> Request Counseling
                        </a>
                    </c:when>
                    <c:otherwise>
                        <a href="${pageContext.request.contextPath}/register" class="btn btn-primary w-100 mb-2">
                            <i class="bi bi-person-plus me-1"></i> Register to Book
                        </a>
                        <a href="${pageContext.request.contextPath}/login" class="btn btn-outline-primary w-100 btn-sm">
                            Existing Member Login
                        </a>
                    </c:otherwise>
                </c:choose>
            </div>

            <!-- Related Awareness Articles -->
            <c:if test="${not empty relatedArticles}">
                <div class="card card-custom p-4 mb-4">
                    <h5 class="fw-bold mb-3"><i class="bi bi-journal-text text-primary me-2"></i>Related Articles</h5>
                    <ul class="list-unstyled mb-0">
                        <c:forEach var="art" items="${relatedArticles}">
                            <li class="mb-3 pb-2 border-bottom">
                                <a href="${pageContext.request.contextPath}/article-detail?id=${art.articleId}" class="fw-bold text-dark d-block">
                                    <c:out value="${art.title}"/>
                                </a>
                                <small class="text-muted"><c:out value="${art.category}"/></small>
                            </li>
                        </c:forEach>
                    </ul>
                </div>
            </c:if>
        </div>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
