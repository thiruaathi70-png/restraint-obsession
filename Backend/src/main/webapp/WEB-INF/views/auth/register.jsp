<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="Member Registration - Restraint Obsession" />
</jsp:include>

<div class="container py-5 my-md-3">
    <div class="row justify-content-center">
        <div class="col-md-8 col-lg-6">
            <div class="card card-custom p-4 p-md-5 bg-white">
                <div class="text-center mb-4">
                    <div class="card-icon-wrapper card-icon-mint mx-auto mb-2">
                        <i class="bi bi-person-plus"></i>
                    </div>
                    <h3 class="fw-bold mb-1">Create Member Account</h3>
                    <p class="text-muted small">Begin your personal step towards a healthier, balanced life</p>
                </div>

                <form action="${pageContext.request.contextPath}/register" method="post" class="needs-validation" novalidate>
                    <div class="mb-3">
                        <label for="fullName" class="form-label fw-semibold">Full Name <span class="text-danger">*</span></label>
                        <div class="input-group">
                            <span class="input-group-text bg-light"><i class="bi bi-person"></i></span>
                            <input type="text" class="form-control" id="fullName" name="fullName" 
                                   value="<c:out value='${fullName}'/>" placeholder="Your full legal or preferred name" required>
                        </div>
                        <div class="invalid-feedback">Please enter your full name.</div>
                    </div>

                    <div class="mb-3">
                        <label for="email" class="form-label fw-semibold">Email Address <span class="text-danger">*</span></label>
                        <div class="input-group">
                            <span class="input-group-text bg-light"><i class="bi bi-envelope"></i></span>
                            <input type="email" class="form-control" id="email" name="email" 
                                   value="<c:out value='${email}'/>" placeholder="name@example.com" required>
                            <button type="button" class="btn btn-outline-primary" id="btnSendOtp">
                                <span class="btn-text"><i class="bi bi-send me-1"></i>Send OTP</span>
                                <span class="spinner-border spinner-border-sm d-none" role="status"></span>
                            </button>
                        </div>
                        <div class="invalid-feedback">Please enter a valid email address.</div>
                        <div id="otpAlert" class="alert alert-info small py-2 mt-2 d-none"></div>
                    </div>

                    <!-- OTP Verification Section -->
                    <div id="otpSection" class="mb-3 p-3 bg-light rounded border d-none">
                        <label for="otpCode" class="form-label fw-semibold">Enter 6-Digit OTP <span class="text-danger">*</span></label>
                        <div class="input-group">
                            <span class="input-group-text bg-white"><i class="bi bi-shield-check"></i></span>
                            <input type="text" class="form-control" id="otpCode" maxlength="6" placeholder="123456" pattern="\d{6}">
                            <button type="button" class="btn btn-success" id="btnVerifyOtp">
                                <span class="btn-text"><i class="bi bi-check-lg me-1"></i>Verify OTP</span>
                                <span class="spinner-border spinner-border-sm d-none" role="status"></span>
                            </button>
                        </div>
                        <small class="text-muted d-block mt-1">Check your inbox for the 6-digit verification code (valid for 5 minutes).</small>
                    </div>

                    <!-- Gender & Date of Birth (HR Issues 2 & 3) -->
                    <div class="row g-3 mb-3">
                        <div class="col-md-6">
                            <label for="gender" class="form-label fw-semibold">Gender <span class="text-danger">*</span></label>
                            <div class="input-group">
                                <span class="input-group-text bg-light"><i class="bi bi-gender-ambiguous"></i></span>
                                <select class="form-select" id="gender" name="gender" required>
                                    <option value="" <c:if test="${empty gender}">selected</c:if> disabled>Select Gender</option>
                                    <option value="Male" <c:if test="${gender eq 'Male'}">selected</c:if>>Male</option>
                                    <option value="Female" <c:if test="${gender eq 'Female'}">selected</c:if>>Female</option>
                                    <option value="Other" <c:if test="${gender eq 'Other'}">selected</c:if>>Other</option>
                                    <option value="Prefer not to say" <c:if test="${gender eq 'Prefer not to say'}">selected</c:if>>Prefer not to say</option>
                                </select>
                            </div>
                            <div class="invalid-feedback" id="genderFeedback">Please select your gender.</div>
                        </div>
                        <div class="col-md-6">
                            <label for="dob" class="form-label fw-semibold">Date of Birth <span class="text-danger">*</span></label>
                            <div class="input-group">
                                <span class="input-group-text bg-light"><i class="bi bi-calendar3"></i></span>
                                <input type="date" class="form-control" id="dob" name="dob" 
                                       value="<c:out value='${dob}'/>" required>
                            </div>
                            <div class="invalid-feedback" id="dobFeedback">Please enter your date of birth (must be at least 18 years old).</div>
                            <div id="dobClientAlert" class="text-danger small mt-1 d-none"></div>
                        </div>
                    </div>

                    <div class="mb-3">
                        <label for="phone" class="form-label fw-semibold">Phone Number (Optional)</label>
                        <div class="input-group">
                            <span class="input-group-text bg-light"><i class="bi bi-telephone"></i></span>
                            <input type="tel" class="form-control" id="phone" name="phone" 
                                   value="<c:out value='${phone}'/>" placeholder="10-digit mobile number">
                        </div>
                    </div>

                    <div class="row g-3 mb-3">
                        <div class="col-md-6">
                            <label for="password" class="form-label fw-semibold">Password <span class="text-danger">*</span></label>
                            <input type="password" class="form-control" id="password" name="password" 
                                   placeholder="At least 6 characters" minlength="6" required>
                            <div class="invalid-feedback">Password must be at least 6 characters.</div>
                        </div>
                        <div class="col-md-6">
                            <label for="confirmPassword" class="form-label fw-semibold">Confirm Password <span class="text-danger">*</span></label>
                            <input type="password" class="form-control" id="confirmPassword" name="confirmPassword" 
                                   placeholder="Re-enter password" required>
                            <div class="invalid-feedback">Please re-enter your password.</div>
                        </div>
                    </div>

                    <div class="mb-4 form-check">
                        <input type="checkbox" class="form-check-input" id="terms" name="terms" required>
                        <label class="form-check-label small text-secondary" for="terms">
                            I understand that this is an addiction awareness and peer support platform, and I agree to the community privacy guidelines.
                        </label>
                        <div class="invalid-feedback">You must acknowledge the terms to register.</div>
                    </div>

                    <button type="submit" class="btn btn-primary w-100 py-2 fw-bold">
                        <i class="bi bi-check2-circle me-1"></i> Complete Member Registration
                    </button>
                </form>

                <hr class="my-4">

                <div class="text-center small">
                    <span class="text-muted">Already registered?</span>
                    <a href="${pageContext.request.contextPath}/login" class="fw-bold ms-1">Log in here</a>
                </div>
            </div>
        </div>
    </div>
</div>

<script>
(function() {
    const btnSendOtp = document.getElementById("btnSendOtp");
    const btnVerifyOtp = document.getElementById("btnVerifyOtp");
    const emailInput = document.getElementById("email");
    const otpSection = document.getElementById("otpSection");
    const otpCodeInput = document.getElementById("otpCode");
    const otpAlert = document.getElementById("otpAlert");
    let isEmailVerified = false;

    function showAlert(msg, type) {
        otpAlert.textContent = msg;
        otpAlert.className = "alert alert-" + type + " small py-2 mt-2";
        otpAlert.classList.remove("d-none");
    }

    btnSendOtp.addEventListener("click", async function() {
        const email = emailInput.value.trim().toLowerCase();
        if (!email || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
            showAlert("Please enter a valid email address.", "danger");
            emailInput.focus();
            return;
        }

        btnSendOtp.disabled = true;
        btnSendOtp.querySelector(".btn-text").classList.add("d-none");
        btnSendOtp.querySelector(".spinner-border").classList.remove("d-none");

        try {
            const resp = await fetch("${pageContext.request.contextPath}/api/auth/send-otp", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify({ email: email, purpose: "REGISTRATION" })
            });
            const data = await resp.json();
            if (resp.ok && data.success) {
                showAlert(data.message || "OTP code sent to your email.", "success");
                otpSection.classList.remove("d-none");
                otpCodeInput.focus();
            } else {
                showAlert(data.error || data.message || "Failed to send OTP code.", "danger");
            }
        } catch (e) {
            showAlert("Network error while sending verification code.", "danger");
        } finally {
            btnSendOtp.disabled = false;
            btnSendOtp.querySelector(".btn-text").classList.remove("d-none");
            btnSendOtp.querySelector(".spinner-border").classList.add("d-none");
        }
    });

    btnVerifyOtp.addEventListener("click", async function() {
        const email = emailInput.value.trim().toLowerCase();
        const otp = otpCodeInput.value.trim();
        if (!otp || !/^\d{6}$/.test(otp)) {
            showAlert("Please enter the 6-digit OTP code.", "danger");
            otpCodeInput.focus();
            return;
        }

        btnVerifyOtp.disabled = true;
        btnVerifyOtp.querySelector(".btn-text").classList.add("d-none");
        btnVerifyOtp.querySelector(".spinner-border").classList.remove("d-none");

        try {
            const resp = await fetch("${pageContext.request.contextPath}/api/auth/verify-otp", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify({ email: email, otp: otp, purpose: "REGISTRATION" })
            });
            const data = await resp.json();
            if (resp.ok && data.success) {
                isEmailVerified = true;
                showAlert("Email verified successfully! You may now submit registration.", "success");
                btnSendOtp.disabled = true;
                btnSendOtp.innerHTML = '<i class="bi bi-check-circle-fill text-success"></i> Verified';
                btnVerifyOtp.disabled = true;
                btnVerifyOtp.innerHTML = '<i class="bi bi-check-circle-fill"></i> Verified';
                emailInput.readOnly = true;
                otpCodeInput.readOnly = true;
            } else {
                showAlert(data.error || data.message || "Incorrect verification code.", "danger");
            }
        } catch (e) {
            showAlert("Network error during verification.", "danger");
        } finally {
            if (!isEmailVerified) {
                btnVerifyOtp.disabled = false;
                btnVerifyOtp.querySelector(".btn-text").classList.remove("d-none");
                btnVerifyOtp.querySelector(".spinner-border").classList.add("d-none");
            }
        }
    });
    // Dynamic Date of Birth calculation for 18 years (HR Issue 2)
    const dobInput = document.getElementById("dob");
    const dobAlert = document.getElementById("dobClientAlert");
    const genderSelect = document.getElementById("gender");
    const regForm = document.querySelector("form.needs-validation");

    function updateDobConstraints() {
        if (!dobInput) return;
        const now = new Date();
        const yyyy = now.getFullYear() - 18;
        const mm = String(now.getMonth() + 1).padStart(2, '0');
        const dd = String(now.getDate()).padStart(2, '0');
        dobInput.max = `${yyyy}-${mm}-${dd}`;
    }
    updateDobConstraints();

    function validateAge(dobStr) {
        if (!dobStr) return { valid: false, message: "Date of birth is required." };
        const birth = new Date(dobStr);
        if (isNaN(birth.getTime())) return { valid: false, message: "Invalid date format." };
        const now = new Date();
        if (birth > now) return { valid: false, message: "Date of birth cannot be in the future." };

        let age = now.getFullYear() - birth.getFullYear();
        const m = now.getMonth() - birth.getMonth();
        if (m < 0 || (m === 0 && now.getDate() < birth.getDate())) {
            age--;
        }
        if (age < 18) {
            return { valid: false, message: "Sorry, you must be at least 18 years old to register." };
        }
        return { valid: true };
    }

    if (dobInput) {
        dobInput.addEventListener("change", function() {
            const check = validateAge(this.value);
            if (!check.valid) {
                dobAlert.textContent = check.message;
                dobAlert.classList.remove("d-none");
                this.classList.add("is-invalid");
                this.classList.remove("is-valid");
            } else {
                dobAlert.classList.add("d-none");
                this.classList.remove("is-invalid");
                this.classList.add("is-valid");
            }
        });
    }

    if (regForm) {
        regForm.addEventListener("submit", function(e) {
            if (genderSelect && (!genderSelect.value || genderSelect.value === "")) {
                e.preventDefault();
                genderSelect.classList.add("is-invalid");
                genderSelect.focus();
                return;
            }
            if (dobInput) {
                const check = validateAge(dobInput.value);
                if (!check.valid) {
                    e.preventDefault();
                    dobAlert.textContent = check.message;
                    dobAlert.classList.remove("d-none");
                    dobInput.classList.add("is-invalid");
                    dobInput.focus();
                    return;
                }
            }
        });
    }
})();
</script>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
