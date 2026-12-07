<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="Clinical Session Record - Restraint Obsession" />
</jsp:include>

<div class="dashboard-container">
    <jsp:include page="/WEB-INF/views/common/sidebar.jsp" />

    <div class="dashboard-main">
        <div class="d-flex align-items-center justify-content-between mb-4">
            <div>
                <a href="${pageContext.request.contextPath}/counselor/appointment-detail?id=${appointment.appointmentId}" class="btn btn-outline-secondary btn-sm mb-2">
                    <i class="bi bi-arrow-left me-1"></i> Back to Appointment
                </a>
                <h2 class="fw-bold mb-0">
                    <c:out value="${record != null ? 'Edit Clinical Record' : 'Document Clinical Session'}"/>
                </h2>
                <p class="text-muted mb-0">Session for member: <strong><c:out value="${appointment.memberName}"/></strong> on <c:out value="${appointment.appointmentDate}"/></p>
            </div>
        </div>

        <div class="row">
            <div class="col-lg-8">
                <div class="card card-custom p-4 p-md-5 bg-white">
                    <form action="${pageContext.request.contextPath}/counselor/save-record" method="post" class="needs-validation" novalidate>
                        <input type="hidden" name="appointmentId" value="${appointment.appointmentId}">

                        <div class="mb-4">
                            <label for="sessionSummary" class="form-label fw-semibold">Clinical Session Summary <span class="text-danger">*</span></label>
                            <textarea class="form-control" id="sessionSummary" name="sessionSummary" rows="6" 
                                      placeholder="Document the clinical evaluation, progress observed, therapeutic techniques used, and key dialogue points..." required><c:out value='${record != null ? record.sessionSummary : ""}'/></textarea>
                            <div class="invalid-feedback">Please enter a session summary.</div>
                        </div>

                        <div class="mb-4">
                            <label for="recommendations" class="form-label fw-semibold">Action Plan &amp; Home Recommendations</label>
                            <textarea class="form-control" id="recommendations" name="recommendations" rows="4" 
                                      placeholder="Self-restraint exercises, journaling prompts, mindfulness triggers, or lifestyle modifications prescribed to the member..."><c:out value='${record != null ? record.recommendations : ""}'/></textarea>
                            <small class="text-muted">These recommendations will be visible to the member in their appointment summary.</small>
                        </div>

                        <div class="mb-3 form-check">
                            <input type="checkbox" class="form-check-input" id="followUpRequired" name="followUpRequired" 
                                   value="true" ${record != null && record.followUpRequired ? 'checked' : ''}
                                   onchange="document.getElementById('followUpDateContainer').style.display = this.checked ? 'block' : 'none';">
                            <label class="form-check-label fw-semibold" for="followUpRequired">
                                Follow-up Session Advised
                            </label>
                        </div>

                        <div class="mb-4" id="followUpDateContainer" style="display: ${record != null && record.followUpRequired ? 'block' : 'none'};">
                            <label for="followUpDate" class="form-label fw-semibold">Suggested Follow-up Date</label>
                            <input type="date" class="form-control w-auto" id="followUpDate" name="followUpDate" 
                                   value="<c:out value='${record != null ? record.followUpDate : ""}'/>">
                        </div>

                        <button type="submit" class="btn btn-primary px-4 py-2">
                            <i class="bi bi-save me-1"></i> Save Clinical Record
                        </button>
                    </form>
                </div>
            </div>

            <div class="col-lg-4">
                <div class="card card-custom p-4 bg-white mb-4">
                    <h5 class="fw-bold mb-3"><i class="bi bi-shield-check text-success me-2"></i>Documentation Ethics</h5>
                    <p class="small text-secondary mb-2">
                        Clinical summaries should be objective, professional, and therapeutic.
                    </p>
                    <ul class="small text-muted ps-3 mb-0">
                        <li class="mb-1">Focus on therapeutic progress and behavioral goals.</li>
                        <li class="mb-1">Encourage accountability and small, incremental victories.</li>
                        <li class="mb-0">Keep records respectful, confidential, and evidence-informed.</li>
                    </ul>
                </div>
            </div>
        </div>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
