document.addEventListener('DOMContentLoaded', () => {
    const exportDateInput = document.getElementById('exportDate');
    if (exportDateInput) {
        exportDateInput.valueAsDate = new Date();
    }

    const addRowBtn = document.getElementById('addExportRowBtn');
    const tbody = document.getElementById('exportProductsBody');

    if (addRowBtn && tbody) {
        addRowBtn.addEventListener('click', () => {
            const firstRow = tbody.querySelector('.product-row');
            if (!firstRow) return;

            const newRow = firstRow.cloneNode(true);

            // Xóa dữ liệu cũ trong hàng mới
            newRow.querySelectorAll('input').forEach(input => {
                input.value = '';
            });
            newRow.querySelectorAll('select').forEach(select => {
                select.selectedIndex = 0;
            });

            tbody.appendChild(newRow);
            updateRowNumbers();
        });
    }

    // Validate đơn giản trước khi submit
    const form = document.getElementById('exportForm');
    if (form) {
        form.addEventListener('submit', (e) => {
            // Kiểm tra nhanh: phải có ít nhất 1 dòng sản phẩm hợp lệ
            const rows = tbody ? tbody.querySelectorAll('.product-row') : [];
            if (!rows.length) {
                e.preventDefault();
                alert('Đơn xuất hàng phải có ít nhất 1 dòng sản phẩm.');
                return;
            }
            // Nếu hợp lệ thì để form submit bình thường tới backend /export/save
        });
    }
});

function removeExportRow(button) {
    const tbody = document.getElementById('exportProductsBody');
    if (!tbody) return;

    const rows = tbody.querySelectorAll('.product-row');
    if (rows.length <= 1) {
        alert('Đơn xuất hàng phải có ít nhất 1 dòng sản phẩm.');
        return;
    }

    const row = button.closest('.product-row');
    if (row) {
        row.remove();
        updateRowNumbers();
    }
}

function updateRowNumbers() {
    const rows = document.querySelectorAll('#exportProductsBody .product-row');
    rows.forEach((row, index) => {
        const cell = row.querySelector('.row-number');
        if (cell) {
            cell.textContent = index + 1;
        }
    });
}

