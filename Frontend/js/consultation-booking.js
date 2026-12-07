/**
 * Restraint Obsession — Server-Anchored 3-Day Consultation Slot Picker
 * Enforces Present + Next Two Days booking window and dynamic counselor slot loading.
 */
(function (global) {
    'use strict';

    function apiUrl(path) {
        if (typeof global.getApiUrl === 'function') {
            return global.getApiUrl(path);
        }
        return '../' + path.replace(/^\/+/, '');
    }

    function escapeHtml(s) {
        if (s === null || s === undefined) return '';
        return String(s)
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;');
    }

    function initSlotPicker(cfg) {
        var dateInput = cfg.dateInput;
        var timeSelect = cfg.timeSelect;
        var quickContainer = cfg.quickDatesContainer;
        var statusEl = cfg.statusEl;
        var counselorEl = cfg.counselorEl;
        var errorEl = cfg.errorEl;
        var bookingMeta = null;

        function setStatus(msg, isError) {
            if (!statusEl) return;
            statusEl.className = 'small mt-1 ' + (isError ? 'text-danger fw-semibold' : 'text-muted');
            statusEl.innerHTML = msg;
        }

        function setError(msg) {
            if (!errorEl) return;
            if (!msg) {
                errorEl.classList.add('d-none');
                errorEl.textContent = '';
            } else {
                errorEl.classList.remove('d-none');
                errorEl.textContent = msg;
            }
        }

        function updateQuickButtonActive(chosenDate) {
            if (!quickContainer) return;
            quickContainer.querySelectorAll('[data-slot-date]').forEach(function (btn) {
                if (btn.getAttribute('data-slot-date') === chosenDate) {
                    btn.classList.remove('btn-outline-success');
                    btn.classList.add('btn-success');
                } else {
                    btn.classList.remove('btn-success');
                    btn.classList.add('btn-outline-success');
                }
            });
        }

        function validateDateClient(dateStr) {
            if (!bookingMeta) return { valid: true };
            if (!dateStr) return { valid: false, message: 'Please select a consultation date.' };
            if (dateStr < bookingMeta.minDate || dateStr > bookingMeta.maxDate) {
                return {
                    valid: false,
                    message: 'Invalid date selected. Booking is permitted strictly between '
                           + bookingMeta.minDate + ' and ' + bookingMeta.maxDate + ' (today and next 2 days only).'
                };
            }
            return { valid: true };
        }

        function loadSlots() {
            var counselorId = counselorEl ? counselorEl.value : (cfg.getCounselorId ? cfg.getCounselorId() : '');
            var dateStr = dateInput ? dateInput.value : '';

            setError('');
            updateQuickButtonActive(dateStr);

            if (!timeSelect) return;

            if (!counselorId) {
                timeSelect.innerHTML = '<option value="">-- Select a counselor first --</option>';
                timeSelect.disabled = true;
                setStatus('<i class="bi bi-info-circle me-1"></i>Choose an active counselor to inspect available time slots.', false);
                return;
            }

            var check = validateDateClient(dateStr);
            if (!check.valid) {
                timeSelect.innerHTML = '<option value="">-- Date outside 3-day booking window --</option>';
                timeSelect.disabled = true;
                setStatus('<i class="bi bi-exclamation-triangle-fill me-1"></i>' + escapeHtml(check.message), true);
                setError(check.message);
                return;
            }

            timeSelect.disabled = true;
            timeSelect.innerHTML = '<option value="">Loading available slots...</option>';
            setStatus('<i class="bi bi-hourglass-split me-1"></i>Checking counselor availability...', false);

            var url = apiUrl('/api/counseling-requests/available-slots')
                    + '?counselorId=' + encodeURIComponent(counselorId)
                    + '&date=' + encodeURIComponent(dateStr);

            fetch(url, { credentials: 'include' })
                .then(function (r) { return r.json().then(function (d) { return { ok: r.ok, body: d }; }); })
                .then(function (resp) {
                    var res = resp.body || {};
                    if (!resp.ok || !res.success || !res.data) {
                        var errMsg = res.message || 'Unable to load available time slots.';
                        timeSelect.innerHTML = '<option value="">-- No slots available --</option>';
                        timeSelect.disabled = true;
                        setStatus('<i class="bi bi-exclamation-circle-fill me-1"></i>' + escapeHtml(errMsg), true);
                        setError(errMsg);
                        return;
                    }

                    var slots = res.data.slots || [];
                    if (!slots.length) {
                        timeSelect.innerHTML = '<option value="">-- No future slots left for ' + escapeHtml(dateStr) + ' --</option>';
                        timeSelect.disabled = true;
                        setStatus('<i class="bi bi-calendar-x me-1"></i>No valid future slots remain on <strong>' + escapeHtml(dateStr) + '</strong>. Try Tomorrow or Day After Tomorrow.', true);
                        return;
                    }

                    timeSelect.disabled = false;
                    timeSelect.innerHTML = '<option value="" selected disabled>-- Select an Available Time Slot --</option>'
                        + slots.map(function (s) {
                            return '<option value="' + escapeHtml(s.time) + '">' + escapeHtml(s.label) + '</option>';
                        }).join('');

                    setStatus('<i class="bi bi-check-circle-fill text-success me-1"></i>'
                        + slots.length + ' available time slot(s) on ' + escapeHtml(dateStr)
                        + ' (' + escapeHtml(res.data.timezone || 'IST') + ').', false);
                })
                .catch(function () {
                    timeSelect.innerHTML = '<option value="">-- Error loading slots --</option>';
                    timeSelect.disabled = true;
                    setStatus('<i class="bi bi-wifi-off me-1"></i>Failed to check counselor availability.', true);
                });
        }

        function applyMeta(meta) {
            bookingMeta = meta;
            if (dateInput) {
                dateInput.min = meta.minDate;
                dateInput.max = meta.maxDate;
                if (!dateInput.value || dateInput.value < meta.minDate || dateInput.value > meta.maxDate) {
                    dateInput.value = meta.today;
                }
            }
            if (quickContainer && Array.isArray(meta.allowedDates)) {
                quickContainer.innerHTML = meta.allowedDates.map(function (d) {
                    return '<button type="button" class="btn btn-outline-success btn-sm rounded-pill px-3" data-slot-date="' + escapeHtml(d.date) + '">'
                         + '  <span class="fw-semibold">' + escapeHtml(d.relativeLabel) + '</span>'
                         + '  <span class="opacity-75 ms-1">(' + escapeHtml(d.date) + ')</span>'
                         + '</button>';
                }).join('');
                quickContainer.querySelectorAll('[data-slot-date]').forEach(function (btn) {
                    btn.addEventListener('click', function () {
                        if (dateInput) {
                            dateInput.value = this.getAttribute('data-slot-date');
                        }
                        loadSlots();
                    });
                });
            }
            loadSlots();
        }

        function refreshMeta() {
            return fetch(apiUrl('/api/counseling-requests/booking-meta'), { credentials: 'include' })
                .then(function (r) { return r.json(); })
                .then(function (res) {
                    if (res && res.success && res.data) {
                        applyMeta(res.data);
                    }
                })
                .catch(function () {});
        }

        if (dateInput) {
            dateInput.addEventListener('change', loadSlots);
            dateInput.addEventListener('input', function () {
                if (this.value && this.value.length === 10) {
                    loadSlots();
                }
            });
        }
        if (counselorEl) {
            counselorEl.addEventListener('change', loadSlots);
        }

        refreshMeta();

        return {
            reloadSlots: loadSlots,
            refreshMeta: refreshMeta,
            validateSelection: function () {
                var dateVal = dateInput ? dateInput.value : '';
                var check = validateDateClient(dateVal);
                if (!check.valid) {
                    setError(check.message);
                    return check;
                }
                if (!timeSelect || !timeSelect.value) {
                    var msg = 'Please select an available counselor time slot.';
                    setError(msg);
                    return { valid: false, message: msg };
                }
                setError('');
                return { valid: true, date: dateVal, time: timeSelect.value };
            }
        };
    }

    global.ROBooking = {
        initSlotPicker: initSlotPicker
    };
})(window);
