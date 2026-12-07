<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="Group Roster - Restraint Obsession" />
</jsp:include>

<div class="dashboard-container">
    <jsp:include page="/WEB-INF/views/common/sidebar.jsp" />

    <div class="dashboard-main">
        <div class="d-flex align-items-center justify-content-between mb-4">
            <div>
                <h2 class="fw-bold mb-1">Roster: <c:out value="${group.groupName}"/></h2>
                <p class="text-muted mb-0">Category: <strong><c:out value="${group.category}"/></strong> &bull; Format: <strong><c:out value="${group.meetingType}"/></strong></p>
            </div>
            <a href="${pageContext.request.contextPath}/admin/support-groups" class="btn btn-outline-secondary btn-sm">
                <i class="bi bi-arrow-left me-1"></i> Back to Support Groups
            </a>
        </div>

        <div class="card card-custom p-4 bg-white">
            <div class="d-flex align-items-center justify-content-between mb-3">
                <h5 class="fw-bold mb-0">
                    <i class="bi bi-people me-2 text-primary"></i>Enrolled Members (<c:out value="${members != null ? members.size() : 0}"/> / <c:out value="${group.maxMembers}"/>)
                </h5>
            </div>

            <c:choose>
                <c:when test="${empty members}">
                    <div class="empty-state py-5 text-center">
                        <i class="bi bi-person-x text-muted display-4 mb-3 d-block"></i>
                        <h5 class="fw-bold">No members have joined yet</h5>
                        <p class="text-muted mb-0">Registered members will appear here once they enroll in this support group.</p>
                    </div>
                </c:when>
                <c:otherwise>
                    <div class="table-responsive">
                        <table class="table table-hover align-middle">
                            <thead class="table-light">
                                <tr>
                                    <th style="width: 50px;">S.No</th>
                                    <th>User ID</th>
                                    <th>Member Name</th>
                                    <th>Email</th>
                                    <th>Joined At</th>
                                    <th>Status</th>
                                </tr>
                            </thead>
                            <tbody>
                                <c:forEach var="m" items="${members}" varStatus="status">
                                    <tr>
                                        <td class="fw-semibold text-secondary"><c:out value="${status.count}"/></td>
                                        <td>#<c:out value="${m.userId}"/></td>
                                        <td class="fw-semibold"><c:out value="${m.userName}"/></td>
                                        <td class="text-muted"><c:out value="${m.userEmail}"/></td>
                                        <td class="small text-muted"><c:out value="${m.joinedAt}"/></td>
                                        <td>
                                            <span class="badge ${m.membershipStatus == 'JOINED' ? 'bg-success' : 'bg-secondary'}">
                                                <c:out value="${m.membershipStatus}"/>
                                            </span>
                                        </td>
                                    </tr>
                                </c:forEach>
                            </tbody>
                        </table>
                    </div>
                </c:otherwise>
            </c:choose>
        </div>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
