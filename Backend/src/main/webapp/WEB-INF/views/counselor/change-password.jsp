<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="Change Password - Restraint Obsession" />
</jsp:include>

<div class="dashboard-container">
    <jsp:include page="/WEB-INF/views/common/sidebar.jsp" />

    <div class="dashboard-main">
        <div class="d-flex align-items-center justify-content-between mb-4">
            <div>
                <h2 class="fw-bold mb-1">Change Account Password</h2>
                <p class="text-muted mb-0">Update your counselor account credentials to keep your profile secure.</p>
            </div>
            <a href="${pageContext.request.contextPath}/counselor/profile" class="btn btn-outline-secondary btn-sm">
                <i class="bi bi-arrow-left me-1"></i> Back to Profile
            </a>
        </div>

        <div class="row">
            <div class="col-md-8 col-lg-6">
                <div class="card card-custom p-4 p-md-5 bg-white">
                    <form action="${pageContext.request.contextPath}/counselor/change-password" method="post" class="needs-validation" novalidate>
                        <div class="mb-3">
                            <label for="currentPassword" class="form-label fw-semibold">Current Password <span class="text-danger">*</span></label>
                            <input type="password" class="form-control" id="currentPassword" name="currentPassword" required>
                            <div class="invalid-feedback">Please enter your current password.</div>
                        </div>

                        <div class="mb-3">
                            <label for="password" class="form-label fw-semibold">New Password <span class="text-danger">*</span></label>
                            <input type="password" class="form-control" id="password" name="newPassword" minlength="6" required>
                            <div class="invalid-feedback">New password must be at least 6 characters.</div>
                        </div>

                        <div class="mb-4">
                            <label for="confirmPassword" class="form-label fw-semibold">Confirm New Password <span class="text-danger">*</span></label>
                            <input type="password" class="form-control" id="confirmPassword" name="confirmPassword" required>
                            <div class="invalid-feedback">Please confirm your new password.</div>
                        </div>

                        <button type="submit" class="btn btn-primary px-4 py-2">
                            <i class="bi bi-shield-lock me-1"></i> Update Password
                        </button>
                    </form>
                </div>
            </div>
        </div>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
