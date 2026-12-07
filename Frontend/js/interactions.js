/**
 * RESTRAINT OBSESSION - CLIENT-SIDE INTERACTIONS & FEEDBACK SYSTEM
 * Handles search, category filtering, password toggle, star rating, and toasts.
 */

// Global Toast System
window.showToast = function (message, type = 'success') {
    let container = document.querySelector('.toast-container');
    if (!container) {
        container = document.createElement('div');
        container.className = 'toast-container';
        document.body.appendChild(container);
    }

    const toast = document.createElement('div');
    toast.className = `toast align-items-center text-white bg-${type === 'success' ? 'success' : type === 'danger' ? 'danger' : type === 'warning' ? 'warning' : 'primary'} border-0 show shadow-lg mb-2`;
    toast.setAttribute('role', 'alert');
    toast.setAttribute('aria-live', 'assertive');
    toast.setAttribute('aria-atomic', 'true');

    const icon = type === 'success' ? 'bi-check-circle-fill' : type === 'danger' ? 'bi-x-circle-fill' : type === 'warning' ? 'bi-exclamation-triangle-fill' : 'bi-info-circle-fill';

    toast.innerHTML = `
        <div class="d-flex">
            <div class="toast-body d-flex align-items-center gap-2">
                <i class="bi ${icon} fs-5"></i>
                <span>${message}</span>
            </div>
            <button type="button" class="btn-close btn-close-white me-2 m-auto" data-bs-dismiss="toast" aria-label="Close"></button>
        </div>
    `;

    container.appendChild(toast);

    setTimeout(() => {
        toast.classList.remove('show');
        setTimeout(() => toast.remove(), 400);
    }, 4000);
};

document.addEventListener('DOMContentLoaded', function () {
    initPasswordToggle();
    initFilterChips();
    initStarRating();
});

// Toggle password visibility
function initPasswordToggle() {
    document.querySelectorAll('.password-toggle').forEach(btn => {
        btn.addEventListener('click', function () {
            const input = this.closest('.input-group').querySelector('input');
            const icon = this.querySelector('i');
            if (input.type === 'password') {
                input.type = 'text';
                icon.classList.remove('bi-eye');
                icon.classList.add('bi-eye-slash');
            } else {
                input.type = 'password';
                icon.classList.remove('bi-eye-slash');
                icon.classList.add('bi-eye');
            }
        });
    });
}

// Category filter chips and search coordination on public and directory pages
function initFilterChips() {
    const filterButtons = document.querySelectorAll('[data-filter]');
    const searchFilterInput = document.getElementById('searchFilterInput');
    const items = document.querySelectorAll('.filter-item');

    if (!filterButtons.length && !searchFilterInput) return;

    let currentCategory = 'all';
    let currentQuery = '';

    function applyCombinedFilter() {
        items.forEach(item => {
            const category = (item.getAttribute('data-category') || '').toLowerCase();
            const text = item.textContent.toLowerCase();

            const matchesCategory = (currentCategory === 'all' || category === currentCategory || category.includes(currentCategory));
            const matchesQuery = (!currentQuery || text.includes(currentQuery));

            item.style.display = (matchesCategory && matchesQuery) ? '' : 'none';
        });
    }

    if (filterButtons.length) {
        filterButtons.forEach(btn => {
            btn.addEventListener('click', function () {
                filterButtons.forEach(b => {
                    b.classList.remove('active', 'btn-success');
                    b.classList.add('btn-outline-secondary');
                });
                this.classList.remove('btn-outline-secondary');
                this.classList.add('active', 'btn-success');

                currentCategory = (this.getAttribute('data-filter') || 'all').toLowerCase();
                applyCombinedFilter();
            });
        });
    }

    window.filterCards = function (q) {
        currentQuery = (q || '').toLowerCase().trim();
        if (searchFilterInput && searchFilterInput.value !== q) {
            searchFilterInput.value = q;
        }
        applyCombinedFilter();
    };

    if (searchFilterInput) {
        searchFilterInput.addEventListener('input', function () {
            currentQuery = this.value.toLowerCase().trim();
            applyCombinedFilter();
        });
    }

    try {
        const urlParams = new URLSearchParams(window.location.search);
        const searchQuery = urlParams.get('search');
        if (searchQuery) {
            window.filterCards(searchQuery);
        }
    } catch (e) {
        // Safe fallback
    }
}

// Star rating interactive selector for feedback forms
function initStarRating() {
    const stars = document.querySelectorAll('.rating-stars i');
    if (!stars.length) return;

    let selectedRating = 5;
    stars.forEach(star => {
        star.addEventListener('click', function () {
            selectedRating = parseInt(this.getAttribute('data-rating') || 5, 10);
            stars.forEach((s, idx) => {
                if (idx < selectedRating) {
                    s.classList.remove('bi-star');
                    s.classList.add('bi-star-fill', 'text-warning');
                } else {
                    s.classList.remove('bi-star-fill', 'text-warning');
                    s.classList.add('bi-star');
                }
            });
            const ratingInput = document.getElementById('ratingValue');
            if (ratingInput) ratingInput.value = selectedRating;
        });
    });
}
