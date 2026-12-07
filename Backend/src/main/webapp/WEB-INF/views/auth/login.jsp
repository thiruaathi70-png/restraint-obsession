<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="Sign In - Restraint Obsession" />
</jsp:include>

<div class="container py-5 my-md-4">
    <div class="row justify-content-center">
        <div class="col-md-7 col-lg-5">
            <div class="card card-custom p-4 p-md-5 bg-white">
                <div class="text-center mb-4">
                    <div class="card-icon-wrapper mx-auto mb-2">
                        <i class="bi bi-box-arrow-in-right"></i>
                    </div>
                    <h3 class="fw-bold mb-1">Welcome Back</h3>
                    <p class="text-muted small">Sign in to your Restraint Obsession account</p>
                </div>

                <c:if test="${param.registered == '1'}">
                    <div class="alert alert-success small d-flex align-items-center">
                        <i class="bi bi-check-circle-fill me-2 fs-5"></i>
                        <span>Registration completed! Please log in with your credentials.</span>
                    </div>
                </c:if>

                <c:if test="${param.counselor_registered == '1'}">
                    <div class="alert alert-info small d-flex align-items-center">
                        <i class="bi bi-info-circle-fill me-2 fs-5"></i>
                        <span>Counselor application submitted! You can log in to check your application review status.</span>
                    </div>
                </c:if>

                <c:if test="${param.logout == '1'}">
                    <div class="alert alert-info small d-flex align-items-center">
                        <i class="bi bi-info-circle-fill me-2 fs-5"></i>
                        <span>You have been signed out safely.</span>
                    </div>
                </c:if>

                <c:if test="${param.reset == '1'}">
                    <div class="alert alert-success small d-flex align-items-center">
                        <i class="bi bi-check-circle-fill me-2 fs-5"></i>
                        <span>Password reset successfully! Please sign in with your new password.</span>
                    </div>
                </c:if>

                <div class="mb-3">
                    <label class="form-label fw-semibold small">Account Portal</label>
                    <div class="btn-group w-100" role="group" id="jspRoleSelector">
                        <button type="button" class="btn btn-outline-primary active" data-role="member">Member</button>
                        <button type="button" class="btn btn-outline-primary" data-role="counselor">Counselor</button>
                        <button type="button" class="btn btn-outline-secondary" data-role="admin">Admin</button>
                    </div>
                </div>

                <form action="${pageContext.request.contextPath}/login" method="post" class="needs-validation" novalidate>
                    <div class="mb-3">
                        <label for="email" class="form-label fw-semibold">Email Address <span class="text-danger">*</span></label>
                        <div class="input-group">
                            <span class="input-group-text bg-light"><i class="bi bi-envelope"></i></span>
                            <input type="email" class="form-control" id="email" name="email" 
                                   value="<c:out value='${email}'/>" placeholder="name@example.com" required autofocus>
                        </div>
                        <div class="invalid-feedback">Please enter your registered email.</div>
                    </div>

                    <div class="mb-4">
                        <div class="d-flex justify-content-between align-items-center mb-1">
                            <label for="password" class="form-label fw-semibold mb-0">Password <span class="text-danger">*</span></label>
                            <a id="jspForgotPasswordLink" href="${pageContext.request.contextPath}/forgot-password?role=member" class="small text-muted">Forgot Password?</a>
                        </div>
                        <div class="input-group">
                            <span class="input-group-text bg-light"><i class="bi bi-lock"></i></span>
                            <input type="password" class="form-control" id="password" name="password" 
                                   placeholder="Enter your password" required>
                        </div>
                        <div class="invalid-feedback">Please enter your password.</div>
                    </div>

                    <button type="submit" class="btn btn-primary w-100 py-2 fw-bold">
                        <i class="bi bi-box-arrow-in-right me-1"></i> Sign In
                    </button>
                </form>

                <script>
                    (function () {
                        const buttons = document.querySelectorAll('#jspRoleSelector [data-role]');
                        const fpLink = document.getElementById('jspForgotPasswordLink');
                        const ctx = '${pageContext.request.contextPath}';
                        buttons.forEach(function (btn) {
                            btn.addEventListener('click', function () {
                                buttons.forEach(function (b) { b.classList.remove('active'); });
                                btn.classList.add('active');
                                const role = btn.getAttribute('data-role');
                                if (fpLink) {
                                    if (role === 'admin') {
                                        fpLink.classList.add('d-none');
                                    } else {
                                        fpLink.classList.remove('d-none');
                                        fpLink.setAttribute('href', ctx + '/forgot-password?role=' + encodeURIComponent(role));
                                    }
                                }
                            });
                        });
                    })();
                </script>

                <hr class="my-4">

                <div class="text-center small">
                    <p class="text-muted mb-1">Don't have an account yet?</p>
                    <div class="d-flex justify-content-center gap-3">
                        <a href="${pageContext.request.contextPath}/register" class="fw-bold">
                            <i class="bi bi-person me-1"></i>Member Sign Up
                        </a>
                        <span class="text-muted">|</span>
                        <a href="${pageContext.request.contextPath}/register-counselor" class="fw-bold text-success">
                            <i class="bi bi-clipboard2-pulse me-1"></i>Counselor Application
                        </a>
                    </div>
                </div>
            </div>
        </div>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
