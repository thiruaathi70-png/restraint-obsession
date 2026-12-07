<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<%
    String uri = request.getRequestURI();
    request.setAttribute("navUri", uri);
%>

<c:set var="sidebarUser" value="${not empty sessionScope.LOGGED_IN_USER ? sessionScope.LOGGED_IN_USER : sessionScope.loggedInUser}" />
<aside class="dashboard-sidebar">
    <div class="sidebar-header">
        <div class="d-flex align-items-center gap-3">
            <div class="rounded-circle bg-primary text-white d-flex align-items-center justify-content-center" style="width: 42px; height: 42px; font-weight: bold; font-size: 1.1rem;">
                <c:choose>
                    <c:when test="${not empty sidebarUser && not empty sidebarUser.fullName}">
                        <c:out value="${sidebarUser.fullName.substring(0, 1).toUpperCase()}"/>
                    </c:when>
                    <c:when test="${not empty sessionScope.loggedInUserName}">
                        <c:out value="${sessionScope.loggedInUserName.substring(0, 1).toUpperCase()}"/>
                    </c:when>
                    <c:otherwise>U</c:otherwise>
                </c:choose>
            </div>
            <div class="overflow-hidden">
                <div class="fw-bold text-truncate" style="max-width: 150px;">
                    <c:out value="${sidebarUser != null ? sidebarUser.fullName : (sessionScope.loggedInUserName != null ? sessionScope.loggedInUserName : 'User')}"/>
                </div>
                <div class="badge bg-secondary-subtle text-secondary border text-uppercase" style="font-size: 0.65rem;">
                    <c:out value="${sidebarUser != null ? sidebarUser.role : (sessionScope.loggedInUserRole != null ? sessionScope.loggedInUserRole : 'MEMBER')}"/>
                </div>
            </div>
        </div>
    </div>

    <ul class="nav flex-column py-3 mb-auto">
        <!-- MEMBER NAVIGATION -->
        <c:if test="${sessionScope.LOGGED_IN_USER.member}">
            <li class="nav-item">
                <a class="nav-link ${navUri.endsWith('/member/dashboard') ? 'active' : ''}" 
                   href="${pageContext.request.contextPath}/member/dashboard">
                    <i class="bi bi-speedometer2"></i>
                    <span>Dashboard</span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${navUri.contains('/member/request-counseling') ? 'active' : ''}" 
                   href="${pageContext.request.contextPath}/member/request-counseling">
                    <i class="bi bi-calendar-plus"></i>
                    <span>Request Counseling</span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${navUri.endsWith('/member/appointments') || navUri.contains('/member/appointment-detail') ? 'active' : ''}" 
                   href="${pageContext.request.contextPath}/member/appointments">
                    <i class="bi bi-calendar-check"></i>
                    <span>My Appointments</span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${navUri.contains('/member/support-groups') ? 'active' : ''}" 
                   href="${pageContext.request.contextPath}/member/support-groups">
                    <i class="bi bi-people"></i>
                    <span>Support Groups</span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link" href="${pageContext.request.contextPath}/articles">
                    <i class="bi bi-journal-text"></i>
                    <span>Awareness Articles</span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link" href="${pageContext.request.contextPath}/rehab-centers">
                    <i class="bi bi-hospital"></i>
                    <span>Rehab Centers</span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${navUri.contains('/member/notifications') ? 'active' : ''}" 
                   href="${pageContext.request.contextPath}/member/notifications">
                    <i class="bi bi-bell"></i>
                    <span>Notifications</span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${navUri.endsWith('/member/profile') ? 'active' : ''}" 
                   href="${pageContext.request.contextPath}/member/profile">
                    <i class="bi bi-person"></i>
                    <span>My Profile</span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${navUri.endsWith('/member/change-password') ? 'active' : ''}" 
                   href="${pageContext.request.contextPath}/member/change-password">
                    <i class="bi bi-key"></i>
                    <span>Change Password</span>
                </a>
            </li>
        </c:if>

        <!-- COUNSELOR NAVIGATION -->
        <c:if test="${sessionScope.LOGGED_IN_USER.counselor}">
            <li class="nav-item">
                <a class="nav-link ${navUri.endsWith('/counselor/dashboard') ? 'active' : ''}" 
                   href="${pageContext.request.contextPath}/counselor/dashboard">
                    <i class="bi bi-speedometer2"></i>
                    <span>Dashboard</span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${navUri.contains('/counselor/requests') ? 'active' : ''}" 
                   href="${pageContext.request.contextPath}/counselor/requests">
                    <i class="bi bi-inbox"></i>
                    <span>Counseling Requests</span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${navUri.endsWith('/counselor/appointments') || navUri.contains('/counselor/appointment-detail') ? 'active' : ''}" 
                   href="${pageContext.request.contextPath}/counselor/appointments">
                    <i class="bi bi-calendar3"></i>
                    <span>My Appointments</span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${navUri.contains('/counselor/records') || navUri.contains('/counselor/record-form') ? 'active' : ''}" 
                   href="${pageContext.request.contextPath}/counselor/records">
                    <i class="bi bi-clipboard2-pulse"></i>
                    <span>Session Records</span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${navUri.contains('/counselor/members') ? 'active' : ''}" 
                   href="${pageContext.request.contextPath}/counselor/members">
                    <i class="bi bi-people"></i>
                    <span>Assigned Members</span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${navUri.contains('/counselor/availability') ? 'active' : ''}" 
                   href="${pageContext.request.contextPath}/counselor/availability">
                    <i class="bi bi-clock"></i>
                    <span>My Availability</span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link" href="${pageContext.request.contextPath}/articles">
                    <i class="bi bi-journal-text"></i>
                    <span>Awareness Resources</span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${navUri.endsWith('/counselor/profile') ? 'active' : ''}" 
                   href="${pageContext.request.contextPath}/counselor/profile">
                    <i class="bi bi-person"></i>
                    <span>My Profile</span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${navUri.endsWith('/counselor/change-password') ? 'active' : ''}" 
                   href="${pageContext.request.contextPath}/counselor/change-password">
                    <i class="bi bi-key"></i>
                    <span>Change Password</span>
                </a>
            </li>
        </c:if>

        <!-- ADMIN NAVIGATION -->
        <c:if test="${sessionScope.LOGGED_IN_USER.admin}">
            <li class="nav-item">
                <a class="nav-link ${navUri.endsWith('/admin/dashboard') ? 'active' : ''}" 
                   href="${pageContext.request.contextPath}/admin/dashboard">
                    <i class="bi bi-speedometer2"></i>
                    <span>Dashboard</span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${navUri.contains('/admin/users') ? 'active' : ''}" 
                   href="${pageContext.request.contextPath}/admin/users">
                    <i class="bi bi-people"></i>
                    <span>Manage Users</span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${navUri.contains('/admin/counselors') ? 'active' : ''}" 
                   href="${pageContext.request.contextPath}/admin/counselors">
                    <i class="bi bi-clipboard2-check"></i>
                    <span>Counselor Approvals</span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${navUri.contains('/admin/articles') || navUri.contains('/admin/article-form') ? 'active' : ''}" 
                   href="${pageContext.request.contextPath}/admin/articles">
                    <i class="bi bi-journal-richtext"></i>
                    <span>Awareness Content</span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${navUri.contains('/admin/addictions') || navUri.contains('/admin/addiction-form') ? 'active' : ''}" 
                   href="${pageContext.request.contextPath}/admin/addictions">
                    <i class="bi bi-tag"></i>
                    <span>Addiction Types</span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${navUri.contains('/admin/support-groups') || navUri.contains('/admin/group-form') ? 'active' : ''}" 
                   href="${pageContext.request.contextPath}/admin/support-groups">
                    <i class="bi bi-chat-heart"></i>
                    <span>Support Groups</span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${navUri.contains('/admin/rehab-centers') || navUri.contains('/admin/rehab-form') || navUri.contains('/admin/rehab-reviews') ? 'active' : ''}" 
                   href="${pageContext.request.contextPath}/admin/rehab-centers">
                    <i class="bi bi-hospital"></i>
                    <span>Rehab Centers &amp; Reviews</span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${navUri.contains('/admin/messages') ? 'active' : ''}" 
                   href="${pageContext.request.contextPath}/admin/messages">
                    <i class="bi bi-envelope"></i>
                    <span>Contact Inquiries</span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${navUri.contains('/admin/feedback') ? 'active' : ''}" 
                   href="${pageContext.request.contextPath}/admin/feedback">
                    <i class="bi bi-star"></i>
                    <span>User Feedback</span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${navUri.contains('/admin/reports') ? 'active' : ''}" 
                   href="${pageContext.request.contextPath}/admin/reports">
                    <i class="bi bi-graph-up-arrow"></i>
                    <span>Reports &amp; Analytics</span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${navUri.contains('/admin/audit-logs') ? 'active' : ''}" 
                   href="${pageContext.request.contextPath}/admin/audit-logs">
                    <i class="bi bi-shield-lock"></i>
                    <span>Audit Logs</span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${navUri.endsWith('/admin/profile') ? 'active' : ''}" 
                   href="${pageContext.request.contextPath}/admin/profile">
                    <i class="bi bi-gear"></i>
                    <span>Admin Profile</span>
                </a>
            </li>
        </c:if>
    </ul>

    <div class="p-3 border-top bg-light">
        <form action="${pageContext.request.contextPath}/logout" method="post" class="m-0">
            <button type="submit" class="btn btn-outline-danger btn-sm w-100 d-flex align-items-center justify-content-center gap-2">
                <i class="bi bi-box-arrow-right"></i>
                <span>Sign Out</span>
            </button>
        </form>
    </div>
</aside>
