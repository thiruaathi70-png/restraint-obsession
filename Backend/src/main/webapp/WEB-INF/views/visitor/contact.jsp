<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="Contact Us - Restraint Obsession" />
</jsp:include>

<div class="py-5 bg-light border-bottom">
    <div class="container text-center">
        <span class="badge bg-primary-subtle text-primary fw-bold px-3 py-2 rounded-pill text-uppercase">Support &amp; Inquiries</span>
        <h1 class="fw-bold mt-2 mb-2">Get in Touch</h1>
        <p class="text-muted lead mx-auto" style="max-width: 600px;">
            Have questions about addiction resources, support groups, or our counseling network? Reach out to our team.
        </p>
    </div>
</div>

<div class="container py-5">
    <div class="row g-5">
        <div class="col-lg-7">
            <div class="card card-custom p-4 p-md-5 bg-white">
                <h4 class="fw-bold mb-4">Send Us a Message</h4>
                
                <form action="${pageContext.request.contextPath}/contact" method="post" class="needs-validation" novalidate>
                    <div class="mb-3">
                        <label for="fullName" class="form-label fw-semibold">Full Name <span class="text-danger">*</span></label>
                        <input type="text" class="form-control" id="fullName" name="fullName" 
                               value="<c:out value='${fullName}'/>" placeholder="Your full name" required>
                        <div class="invalid-feedback">Please enter your name.</div>
                    </div>

                    <div class="row g-3 mb-3">
                        <div class="col-md-6">
                            <label for="email" class="form-label fw-semibold">Email Address <span class="text-danger">*</span></label>
                            <input type="email" class="form-control" id="email" name="email" 
                                   value="<c:out value='${email}'/>" placeholder="name@example.com" required>
                            <div class="invalid-feedback">Please provide a valid email.</div>
                        </div>
                        <div class="col-md-6">
                            <label for="phone" class="form-label fw-semibold">Phone Number (Optional)</label>
                            <input type="tel" class="form-control" id="phone" name="phone" 
                                   value="<c:out value='${phone}'/>" placeholder="e.g. +91 9876543210">
                        </div>
                    </div>

                    <div class="mb-3">
                        <label for="subject" class="form-label fw-semibold">Subject <span class="text-danger">*</span></label>
                        <input type="text" class="form-control" id="subject" name="subject" 
                               value="<c:out value='${subject}'/>" placeholder="What is this inquiry about?" required>
                        <div class="invalid-feedback">Please specify a subject.</div>
                    </div>

                    <div class="mb-4">
                        <label for="message" class="form-label fw-semibold">Message <span class="text-danger">*</span></label>
                        <textarea class="form-control" id="message" name="message" rows="5" 
                                  placeholder="Type your message, question, or support inquiry here..." required><c:out value='${message}'/></textarea>
                        <div class="invalid-feedback">Please provide your message.</div>
                    </div>

                    <button type="submit" class="btn btn-primary px-4 py-2">
                        <i class="bi bi-send me-1"></i> Send Message
                    </button>
                </form>
            </div>
        </div>

        <div class="col-lg-5">
            <div class="card card-custom p-4 bg-white mb-4">
                <h5 class="fw-bold mb-3"><i class="bi bi-clock-history text-primary me-2"></i>Response Times</h5>
                <p class="text-secondary small">
                    Our team reviews inquiries on business days. Standard responses are typically delivered within 24–48 hours to the email address provided.
                </p>
                <hr>
                <div class="p-3 bg-light rounded-3 border">
                    <span class="badge bg-danger mb-2">Emergency Notice</span>
                    <p class="small text-secondary mb-0">
                        This contact form is not monitored 24/7 for medical emergencies. If you are experiencing acute withdrawal symptoms, severe depression, or a life-threatening crisis, please call your local emergency service or national crisis helpline immediately.
                    </p>
                </div>
            </div>

            <div class="card card-custom p-4 bg-white">
                <h5 class="fw-bold mb-3"><i class="bi bi-chat-heart text-success me-2"></i>Looking to Share Feedback?</h5>
                <p class="text-secondary small mb-3">
                    If you've used our awareness tools or counseling directory, we welcome your suggestions and ratings.
                </p>
                <a href="${pageContext.request.contextPath}/feedback" class="btn btn-outline-primary btn-sm">
                    Submit Platform Feedback
                </a>
            </div>
        </div>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
