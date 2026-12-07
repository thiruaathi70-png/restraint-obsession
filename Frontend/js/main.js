/**
 * RESTRAINT OBSESSION - MAIN APPLICATION SCRIPT
 * Coordinates components, tooltips, popovers, and demo modal interactions
 */

document.addEventListener('DOMContentLoaded', function () {
    // Initialize Bootstrap tooltips if any
    const tooltipTriggerList = [].slice.call(document.querySelectorAll('[data-bs-toggle="tooltip"]'));
    tooltipTriggerList.map(function (tooltipTriggerEl) {
        return new bootstrap.Tooltip(tooltipTriggerEl);
    });

    console.log('Restraint Obsession - Frontend System Initialized');
});
