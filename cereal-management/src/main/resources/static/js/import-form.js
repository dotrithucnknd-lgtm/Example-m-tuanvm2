document.addEventListener("DOMContentLoaded", function () {
    var form = document.getElementById("importForm");
    var rowsContainer = document.getElementById("importProductRows");
    var addRowBtn = document.getElementById("addImportRowBtn");
    var importDateInput = document.getElementById("importDate");
    var receiveDateInput = document.getElementById("receiveDate");

    if (!form || !rowsContainer || !addRowBtn) {
        return;
    }

    if (importDateInput && !importDateInput.value) {
        importDateInput.valueAsDate = new Date();
    }
    if (receiveDateInput && !receiveDateInput.value) {
        receiveDateInput.valueAsDate = new Date();
    }

    addRowBtn.addEventListener("click", function () {
        var firstRow = rowsContainer.querySelector(".import-row");
        if (!firstRow) {
            return;
        }
        var clone = firstRow.cloneNode(true);
        clone.querySelectorAll("select").forEach(function (el) {
            el.selectedIndex = 0;
        });
        clone.querySelectorAll("input").forEach(function (el) {
            el.value = "";
        });
        rowsContainer.appendChild(clone);
        updateIndexes(rowsContainer);
    });

    rowsContainer.addEventListener("click", function (event) {
        var target = event.target;
        if (!target.classList.contains("efc-remove-import-row")) {
            return;
        }

        var rows = rowsContainer.querySelectorAll(".import-row");
        if (rows.length <= 1) {
            alert("Đơn nhập phải có ít nhất 1 dòng sản phẩm.");
            return;
        }

        var row = target.closest(".import-row");
        if (row) {
            row.remove();
            updateIndexes(rowsContainer);
        }
    });

    form.addEventListener("submit", function (event) {
        if (!validateRows(rowsContainer)) {
            event.preventDefault();
        }
    });
});

function updateIndexes(rowsContainer) {
    var rows = rowsContainer.querySelectorAll(".import-row");
    rows.forEach(function (row, index) {
        var indexCell = row.querySelector(".efc-index");
        if (indexCell) {
            indexCell.textContent = String(index + 1);
        }
    });
}

function validateRows(rowsContainer) {
    var rows = rowsContainer.querySelectorAll(".import-row");
    if (rows.length === 0) {
        alert("Đơn nhập phải có ít nhất 1 dòng sản phẩm.");
        return false;
    }

    for (var i = 0; i < rows.length; i++) {
        var product = rows[i].querySelector('select[name="productIds"]');
        var quantity = rows[i].querySelector('input[name="quantities"]');
        if (!product || !product.value) {
            alert("Vui lòng chọn sản phẩm cho dòng " + (i + 1) + ".");
            return false;
        }
        if (!quantity || !quantity.value || Number(quantity.value) <= 0) {
            alert("Số lượng dòng " + (i + 1) + " phải lớn hơn 0.");
            return false;
        }
    }
    return true;
}
