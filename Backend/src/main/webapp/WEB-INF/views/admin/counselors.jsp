<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="Counselor Verification &amp; Approvals - Restraint Obsession" />
</jsp:include>

<div class="dashboard-container">
    <jsp:include page="/WEB-INF/views/common/sidebar.jsp" />

    <div class="dashboard-main">
        <div class="d-flex flex-wrap align-items-center justify-content-between mb-4">
            <div>
                <h2 class="fw-bold mb-1">Counselor Approvals &amp; Management</h2>
                <p class="text-muted mb-0">Review counselor qualifications, credentials, licenses, and approve or reject applications.</p>
            </div>
            <div class="text-muted">
                Total Counselors: <strong class="text-dark"><c:out value="${totalCounselors}"/></strong>
            </div>
        </div>

        <!-- Filter Bar -->
        <div class="card card-custom p-3 bg-white mb-4">
            <form action="${pageContext.request.contextPath}/admin/counselors" method="get" class="row g-2 align-items-center">
                <div class="col-md-6">
                    <div class="input-group">
                        <span class="input-group-text bg-light"><i class="bi bi-search"></i></span>
                        <input type="text" class="form-control" name="q" placeholder="Search by name, email, specialization, license..." value="<c:out value='${searchQuery}'/>">
                    </div>
                </div>
                <div class="col-md-3">
                    <select class="form-select" name="status">
                        <option value="">All Statuses</option>
                        <option value="PENDING" ${selectedStatus == 'PENDING' ? 'selected' : ''}>Pending Verification</option>
                        <option value="APPROVED" ${selectedStatus == 'APPROVED' ? 'selected' : ''}>Approved &amp; Active</option>
                        <option value="REJECTED" ${selectedStatus == 'REJECTED' ? 'selected' : ''}>Rejected</option>
                    </select>
                </div>
                <div class="col-md-3 d-flex gap-2">
                    <button type="submit" class="btn btn-primary w-100">Filter</button>
                    <a href="${pageContext.request.contextPath}/admin/counselors" class="btn btn-outline-secondary" title="Reset">
                        <i class="bi bi-arrow-counterclockwise"></i>
                    </a>
                </div>
            </form>
        </div>

        <!-- Counselors List -->
        <div class="card card-custom p-4 bg-white">
            <c:choose>
                <c:when test="${empty counselors}">
                    <div class="empty-state py-5 text-center">
                        <i class="bi bi-clipboard2-check text-muted display-4 mb-3 d-block"></i>
                        <h5 class="fw-bold">No counselors found</h5>
                        <p class="text-muted mb-0">No counselor profiles match your search criteria.</p>
                    </div>
                </c:when>
                <c:otherwise>
                    <div class="table-responsive">
                        <table class="table table-hover align-middle">
                            <thead class="table-light">
                                <tr>
                                    <th style="width: 60px;">S.No</th>
                                    <th>Counselor</th>
                                    <th>Qualifications &amp; License</th>
                                    <th>Experience</th>
                                    <th>Applied On</th>
                                    <th>Approval Status</th>
                                    <th class="text-end">Verification Actions</th>
                                </tr>
                            </thead>
                            <tbody>
                                <c:forEach var="c" items="${counselors}" varStatus="status">
                                    <tr>
                                        <td class="fw-semibold text-secondary">
                                            <c:choose>
                                                <c:when test="${not empty currentPage && currentPage > 1}">
                                                    <c:out value="${((currentPage - 1) * 15) + status.count}"/>
                                                </c:when>
                                                <c:otherwise>
                                                    <c:out value="${status.count}"/>
                                                </c:otherwise>
                                            </c:choose>
                                        </td>
                                        <td>
                                            <div class="fw-bold"><c:out value="${c.fullName}"/></div>
                                            <div class="small text-muted"><c:out value="${c.email}"/></div>
                                            <c:if test="${c.phone != null}">
                                                <div class="small text-muted"><i class="bi bi-telephone me-1"></i><c:out value="${c.phone}"/></div>
                                            </c:if>
                                        </td>
                                        <td>
                                            <div class="fw-semibold"><c:out value="${c.qualification}"/></div>
                                            <div class="small text-primary"><c:out value="${c.specialization}"/></div>
                                            <c:if test="${c.licenseNumber != null}">
                                                <div class="small text-muted">License: <span class="font-monospace"><c:out value="${c.licenseNumber}"/></span></div>
                                            </c:if>
                                            <c:if test="${c.documentPath != null && !empty c.documentPath}">
                                                <div class="mt-1">
                                                    <a href="${pageContext.request.contextPath}/api/admin/documents?userId=${c.userId}" target="_blank" class="badge bg-primary text-white text-decoration-none">
                                                        <i class="bi bi-file-earmark-arrow-down me-1"></i> View Submitted Document
                                                    </a>
                                                </div>
                                            </c:if>
                                        </td>
                                        <td>
                                            <span class="badge bg-light text-dark border">
                                                <c:out value="${c.experienceYears}"/> years
                                            </span>
                                        </td>
                                        <td class="small text-muted"><c:out value="${c.createdAt}"/></td>
                                         <td>
                                             <span class="badge ${c.approvalStatus == 'APPROVED' ? 'bg-success' : (c.approvalStatus == 'PENDING' ? 'bg-warning text-dark' : 'bg-danger')}">
                                                 <c:out value="${c.approvalStatus}"/>
                                             </span>
                                             <c:if test="${c.approvalStatus != 'PENDING'}">
                                                 <div class="mt-1">
                                                     <span class="badge ${c.emailDeliveryStatus == 'SENT' ? 'bg-info text-dark' : (c.emailDeliveryStatus == 'MOCK_SENT' ? 'bg-secondary' : (c.emailDeliveryStatus == 'FAILED' ? 'bg-danger' : 'bg-light text-dark border'))}">
                                                         Email: <c:out value="${empty c.emailDeliveryStatus ? 'NOT_SENT' : c.emailDeliveryStatus}"/>
                                                     </span>
                                                 </div>
                                             </c:if>
                                             <c:if test="${c.approvalStatus == 'REJECTED' && c.rejectionReason != null}">
                                                 <div class="small text-danger mt-1">Reason: <c:out value="${c.rejectionReason}"/></div>
                                             </c:if>
                                         </td>
                                         <td class="text-end">
                                             <c:choose>
                                                 <c:when test="${c.approvalStatus == 'PENDING'}">
                                                     <div class="d-flex justify-content-end gap-2">
                                                         <form action="${pageContext.request.contextPath}/admin/counselor-action" method="post" class="d-inline" onsubmit="return confirm('Accept and activate counselor application for ${c.fullName}?');">
                                                             <input type="hidden" name="userId" value="${c.userId}">
                                                             <input type="hidden" name="action" value="APPROVE">
                                                             <button type="submit" class="btn btn-sm btn-success">
                                                                 <i class="bi bi-check-circle me-1"></i> Accept
                                                             </button>
                                                         </form>
                                                         <button type="button" class="btn btn-sm btn-outline-danger" data-bs-toggle="modal" data-bs-target="#rejectModal${c.userId}">
                                                             <i class="bi bi-x-circle me-1"></i> Reject
                                                         </button>
                                                     </div>

                                                     <!-- Rejection Modal -->
                                                     <div class="modal fade" id="rejectModal${c.userId}" tabindex="-1" aria-hidden="true">
                                                         <div class="modal-dialog">
                                                             <div class="modal-content text-start">
                                                                 <form action="${pageContext.request.contextPath}/admin/counselor-action" method="post">
                                                                     <div class="modal-header">
                                                                         <h5 class="modal-title">Reject Counselor Application</h5>
                                                                         <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button>
                                                                     </div>
                                                                     <div class="modal-body">
                                                                         <p>You are about to reject the counselor application for <strong><c:out value="${c.fullName}"/></strong>.</p>
                                                                         <input type="hidden" name="userId" value="${c.userId}">
                                                                         <input type="hidden" name="action" value="REJECT">
                                                                         <div class="mb-3">
                                                                             <label class="form-label fw-semibold">Rejection Reason <span class="text-muted fw-normal">(Optional)</span></label>
                                                                             <textarea class="form-control" name="rejectionReason" rows="3" placeholder="Optional note to include in the decision email if provided..."></textarea>
                                                                         </div>
                                                                     </div>
                                                                     <div class="modal-footer">
                                                                         <button type="button" class="btn btn-secondary" data-bs-dismiss="modal">Cancel</button>
                                                                         <button type="submit" class="btn btn-danger">Confirm Rejection</button>
                                                                     </div>
                                                                 </form>
                                                             </div>
                                                         </div>
                                                     </div>
                                                 </c:when>
                                                 <c:otherwise>
                                                     <div class="d-flex justify-content-end align-items-center gap-2">
                                                         <span class="badge ${c.approvalStatus == 'APPROVED' ? 'bg-light text-success border' : 'bg-light text-danger border'}">
                                                             <i class="bi ${c.approvalStatus == 'APPROVED' ? 'bi-shield-check' : 'bi-lock'} me-1"></i>
                                                             <c:out value="${c.approvalStatus == 'APPROVED' ? 'Approved & Active' : 'Rejected (Inactive)'}"/>
                                                         </span>
                                                         <form action="${pageContext.request.contextPath}/admin/counselor-action" method="post" class="d-inline">
                                                             <input type="hidden" name="userId" value="${c.userId}">
                                                             <input type="hidden" name="action" value="RETRY_EMAIL">
                                                             <button type="submit" class="btn btn-sm btn-outline-primary" title="Resend decision notification email">
                                                                 <i class="bi bi-envelope-arrow-up me-1"></i> Retry Email
                                                             </button>
                                                         </form>
                                                     </div>
                                                 </c:otherwise>
                                             </c:choose>
                                         </td>
                                    </tr>
                                </c:forEach>
                            </tbody>
                        </table>
                    </div>

                    <!-- Pagination -->
                    <c:if test="${totalPages > 1}">
                        <nav aria-label="Counselors page navigation" class="mt-4">
                            <ul class="pagination justify-content-center mb-0">
                                <li class="page-item ${currentPage <= 1 ? 'disabled' : ''}">
                                    <a class="page-link" href="${pageContext.request.contextPath}/admin/counselors?page=${currentPage - 1}&q=${searchQuery}&status=${selectedStatus}">Previous</a>
                                </li>
                                <c:forEach begin="1" end="${totalPages}" var="p">
                                    <li class="page-item ${p == currentPage ? 'active' : ''}">
                                        <a class="page-link" href="${pageContext.request.contextPath}/admin/counselors?page=${p}&q=${searchQuery}&status=${selectedStatus}"><c:out value="${p}"/></a>
                                    </li>
                                </c:forEach>
                                <li class="page-item ${currentPage >= totalPages ? 'disabled' : ''}">
                                    <a class="page-link" href="${pageContext.request.contextPath}/admin/counselors?page=${currentPage + 1}&q=${searchQuery}&status=${selectedStatus}">Next</a>
                                </li>
                            </ul>
                        </nav>
                    </c:if>
                </c:otherwise>
            </c:choose>
        </div>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
