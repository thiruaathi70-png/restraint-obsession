<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="${center.centerName} - Restraint Obsession" />
</jsp:include>

<div class="py-5 bg-light border-bottom">
    <div class="container">
        <a href="${pageContext.request.contextPath}/rehab-centers" class="btn btn-outline-secondary btn-sm mb-3">
            <i class="bi bi-arrow-left me-1"></i> Back to Rehab Centers
        </a>
        <div class="d-flex flex-wrap justify-content-between align-items-center gap-3">
            <div>
                <span class="badge bg-mint text-white mb-2"><c:out value="${center.city}"/>, <c:out value="${center.state}"/></span>
                <h1 class="fw-bold mb-1"><c:out value="${center.centerName}"/></h1>
                <p class="text-muted mb-0"><i class="bi bi-geo-alt text-danger me-1"></i><c:out value="${center.address}"/>, <c:out value="${center.city}"/> - <c:out value="${center.pincode}"/></p>
            </div>
            <c:if test="${center.reviewCount > 0}">
                <div class="text-end bg-white p-3 rounded-3 border shadow-sm">
                    <div class="star-rating fs-5 mb-1">
                        <i class="bi bi-star-fill"></i>
                        <span class="fw-bold text-dark"><c:out value="${String.format('%.1f', center.averageRating)}"/></span>
                        <span class="text-muted small">/ 5.0</span>
                    </div>
                    <small class="text-muted"><c:out value="${center.reviewCount}"/> verified reviews</small>
                </div>
            </c:if>
        </div>
    </div>
</div>

<div class="container py-5">
    <div class="row g-4">
        <!-- Main Info -->
        <div class="col-lg-8">
            <!-- Center Overview Card -->
            <div class="card card-custom p-4 mb-4 bg-white">
                <h4 class="fw-bold mb-3"><i class="bi bi-info-circle text-primary me-2"></i>About the Facility</h4>
                <div class="text-secondary leading-relaxed" style="white-space: pre-line;">
                    <c:out value="${center.description}"/>
                </div>
            </div>

            <!-- Services Card -->
            <c:if test="${not empty center.services}">
                <div class="card card-custom p-4 mb-4 bg-white">
                    <h4 class="fw-bold mb-3"><i class="bi bi-gear-wide-connected text-success me-2"></i>Offered Services &amp; Programs</h4>
                    <div class="text-secondary leading-relaxed" style="white-space: pre-line;">
                        <c:out value="${center.services}"/>
                    </div>
                </div>
            </c:if>

            <!-- Reviews Section -->
            <div class="card card-custom p-4 mb-4 bg-white">
                <div class="d-flex justify-content-between align-items-center mb-4">
                    <h4 class="fw-bold mb-0"><i class="bi bi-chat-quote text-info me-2"></i>Member Reviews</h4>
                    <span class="badge bg-secondary-subtle text-secondary"><c:out value="${reviews.size()}"/> reviews published</span>
                </div>

                <c:choose>
                    <c:when test="${not empty reviews}">
                        <div class="d-flex flex-column gap-3">
                            <c:forEach var="rev" items="${reviews}">
                                <div class="p-3 bg-light rounded-3 border">
                                    <div class="d-flex justify-content-between align-items-center mb-2">
                                        <div class="fw-bold text-dark">
                                            <i class="bi bi-person-circle me-1 text-primary"></i>
                                            <c:out value="${rev.userName}"/>
                                        </div>
                                        <div class="star-rating">
                                            <c:forEach begin="1" end="${rev.rating}">
                                                <i class="bi bi-star-fill"></i>
                                            </c:forEach>
                                            <c:forEach begin="${rev.rating + 1}" end="5">
                                                <i class="bi bi-star text-muted"></i>
                                            </c:forEach>
                                        </div>
                                    </div>
                                    <p class="text-secondary small mb-1"><c:out value="${rev.reviewText}"/></p>
                                    <small class="text-muted" style="font-size:0.75rem;">
                                        <c:out value="${rev.createdAt != null ? rev.createdAt.toString().substring(0, 10) : ''}"/>
                                    </small>
                                </div>
                            </c:forEach>
                        </div>
                    </c:when>
                    <c:otherwise>
                        <p class="text-muted small mb-0">No published reviews yet. Be the first registered member to review this facility.</p>
                    </c:otherwise>
                </c:choose>
            </div>

            <!-- Submit Review Form (for members) -->
            <c:choose>
                <c:when test="${not empty sessionScope.LOGGED_IN_USER && sessionScope.LOGGED_IN_USER.member}">
                    <div class="card card-custom p-4 bg-white border-primary-subtle">
                        <h5 class="fw-bold mb-3"><i class="bi bi-pencil-square text-primary me-2"></i>Write a Facility Review</h5>
                        <form action="${pageContext.request.contextPath}/member/rehab-review" method="post">
                            <input type="hidden" name="centerId" value="${center.centerId}">
                            
                            <div class="mb-3">
                                <label class="form-label fw-semibold">Rating (1 to 5 Stars):</label>
                                <select name="rating" class="form-select w-auto" required>
                                    <option value="" ${userReview == null || userReview.rating == null ? 'selected' : ''} disabled>Select Rating</option>
                                    <option value="5" ${userReview != null && userReview.rating == 5 ? 'selected' : ''}>5 Stars - Excellent Facility</option>
                                    <option value="4" ${userReview != null && userReview.rating == 4 ? 'selected' : ''}>4 Stars - Very Good</option>
                                    <option value="3" ${userReview != null && userReview.rating == 3 ? 'selected' : ''}>3 Stars - Average</option>
                                    <option value="2" ${userReview != null && userReview.rating == 2 ? 'selected' : ''}>2 Stars - Below Expectations</option>
                                    <option value="1" ${userReview != null && userReview.rating == 1 ? 'selected' : ''}>1 Star - Poor Experience</option>
                                </select>
                            </div>

                            <div class="mb-3">
                                <label class="form-label fw-semibold">Your Honest Experience &amp; Comments:</label>
                                <textarea name="reviewText" class="form-control" rows="3" placeholder="Share your experience regarding cleanliness, medical staff, rehabilitation programs, and atmosphere..."><c:out value="${userReview != null ? userReview.reviewText : ''}"/></textarea>
                            </div>

                            <button type="submit" class="btn btn-primary btn-sm">
                                <i class="bi bi-send me-1"></i> Submit Review for Moderation
                            </button>
                            <small class="text-muted d-block mt-2">All reviews are moderated by administration before publication.</small>
                        </form>
                    </div>
                </c:when>
                <c:otherwise>
                    <div class="alert alert-light border p-3 rounded-3 text-center">
                        <i class="bi bi-lock me-1 text-muted"></i>
                        <span>Have you received treatment here? <a href="${pageContext.request.contextPath}/login" class="fw-bold">Log in as a member</a> to share your review.</span>
                    </div>
                </c:otherwise>
            </c:choose>
        </div>

        <!-- Sidebar Contact Card -->
        <div class="col-lg-4">
            <div class="card card-custom p-4 bg-white mb-4">
                <h5 class="fw-bold mb-3"><i class="bi bi-telephone-inbound text-primary me-2"></i>Contact Information</h5>
                <ul class="list-unstyled mb-0 small">
                    <c:if test="${not empty center.phone}">
                        <li class="mb-3">
                            <strong class="d-block text-muted">Telephone:</strong>
                            <span class="fs-6 fw-bold text-dark"><i class="bi bi-telephone me-1"></i><c:out value="${center.phone}"/></span>
                        </li>
                    </c:if>
                    <c:if test="${not empty center.email}">
                        <li class="mb-3">
                            <strong class="d-block text-muted">Email:</strong>
                            <a href="mailto:${center.email}"><i class="bi bi-envelope me-1"></i><c:out value="${center.email}"/></a>
                        </li>
                    </c:if>
                    <c:if test="${not empty center.website}">
                        <li class="mb-3">
                            <strong class="d-block text-muted">Official Website:</strong>
                            <a href="${center.website}" target="_blank" rel="noopener noreferrer">
                                <i class="bi bi-globe me-1"></i>Visit Website <i class="bi bi-box-arrow-up-right small"></i>
                            </a>
                        </li>
                    </c:if>
                    <li class="mb-0">
                        <strong class="d-block text-muted">Address:</strong>
                        <span class="text-dark"><c:out value="${center.address}"/>, <c:out value="${center.city}"/>, <c:out value="${center.state}"/> - <c:out value="${center.pincode}"/></span>
                    </li>
                </ul>
            </div>
        </div>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
