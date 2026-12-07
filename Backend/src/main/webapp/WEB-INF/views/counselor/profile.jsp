<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="Counselor Profile - Restraint Obsession" />
</jsp:include>

<div class="dashboard-container">
    <jsp:include page="/WEB-INF/views/common/sidebar.jsp" />

    <div class="dashboard-main">
        <div class="d-flex align-items-center justify-content-between mb-4">
            <div>
                <h2 class="fw-bold mb-1">My Professional Profile</h2>
                <p class="text-muted mb-0">Manage your credentials, bio, and contact information visible to recovery seekers.</p>
            </div>
            <a href="${pageContext.request.contextPath}/counselor/change-password" class="btn btn-outline-primary btn-sm">
                <i class="bi bi-key me-1"></i> Change Password
            </a>
        </div>

        <div class="row">
            <div class="col-lg-8">
                <div class="card card-custom p-4 p-md-5 bg-white">
                    <form action="${pageContext.request.contextPath}/counselor/profile" method="post" class="needs-validation" enctype="multipart/form-data" novalidate>
                        <h5 class="fw-bold mb-3 text-primary"><i class="bi bi-person me-2"></i>Account &amp; Contact</h5>

                        <div class="row g-3 mb-3">
                            <div class="col-md-6">
                                <label for="fullName" class="form-label fw-semibold">Full Name <span class="text-danger">*</span></label>
                                <input type="text" class="form-control" id="fullName" name="fullName" 
                                       value="<c:out value='${LOGGED_IN_USER.fullName}'/>" required>
                                <div class="invalid-feedback">Please enter your full name.</div>
                            </div>
                            <div class="col-md-6">
                                <label for="email" class="form-label fw-semibold">Email Address (Read-only)</label>
                                <input type="email" class="form-control bg-light" id="email" 
                                       value="<c:out value='${LOGGED_IN_USER.email}'/>" readonly>
                                <small class="text-muted">Contact admin to request an email change.</small>
                            </div>
                        </div>

                        <div class="row g-3 mb-4">
                            <div class="col-md-6">
                                <label for="phone" class="form-label fw-semibold">Phone Number</label>
                                <input type="tel" class="form-control" id="phone" name="phone" 
                                       value="<c:out value='${LOGGED_IN_USER.phone}'/>" placeholder="10-digit number">
                            </div>
                            <div class="col-md-6">
                                <label for="experienceYears" class="form-label fw-semibold">Experience (Years) <span class="text-danger">*</span></label>
                                <input type="number" min="0" max="60" class="form-control" id="experienceYears" name="experienceYears" 
                                       value="<c:out value='${profile.experienceYears}'/>" required>
                                <div class="invalid-feedback">Please enter years of experience.</div>
                            </div>
                        </div>

                        <h5 class="fw-bold mb-3 text-primary"><i class="bi bi-award me-2"></i>Credentials &amp; Practice</h5>

                        <div class="row g-3 mb-3">
                            <div class="col-md-6">
                                <label for="qualification" class="form-label fw-semibold">Qualification <span class="text-danger">*</span></label>
                                <input type="text" class="form-control" id="qualification" name="qualification" 
                                       value="<c:out value='${profile.qualification}'/>" placeholder="e.g., M.Sc. Clinical Psychology, MBBS Psychiatry" required>
                                <div class="invalid-feedback">Please provide your highest qualification.</div>
                            </div>
                            <div class="col-md-6">
                                <label for="specialization" class="form-label fw-semibold">Specialization <span class="text-danger">*</span></label>
                                <input type="text" class="form-control" id="specialization" name="specialization" 
                                       value="<c:out value='${profile.specialization}'/>" placeholder="e.g., Alcoholism, Substance Abuse, Behavioral Addictions" required>
                                <div class="invalid-feedback">Please provide your area of specialization.</div>
                            </div>
                        </div>

                        <div class="mb-4">
                            <label for="licenseNumber" class="form-label fw-semibold">License / Registration Number</label>
                            <input type="text" class="form-control" id="licenseNumber" name="licenseNumber" 
                                   value="<c:out value='${profile.licenseNumber}'/>" placeholder="e.g., RCI-CRR-12345 or Medical Council Reg No.">
                        </div>

                        <div class="mb-4">
                            <label for="profileImage" class="form-label fw-semibold">Profile Photo</label>
                            <input type="file" class="form-control" id="profileImage" name="profileImage" accept="image/jpeg,image/png,image/jpg">
                            <div class="form-text">Upload JPG, JPEG or PNG (Max 2MB).</div>
                        </div>

                        <div class="mb-4">
                            <label for="bio" class="form-label fw-semibold">Professional Biography</label>
                            <textarea class="form-control" id="bio" name="bio" rows="4" 
                                      placeholder="Share your approach to counseling, background, and how you support clients on their path to recovery..."><c:out value="${profile.bio}"/></textarea>
                            <div class="form-text">This will be visible to members seeking counseling.</div>
                        </div>

                        <div class="d-flex justify-content-end">
                            <button type="submit" class="btn btn-primary px-4 py-2">
                                <i class="bi bi-check-circle me-1"></i> Save Changes
                            </button>
                        </div>
                    </form>
                </div>
            </div>

            <div class="col-lg-4 mt-4 mt-lg-0">
                <div class="card card-custom p-4 bg-white mb-4">
                    <div class="text-center mb-3">
                        <div class="rounded-circle bg-primary text-white d-flex align-items-center justify-content-center mx-auto mb-2 profile-avatar" style="overflow: hidden; width: 80px; height: 80px;">
                            <c:choose>
                                <c:when test="${not empty profile.profileImage}">
                                    <img src="${pageContext.request.contextPath}/${profile.profileImage}" alt="Counselor Avatar" class="w-100 h-100" style="object-fit: cover;" onerror="this.onerror=null; this.src='${pageContext.request.contextPath}/assets/default-avatar.png';">
                                </c:when>
                                <c:when test="${not empty LOGGED_IN_USER.fullName}">
                                    <span class="fs-3 fw-bold"><c:out value="${LOGGED_IN_USER.fullName.substring(0,1).toUpperCase()}"/></span>
                                </c:when>
                                <c:otherwise>
                                    <span class="fs-3 fw-bold">C</span>
                                </c:otherwise>
                            </c:choose>
                        </div>
                        <h5 class="fw-bold mb-0"><c:out value="${LOGGED_IN_USER.fullName}"/></h5>
                        <small class="text-muted"><c:out value="${profile.specialization}"/></small>
                    </div>
                    <h5 class="fw-bold mb-3"><i class="bi bi-shield-check text-success me-2"></i>Status &amp; Verification</h5>
                    <div class="d-flex align-items-center mb-3">
                        <span class="badge bg-success fs-6 px-3 py-2">
                            <i class="bi bi-patch-check-fill me-1"></i> <c:out value="${profile.approvalStatus}"/>
                        </span>
                    </div>
                    <ul class="list-unstyled text-muted small mb-0">
                        <li class="mb-2"><i class="bi bi-calendar-event me-2"></i>Registered: <c:out value="${LOGGED_IN_USER.createdAt}"/></li>
                        <c:if test="${profile.approvedAt != null}">
                            <li class="mb-2"><i class="bi bi-check2-circle text-success me-2"></i>Approved At: <c:out value="${profile.approvedAt}"/></li>
                        </c:if>
                        <li class="mb-2"><i class="bi bi-envelope me-2"></i><c:out value="${LOGGED_IN_USER.email}"/></li>
                        <c:if test="${LOGGED_IN_USER.phone != null}">
                            <li class="mb-2"><i class="bi bi-telephone me-2"></i><c:out value="${LOGGED_IN_USER.phone}"/></li>
                        </c:if>
                    </ul>
                </div>

                <div class="card card-custom p-4 bg-white">
                    <h5 class="fw-bold mb-3"><i class="bi bi-clock-history text-primary me-2"></i>Manage Availability</h5>
                    <p class="text-muted small mb-3">Configure days and time slots during which members can request counseling sessions with you.</p>
                    <a href="${pageContext.request.contextPath}/counselor/availability" class="btn btn-outline-primary btn-sm w-100">
                        <i class="bi bi-calendar3 me-1"></i> Set Weekly Schedule
                    </a>
                </div>
            </div>
        </div>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
