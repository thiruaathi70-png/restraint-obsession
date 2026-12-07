<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="${group != null ? 'Edit Support Group' : 'Create Support Group'} - Restraint Obsession" />
</jsp:include>

<div class="dashboard-container">
    <jsp:include page="/WEB-INF/views/common/sidebar.jsp" />

    <div class="dashboard-main">
        <div class="d-flex align-items-center justify-content-between mb-4">
            <div>
                <h2 class="fw-bold mb-1"><c:out value="${group != null ? 'Edit Support Group' : 'Create New Support Group'}"/></h2>
                <p class="text-muted mb-0">Define meeting cadence, category, capacity, and online or in-person guidelines.</p>
            </div>
            <a href="${pageContext.request.contextPath}/admin/support-groups" class="btn btn-outline-secondary btn-sm">
                <i class="bi bi-arrow-left me-1"></i> Back to Groups
            </a>
        </div>

        <div class="card card-custom p-4 p-md-5 bg-white">
            <form action="${pageContext.request.contextPath}/admin/group-save" method="post" class="needs-validation" novalidate>
                <input type="hidden" name="groupId" value="${group != null ? group.groupId : 0}">

                <div class="row g-3 mb-3">
                    <div class="col-md-8">
                        <label for="groupName" class="form-label fw-semibold">Group Name <span class="text-danger">*</span></label>
                        <input type="text" class="form-control" id="groupName" name="groupName" 
                               value="<c:out value='{group != null ? group.groupName : \"\"}'/>" placeholder="e.g., Young Adults Substance Recovery Circle" required>
                        <div class="invalid-feedback">Group name is required.</div>
                    </div>
                    <div class="col-md-4">
                        <label for="category" class="form-label fw-semibold">Category <span class="text-danger">*</span></label>
                        <select class="form-select" id="category" name="category" required>
                            <option value="" ${group == null || empty group.category ? 'selected' : ''} disabled>Select Category</option>
                            <option value="Alcohol Support" ${group != null && group.category == 'Alcohol Support' ? 'selected' : ''}>Alcohol Support</option>
                            <option value="Substance Recovery" ${group != null && group.category == 'Substance Recovery' ? 'selected' : ''}>Substance Recovery</option>
                            <option value="Digital Detox &amp; Gaming" ${group != null && group.category == 'Digital Detox & Gaming' ? 'selected' : ''}>Digital Detox &amp; Gaming</option>
                            <option value="Smoking Cessation" ${group != null && group.category == 'Smoking Cessation' ? 'selected' : ''}>Smoking Cessation</option>
                            <option value="General Recovery" ${group != null && group.category == 'General Recovery' ? 'selected' : ''}>General Recovery</option>
                            <option value="Family &amp; Loved Ones" ${group != null && group.category == 'Family & Loved Ones' ? 'selected' : ''}>Family &amp; Loved Ones</option>
                        </select>
                        <div class="invalid-feedback">Please select a category.</div>
                    </div>
                </div>

                <div class="row g-3 mb-3">
                    <div class="col-md-4">
                        <label for="meetingType" class="form-label fw-semibold">Meeting Format <span class="text-danger">*</span></label>
                        <select class="form-select" id="meetingType" name="meetingType" required>
                            <option value="" ${group == null || empty group.meetingType ? 'selected' : ''} disabled>Select Meeting Format</option>
                            <option value="ONLINE" ${group != null && group.meetingType == 'ONLINE' ? 'selected' : ''}>Online (Virtual Meet / Zoom)</option>
                            <option value="IN_PERSON" ${group != null && group.meetingType == 'IN_PERSON' ? 'selected' : ''}>In-Person</option>
                            <option value="HYBRID" ${group != null && group.meetingType == 'HYBRID' ? 'selected' : ''}>Hybrid</option>
                        </select>
                    </div>
                    <div class="col-md-4">
                        <label for="maxMembers" class="form-label fw-semibold">Max Member Capacity</label>
                        <input type="number" class="form-control" id="maxMembers" name="maxMembers" min="5" max="500" >
                    </div>
                    <div class="col-md-4">
                        <label for="status" class="form-label fw-semibold">Status <span class="text-danger">*</span></label>
                        <select class="form-select" id="status" name="status" required>
                            <option value="" ${group == null || empty group.status ? 'selected' : ''} disabled>Select Status</option>
                            <option value="ACTIVE" ${group != null && group.status == 'ACTIVE' ? 'selected' : ''}>Active</option>
                            <option value="INACTIVE" ${group != null && group.status == 'INACTIVE' ? 'selected' : ''}>Inactive</option>
                        </select>
                    </div>
                </div>

                <div class="mb-3">
                    <label for="meetingDetails" class="form-label fw-semibold">Meeting Schedule &amp; Access Details</label>
                    <input type="text" class="form-control" id="meetingDetails" name="meetingDetails" 
                           value="<c:out value='{group != null ? group.meetingDetails : \"\"}'/>" placeholder="e.g., Every Wednesday 7:00 PM IST via Google Meet / Room 204 Wellness Hall">
                    <div class="form-text">Shared with members after they join the group.</div>
                </div>

                <div class="mb-4">
                    <label for="description" class="form-label fw-semibold">Group Description &amp; Ground Rules <span class="text-danger">*</span></label>
                    <textarea class="form-control" id="description" name="description" rows="5" 
                              placeholder="Describe the group's purpose, target participants, and peer guidelines (confidentiality, non-judgmental space)..." required><c:out value="${group != null ? group.description : ''}"/></textarea>
                    <div class="invalid-feedback">Description is required.</div>
                </div>

                <div class="d-flex justify-content-end gap-2">
                    <a href="${pageContext.request.contextPath}/admin/support-groups" class="btn btn-outline-secondary px-4">Cancel</a>
                    <button type="submit" class="btn btn-primary px-4">
                        <i class="bi bi-check-circle me-1"></i> Save Support Group
                    </button>
                </div>
            </form>
        </div>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
