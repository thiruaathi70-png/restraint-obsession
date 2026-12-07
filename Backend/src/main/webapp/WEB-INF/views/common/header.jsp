<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<%
    String currentPath = request.getRequestURI();
    request.setAttribute("currentUri", currentPath);
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title><c:out value="${pageTitle != null ? pageTitle : 'Restraint Obsession - A Step Towards A Healthier You'}"/></title>
    
    <!-- Bootstrap 5 CSS -->
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.2/dist/css/bootstrap.min.css" rel="stylesheet">
    <!-- Bootstrap Icons -->
    <link href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.2/font/bootstrap-icons.css" rel="stylesheet">
    <!-- Google Fonts -->
    <link rel="preconnect" href="https://fonts.googleapis.com">
    <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
    <link href="https://fonts.googleapis.com/css2?family=Plus+Jakarta+Sans:wght@400;500;600;700;800&display=swap" rel="stylesheet">
    
    <!-- Custom Style -->
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/style.css">
</head>
<body>

<!-- Public Top Navigation -->
<nav class="navbar navbar-expand-lg navbar-custom sticky-top">
    <div class="container">
        <a class="navbar-brand" href="${pageContext.request.contextPath}/home">
            <i class="bi bi-shield-heart text-primary"></i>
            <span>Restraint Obsession</span>
            <span class="brand-badge d-none d-md-inline-block">Recovery &amp; Hope</span>
        </a>
        <button class="navbar-toggler" type="button" data-bs-toggle="collapse" data-bs-target="#navbarMain"
                aria-controls="navbarMain" aria-expanded="false" aria-label="Toggle navigation">
            <span class="navbar-toggler-icon"></span>
        </button>
        
        <div class="collapse navbar-collapse" id="navbarMain">
            <ul class="navbar-nav me-auto mb-2 mb-lg-0 ms-lg-3">
                <li class="nav-item">
                    <a class="nav-link ${currentUri.endsWith('/home') || currentUri.endsWith('/') ? 'active' : ''}" 
                       href="${pageContext.request.contextPath}/home">Home</a>
                </li>
                <li class="nav-item">
                    <a class="nav-link ${currentUri.contains('/about') ? 'active' : ''}" 
                       href="${pageContext.request.contextPath}/about">About Us</a>
                </li>
                <li class="nav-item">
                    <a class="nav-link ${currentUri.contains('/addictions') ? 'active' : ''}" 
                       href="${pageContext.request.contextPath}/addictions">Addiction Types</a>
                </li>
                <li class="nav-item">
                    <a class="nav-link ${currentUri.contains('/articles') ? 'active' : ''}" 
                       href="${pageContext.request.contextPath}/articles">Articles</a>
                </li>
                <li class="nav-item">
                    <a class="nav-link ${currentUri.contains('/rehab-centers') ? 'active' : ''}" 
                       href="${pageContext.request.contextPath}/rehab-centers">Rehab Centers</a>
                </li>
                <li class="nav-item">
                    <a class="nav-link ${currentUri.contains('/contact') ? 'active' : ''}" 
                       href="${pageContext.request.contextPath}/contact">Contact</a>
                </li>
                <li class="nav-item">
                    <a class="nav-link ${currentUri.contains('/feedback') ? 'active' : ''}" 
                       href="${pageContext.request.contextPath}/feedback">Feedback</a>
                </li>
            </ul>
            
            <div class="d-flex align-items-center gap-2">
                <c:choose>
                    <c:when test="${sessionScope.authenticated == true || not empty sessionScope.LOGGED_IN_USER || not empty sessionScope.loggedInUser}">
                        <c:set var="currentUserObj" value="${not empty sessionScope.LOGGED_IN_USER ? sessionScope.LOGGED_IN_USER : sessionScope.loggedInUser}" />
                        <c:set var="resolvedRole" value="${not empty sessionScope.role ? sessionScope.role : (not empty currentUserObj.role ? currentUserObj.role : sessionScope.loggedInUserRole)}" />
                        <c:set var="resolvedName" value="${not empty currentUserObj.fullName ? currentUserObj.fullName : (not empty sessionScope.loggedInUserName ? sessionScope.loggedInUserName : sessionScope.email)}" />
                        <!-- Logged In User Dropdown -->
                        <div class="dropdown">
                            <button class="btn btn-outline-primary dropdown-toggle d-flex align-items-center gap-2" 
                                    type="button" id="userMenuBtn" data-bs-toggle="dropdown" aria-expanded="false">
                                <i class="bi bi-person-circle"></i>
                                <span><c:out value="${resolvedName}"/></span>
                                <span class="badge bg-primary text-uppercase ms-1" style="font-size:0.65rem;">
                                    <c:out value="${resolvedRole}"/>
                                </span>
                            </button>
                            <ul class="dropdown-menu dropdown-menu-end shadow-sm" aria-labelledby="userMenuBtn">
                                <c:choose>
                                    <c:when test="${resolvedRole == 'ADMIN'}">
                                        <li><a class="dropdown-item" href="${pageContext.request.contextPath}/admin/dashboard">
                                            <i class="bi bi-speedometer2 me-2"></i>Admin Dashboard</a></li>
                                        <li><a class="dropdown-item" href="${pageContext.request.contextPath}/admin/profile">
                                            <i class="bi bi-gear me-2"></i>Profile &amp; Settings</a></li>
                                    </c:when>
                                    <c:when test="${resolvedRole == 'COUNSELOR'}">
                                        <li><a class="dropdown-item" href="${pageContext.request.contextPath}/counselor/dashboard">
                                            <i class="bi bi-speedometer2 me-2"></i>Counselor Dashboard</a></li>
                                        <li><a class="dropdown-item" href="${pageContext.request.contextPath}/counselor/profile">
                                            <i class="bi bi-person me-2"></i>My Profile</a></li>
                                    </c:when>
                                    <c:when test="${resolvedRole == 'VISITOR'}">
                                        <li><a class="dropdown-item" href="${pageContext.request.contextPath}/visitor/awareness.html">
                                            <i class="bi bi-book me-2"></i>Awareness Portal</a></li>
                                    </c:when>
                                    <c:otherwise>
                                        <li><a class="dropdown-item" href="${pageContext.request.contextPath}/member/dashboard">
                                            <i class="bi bi-speedometer2 me-2"></i>Member Dashboard</a></li>
                                        <li><a class="dropdown-item" href="${pageContext.request.contextPath}/member/profile">
                                            <i class="bi bi-person me-2"></i>My Profile</a></li>
                                    </c:otherwise>
                                </c:choose>
                                <li><hr class="dropdown-divider"></li>
                                <li>
                                    <form action="${pageContext.request.contextPath}/logout" method="post" class="m-0">
                                        <button type="submit" class="dropdown-item text-danger">
                                            <i class="bi bi-box-arrow-right me-2"></i>Logout
                                        </button>
                                    </form>
                                </li>
                            </ul>
                        </div>
                    </c:when>
                    <c:otherwise>
                        <!-- Visitor Guest Actions -->
                        <a href="${pageContext.request.contextPath}/login" class="btn btn-outline-primary btn-sm px-3">
                            <i class="bi bi-box-arrow-in-right me-1"></i>Login
                        </a>
                        <div class="dropdown">
                            <button class="btn btn-primary btn-sm px-3 dropdown-toggle" type="button" 
                                    id="registerDropdown" data-bs-toggle="dropdown" aria-expanded="false">
                                <i class="bi bi-person-plus me-1"></i>Register
                            </button>
                            <ul class="dropdown-menu dropdown-menu-end shadow-sm" aria-labelledby="registerDropdown">
                                <li><a class="dropdown-item" href="${pageContext.request.contextPath}/register">
                                    <i class="bi bi-person me-2"></i>Member Registration</a></li>
                                <li><a class="dropdown-item" href="${pageContext.request.contextPath}/register-counselor">
                                    <i class="bi bi-clipboard2-pulse me-2"></i>Counselor Application</a></li>
                            </ul>
                        </div>
                    </c:otherwise>
                </c:choose>
            </div>
        </div>
    </div>
</nav>

<!-- Global Flash Alerts -->
<div class="container mt-3">
    <c:if test="${not empty sessionScope.SUCCESS_MSG}">
        <div class="alert alert-success alert-dismissible fade show d-flex align-items-center shadow-sm" role="alert">
            <i class="bi bi-check-circle-fill me-2 fs-5"></i>
            <div><c:out value="${sessionScope.SUCCESS_MSG}"/></div>
            <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Close"></button>
        </div>
        <% session.removeAttribute("SUCCESS_MSG"); %>
    </c:if>
    
    <c:if test="${not empty sessionScope.ERROR_MSG}">
        <div class="alert alert-danger alert-dismissible fade show d-flex align-items-center shadow-sm" role="alert">
            <i class="bi bi-exclamation-triangle-fill me-2 fs-5"></i>
            <div><c:out value="${sessionScope.ERROR_MSG}"/></div>
            <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Close"></button>
        </div>
        <% session.removeAttribute("ERROR_MSG"); %>
    </c:if>

    <c:if test="${not empty error}">
        <div class="alert alert-danger alert-dismissible fade show d-flex align-items-center shadow-sm" role="alert">
            <i class="bi bi-exclamation-triangle-fill me-2 fs-5"></i>
            <div><c:out value="${error}"/></div>
            <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Close"></button>
        </div>
    </c:if>

    <c:if test="${not empty success}">
        <div class="alert alert-success alert-dismissible fade show d-flex align-items-center shadow-sm" role="alert">
            <i class="bi bi-check-circle-fill me-2 fs-5"></i>
            <div><c:out value="${success}"/></div>
            <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Close"></button>
        </div>
    </c:if>
</div>

<main>
