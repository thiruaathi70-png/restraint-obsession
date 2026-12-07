<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<%
    java.time.LocalDate appToday = com.restraintobsession.util.AppTimeUtil.today();
    request.setAttribute("minDate", appToday.toString());
    request.setAttribute("maxDate", appToday.plusDays(2).toString());
%>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="Request Counseling - Restraint Obsession" />
</jsp:include>

<div class="dashboard-container">
    <jsp:include page="/WEB-INF/views/common/sidebar.jsp" />

    <div class="dashboard-main">
        <div class="d-flex align-items-center justify-content-between mb-4">
            <div>
                <h2 class="fw-bold mb-1">Request a Counseling Session</h2>
                <p class="text-muted mb-0">Schedule a safe, private session with an accredited counselor.</p>
            </div>
            <a href="${pageContext.request.contextPath}/member/appointments" class="btn btn-outline-secondary btn-sm">
                <i class="bi bi-arrow-left me-1"></i> Back to Appointments
            </a>
        </div>

        <div class="row">
            <div class="col-lg-8">
                <div class="card card-custom p-4 p-md-5 bg-white">
                    <form action="${pageContext.request.contextPath}/member/request-counseling" method="post" class="needs-validation" novalidate>
                        <!-- Counselor Selection -->
                        <div class="mb-4">
                            <label for="counselorId" class="form-label fw-semibold">
                                Select Counselor <span class="text-danger">*</span>
                            </label>
                            <select class="form-select" id="counselorId" name="counselorId" required>
                                <option value="" disabled ${counselorId == null ? 'selected' : ''}>-- Choose an Approved Counselor --</option>
                                <c:forEach var="c" items="${counselors}">
                                    <option value="${c.userId}" ${counselorId == c.userId ? 'selected' : ''}>
                                        <c:out value="${c.fullName}"/> &mdash; <c:out value="${c.specialization}"/> (<c:out value="${c.experienceYears}"/> yrs exp)
                                    </option>
                                </c:forEach>
                            </select>
                            <div class="invalid-feedback">Please select a counselor.</div>
                            <small class="text-muted">Only verified and accredited counselors appear in this list.</small>
                        </div>

                        <!-- Date & Time -->
                        <div class="row g-3 mb-4">
                            <div class="col-md-6">
                                <label for="appointmentDate" class="form-label fw-semibold">
                                    Appointment Date <span class="text-danger">*</span>
                                </label>
                                <input type="date" class="form-control" id="appointmentDate" name="appointmentDate" 
                                       min="${minDate}" max="${maxDate}" value="<c:out value='${appointmentDate}'/>" required>
                                <div class="invalid-feedback">Please select a valid date within the next 2 days.</div>
                            </div>
                            <div class="col-md-6">
                                <label for="appointmentTime" class="form-label fw-semibold">
                                    Appointment Time <span class="text-danger">*</span>
                                </label>
                                <input type="time" class="form-control" id="appointmentTime" name="appointmentTime" 
                                       value="<c:out value='${appointmentTime}'/>" required>
                                <div class="invalid-feedback">Please select an appointment time.</div>
                            </div>
                        </div>

                        <!-- Session Format -->
                        <div class="mb-4">
                            <label class="form-label fw-semibold d-block">Session Format <span class="text-danger">*</span></label>
                            <div class="form-check form-check-inline">
                                <input class="form-check-input" type="radio" name="counselingType" id="typeOnline" 
                                       value="ONLINE" ${counselingType == 'ONLINE' || counselingType == null ? 'checked' : ''}>
                                <label class="form-check-label" for="typeOnline">
                                    <i class="bi bi-camera-video me-1 text-primary"></i> Online Video / Audio Session
                                </label>
                            </div>
                            <div class="form-check form-check-inline">
                                <input class="form-check-input" type="radio" name="counselingType" id="typeInPerson" 
                                       value="IN_PERSON" ${counselingType == 'IN_PERSON' ? 'checked' : ''}>
                                <label class="form-check-label" for="typeInPerson">
                                    <i class="bi bi-geo-alt me-1 text-success"></i> In-Person Consultation
                                </label>
                            </div>
                        </div>

                        <!-- Reason -->
                        <div class="mb-4">
                            <label for="reason" class="form-label fw-semibold">
                                Reason for Consultation / Primary Concern <span class="text-danger">*</span>
                            </label>
                            <textarea class="form-control" id="reason" name="reason" rows="4" 
                                      placeholder="Briefly describe what you are going through (e.g. tobacco cravings, gaming habits, alcohol triggers, relapse anxiety). This helps your counselor prepare." required><c:out value='${reason}'/></textarea>
                            <div class="invalid-feedback">Please provide a brief reason for counseling.</div>
                        </div>

                        <div class="alert alert-light border small text-muted mb-4">
                            <i class="bi bi-shield-lock-fill text-primary me-1"></i>
                            <strong>Privacy Promise:</strong> Your counseling reason and session history are strictly confidential between you and your counselor.
                        </div>

                        <button type="submit" class="btn btn-primary px-4 py-2 fw-bold">
                            <i class="bi bi-calendar-check me-1"></i> Submit Counseling Request
                        </button>
                    </form>
                </div>
            </div>

            <!-- Guidelines Sidebar -->
            <div class="col-lg-4">
                <div class="card card-custom p-4 bg-white mb-4">
                    <h5 class="fw-bold mb-3"><i class="bi bi-info-circle text-primary me-2"></i>Booking Guidelines</h5>
                    <ul class="list-unstyled small text-secondary mb-0">
                        <li class="mb-2"><i class="bi bi-dot text-primary fs-5"></i> Requests are created in <strong>PENDING</strong> status.</li>
                        <li class="mb-2"><i class="bi bi-dot text-primary fs-5"></i> Once your counselor reviews and approves the request, meeting links or location details will become visible.</li>
                        <li class="mb-2"><i class="bi bi-dot text-primary fs-5"></i> You will receive an immediate in-app notification when the counselor responds.</li>
                        <li class="mb-0"><i class="bi bi-dot text-primary fs-5"></i> You can cancel pending or upcoming requests at any time from <em>My Appointments</em>.</li>
                    </ul>
                </div>

                <div class="card card-custom p-4 bg-light border-dashed">
                    <h6 class="fw-bold text-dark mb-2">Need Immediate Support?</h6>
                    <p class="small text-secondary mb-0">
                        For acute psychiatric emergencies or crisis situations, please reach out to the 24/7 National Tele-MANAS helpline at <strong>14416</strong> or your local emergency services.
                    </p>
                </div>
            </div>
        </div>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
