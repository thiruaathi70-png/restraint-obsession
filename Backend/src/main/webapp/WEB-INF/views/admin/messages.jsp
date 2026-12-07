<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="Contact Messages - Restraint Obsession" />
</jsp:include>

<div class="dashboard-container">
    <jsp:include page="/WEB-INF/views/common/sidebar.jsp" />

    <div class="dashboard-main">
        <div class="d-flex align-items-center justify-content-between mb-4">
            <div>
                <h2 class="fw-bold mb-1">Public Inquiries &amp; Contact Messages</h2>
                <p class="text-muted mb-0">Help desk messages submitted by visitors, families, and recovery seekers.</p>
            </div>
            <a href="${pageContext.request.contextPath}/admin/feedback" class="btn btn-outline-primary btn-sm">
                <i class="bi bi-star me-1"></i> User Feedback
            </a>
        </div>

        <!-- Filter Bar -->
        <div class="card card-custom p-3 bg-white mb-4">
            <form action="${pageContext.request.contextPath}/admin/messages" method="get" class="row g-2 align-items-center">
                <div class="col-md-4">
                    <select class="form-select" name="status">
                        <option value="">All Message Statuses</option>
                        <option value="NEW" ${selectedStatus == 'NEW' ? 'selected' : ''}>New / Unread</option>
                        <option value="REPLIED" ${selectedStatus == 'REPLIED' ? 'selected' : ''}>Replied</option>
                        <option value="CLOSED" ${selectedStatus == 'CLOSED' ? 'selected' : ''}>Closed / Resolved</option>
                    </select>
                </div>
                <div class="col-md-2">
                    <button type="submit" class="btn btn-primary w-100">Filter</button>
                </div>
            </form>
        </div>

        <!-- Messages List -->
        <div class="card card-custom p-4 bg-white">
            <c:choose>
                <c:when test="${empty messages}">
                    <div class="empty-state py-5 text-center">
                        <i class="bi bi-envelope-check text-muted display-4 mb-3 d-block"></i>
                        <h5 class="fw-bold">No contact messages</h5>
                        <p class="text-muted mb-0">Inquiries submitted through the Contact Us page will appear here.</p>
                    </div>
                </c:when>
                <c:otherwise>
                    <div class="accordion accordion-flush" id="messagesAccordion">
                        <c:forEach var="m" items="${messages}" varStatus="status">
                            <div class="accordion-item border rounded mb-3 overflow-hidden">
                                <h2 class="accordion-header" id="heading${m.messageId}">
                                    <button class="accordion-button collapsed py-3" type="button" data-bs-toggle="collapse" data-bs-target="#collapse${m.messageId}">
                                        <div class="d-flex flex-wrap align-items-center justify-content-between w-100 me-3">
                                            <div>
                                                <span class="badge ${m.status == 'NEW' ? 'bg-danger' : (m.status == 'REPLIED' ? 'bg-success' : 'bg-secondary')} me-2">
                                                    <c:out value="${m.status}"/>
                                                </span>
                                                <strong class="me-2"><c:out value="${m.subject}"/></strong>
                                                <span class="text-muted small">&bull; <c:out value="${m.fullName}"/> (<c:out value="${m.email}"/>)</span>
                                            </div>
                                            <div class="text-muted small mt-1 mt-md-0">
                                                <c:out value="${m.createdAt}"/>
                                            </div>
                                        </div>
                                    </button>
                                </h2>
                                <div id="collapse${m.messageId}" class="accordion-collapse collapse" data-bs-parent="#messagesAccordion">
                                    <div class="accordion-body bg-light p-4">
                                        <div class="card card-custom p-3 bg-white mb-3">
                                            <div class="row text-muted small mb-3">
                                                <div class="col-md-4"><strong>Sender:</strong> <c:out value="${m.fullName}"/></div>
                                                <div class="col-md-4"><strong>Email:</strong> <a href="mailto:${m.email}"><c:out value="${m.email}"/></a></div>
                                                <c:if test="${m.phone != null}">
                                                    <div class="col-md-4"><strong>Phone:</strong> <c:out value="${m.phone}"/></div>
                                                </c:if>
                                            </div>
                                            <h6 class="fw-bold mb-2">Message Content:</h6>
                                            <p class="mb-0 text-secondary" style="white-space: pre-wrap;"><c:out value="${m.message}"/></p>
                                        </div>

                                        <c:if test="${m.adminReply != null && !empty m.adminReply}">
                                            <div class="card card-custom p-3 bg-white border-start border-success border-4 mb-3">
                                                <div class="d-flex justify-content-between text-muted small mb-2">
                                                    <strong class="text-success"><i class="bi bi-reply-fill me-1"></i>Administrator Response</strong>
                                                    <span><c:out value="${m.repliedAt}"/></span>
                                                </div>
                                                <p class="mb-0 text-secondary" style="white-space: pre-wrap;"><c:out value="${m.adminReply}"/></p>
                                            </div>
                                        </c:if>

                                        <!-- Reply Form -->
                                        <div class="card card-custom p-3 bg-white">
                                            <form action="${pageContext.request.contextPath}/admin/message-reply" method="post">
                                                <input type="hidden" name="messageId" value="${m.messageId}">
                                                <label class="form-label fw-semibold mb-2">Record Admin Reply / Resolution Note:</label>
                                                <textarea class="form-control mb-3" name="replyText" rows="3" placeholder="Enter response note sent to the user..." required></textarea>
                                                <div class="d-flex justify-content-between align-items-center">
                                                    <button type="submit" class="btn btn-sm btn-primary">
                                                        <i class="bi bi-send me-1"></i> Save Reply &amp; Mark Replied
                                                    </button>
                                                    <a href="${pageContext.request.contextPath}/admin/message-status" 
                                                       onclick="event.preventDefault(); document.getElementById('closeForm${m.messageId}').submit();" 
                                                       class="btn btn-sm btn-outline-secondary">
                                                        Mark Closed
                                                    </a>
                                                </div>
                                            </form>
                                            <form id="closeForm${m.messageId}" action="${pageContext.request.contextPath}/admin/message-status" method="post" style="display:none;">
                                                <input type="hidden" name="messageId" value="${m.messageId}">
                                                <input type="hidden" name="status" value="CLOSED">
                                            </form>
                                        </div>
                                    </div>
                                </div>
                            </div>
                        </c:forEach>
                    </div>
                </c:otherwise>
            </c:choose>
        </div>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
