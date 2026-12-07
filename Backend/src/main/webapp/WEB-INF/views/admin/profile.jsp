<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="Admin Profile - Restraint Obsession" />
</jsp:include>

<div class="dashboard-container">
    <jsp:include page="/WEB-INF/views/common/sidebar.jsp" />

    <div class="dashboard-main">
        <div class="d-flex align-items-center justify-content-between mb-4">
            <div>
                <h2 class="fw-bold mb-1">Administrator Profile</h2>
                <p class="text-muted mb-0">Manage system administrator credentials and contact information.</p>
            </div>
            <a href="${pageContext.request.contextPath}/admin/change-password" class="btn btn-outline-primary btn-sm">
                <i class="bi bi-key me-1"></i> Change Password
            </a>
        </div>

        <div class="row">
            <div class="col-lg-7">
                <div class="card card-custom p-4 p-md-5 bg-white">
                    <form action="${pageContext.request.contextPath}/admin/profile" method="post" class="needs-validation" novalidate>
                        <h5 class="fw-bold mb-3 text-primary"><i class="bi bi-shield-person me-2"></i>Account Information</h5>

                        <div class="mb-3">
                            <label for="fullName" class="form-label fw-semibold">Administrator Name <span class="text-danger">*</span></label>
                            <input type="text" class="form-control" id="fullName" name="fullName" 
                                   value="<c:out value='${adminUser.fullName}'/>" required>
                            <div class="invalid-feedback">Name is required.</div>
                        </div>

                        <div class="mb-3">
                            <label for="email" class="form-label fw-semibold">Email Address (System Primary)</label>
                            <input type="email" class="form-control bg-light" id="email" 
                                   value="<c:out value='${adminUser.email}'/>" readonly>
                            <div class="form-text">System administrator email cannot be modified directly from this form.</div>
                        </div>

                        <div class="mb-4">
                            <label for="phone" class="form-label fw-semibold">Emergency Helpline / Phone</label>
                            <input type="tel" class="form-control" id="phone" name="phone" 
                                   value="<c:out value='${adminUser.phone}'/>" placeholder="10-digit number">
                        </div>

                        <div class="d-flex justify-content-end">
                            <button type="submit" class="btn btn-primary px-4">
                                <i class="bi bi-check-circle me-1"></i> Update Profile
                            </button>
                        </div>
                    </form>
                </div>
            </div>

            <div class="col-lg-5 mt-4 mt-lg-0">
                <div class="card card-custom p-4 bg-white mb-4">
                    <h5 class="fw-bold mb-3"><i class="bi bi-shield-lock text-danger me-2"></i>Privilege Details</h5>
                    <ul class="list-unstyled text-muted small mb-0">
                        <li class="mb-2"><strong>Role:</strong> <span class="badge bg-danger ms-1">SUPER_ADMIN</span></li>
                        <li class="mb-2"><strong>Account Status:</strong> <span class="badge bg-success ms-1"><c:out value="${adminUser.accountStatus}"/></span></li>
                        <li class="mb-2"><strong>Account Created:</strong> <c:out value="${adminUser.createdAt}"/></li>
                        <li class="mb-2"><strong>Last Updated:</strong> <c:out value="${adminUser.updatedAt}"/></li>
                    </ul>
                </div>

                <div class="card card-custom p-4 bg-white">
                    <h5 class="fw-bold mb-2"><i class="bi bi-journal-text text-secondary me-2"></i>Security Audit</h5>
                    <p class="text-muted small mb-3">All administrative updates, approvals, blocks, and article publications are timestamped and logged with your IP address.</p>
                    <a href="${pageContext.request.contextPath}/admin/audit-logs" class="btn btn-outline-secondary btn-sm w-100">
                        <i class="bi bi-eye me-1"></i> Inspect System Audit Logs
                    </a>
                </div>
            </div>
        </div>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
