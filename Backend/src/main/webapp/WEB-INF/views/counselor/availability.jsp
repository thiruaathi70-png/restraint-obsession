<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="Manage Availability - Restraint Obsession" />
</jsp:include>

<div class="dashboard-container">
    <jsp:include page="/WEB-INF/views/common/sidebar.jsp" />

    <div class="dashboard-main">
        <div class="d-flex align-items-center justify-content-between mb-4">
            <div>
                <h2 class="fw-bold mb-1">Weekly Counseling Availability</h2>
                <p class="text-muted mb-0">Define days and hours when you are available for recovery counseling appointments.</p>
            </div>
            <a href="${pageContext.request.contextPath}/counselor/profile" class="btn btn-outline-secondary btn-sm">
                <i class="bi bi-person me-1"></i> Back to Profile
            </a>
        </div>

        <div class="row">
            <!-- Add Slot Form -->
            <div class="col-lg-4 mb-4">
                <div class="card card-custom p-4 bg-white">
                    <h5 class="fw-bold mb-3"><i class="bi bi-plus-circle text-primary me-2"></i>Add Availability Slot</h5>
                    <form action="${pageContext.request.contextPath}/counselor/add-availability" method="post" class="needs-validation" novalidate>
                        <div class="mb-3">
                            <label for="dayOfWeek" class="form-label fw-semibold">Day of Week <span class="text-danger">*</span></label>
                            <select class="form-select" id="dayOfWeek" name="dayOfWeek" required>
                                <option value="" selected disabled>Select Day</option>
                                <option value="Monday">Monday</option>
                                <option value="Tuesday">Tuesday</option>
                                <option value="Wednesday">Wednesday</option>
                                <option value="Thursday">Thursday</option>
                                <option value="Friday">Friday</option>
                                <option value="Saturday">Saturday</option>
                                <option value="Sunday">Sunday</option>
                            </select>
                            <div class="invalid-feedback">Please select a day.</div>
                        </div>

                        <div class="row g-2 mb-3">
                            <div class="col-6">
                                <label for="startTime" class="form-label fw-semibold">Start Time <span class="text-danger">*</span></label>
                                <input type="time" class="form-control" id="startTime" name="startTime" required>
                                <div class="invalid-feedback">Required.</div>
                            </div>
                            <div class="col-6">
                                <label for="endTime" class="form-label fw-semibold">End Time <span class="text-danger">*</span></label>
                                <input type="time" class="form-control" id="endTime" name="endTime" required>
                                <div class="invalid-feedback">Required.</div>
                            </div>
                        </div>

                        <div class="mb-4">
                            <label for="duration" class="form-label fw-semibold">Session Duration (Minutes) <span class="text-danger">*</span></label>
                            <select class="form-select" id="duration" name="duration" required>
                                <option value="" selected disabled>Select Duration</option>
                                <option value="30">30 Minutes</option>
                                <option value="45">45 Minutes</option>
                                <option value="60">60 Minutes</option>
                            </select>
                        </div>

                        <button type="submit" class="btn btn-primary w-100">
                            <i class="bi bi-calendar-plus me-1"></i> Add Weekly Slot
                        </button>
                    </form>
                </div>
            </div>

            <!-- Existing Slots List -->
            <div class="col-lg-8">
                <div class="card card-custom p-4 bg-white">
                    <h5 class="fw-bold mb-3"><i class="bi bi-clock-history text-primary me-2"></i>Current Schedule</h5>

                    <c:choose>
                        <c:when test="${empty availabilityList}">
                            <div class="empty-state py-5 text-center">
                                <i class="bi bi-calendar-x text-muted display-4 mb-3 d-block"></i>
                                <h5 class="fw-bold">No availability slots configured yet</h5>
                                <p class="text-muted mb-0">Use the form on the left to set your regular counseling hours so members know when to book sessions.</p>
                            </div>
                        </c:when>
                        <c:otherwise>
                            <div class="table-responsive">
                                <table class="table table-hover align-middle">
                                    <thead class="table-light">
                                        <tr>
                                            <th style="width: 50px;">S.No</th>
                                            <th>Day</th>
                                            <th>Time Window</th>
                                            <th>Session Length</th>
                                            <th>Status</th>
                                            <th class="text-end">Actions</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <c:forEach var="slot" items="${availabilityList}" varStatus="status">
                                            <tr>
                                                <td class="fw-semibold text-secondary"><c:out value="${status.count}"/></td>
                                                <td class="fw-semibold text-capitalize">
                                                    <i class="bi bi-calendar3 me-1 text-primary"></i> <c:out value="${slot.dayOfWeek}"/>
                                                </td>
                                                <td>
                                                    <c:out value="${slot.startTime}"/> &mdash; <c:out value="${slot.endTime}"/>
                                                </td>
                                                <td>
                                                    <span class="badge bg-light text-dark border">
                                                        <c:out value="${slot.sessionDurationMinutes}"/> min
                                                    </span>
                                                </td>
                                                <td>
                                                    <c:choose>
                                                        <c:when test="${slot.available}">
                                                            <span class="badge bg-success">Active</span>
                                                        </c:when>
                                                        <c:otherwise>
                                                            <span class="badge bg-secondary">Inactive</span>
                                                        </c:otherwise>
                                                    </c:choose>
                                                </td>
                                                <td class="text-end">
                                                    <form action="${pageContext.request.contextPath}/counselor/delete-availability" method="post" class="d-inline" onsubmit="return confirm('Remove this availability slot?');">
                                                        <input type="hidden" name="availabilityId" value="${slot.availabilityId}">
                                                        <button type="submit" class="btn btn-outline-danger btn-sm" title="Remove slot">
                                                            <i class="bi bi-trash"></i>
                                                        </button>
                                                    </form>
                                                </td>
                                            </tr>
                                        </c:forEach>
                                    </tbody>
                                </table>
                            </div>
                        </c:otherwise>
                    </c:choose>
                </div>
            </div>
        </div>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
