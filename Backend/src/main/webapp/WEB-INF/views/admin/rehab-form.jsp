<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="${center != null ? 'Edit Facility' : 'Add Rehab Center'} - Restraint Obsession" />
</jsp:include>

<div class="dashboard-container">
    <jsp:include page="/WEB-INF/views/common/sidebar.jsp" />

    <div class="dashboard-main">
        <div class="d-flex align-items-center justify-content-between mb-4">
            <div>
                <h2 class="fw-bold mb-1"><c:out value="${center != null ? 'Edit Facility' : 'Register New Rehabilitation Center'}"/></h2>
                <p class="text-muted mb-0">Add licensed treatment clinics, contact details, services offered, and location.</p>
            </div>
            <a href="${pageContext.request.contextPath}/admin/rehab-centers" class="btn btn-outline-secondary btn-sm">
                <i class="bi bi-arrow-left me-1"></i> Back to Centers
            </a>
        </div>

        <div class="card card-custom p-4 p-md-5 bg-white">
            <form action="${pageContext.request.contextPath}/admin/rehab-save" method="post" class="needs-validation" novalidate>
                <input type="hidden" name="centerId" value="${center != null ? center.centerId : 0}">

                <div class="row g-3 mb-3">
                    <div class="col-md-8">
                        <label for="centerName" class="form-label fw-semibold">Center / Clinic Name <span class="text-danger">*</span></label>
                        <input type="text" class="form-control" id="centerName" name="centerName" 
                               value="<c:out value='{center != null ? center.centerName : \"\"}'/>" placeholder="e.g., Hope Horizon De-Addiction &amp; Wellness Center" required>
                        <div class="invalid-feedback">Center name is required.</div>
                    </div>
                    <div class="col-md-4">
                        <label for="status" class="form-label fw-semibold">Status <span class="text-danger">*</span></label>
                        <select class="form-select" id="status" name="status" required>
                            <option value="" ${center == null || empty center.status ? 'selected' : ''} disabled>Select Status</option>
                            <option value="ACTIVE" ${center != null && center.status == 'ACTIVE' ? 'selected' : ''}>Active (Visible to public)</option>
                            <option value="INACTIVE" ${center != null && center.status == 'INACTIVE' ? 'selected' : ''}>Inactive (Hidden)</option>
                        </select>
                    </div>
                </div>

                <div class="row g-3 mb-3">
                    <div class="col-md-4">
                        <label for="phone" class="form-label fw-semibold">Helpline / Phone Number</label>
                        <input type="tel" class="form-control" id="phone" name="phone" 
                               value="<c:out value='{center != null ? center.phone : \"\"}'/>" placeholder="e.g., +91 9876543210">
                    </div>
                    <div class="col-md-4">
                        <label for="email" class="form-label fw-semibold">Email Address</label>
                        <input type="email" class="form-control" id="email" name="email" 
                               value="<c:out value='{center != null ? center.email : \"\"}'/>" placeholder="e.g., contact@hopehorizon.org">
                    </div>
                    <div class="col-md-4">
                        <label for="website" class="form-label fw-semibold">Website (Optional)</label>
                        <input type="url" class="form-control" id="website" name="website" 
                               value="<c:out value='{center != null ? center.website : \"\"}'/>" placeholder="https://www.example.com">
                    </div>
                </div>

                <div class="row g-3 mb-3">
                    <div class="col-md-6">
                        <label for="address" class="form-label fw-semibold">Street Address <span class="text-danger">*</span></label>
                        <input type="text" class="form-control" id="address" name="address" 
                               value="<c:out value='{center != null ? center.address : \"\"}'/>" placeholder="Plot No, Street, Landmark" required>
                        <div class="invalid-feedback">Address is required.</div>
                    </div>
                    <div class="col-md-2">
                        <label for="city" class="form-label fw-semibold">City <span class="text-danger">*</span></label>
                        <input type="text" class="form-control" id="city" name="city" 
                               value="<c:out value='{center != null ? center.city : \"\"}'/>" placeholder="City" required>
                        <div class="invalid-feedback">City is required.</div>
                    </div>
                    <div class="col-md-2">
                        <label for="state" class="form-label fw-semibold">State <span class="text-danger">*</span></label>
                        <input type="text" class="form-control" id="state" name="state" 
                               value="<c:out value='{center != null ? center.state : \"\"}'/>" placeholder="State" required>
                        <div class="invalid-feedback">State is required.</div>
                    </div>
                    <div class="col-md-2">
                        <label for="pincode" class="form-label fw-semibold">Pincode</label>
                        <input type="text" class="form-control" id="pincode" name="pincode" 
                               value="<c:out value='{center != null ? center.pincode : \"\"}'/>" placeholder="6-digit ZIP">
                    </div>
                </div>

                <div class="mb-3">
                    <label for="services" class="form-label fw-semibold">Services Offered (Comma separated tags) <span class="text-danger">*</span></label>
                    <input type="text" class="form-control" id="services" name="services" 
                           value="<c:out value='{center != null ? center.services : \"\"}'/>" placeholder="e.g., Medical Detox, Inpatient Rehab, Outpatient Counseling, CBT Therapy, 12-Step Program" required>
                    <div class="invalid-feedback">Please provide services offered.</div>
                </div>

                <div class="mb-3">
                    <label for="imagePath" class="form-label fw-semibold">Photo / Banner URL (Optional)</label>
                    <input type="text" class="form-control" id="imagePath" name="imagePath" 
                           value="<c:out value='{center != null ? center.imagePath : \"\"}'/>" placeholder="https://images.unsplash.com/... or relative path">
                </div>

                <div class="mb-4">
                    <label for="description" class="form-label fw-semibold">Facility Description &amp; Philosophy <span class="text-danger">*</span></label>
                    <textarea class="form-control" id="description" name="description" rows="5" 
                              placeholder="Describe the facility's medical oversight, therapy programs, living arrangements, family inclusion, and admission process..." required><c:out value="${center != null ? center.description : ''}"/></textarea>
                    <div class="invalid-feedback">Description is required.</div>
                </div>

                <div class="d-flex justify-content-end gap-2">
                    <a href="${pageContext.request.contextPath}/admin/rehab-centers" class="btn btn-outline-secondary px-4">Cancel</a>
                    <button type="submit" class="btn btn-primary px-4">
                        <i class="bi bi-check-circle me-1"></i> Save Facility
                    </button>
                </div>
            </form>
        </div>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
 