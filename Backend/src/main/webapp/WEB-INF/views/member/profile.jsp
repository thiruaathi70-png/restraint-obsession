
<%@ page language="java"
         contentType="text/html; charset=UTF-8"
         pageEncoding="UTF-8"
         isELIgnored="false" %>

<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>

<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="My Profile - Restraint Obsession" />
</jsp:include>
<!-- Page Styles -->
<style>
    .profile-avatar {
        width: 72px;
        height: 72px;
        font-size: 2rem;
        font-weight: bold;
        flex-shrink: 0;
    }

    #profileForm .form-control,
    #profileForm .form-select {
        min-height: 44px;
        border-radius: 8px;
    }

    #profileForm .form-control:focus,
    #profileForm .form-select:focus {
        border-color: #0d6efd;
        box-shadow: 0 0 0 0.2rem rgba(13, 110, 253, 0.12);
    }

    .card-custom {
        border: 1px solid #e9edf3;
        border-radius: 16px;
        box-shadow: 0 4px 18px rgba(0, 0, 0, 0.04);
    }

    @media (max-width: 767px) {
        .dashboard-main {
            min-width: 0;
        }

        #profileForm button {
            width: 100%;
        }
    }
</style>

<div class="dashboard-container">

    <!-- Sidebar -->
    <jsp:include page="/WEB-INF/views/common/sidebar.jsp" />

    <div class="dashboard-main">

        <!-- Page Header -->
        <div class="d-flex flex-wrap align-items-center justify-content-between gap-3 mb-4">

            <div>
                <h2 class="fw-bold mb-1">My Member Profile</h2>

                <p class="text-muted mb-0">
                    Manage your contact information, personal recovery profile,
                    and account settings.
                </p>
            </div>

            <a href="${pageContext.request.contextPath}/member/change-password"
               class="btn btn-outline-primary btn-sm">

                <i class="bi bi-key me-1"></i>
                Change Password

            </a>

        </div>

        <!-- Success Message -->
        <c:if test="${not empty successMessage}">
            <div class="alert alert-success alert-dismissible fade show"
                 role="alert">

                <i class="bi bi-check-circle-fill me-2"></i>

                <c:out value="${successMessage}" />

                <button type="button"
                        class="btn-close"
                        data-bs-dismiss="alert"
                        aria-label="Close">
                </button>

            </div>
        </c:if>

        <!-- Error Message -->
        <c:if test="${not empty errorMessage}">
            <div class="alert alert-danger alert-dismissible fade show"
                 role="alert">

                <i class="bi bi-exclamation-triangle-fill me-2"></i>

                <c:out value="${errorMessage}" />

                <button type="button"
                        class="btn-close"
                        data-bs-dismiss="alert"
                        aria-label="Close">
                </button>

            </div>
        </c:if>

        <div class="row g-4">

            <!-- Profile Form -->
            <div class="col-lg-8">

                <div class="card card-custom p-4 p-md-5 bg-white">

                    <form action="${pageContext.request.contextPath}/member/profile"
                          method="post"
                          id="profileForm"
                          class="needs-validation"
                          enctype="multipart/form-data"
                          novalidate>

                        <!-- Account and Contact -->
                        <h5 class="fw-bold mb-3 text-primary">

                            <i class="bi bi-person me-2"></i>
                            Account &amp; Contact

                        </h5>

                        <div class="row g-3 mb-3">

                            <!-- Full Name -->
                            <div class="col-md-6">

                                <label for="fullName"
                                       class="form-label fw-semibold">

                                    Full Name
                                    <span class="text-danger">*</span>

                                </label>

                                <input type="text"
                                       class="form-control"
                                       id="fullName"
                                       name="fullName"
                                       value="<c:out value='${profile.fullName}'/>"
                                       placeholder="Enter your full name"
                                       maxlength="100"
                                       autocomplete="name"
                                       required>

                                <div class="invalid-feedback">
                                    Please enter your full name.
                                </div>

                            </div>

                            <!-- Email -->
                            <div class="col-md-6">

                                <label for="email"
                                       class="form-label fw-semibold">

                                    Email Address

                                </label>

                                <input type="email"
                                       class="form-control bg-light"
                                       id="email"
                                       value="<c:out value='{profile.email}'/>"
                                       placeholder="Your registered email"
                                       autocomplete="email"
                                       readonly>

                                <small class="text-muted">
                                    Contact the administrator to request
                                    an email address change.
                                </small>

                            </div>

                        </div>

                        <div class="row g-3 mb-4">

                            <!-- Phone -->
                            <div class="col-md-6">

                                <label for="phone"
                                       class="form-label fw-semibold">

                                    Phone Number

                                </label>

                                <input type="tel"
                                       class="form-control"
                                       id="phone"
                                       name="phone"
                                       value="<c:out value='{profile.phone}'/>"
                                       placeholder="Enter phone number"
                                       maxlength="15"
                                       autocomplete="tel"
                                       pattern="[0-9+\-\s]{7,15}">

                                <div class="invalid-feedback">
                                    Please enter a valid phone number.
                                </div>

                            </div>

                            <!-- Profile Image Upload -->
                            <div class="col-md-6">

                                <label for="profileImage"
                                       class="form-label fw-semibold">

                                    Profile Avatar Photo

                                </label>

                                <input type="file"
                                       class="form-control"
                                       id="profileImage"
                                       name="profileImage"
                                       accept="image/jpeg,image/png,image/jpg">

                                <div class="form-text small text-muted">
                                    Upload JPG, JPEG or PNG (Max 2MB).
                                </div>

                            </div>

                            <!-- Gender -->
                            <div class="col-md-3">

                                <label for="gender"
                                       class="form-label fw-semibold">

                                    Gender

                                </label>

                                <select class="form-select"
                                        id="gender"
                                        name="gender">

                                    <option value=""
                                        <c:if test="${empty profile.gender}">
                                            selected="selected"
                                        </c:if> disabled="disabled">
                                        Select Gender
                                    </option>

                                    <option value="Male"
                                        <c:if test="${profile.gender eq 'Male'}">
                                            selected="selected"
                                        </c:if>>
                                        Male
                                    </option>

                                    <option value="Female"
                                        <c:if test="${profile.gender eq 'Female'}">
                                            selected="selected"
                                        </c:if>>
                                        Female
                                    </option>

                                    <option value="Other"
                                        <c:if test="${profile.gender eq 'Other'}">
                                            selected="selected"
                                        </c:if>>
                                        Other
                                    </option>

                                    <option value="Prefer not to say"
                                        <c:if test="${profile.gender eq 'Prefer not to say'}">
                                            selected="selected"
                                        </c:if>>
                                        Prefer not to say
                                    </option>

                                </select>

                            </div>

                            <!-- Date of Birth -->
                            <div class="col-md-3">

                                <label for="dateOfBirth"
                                       class="form-label fw-semibold">

                                    Date of Birth

                                </label>

                                <input type="date"
                                       class="form-control"
                                       id="dateOfBirth"
                                       name="dateOfBirth"
                                       value="<c:out value='{profile.dateOfBirth}'/>">

                            </div>

                        </div>

                        <hr class="my-4">

                        <!-- Address -->
                        <h5 class="fw-bold mb-3 text-primary">

                            <i class="bi bi-geo-alt me-2"></i>
                            Address &amp; Location

                        </h5>

                        <!-- Street Address -->
                        <div class="mb-3">

                            <label for="address"
                                   class="form-label fw-semibold">

                                Street Address

                            </label>

                            <input type="text"
                                   class="form-control"
                                   id="address"
                                   name="address"
                                   value="<c:out value='{profile.address}'/>"
                                   placeholder="Enter your street address"
                                   maxlength="255"
                                   autocomplete="street-address">

                        </div>

                        <div class="row g-3 mb-4">

                            <!-- City -->
                            <div class="col-md-4">

                                <label for="city"
                                       class="form-label fw-semibold">

                                    City

                                </label>

                                <input type="text"
                                       class="form-control"
                                       id="city"
                                       name="city"
                                       value="<c:out value='{profile.city}'/>"
                                       placeholder="Enter city"
                                       maxlength="100"
                                       autocomplete="address-level2">

                            </div>

                            <!-- State -->
                            <div class="col-md-4">

                                <label for="state"
                                       class="form-label fw-semibold">

                                    State

                                </label>

                                <c:set var="profileState"
                                       value="${profile.state}" />

                                <input type="text"
                                       class="form-control"
                                       id="state"
                                       name="state"
                                       value="<c:out value='${profileState}'/>"
                                       placeholder="Enter state"
                                       maxlength="100"
                                       autocomplete="address-level1">

                            </div>

                            <!-- Pincode -->
                            <div class="col-md-4">

                                <label for="pincode"
                                       class="form-label fw-semibold">

                                    Pincode

                                </label>

                                <input type="text"
                                       class="form-control"
                                       id="pincode"
                                       name="pincode"
                                       value="<c:out value='{profile.pincode}'/>"
                                       placeholder="6-digit pincode"
                                       maxlength="6"
                                       inputmode="numeric"
                                       pattern="[0-9]{6}"
                                       autocomplete="postal-code">

                                <div class="invalid-feedback">
                                    Please enter a valid 6-digit pincode.
                                </div>

                            </div>

                        </div>

                        <!-- Buttons -->
                        <div class="d-flex flex-wrap gap-2">

                            <button type="submit"
                                    class="btn btn-primary px-4 py-2">

                                <i class="bi bi-save me-1"></i>
                                Save Profile Changes

                            </button>

                            <button type="reset"
                                    class="btn btn-outline-secondary px-4 py-2">

                                <i class="bi bi-arrow-counterclockwise me-1"></i>
                                Reset

                            </button>

                        </div>

                    </form>

                </div>

            </div>

            <!-- Profile Summary -->
            <div class="col-lg-4">

                <div class="card card-custom p-4 bg-white mb-4 text-center">

                    <!-- Avatar Photo / Initial Letter -->
                    <div class="rounded-circle bg-primary text-white
                                d-flex align-items-center justify-content-center
                                mx-auto mb-3 profile-avatar" style="overflow: hidden; width: 80px; height: 80px;">

                        <c:choose>
                            <c:when test="${not empty profile.profileImage}">
                                <img src="${pageContext.request.contextPath}/${profile.profileImage}" alt="Profile Avatar" class="w-100 h-100" style="object-fit: cover;" onerror="this.onerror=null; this.src='${pageContext.request.contextPath}/assets/default-avatar.png';">
                            </c:when>
                            <c:when test="${not empty profile.profilePhoto}">
                                <img src="${pageContext.request.contextPath}/${profile.profilePhoto}" alt="Profile Avatar" class="w-100 h-100" style="object-fit: cover;" onerror="this.onerror=null; this.src='${pageContext.request.contextPath}/assets/default-avatar.png';">
                            </c:when>
                            <c:when test="${not empty profile.fullName}">
                                <c:out value="${profile.fullName.substring(0,1).toUpperCase()}"/>
                            </c:when>
                            <c:otherwise>
                                M
                            </c:otherwise>
                        </c:choose>

                    </div>

                    <!-- Name -->
                    <h5 class="fw-bold mb-1">

                        <c:choose>

                            <c:when test="${not empty profile.fullName}">
                                <c:out value="${profile.fullName}"/>
                            </c:when>

                            <c:otherwise>
                                Member
                            </c:otherwise>

                        </c:choose>

                    </h5>

                    <!-- Email -->
                    <p class="text-muted small mb-3">

                        <c:out value="${profile.email}"/>

                    </p>

                    <!-- Membership Status -->
                    <span class="badge bg-success mb-3">
                        Active Member
                    </span>

                    <hr>

                    <!-- Member Information -->
                    <div class="text-start small text-muted">

                        <div class="mb-2">

                            <i class="bi bi-calendar3 me-2"></i>

                            <strong>Member Since:</strong>

                            <c:choose>

                                <c:when test="${not empty profile.createdAt}">
                                    <c:out value="${profile.createdAt}"/>
                                </c:when>

                                <c:otherwise>
                                    Recent
                                </c:otherwise>

                            </c:choose>

                        </div>

                        <div class="mb-2">

                            <i class="bi bi-shield-check me-2"></i>

                            <strong>Account:</strong>
                            Active

                        </div>

                    </div>

                </div>

                <!-- Security Card -->
                <div class="card card-custom p-4 bg-white">

                    <div class="d-flex align-items-start">

                        <div class="text-primary fs-3 me-3">
                            <i class="bi bi-shield-lock"></i>
                        </div>

                        <div>

                            <h6 class="fw-bold mb-2">
                                Account Security
                            </h6>

                            <p class="text-muted small mb-3">
                                Keep your account secure by using a strong,
                                unique password.
                            </p>

                            <a href="${pageContext.request.contextPath}/member/change-password"
                               class="btn btn-outline-primary btn-sm">

                                <i class="bi bi-key me-1"></i>
                                Update Password

                            </a>

                        </div>

                    </div>

                </div>

            </div>

        </div>

    </div>

</div>



<!-- Form Validation -->
<script>
    (function () {
        "use strict";

        var form = document.getElementById("profileForm");

        if (!form) {
            return;
        }

        form.addEventListener("submit", function (event) {

            if (!form.checkValidity()) {
                event.preventDefault();
                event.stopPropagation();
            }

            form.classList.add("was-validated");

        }, false);

        var dateInput = document.getElementById("dateOfBirth");

        if (dateInput) {
            var today = new Date();
            var year = today.getFullYear();
            var month = String(today.getMonth() + 1).padStart(2, "0");
            var day = String(today.getDate()).padStart(2, "0");

            dateInput.max = year + "-" + month + "-" + day;
        }

    })();
</script>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />