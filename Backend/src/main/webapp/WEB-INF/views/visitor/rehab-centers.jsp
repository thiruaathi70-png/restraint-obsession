<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="Rehabilitation Centers - Restraint Obsession" />
</jsp:include>

<div class="py-5 bg-light border-bottom">
    <div class="container text-center">
        <span class="badge bg-success-subtle text-success fw-bold px-3 py-2 rounded-pill text-uppercase">Directory</span>
        <h1 class="fw-bold mt-2 mb-2">Rehabilitation &amp; Recovery Centers</h1>
        <p class="text-muted lead mx-auto" style="max-width: 650px;">
            Find accredited rehabilitation facilities, detoxification clinics, and therapeutic communities offering specialized medical care and recovery support.
        </p>

        <!-- Search & Filter Form -->
        <div class="row justify-content-center mt-4">
            <div class="col-md-8 col-lg-6">
                <form action="${pageContext.request.contextPath}/rehab-centers" method="get" class="d-flex gap-2">
                    <input type="text" name="q" class="form-control" placeholder="Search by center name or keyword..." 
                           value="<c:out value='${searchQuery}'/>">
                    <select name="city" class="form-select" style="max-width: 180px;">
                        <option value="ALL">All Cities</option>
                        <c:forEach var="c" items="${cities}">
                            <option value="<c:out value='${c}'/>" ${selectedCity == c ? 'selected' : ''}>
                                <c:out value="${c}"/>
                            </option>
                        </c:forEach>
                    </select>
                    <button type="submit" class="btn btn-primary px-3">
                        <i class="bi bi-search"></i>
                    </button>
                </form>
            </div>
        </div>
    </div>
</div>

<div class="container py-5">
    <c:choose>
        <c:when test="${not empty centers}">
            <div class="row g-4">
                <c:forEach var="center" items="${centers}">
                    <div class="col-lg-4 col-md-6">
                        <div class="card card-custom h-100 d-flex flex-column">
                            <div class="p-4 flex-grow-1 d-flex flex-column">
                                <div class="d-flex justify-content-between align-items-start mb-2">
                                    <h5 class="fw-bold mb-1 text-dark"><c:out value="${center.centerName}"/></h5>
                                    <span class="badge bg-mint text-white"><c:out value="${center.city}"/></span>
                                </div>
                                <p class="text-muted small mb-2">
                                    <i class="bi bi-geo-alt text-danger me-1"></i><c:out value="${center.address}"/>
                                </p>
                                
                                <c:if test="${center.reviewCount > 0}">
                                    <div class="mb-2 d-flex align-items-center gap-1 small">
                                        <span class="star-rating"><i class="bi bi-star-fill"></i></span>
                                        <strong><c:out value="${String.format('%.1f', center.averageRating)}"/></strong>
                                        <span class="text-muted">(<c:out value="${center.reviewCount}"/> reviews)</span>
                                    </div>
                                </c:if>

                                <p class="text-secondary small flex-grow-1">
                                    <c:out value="${center.description}"/>
                                </p>

                                <c:if test="${not empty center.services}">
                                    <div class="mb-3">
                                        <small class="text-muted d-block mb-1"><strong>Services:</strong></small>
                                        <small class="badge bg-light text-dark border me-1"><c:out value="${center.services}"/></small>
                                    </div>
                                </c:if>

                                <div class="pt-3 border-top mt-3">
                                    <a href="${pageContext.request.contextPath}/rehab-detail?id=${center.centerId}" 
                                       class="btn btn-outline-primary btn-sm w-100">
                                        View Details &amp; Reviews <i class="bi bi-chevron-right ms-1"></i>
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
                    <i class="bi bi-hospital"></i>
                </div>
                <h4 class="empty-state-title">No Rehabilitation Centers Found</h4>
                <p class="empty-state-text">
                    <c:choose>
                        <c:when test="${not empty searchQuery || not empty selectedCity}">
                            No active rehabilitation facilities match your filter. Try clearing the search or choosing another city.
                        </c:when>
                        <c:otherwise>
                            Our team is compiling accredited rehabilitation centers. They will appear here once configured by an administrator.
                        </c:otherwise>
                    </c:choose>
                </p>
                <c:if test="${not empty searchQuery || not empty selectedCity}">
                    <a href="${pageContext.request.contextPath}/rehab-centers" class="btn btn-outline-primary btn-sm">
                        Clear Search &amp; Filter
                    </a>
                </c:if>
                <c:if test="${sessionScope.LOGGED_IN_USER.admin}">
                    <a href="${pageContext.request.contextPath}/admin/rehab-form" class="btn btn-primary btn-sm ms-2">
                        <i class="bi bi-plus-circle me-1"></i> Add Rehab Center
                    </a>
                </c:if>
            </div>
        </c:otherwise>
    </c:choose>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
