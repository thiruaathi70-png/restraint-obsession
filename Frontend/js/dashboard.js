/**
 * RESTRAINT OBSESSION - DASHBOARD CORE JAVASCRIPT
 * Powers Administrator, Counselor, and Member Dashboards
 * Features: Sidebar toggle, Table search/filter, Status actions, Toast confirmations, CSV export
 */

document.addEventListener('DOMContentLoaded', function () {
    initSidebarToggle();
    initDashboardTableFilters();
    updateAllTableSerialNumbers();
});

// Dynamic S.No generator for tables with S.No column
function updateTableSerialNumbers(targetTable) {
    if (!targetTable) return;
    const headerRow = targetTable.querySelector('thead tr');
    if (!headerRow) return;
    const firstHeader = headerRow.querySelector('th');
    if (!firstHeader) return;
    const headerText = firstHeader.textContent.trim().toLowerCase();
    if (headerText !== 's.no' && headerText !== 's.no.' && headerText !== '#' && !firstHeader.classList.contains('sno-col')) {
        return;
    }

    const rows = targetTable.querySelectorAll('tbody tr');
    let sno = 1;
    const pageAttr = targetTable.getAttribute('data-page');
    const pageSizeAttr = targetTable.getAttribute('data-page-size');
    if (pageAttr && pageSizeAttr) {
        const page = parseInt(pageAttr, 10) || 1;
        const pageSize = parseInt(pageSizeAttr, 10) || 10;
        sno = (page - 1) * pageSize + 1;
    }

    rows.forEach(row => {
        const firstTd = row.querySelector('td');
        if (!firstTd || firstTd.getAttribute('colspan')) return;
        if (row.style.display !== 'none') {
            firstTd.textContent = sno++;
            firstTd.classList.add('fw-semibold', 'text-secondary');
        }
    });
}
window.updateTableSerialNumbers = updateTableSerialNumbers;

function updateAllTableSerialNumbers() {
    document.querySelectorAll('table.table-custom, table.table').forEach(table => {
        updateTableSerialNumbers(table);
    });
}
window.updateAllTableSerialNumbers = updateAllTableSerialNumbers;

// Sidebar Toggle & Mobile Overlay
function initSidebarToggle() {
    const toggleBtn = document.querySelector('.sidebar-toggle-btn');
    const sidebar = document.querySelector('.sidebar');
    
    if (!toggleBtn || !sidebar) return;

    // Create overlay if not present
    let overlay = document.querySelector('.sidebar-overlay');
    if (!overlay) {
        overlay = document.createElement('div');
        overlay.className = 'sidebar-overlay';
        document.body.appendChild(overlay);
    }

    toggleBtn.addEventListener('click', function () {
        sidebar.classList.toggle('show');
        overlay.classList.toggle('active');
    });

    overlay.addEventListener('click', function () {
        sidebar.classList.remove('show');
        overlay.classList.remove('active');
    });
}

// Table live search and status dropdown filtering
function initDashboardTableFilters() {
    const searchInputs = document.querySelectorAll('[data-table-search]');
    searchInputs.forEach(input => {
        const targetTableId = input.getAttribute('data-table-search');
        const targetTable = document.getElementById(targetTableId);
        if (!targetTable) return;

        input.addEventListener('input', function () {
            const query = this.value.toLowerCase().trim();
            const rows = targetTable.querySelectorAll('tbody tr');
            rows.forEach(row => {
                const text = row.textContent.toLowerCase();
                row.style.display = text.includes(query) ? '' : 'none';
            });
            updateTableSerialNumbers(targetTable);
        });
    });

    const statusFilters = document.querySelectorAll('[data-table-filter]');
    statusFilters.forEach(select => {
        const targetTableId = select.getAttribute('data-table-filter');
        const targetTable = document.getElementById(targetTableId);
        if (!targetTable) return;

        select.addEventListener('change', function () {
            const filterVal = this.value.toLowerCase();
            const rows = targetTable.querySelectorAll('tbody tr');
            rows.forEach(row => {
                const rowStatus = row.getAttribute('data-status') ? row.getAttribute('data-status').toLowerCase() : '';
                if (filterVal === 'all' || rowStatus === filterVal || rowStatus.includes(filterVal)) {
                    row.style.display = '';
                } else {
                    row.style.display = 'none';
                }
            });
            updateTableSerialNumbers(targetTable);
        });
    });
}

// Client-Side CSV Export for Visible Table Records
window.exportTableToCSV = function (tableId, filename = 'export_data.csv') {
    const table = document.getElementById(tableId);
    if (!table) {
        if (window.showToast) window.showToast('Table not found for export', 'danger');
        return;
    }

    const rows = table.querySelectorAll('tr');
    const csvContent = [];

    rows.forEach(row => {
        if (row.style.display !== 'none') {
            const cols = row.querySelectorAll('th, td');
            const rowData = [];
            cols.forEach((col, index) => {
                // Skip the last action buttons column if desired
                if (index < cols.length - 1 || cols.length === 1) {
                    let text = col.innerText.replace(/"/g, '""').trim();
                    rowData.push(`"${text}"`);
                }
            });
            if (rowData.length > 0) {
                csvContent.push(rowData.join(','));
            }
        }
    });

    const blob = new Blob([csvContent.join('\n')], { type: 'text/csv;charset=utf-8;' });
    const link = document.createElement('a');
    const url = URL.createObjectURL(blob);
    link.setAttribute('href', url);
    link.setAttribute('download', filename);
    link.style.visibility = 'hidden';
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);

    if (window.showToast) {
        window.showToast(`Exported ${filename} successfully!`, 'success');
    }
};
