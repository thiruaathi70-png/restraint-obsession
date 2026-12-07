<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="${addiction != null ? 'Edit Addiction Type' : 'Add Addiction Type'} - Restraint Obsession" />
</jsp:include>

<div class="dashboard-container">
    <jsp:include page="/WEB-INF/views/common/sidebar.jsp" />

    <div class="dashboard-main">
        <div class="d-flex align-items-center justify-content-between mb-4">
            <div>
                <h2 class="fw-bold mb-1"><c:out value="${addiction != null ? 'Edit Addiction Type' : 'Add New Addiction Category'}"/></h2>
                <p class="text-muted mb-0">Configure symptoms, biological/psychological causes, and prevention tips for recovery education.</p>
            </div>
            <a href="${pageContext.request.contextPath}/admin/addictions" class="btn btn-outline-secondary btn-sm">
                <i class="bi bi-arrow-left me-1"></i> Back to Categories
            </a>
        </div>

        <div class="card card-custom p-4 p-md-5 bg-white">
            <form action="${pageContext.request.contextPath}/admin/addiction-save" method="post" class="needs-validation" novalidate>
                <input type="hidden" name="addictionId" value="${addiction != null ? addiction.addictionId : 0}">

                <div class="row g-3 mb-3">
                    <div class="col-md-8">
                        <label for="addictionName" class="form-label fw-semibold">Addiction Name <span class="text-danger">*</span></label>
                        <input type="text" class="form-control" id="addictionName" name="addictionName" 
                               value="<c:out value='{addiction != null ? addiction.addictionName : \"\"}'/>" placeholder="e.g., Alcohol Use Disorder, Nicotine &amp; Vaping, Digital &amp; Gaming Addiction" required>
                        <div class="invalid-feedback">Name is required.</div>
                    </div>
                    <div class="col-md-4">
                        <label for="status" class="form-label fw-semibold">Status <span class="text-danger">*</span></label>
                        <select class="form-select" id="status" name="status" required>
                            <option value="" ${addiction == null || empty addiction.status ? 'selected' : ''} disabled>Select Status</option>
                            <option value="ACTIVE" ${addiction != null && addiction.status == 'ACTIVE' ? 'selected' : ''}>Active (Visible to public)</option>
                            <option value="INACTIVE" ${addiction != null && addiction.status == 'INACTIVE' ? 'selected' : ''}>Inactive (Hidden)</option>
                        </select>
                    </div>
                </div>

                <div class="mb-3">
                    <label for="imagePath" class="form-label fw-semibold">Image URL or Icon Path (Optional)</label>
                    <input type="text" class="form-control" id="imagePath" name="imagePath" 
                           value="<c:out value='{addiction != null ? addiction.imagePath : \"\"}'/>" placeholder="e.g., https://images.unsplash.com/... or relative path">
                </div>

                <div class="mb-3">
                    <label for="shortDescription" class="form-label fw-semibold">Short Summary / Tagline <span class="text-danger">*</span></label>
                    <input type="text" class="form-control" id="shortDescription" name="shortDescription" 
                           value="<c:out value='{addiction != null ? addiction.shortDescription : \"\"}'/>" placeholder="Concise overview shown in cards..." required>
                    <div class="invalid-feedback">Short description is required.</div>
                </div>

                <div class="mb-4">
                    <label for="fullDescription" class="form-label fw-semibold">Comprehensive Overview <span class="text-danger">*</span></label>
                    <textarea class="form-control" id="fullDescription" name="fullDescription" rows="5" 
                              placeholder="Describe the medical and psychological nature of this addiction, cycle of dependence, and impact..." required><c:out value="${addiction != null ? addiction.fullDescription : ''}"/></textarea>
                    <div class="invalid-feedback">Full description is required.</div>
                </div>

                <h5 class="fw-bold mb-3 text-primary"><i class="bi bi-heart-pulse me-2"></i>Clinical &amp; Recovery Guidance</h5>

                <div class="row g-3 mb-4">
                    <div class="col-md-4">
                        <label for="symptoms" class="form-label fw-semibold">Warning Signs &amp; Symptoms</label>
                        <textarea class="form-control" id="symptoms" name="symptoms" rows="5" 
                                  placeholder="Physical and behavioral symptoms (e.g. cravings, irritability, isolation)..."><c:out value="${addiction != null ? addiction.symptoms : ''}"/></textarea>
                    </div>
                    <div class="col-md-4">
                        <label for="causes" class="form-label fw-semibold">Risk Factors &amp; Causes</label>
                        <textarea class="form-control" id="causes" name="causes" rows="5" 
                                  placeholder="Genetic vulnerability, trauma, chronic stress, peer pressure, environmental triggers..."><c:out value="${addiction != null ? addiction.causes : ''}"/></textarea>
                    </div>
                    <div class="col-md-4">
                        <label for="preventionTips" class="form-label fw-semibold">Prevention &amp; Coping Strategies</label>
                        <textarea class="form-control" id="preventionTips" name="preventionTips" rows="5" 
                                  placeholder="Healthy boundaries, trigger identification, mindfulness exercises, support networks..."><c:out value="${addiction != null ? addiction.preventionTips : ''}"/></textarea>
                    </div>
                </div>

                <div class="d-flex justify-content-end gap-2">
                    <a href="${pageContext.request.contextPath}/admin/addictions" class="btn btn-outline-secondary px-4">Cancel</a>
                    <button type="submit" class="btn btn-primary px-4">
                        <i class="bi bi-check-circle me-1"></i> Save Addiction Type
                    </button>
                </div>
            </form>
        </div>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
