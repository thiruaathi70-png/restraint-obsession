<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="Restraint Obsession - A Step Towards A Healthier You" />
</jsp:include>

<!-- Hero Section -->
<section class="hero-banner">
    <div class="container position-relative">
        <div class="row align-items-center">
            <div class="col-lg-7">
                <span class="hero-tagline">
                    <i class="bi bi-shield-check me-1"></i> A Step Towards A Healthier You
                </span>
                <h1 class="hero-title mb-3">
                    Your Journey Towards A Healthier Life Starts Here.
                </h1>
                <p class="hero-subtitle mb-4">
                    Understand addiction, explore trusted resources, and take your next step towards recovery with support, counseling, and informed awareness.
                </p>
                <div class="d-flex flex-wrap gap-3">
                    <a href="${pageContext.request.contextPath}/addictions" class="btn btn-primary btn-lg">
                        <i class="bi bi-journal-bookmark me-2"></i> Explore Addictions
                    </a>
                    <c:choose>
                        <c:when test="${not empty sessionScope.LOGGED_IN_USER}">
                            <a href="${pageContext.request.contextPath}/member/request-counseling" class="btn btn-outline-primary btn-lg">
                                <i class="bi bi-calendar-check me-2"></i> Request Counseling
                            </a>
                        </c:when>
                        <c:otherwise>
                            <a href="${pageContext.request.contextPath}/register" class="btn btn-outline-primary btn-lg">
                                <i class="bi bi-person-plus me-2"></i> Join as Member
                            </a>
                        </c:otherwise>
                    </c:choose>
                </div>
            </div>
            <div class="col-lg-5 d-none d-lg-block text-center">
                <div class="p-4 bg-white rounded-4 shadow-lg border text-start">
                    <div class="d-flex align-items-center gap-3 mb-3">
                        <div class="card-icon-wrapper card-icon-mint mb-0">
                            <i class="bi bi-heart-pulse"></i>
                        </div>
                        <div>
                            <h6 class="mb-0 fw-bold">Safe &amp; Confidential</h6>
                            <small class="text-muted">Evidence-informed recovery community</small>
                        </div>
                    </div>
                    <hr>
                    <div class="row text-center g-2">
                        <div class="col-4 p-2 bg-light rounded">
                            <div class="fs-4 fw-bold text-primary">100%</div>
                            <small class="text-muted">Confidential</small>
                        </div>
                        <div class="col-4 p-2 bg-light rounded">
                            <div class="fs-4 fw-bold text-success">Verified</div>
                            <small class="text-muted">Counselors</small>
                        </div>
                        <div class="col-4 p-2 bg-light rounded">
                            <div class="fs-4 fw-bold text-info">Active</div>
                            <small class="text-muted">Groups</small>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    </div>
</section>

<!-- How It Works Section -->
<section class="py-5 bg-white">
    <div class="container py-3">
        <div class="text-center mb-5">
            <span class="badge bg-primary-subtle text-primary fw-bold px-3 py-2 rounded-pill text-uppercase">Roadmap</span>
            <h2 class="mt-2">How Restraint Obsession Helps You</h2>
            <p class="text-muted">A structured, compassionate framework for self-awareness and recovery support</p>
        </div>

        <div class="row g-4">
            <div class="col-md-4">
                <div class="card card-custom h-100 p-4 text-center">
                    <div class="card-icon-wrapper mx-auto">
                        <i class="bi bi-search"></i>
                    </div>
                    <h4>1. Learn &amp; Understand</h4>
                    <p class="text-muted small">
                        Browse verified addiction types, signs, symptoms, and coping strategies written to promote healthy prevention and understanding.
                    </p>
                </div>
            </div>
            <div class="col-md-4">
                <div class="card card-custom h-100 p-4 text-center">
                    <div class="card-icon-wrapper card-icon-mint mx-auto">
                        <i class="bi bi-person-video3"></i>
                    </div>
                    <h4>2. Connect with Counselors</h4>
                    <p class="text-muted small">
                        Schedule structured, one-on-one sessions with verified professional counselors online or in person according to your availability.
                    </p>
                </div>
            </div>
            <div class="col-md-4">
                <div class="card card-custom h-100 p-4 text-center">
                    <div class="card-icon-wrapper card-icon-accent mx-auto">
                        <i class="bi bi-people-fill"></i>
                    </div>
                    <h4>3. Join Peer Support</h4>
                    <p class="text-muted small">
                        Participate in supportive group discussions and locate accredited rehabilitation centers across your region.
                    </p>
                </div>
            </div>
        </div>
    </div>
</section>

<!-- Addiction Types Navigation Section -->
<section class="py-5 bg-light">
    <div class="container py-3">
        <div class="card border-0 shadow-sm p-4 p-md-5 d-flex flex-md-row align-items-md-center justify-content-between gap-4">
            <div>
                <span class="badge bg-secondary-subtle text-secondary fw-bold px-3 py-2 rounded-pill text-uppercase">Awareness</span>
                <h2 class="mt-2 mb-2">Addiction Types</h2>
                <p class="text-muted mb-0">
                    Explore educational guides covering substance and behavioral addictions, warning signs, and recovery pathways.
                </p>
            </div>
            <div class="flex-shrink-0">
                <a href="${pageContext.request.contextPath}/addictions" class="btn btn-primary-custom">
                    <i class="bi bi-grid-3x3-gap me-1"></i> Addiction Types
                </a>
            </div>
        </div>
    </div>
</section>

<!-- Featured Awareness Articles Section (Database-Driven) -->
<section class="py-5 bg-white">
    <div class="container py-3">
        <div class="d-flex justify-content-between align-items-end mb-4">
            <div>
                <span class="badge bg-info-subtle text-info fw-bold px-3 py-2 rounded-pill text-uppercase">Knowledge Hub</span>
                <h2 class="mt-2 mb-0">Featured Awareness Articles</h2>
            </div>
            <a href="${pageContext.request.contextPath}/articles" class="btn btn-outline-primary btn-sm">
                Browse All Articles <i class="bi bi-arrow-right ms-1"></i>
            </a>
        </div>

        <c:choose>
            <c:when test="${not empty recentArticles}">
                <div class="row g-4">
                    <c:forEach var="art" items="${recentArticles}">
                        <div class="col-lg-4 col-md-6">
                            <div class="card card-custom h-100">
                                <div class="p-4 d-flex flex-column h-100">
                                    <div class="d-flex justify-content-between align-items-center mb-2">
                                        <span class="badge bg-primary-subtle text-primary">
                                            <c:out value="${art.category}"/>
                                        </span>
                                        <small class="text-muted">
                                            <i class="bi bi-clock me-1"></i><c:out value="${art.publishedAt != null ? art.publishedAt.toString().substring(0, 10) : ''}"/>
                                        </small>
                                    </div>
                                    <h5 class="fw-bold mt-2">
                                        <a href="${pageContext.request.contextPath}/article-detail?id=${art.articleId}" class="text-dark">
                                            <c:out value="${art.title}"/>
                                        </a>
                                    </h5>
                                    <p class="text-muted small flex-grow-1">
                                        <c:out value="${art.summary != null ? art.summary : art.content.substring(0, 120)}"/>...
                                    </p>
                                    <div class="mt-3 pt-3 border-top d-flex justify-content-between align-items-center">
                                        <small class="text-muted">By <c:out value="${art.authorName != null ? art.authorName : 'Editorial Team'}"/></small>
                                        <a href="${pageContext.request.contextPath}/article-detail?id=${art.articleId}" class="fw-bold small text-primary">
                                            Read Article <i class="bi bi-arrow-right"></i>
                                        </a>
                                    </div>
                                </div>
                            </div>
                        </div>
                    </c:forEach>
                </div>
            </c:when>
            <c:otherwise>
                <div class="empty-state">
                    <div class="empty-state-icon">
                        <i class="bi bi-file-earmark-text"></i>
                    </div>
                    <div class="empty-state-title">No Articles Published Yet</div>
                    <p class="empty-state-text">
                        Published articles will appear here once reviewed by our editorial and counseling team.
                    </p>
                </div>
            </c:otherwise>
        </c:choose>
    </div>
</section>

<!-- Rehabilitation Centers Preview -->
<section class="py-5 bg-light">
    <div class="container py-3">
        <div class="d-flex justify-content-between align-items-end mb-4">
            <div>
                <span class="badge bg-success-subtle text-success fw-bold px-3 py-2 rounded-pill text-uppercase">Rehabilitation</span>
                <h2 class="mt-2 mb-0">Rehabilitation &amp; Recovery Resources</h2>
            </div>
            <a href="${pageContext.request.contextPath}/rehab-centers" class="btn btn-outline-primary btn-sm">
                Explore Centers <i class="bi bi-arrow-right ms-1"></i>
            </a>
        </div>

        <c:choose>
            <c:when test="${not empty featuredCenters}">
                <div class="row g-4">
                    <c:forEach var="center" items="${featuredCenters}">
                        <div class="col-lg-4 col-md-6">
                            <div class="card card-custom h-100 p-4">
                                <div class="d-flex justify-content-between align-items-start mb-2">
                                    <h5 class="fw-bold mb-1"><c:out value="${center.centerName}"/></h5>
                                    <span class="badge bg-mint text-white"><c:out value="${center.city}"/></span>
                                </div>
                                <p class="text-muted small mb-2"><i class="bi bi-geo-alt me-1 text-danger"></i><c:out value="${center.address}"/></p>
                                <p class="text-muted small flex-grow-1"><c:out value="${center.description}"/></p>
                                <div class="mt-3 pt-3 border-top">
                                    <a href="${pageContext.request.contextPath}/rehab-detail?id=${center.centerId}" 
                                       class="btn btn-outline-primary btn-sm w-100">
                                        View Details &amp; Services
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
                        <i class="bi bi-hospital"></i>
                    </div>
                    <div class="empty-state-title">Rehabilitation Centers Under Review</div>
                    <p class="empty-state-text">
                        Accredited rehabilitation centers will be listed once registered in our directory.
                    </p>
                </div>
            </c:otherwise>
        </c:choose>
    </div>
</section>

<!-- Join Call to Action -->
<section class="py-5" style="background: linear-gradient(135deg, var(--primary) 0%, var(--secondary) 100%);">
    <div class="container text-center text-white py-4">
        <h2 class="text-white fw-bold mb-3">Begin Your Step Towards A Healthier You Today</h2>
        <p class="lead mb-4" style="max-width: 650px; margin: 0 auto; opacity: 0.95;">
            Join our secure recovery community. Connect with certified counselors, discover peer groups, and access evidence-informed education at your own pace.
        </p>
        <div class="d-flex justify-content-center gap-3 flex-wrap">
            <a href="${pageContext.request.contextPath}/register" class="btn btn-light btn-lg text-primary fw-bold px-4">
                <i class="bi bi-person-plus me-1"></i> Register as Member
            </a>
            <a href="${pageContext.request.contextPath}/register-counselor" class="btn btn-outline-light btn-lg fw-bold px-4">
                <i class="bi bi-clipboard2-pulse me-1"></i> Apply as Counselor
            </a>
        </div>
    </div>
</section>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
