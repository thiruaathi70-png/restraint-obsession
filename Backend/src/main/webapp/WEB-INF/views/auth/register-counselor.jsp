<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="Counselor Application - Restraint Obsession" />
</jsp:include>

<div class="py-5 bg-light border-bottom">
    <div class="container text-center">
        <span class="badge bg-mint text-white fw-bold px-3 py-2 rounded-pill text-uppercase">Professional Network</span>
        <h1 class="fw-bold mt-2 mb-2">Apply as an Accredited Counselor</h1>
        <p class="text-muted lead mx-auto" style="max-width: 650px;">
            Join our professional network of certified psychologists, addiction therapists, and social workers helping individuals regain control and emotional health.
        </p>
    </div>
</div>

<div class="container py-5">
    <div class="row justify-content-center">
        <div class="col-lg-8">
            <div class="card card-custom p-4 p-md-5 bg-white">
                <div class="alert alert-info border-info-subtle small d-flex align-items-center mb-4">
                    <i class="bi bi-shield-check fs-4 me-3 text-info"></i>
                    <div>
                        <strong>Verification Policy:</strong>
                        All counselor applications are manually reviewed by platform administrators. Your profile will remain in pending status until qualifications and credentials are confirmed.
                    </div>
                </div>

                <form action="${pageContext.request.contextPath}/register-counselor" method="post" enctype="multipart/form-data" class="needs-validation" novalidate>
                    <h5 class="fw-bold mb-3 text-primary"><i class="bi bi-person me-2"></i>Account &amp; Contact Details</h5>
                    
                    <div class="row g-3 mb-3">
                        <div class="col-md-6">
                            <label for="fullName" class="form-label fw-semibold">Full Legal Name <span class="text-danger">*</span></label>
                            <input type="text" class="form-control" id="fullName" name="fullName" 
                                   value="<c:out value='${fullName}'/>" placeholder="Dr. / Mr. / Ms. Full Name" required>
                            <div class="invalid-feedback">Please enter your name.</div>
                        </div>
                        <div class="col-md-6">
                            <label for="email" class="form-label fw-semibold">Professional Email <span class="text-danger">*</span></label>
                            <input type="email" class="form-control" id="email" name="email" 
                                   value="<c:out value='${email}'/>" placeholder="counselor@example.com" required>
                            <div class="invalid-feedback">Please provide a valid email.</div>
                        </div>
                    </div>

                    <div class="row g-3 mb-3">
                        <div class="col-md-4">
                            <label for="phone" class="form-label fw-semibold">Phone Number</label>
                            <input type="tel" class="form-control" id="phone" name="phone" 
                                   value="<c:out value='${phone}'/>" placeholder="e.g. +91 9876543210">
                        </div>
                        <div class="col-md-4">
                            <label for="password" class="form-label fw-semibold">Password <span class="text-danger">*</span></label>
                            <input type="password" class="form-control" id="password" name="password" 
                                   placeholder="At least 6 chars" minlength="6" required>
                            <div class="invalid-feedback">Minimum 6 characters.</div>
                        </div>
                        <div class="col-md-4">
                            <label for="confirmPassword" class="form-label fw-semibold">Confirm Password <span class="text-danger">*</span></label>
                            <input type="password" class="form-control" id="confirmPassword" name="confirmPassword" 
                                   placeholder="Re-enter password" required>
                            <div class="invalid-feedback">Please confirm your password.</div>
                        </div>
                    </div>

                    <hr class="my-4">

                    <h5 class="fw-bold mb-3 text-primary"><i class="bi bi-award me-2"></i>Professional Qualifications &amp; Practice</h5>

                    <div class="row g-3 mb-3">
                        <div class="col-md-6">
                            <label for="qualification" class="form-label fw-semibold">Degree / Qualification <span class="text-danger">*</span></label>
                            <input type="text" class="form-control" id="qualification" name="qualification" 
                                   value="<c:out value='${qualification}'/>" placeholder="e.g. M.Sc Clinical Psychology, MD Psychiatry, MSW" required>
                            <div class="invalid-feedback">Please enter your highest qualification.</div>
                        </div>
                        <div class="col-md-6">
                            <label for="specialization" class="form-label fw-semibold">Primary Specialization <span class="text-danger">*</span></label>
                            <input type="text" class="form-control" id="specialization" name="specialization" 
                                   value="<c:out value='${specialization}'/>" placeholder="e.g. Substance Abuse, Behavioral Addiction, CBT" required>
                            <div class="invalid-feedback">Please specify your specialization.</div>
                        </div>
                    </div>

                    <div class="row g-3 mb-3">
                        <div class="col-md-6">
                            <label for="experienceYears" class="form-label fw-semibold">Years of Clinical Experience</label>
                            <input type="number" class="form-control" id="experienceYears" name="experienceYears" 
                                   value="<c:out value='${experienceYears != null ? experienceYears : 1}'/>" min="0" max="60">
                        </div>
                        <div class="col-md-6">
                            <label for="licenseNumber" class="form-label fw-semibold">Registration / License ID (Optional)</label>
                            <input type="text" class="form-control" id="licenseNumber" name="licenseNumber" 
                                   value="<c:out value='${licenseNumber}'/>" placeholder="e.g. RCI / Medical Council Reg #">
                        </div>
                    </div>

                    <div class="mb-3">
                        <label for="document" class="form-label fw-semibold">Application Document / Credentials <span class="text-danger">*</span></label>
                        <input type="file" class="form-control" id="document" name="document" accept=".pdf,.jpg,.jpeg,.png" required>
                        <div class="form-text small text-muted">Upload your degree certificate, council registration, or ID verification (PDF, JPG, or PNG up to 5 MB).</div>
                        <div class="invalid-feedback">Please upload your credential document.</div>
                    </div>

                    <div class="mb-4">
                        <label for="bio" class="form-label fw-semibold">Professional Bio &amp; Counseling Approach</label>
                        <textarea class="form-control" id="bio" name="bio" rows="4" 
                                  placeholder="Describe your background, therapeutic methodologies (e.g. Motivational Interviewing, CBT), and counseling experience..."><c:out value='${bio}'/></textarea>
                    </div>

                    <button type="submit" class="btn btn-primary w-100 py-2 fw-bold">
                        <i class="bi bi-send me-1"></i> Submit Counselor Application
                    </button>
                </form>

                <hr class="my-4">

                <div class="text-center small">
                    <span class="text-muted">Already applied or registered?</span>
                    <a href="${pageContext.request.contextPath}/login" class="fw-bold ms-1">Log in here</a>
                </div>
            </div>
        </div>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
