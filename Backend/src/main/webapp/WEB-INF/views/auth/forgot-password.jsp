<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="Forgot Password - Restraint Obsession" />
</jsp:include>

<div class="container py-5 my-md-4">
    <div class="row justify-content-center">
        <div class="col-md-7 col-lg-5">
            <div class="card card-custom p-4 p-md-5 bg-white">
                <div class="text-center mb-4">
                    <h3 class="fw-bold mb-1">Password Recovery</h3>
                    <p class="text-muted small">Available for Member and Counselor accounts only</p>
                </div>

                <c:if test="${not empty error}">
                    <div class="alert alert-danger small"><c:out value="${error}"/></div>
                </c:if>
                <c:if test="${not empty success}">
                    <div class="alert alert-success small"><c:out value="${success}"/></div>
                </c:if>

                <c:choose>
                    <c:when test="${stage == 'VERIFY'}">
                        <form action="${pageContext.request.contextPath}/forgot-password" method="post">
                            <input type="hidden" name="step" value="verify-otp">
                            <input type="hidden" name="role" value="<c:out value='${selectedRole}'/>">
                            <input type="hidden" name="email" value="<c:out value='${email}'/>">
                            <div class="mb-3">
                                <label for="otp" class="form-label fw-semibold">6-Digit OTP</label>
                                <input type="text" class="form-control" id="otp" name="otp" maxlength="6" pattern="\d{6}" required placeholder="Enter 6-digit OTP">
                            </div>
                            <button type="submit" class="btn btn-primary w-100 fw-bold">Verify OTP</button>
                        </form>
                    </c:when>
                    <c:when test="${stage == 'RESET'}">
                        <form action="${pageContext.request.contextPath}/forgot-password" method="post">
                            <input type="hidden" name="step" value="reset">
                            <input type="hidden" name="role" value="<c:out value='${selectedRole}'/>">
                            <input type="hidden" name="email" value="<c:out value='${email}'/>">
                            <div class="mb-3">
                                <label for="newPassword" class="form-label fw-semibold">New Password</label>
                                <input type="password" class="form-control" id="newPassword" name="newPassword" minlength="8" required>
                            </div>
                            <div class="mb-3">
                                <label for="confirmPassword" class="form-label fw-semibold">Confirm New Password</label>
                                <input type="password" class="form-control" id="confirmPassword" name="confirmPassword" minlength="8" required>
                            </div>
                            <button type="submit" class="btn btn-success w-100 fw-bold">Reset Password</button>
                        </form>
                    </c:when>
                    <c:otherwise>
                        <form action="${pageContext.request.contextPath}/forgot-password" method="post">
                            <input type="hidden" name="step" value="send-otp">
                            <div class="mb-3">
                                <label for="role" class="form-label fw-semibold">Account Type <span class="text-danger">*</span></label>
                                <select class="form-select" id="role" name="role" required>
                                    <option value="" ${empty selectedRole ? 'selected' : ''} disabled>Select Role</option>
                                    <option value="MEMBER" ${selectedRole == 'MEMBER' ? 'selected' : ''}>Member</option>
                                    <option value="COUNSELOR" ${selectedRole == 'COUNSELOR' ? 'selected' : ''}>Counselor</option>
                                </select>
                            </div>
                            <div class="mb-3">
                                <label for="email" class="form-label fw-semibold">Registered Email Address</label>
                                <input type="email" class="form-control" id="email" name="email" value="<c:out value='${email}'/>" required>
                            </div>
                            <button type="submit" class="btn btn-primary w-100 fw-bold">Send Recovery OTP</button>
                        </form>
                    </c:otherwise>
                </c:choose>

                <div class="text-center mt-3 small">
                    <a href="${pageContext.request.contextPath}/login">Back to Sign In</a>
                </div>
            </div>
        </div>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
