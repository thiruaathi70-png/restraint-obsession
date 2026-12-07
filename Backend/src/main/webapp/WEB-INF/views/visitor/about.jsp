<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="About Us - Restraint Obsession" />
</jsp:include>

<div class="py-5 bg-light border-bottom">
    <div class="container text-center">
        <span class="badge bg-primary-subtle text-primary fw-bold px-3 py-2 rounded-pill text-uppercase">Our Purpose</span>
        <h1 class="fw-bold mt-2 mb-3">About Restraint Obsession</h1>
        <p class="text-muted lead mx-auto" style="max-width: 700px;">
            A compassionate, student-led digital platform bridging the gap between addiction awareness, professional counseling, and guided recovery pathways.
        </p>
    </div>
</div>

<div class="container py-5">
    <div class="row g-5 align-items-center mb-5">
        <div class="col-lg-6">
            <h2 class="fw-bold mb-3">Mission &amp; Vision</h2>
            <p class="text-secondary leading-relaxed">
                Addiction in its various forms—substance-related, behavioral, or digital—often develops silently, surrounded by stigma, isolation, and misunderstanding. 
                <strong>Restraint Obsession: A Step Towards A Healthier You</strong> was conceived as a college project to address this critical societal challenge.
            </p>
            <p class="text-secondary leading-relaxed">
                Our vision is to empower individuals, families, and communities with evidence-informed education, accessible professional counseling support, and structured peer groups that emphasize restraint, personal resilience, and long-term well-being.
            </p>
            <div class="row g-3 mt-2">
                <div class="col-sm-6">
                    <div class="p-3 bg-light rounded border">
                        <div class="fw-bold text-primary mb-1"><i class="bi bi-shield-check me-2"></i>Stigma-Free Awareness</div>
                        <small class="text-muted">Education focused on understanding rather than judgment.</small>
                    </div>
                </div>
                <div class="col-sm-6">
                    <div class="p-3 bg-light rounded border">
                        <div class="fw-bold text-success mb-1"><i class="bi bi-person-check me-2"></i>Verified Counselors</div>
                        <small class="text-muted">Strict admin verification of licensed professionals.</small>
                    </div>
                </div>
            </div>
        </div>
        <div class="col-lg-6">
            <div class="card card-custom p-4 bg-white">
                <h4 class="fw-bold mb-3"><i class="bi bi-bullseye text-primary me-2"></i>Core Objectives</h4>
                <ul class="list-unstyled mb-0">
                    <li class="d-flex align-items-start gap-3 mb-3">
                        <i class="bi bi-check-circle-fill text-success fs-5"></i>
                        <div>
                            <strong>Early Identification</strong>
                            <p class="text-muted small mb-0">Help individuals recognize early symptoms, triggers, and psychological patterns before habits become deeply entrenched.</p>
                        </div>
                    </li>
                    <li class="d-flex align-items-start gap-3 mb-3">
                        <i class="bi bi-check-circle-fill text-success fs-5"></i>
                        <div>
                            <strong>Confidential Counseling Access</strong>
                            <p class="text-muted small mb-0">Provide an organized channel for members to schedule online or in-person sessions with accredited counselors.</p>
                        </div>
                    </li>
                    <li class="d-flex align-items-start gap-3 mb-3">
                        <i class="bi bi-check-circle-fill text-success fs-5"></i>
                        <div>
                            <strong>Peer Support Groups</strong>
                            <p class="text-muted small mb-0">Facilitate structured peer groups with strict capacity limits to promote meaningful, supportive dialogue.</p>
                        </div>
                    </li>
                    <li class="d-flex align-items-start gap-3">
                        <i class="bi bi-check-circle-fill text-success fs-5"></i>
                        <div>
                            <strong>Rehabilitation Discovery</strong>
                            <p class="text-muted small mb-0">Maintain a directory of rehabilitation facilities with verified services, contact info, and member reviews.</p>
                        </div>
                    </li>
                </ul>
            </div>
        </div>
    </div>

    <!-- Notice & Disclaimer Banner -->
    <div class="alert alert-info p-4 rounded-4 border-info-subtle shadow-sm">
        <div class="d-flex align-items-start gap-3">
            <i class="bi bi-info-circle-fill fs-3 text-info"></i>
            <div>
                <h5 class="fw-bold text-dark mb-1">Academic &amp; Ethical Disclaimer</h5>
                <p class="mb-0 text-secondary small">
                    This platform is developed as a computer science college final-year capstone project. 
                    It is not a registered medical institution, hospital, or emergency clinic. The resources, articles, and discussion forums provided on this website are designed for educational, awareness, and peer-support purposes only. If you or someone you know is in need of urgent psychiatric or medical intervention, please consult a licensed medical practitioner or call your local emergency crisis hotline immediately.
                </p>
            </div>
        </div>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
