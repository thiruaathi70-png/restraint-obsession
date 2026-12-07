<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="Notifications - Restraint Obsession" />
</jsp:include>

<div class="dashboard-container">
    <jsp:include page="/WEB-INF/views/common/sidebar.jsp" />

    <div class="dashboard-main">
        <div class="d-flex flex-wrap justify-content-between align-items-center mb-4 gap-3">
            <div>
                <h2 class="fw-bold mb-1">My Notifications</h2>
                <p class="text-muted mb-0">Updates regarding your appointments, support groups, and account status.</p>
            </div>
            <c:if test="${not empty notifications}">
                <form action="${pageContext.request.contextPath}/member/notifications" method="post">
                    <input type="hidden" name="action" value="markAll">
                    <button type="submit" class="btn btn-outline-secondary btn-sm">
                        <i class="bi bi-check2-all me-1"></i> Mark All as Read
                    </button>
                </form>
            </c:if>
        </div>

        <c:choose>
            <c:when test="${not empty notifications}">
                <div class="d-flex flex-column gap-3">
                    <c:forEach var="n" items="${notifications}">
                        <div class="card card-custom p-3 bg-white ${n.read ? '' : 'border-primary-subtle shadow-sm'}">
                            <div class="d-flex justify-content-between align-items-start">
                                <div class="d-flex align-items-start gap-3">
                                    <div class="stat-icon ${n.read ? 'bg-light text-muted' : 'bg-primary-subtle text-primary'}" style="width: 2.75rem; height: 2.75rem; font-size: 1.25rem;">
                                        <i class="bi ${n.notificationType == 'APPOINTMENT' ? 'bi-calendar-event' : 'bi-bell'}"></i>
                                    </div>
                                    <div>
                                        <h6 class="fw-bold mb-1 text-dark"><c:out value="${n.title}"/></h6>
                                        <p class="text-secondary small mb-1"><c:out value="${n.message}"/></p>
                                        <small class="text-muted" style="font-size: 0.75rem;">
                                            <i class="bi bi-clock me-1"></i><c:out value="${n.createdAt != null ? n.createdAt.toString().substring(0, 16) : ''}"/>
                                        </small>
                                    </div>
                                </div>
                                <c:if test="${!n.read}">
                                    <form action="${pageContext.request.contextPath}/member/notifications" method="post">
                                        <input type="hidden" name="notificationId" value="${n.notificationId}">
                                        <button type="submit" class="btn btn-sm btn-link text-primary text-decoration-none p-0">
                                            Mark read
                                        </button>
                                    </form>
                                </c:if>
                            </div>
                        </div>
                    </c:forEach>
                </div>
            </c:when>
            <c:otherwise>
                <div class="empty-state">
                    <div class="empty-state-icon">
                        <i class="bi bi-bell-slash"></i>
                    </div>
                    <h4 class="empty-state-title">No Notifications</h4>
                    <p class="empty-state-text">You are all caught up! New updates on appointments and groups will appear here.</p>
                </div>
            </c:otherwise>
        </c:choose>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
