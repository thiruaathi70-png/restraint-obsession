<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="User Feedback - Restraint Obsession" />
</jsp:include>

<div class="py-5 bg-light border-bottom">
    <div class="container text-center">
        <span class="badge bg-mint text-white fw-bold px-3 py-2 rounded-pill text-uppercase">Continuous Improvement</span>
        <h1 class="fw-bold mt-2 mb-2">Share Your Feedback</h1>
        <p class="text-muted lead mx-auto" style="max-width: 600px;">
            Help us improve Restraint Obsession. Tell us about your experience using our articles, support group features, or counselor connections.
        </p>
    </div>
</div>

<div class="container py-5">
    <div class="row justify-content-center">
        <div class="col-lg-7">
            <div class="card card-custom p-4 p-md-5 bg-white">
                <h4 class="fw-bold mb-4">Platform Feedback &amp; Suggestions</h4>

                <form action="${pageContext.request.contextPath}/feedback" method="post" class="needs-validation" novalidate>
                    <div class="mb-3">
                        <label for="rating" class="form-label fw-semibold">Overall Experience Rating <span class="text-danger">*</span></label>
                        <select class="form-select" id="rating" name="rating" required>
                            <option value="" ${rating == null ? 'selected' : ''} disabled>Select Rating</option>
                            <option value="5" ${rating == 5 ? 'selected' : ''}>5 Stars - Excellent &amp; Very Helpful</option>
                            <option value="4" ${rating == 4 ? 'selected' : ''}>4 Stars - Good Experience</option>
                            <option value="3" ${rating == 3 ? 'selected' : ''}>3 Stars - Average, Has Potential</option>
                            <option value="2" ${rating == 2 ? 'selected' : ''}>2 Stars - Needs Improvement</option>
                            <option value="1" ${rating == 1 ? 'selected' : ''}>1 Star - Poor Experience</option>
                        </select>
                    </div>

                    <div class="mb-3">
                        <label for="subject" class="form-label fw-semibold">Topic / Subject <span class="text-danger">*</span></label>
                        <input type="text" class="form-control" id="subject" name="subject" 
                               value="<c:out value='${subject}'/>" placeholder="e.g. Article Quality, Booking Process, Group Meetings..." required>
                        <div class="invalid-feedback">Please enter a subject.</div>
                    </div>

                    <div class="mb-4">
                        <label for="message" class="form-label fw-semibold">Detailed Comments <span class="text-danger">*</span></label>
                        <textarea class="form-control" id="message" name="message" rows="5" 
                                  placeholder="What worked well? What could we improve or add to make your recovery journey better?" required><c:out value='${message}'/></textarea>
                        <div class="invalid-feedback">Please provide your feedback comments.</div>
                    </div>

                    <button type="submit" class="btn btn-primary px-4 py-2">
                        <i class="bi bi-star me-1"></i> Submit Feedback
                    </button>
                </form>
            </div>
        </div>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
