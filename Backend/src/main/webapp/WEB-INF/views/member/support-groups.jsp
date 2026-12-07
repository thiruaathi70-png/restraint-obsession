<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="Support Groups - Restraint Obsession" />
</jsp:include>

<div class="dashboard-container">
    <jsp:include page="/WEB-INF/views/common/sidebar.jsp" />

    <div class="dashboard-main">
        <div class="d-flex flex-wrap justify-content-between align-items-center mb-4 gap-3">
            <div>
                <h2 class="fw-bold mb-1">Community Support Groups</h2>
                <p class="text-muted mb-0">Join structured peer support circles to share experiences, maintain restraint, and grow together.</p>
            </div>
        </div>

        <c:choose>
            <c:when test="${not empty groups}">
                <div class="row g-4">
                    <c:forEach var="g" items="${groups}">
                        <div class="col-lg-6">
                            <div class="card card-custom h-100 p-4 bg-white d-flex flex-column">
                                <div class="d-flex justify-content-between align-items-start mb-2">
                                    <div>
                                        <span class="badge bg-primary-subtle text-primary mb-1"><c:out value="${g.category}"/></span>
                                        <h5 class="fw-bold mb-1"><c:out value="${g.groupName}"/></h5>
                                    </div>
                                    <span class="badge ${g.meetingType == 'ONLINE' ? 'badge-online' : 'badge-inperson'}">
                                        <c:out value="${g.meetingType}"/>
                                    </span>
                                </div>

                                <p class="text-secondary small flex-grow-1">
                                    <c:out value="${g.description}"/>
                                </p>

                                <div class="p-3 bg-light rounded-3 border mb-3 small">
                                    <div class="d-flex justify-content-between mb-1">
                                        <span class="text-muted"><i class="bi bi-people me-1"></i>Capacity:</span>
                                        <strong><c:out value="${g.currentMemberCount}"/> / <c:out value="${g.maxMembers}"/> Members</strong>
                                    </div>
                                    <c:if test="${not empty g.meetingDetails}">
                                        <div class="text-truncate">
                                            <span class="text-muted"><i class="bi bi-geo-alt me-1"></i>Meeting Schedule / Info:</span>
                                            <span class="text-dark fw-semibold"><c:out value="${g.meetingDetails}"/></span>
                                        </div>
                                    </c:if>
                                </div>

                                <div class="d-flex justify-content-between align-items-center pt-2 border-top">
                                    <div>
                                        <c:choose>
                                            <c:when test="${g.userMembershipStatus == 'JOINED'}">
                                                <span class="badge bg-success-subtle text-success border border-success-subtle px-2 py-1">
                                                    <i class="bi bi-check-circle-fill me-1"></i> Joined Member
                                                </span>
                                            </c:when>
                                            <c:when test="${g.isFull()}">
                                                <span class="badge bg-warning-subtle text-warning border px-2 py-1">Group Full</span>
                                            </c:when>
                                            <c:otherwise>
                                                <span class="text-muted small">Open to new members</span>
                                            </c:otherwise>
                                        </c:choose>
                                    </div>

                                    <div>
                                        <c:choose>
                                            <c:when test="${g.userMembershipStatus == 'JOINED'}">
                                                <form action="${pageContext.request.contextPath}/member/leave-group" method="post" class="d-inline">
                                                    <input type="hidden" name="groupId" value="${g.groupId}">
                                                    <button type="submit" class="btn btn-outline-danger btn-sm" 
                                                            data-confirm="Are you sure you want to leave ${g.groupName}?">
                                                        <i class="bi bi-box-arrow-left me-1"></i> Leave Group
                                                    </button>
                                                </form>
                                            </c:when>
                                            <c:otherwise>
                                                <form action="${pageContext.request.contextPath}/member/join-group" method="post" class="d-inline">
                                                    <input type="hidden" name="groupId" value="${g.groupId}">
                                                    <button type="submit" class="btn btn-primary btn-sm" ${g.isFull() ? 'disabled' : ''}>
                                                        <i class="bi bi-person-plus me-1"></i> Join Group
                                                    </button>
                                                </form>
                                            </c:otherwise>
                                        </c:choose>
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
                        <i class="bi bi-people"></i>
                    </div>
                    <h4 class="empty-state-title">No Active Support Groups</h4>
                    <p class="empty-state-text">
                        There are currently no active support groups. The administration team organizes groups based on member needs.
                    </p>
                </div>
            </c:otherwise>
        </c:choose>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
