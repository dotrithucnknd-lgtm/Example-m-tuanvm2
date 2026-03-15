/**
 * Initialize export form behavior.
 */
document.addEventListener("DOMContentLoaded", function () {
    var form = document.getElementById("exportForm");
    var rowsContainer = document.getElementById("productRows");
    var addRowBtn = document.getElementById("addRowBtn");
    var exportDateInput = document.getElementById("exportDate");

    if (!form || !rowsContainer || !addRowBtn) {
        return;
    }

    if (exportDateInput && !exportDateInput.value) {
        exportDateInput.valueAsDate = new Date();
    }

    addRowBtn.addEventListener("click", function () {
        var firstRow = rowsContainer.querySelector(".efc-row");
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
        if (!target.classList.contains("efc-remove-btn")) {
            return;
        }

        var rows = rowsContainer.querySelectorAll(".efc-row");
        if (rows.length <= 1) {
            alert("Export order must contain at least one product row.");
            return;
        }

        var row = target.closest(".efc-row");
        if (row) {
            row.remove();
            updateIndexes(rowsContainer);
        }
    });

    form.addEventListener("click", function (event) {
        var submitBtn = event.target.closest("[data-submit-mode]");
        if (!submitBtn) {
            return;
        }
        var mode = submitBtn.getAttribute("data-submit-mode");
        if (mode === "submit") {
            form.action = "/export/submit";
        } else {
            form.action = "/export/draft";
        }
    });

    form.addEventListener("submit", function (event) {
        var valid = validateRows(rowsContainer);
        if (!valid) {
            event.preventDefault();
        }
    });
});

/**
 * Update product row index labels.
 */
function updateIndexes(rowsContainer) {
    var rows = rowsContainer.querySelectorAll(".efc-row");
    rows.forEach(function (row, index) {
        var indexCell = row.querySelector(".efc-index");
        if (indexCell) {
            indexCell.textContent = String(index + 1);
        }
    });
}

/**
 * Validate product rows before submit.
 */
function validateRows(rowsContainer) {
    var rows = rowsContainer.querySelectorAll(".efc-row");
    if (rows.length === 0) {
        alert("Export order must contain at least one product row.");
        return false;
    }

    for (var i = 0; i < rows.length; i++) {
        var product = rows[i].querySelector('select[name="productIds"]');
        var quantity = rows[i].querySelector('input[name="quantities"]');
        if (!product || !product.value) {
            alert("Please choose a product for row " + (i + 1) + ".");
            return false;
        }
        if (!quantity || !quantity.value || Number(quantity.value) <= 0) {
            alert("Quantity in row " + (i + 1) + " must be greater than 0.");
            return false;
        }
    }
    return true;
}
