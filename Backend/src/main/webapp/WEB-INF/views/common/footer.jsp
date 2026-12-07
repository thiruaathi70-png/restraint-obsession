<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
</main>

<!-- Professional Footer -->
<footer class="footer-custom">
    <div class="container">
        <div class="row g-4">
            <!-- Brand Column -->
            <div class="col-lg-4 col-md-6">
                <h5 class="d-flex align-items-center gap-2">
                    <i class="bi bi-shield-heart text-info"></i>
                    <span>Restraint Obsession</span>
                </h5>
                <p class="text-secondary small mt-2">
                    A Step Towards A Healthier You. Dedicated to addiction awareness, evidence-informed education, professional counseling support, and guided recovery resources.
                </p>
            </div>

            <!-- Quick Links -->
            <div class="col-lg-2 col-md-6 col-6">
                <h5>Platform</h5>
                <ul class="list-unstyled small">
                    <li class="mb-2"><a href="${pageContext.request.contextPath}/home"><i class="bi bi-chevron-right me-1"></i> Home</a></li>
                    <li class="mb-2"><a href="${pageContext.request.contextPath}/about"><i class="bi bi-chevron-right me-1"></i> About Us</a></li>
                    <li class="mb-2"><a href="${pageContext.request.contextPath}/addictions"><i class="bi bi-chevron-right me-1"></i> Addiction Types</a></li>
                    <li class="mb-2"><a href="${pageContext.request.contextPath}/articles"><i class="bi bi-chevron-right me-1"></i> Awareness Articles</a></li>
                    <li class="mb-2"><a href="${pageContext.request.contextPath}/rehab-centers"><i class="bi bi-chevron-right me-1"></i> Rehab Centers</a></li>
                </ul>
            </div>

            <!-- Portals -->
            <div class="col-lg-3 col-md-6 col-6">
                <h5>Access Portals</h5>
                <ul class="list-unstyled small">
                    <li class="mb-2"><a href="${pageContext.request.contextPath}/login"><i class="bi bi-chevron-right me-1"></i> User Login</a></li>
                    <li class="mb-2"><a href="${pageContext.request.contextPath}/register"><i class="bi bi-chevron-right me-1"></i> Member Registration</a></li>
                    <li class="mb-2"><a href="${pageContext.request.contextPath}/register-counselor"><i class="bi bi-chevron-right me-1"></i> Counselor Application</a></li>
                    <li class="mb-2"><a href="${pageContext.request.contextPath}/feedback"><i class="bi bi-chevron-right me-1"></i> Share Feedback</a></li>
                </ul>
            </div>

            <!-- Disclaimer -->
            <div class="col-lg-3 col-md-6">
                <h5>Academic Project</h5>
                <p class="text-secondary small mb-2">
                    College-level addiction awareness &amp; recovery support web application built with Java Servlets, JSP, JDBC, MySQL, and Bootstrap 5.
                </p>
                <div class="d-flex gap-3 text-secondary fs-5 mt-3">
                    <a href="javascript:void(0);" class="text-secondary"><i class="bi bi-shield-check"></i></a>
                    <a href="javascript:void(0);" class="text-secondary"><i class="bi bi-hospital"></i></a>
                    <a href="javascript:void(0);" class="text-secondary"><i class="bi bi-heart-pulse"></i></a>
                    <a href="javascript:void(0);" class="text-secondary"><i class="bi bi-journal-medical"></i></a>
                </div>
            </div>
        </div>

        <hr class="footer-divider">

        <div class="d-flex flex-column flex-md-row justify-content-between align-items-center small text-secondary">
            <div>
                &copy; <span id="footerYear"></span> <strong>Restraint Obsession</strong>. All rights reserved.
            </div>
            <div class="mt-2 mt-md-0">
                <span class="text-muted">A Step Towards A Healthier You &bull; Built with MVC Architecture</span>
            </div>
        </div>
    </div>
</footer>

<!-- Bootstrap 5 Bundle JS -->
<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.2/dist/js/bootstrap.bundle.min.js"></script>
<!-- Custom JS -->
<script src="${pageContext.request.contextPath}/assets/js/main.js"></script>

</body>
</html>
