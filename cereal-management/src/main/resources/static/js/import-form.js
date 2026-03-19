document.addEventListener("DOMContentLoaded", function () {
    var form = document.getElementById("importForm");
    var rowsContainer = document.getElementById("importProductRows");
    var addRowBtn = document.getElementById("addImportRowBtn");
    var importDateInput = document.getElementById("importDate");
    var receiveDateInput = document.getElementById("receiveDate");
    var partnerSelect = document.getElementById("partnerId");

    if (!form || !rowsContainer || !addRowBtn) {
        return;
    }

    if (importDateInput && !importDateInput.value) {
        importDateInput.valueAsDate = new Date();
    }
    if (receiveDateInput && !receiveDateInput.value) {
        receiveDateInput.valueAsDate = new Date();
    }

    var partnerFilter = createPartnerBloomFilter(partnerSelect);

    if (partnerSelect) {
        partnerSelect.addEventListener("change", function () {
            validatePartnerSelection(partnerSelect, partnerFilter);
        });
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
        if (!validatePartnerSelection(partnerSelect, partnerFilter) || !validateRows(rowsContainer)) {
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

function validatePartnerSelection(partnerSelect, partnerFilter) {
    if (!partnerSelect || !partnerSelect.value) {
        return true;
    }

    var selected = partnerSelect.options[partnerSelect.selectedIndex];
    var partnerName = selected ? (selected.getAttribute("data-name") || selected.textContent || "") : "";
    var isValid = !!partnerFilter && partnerFilter.validate(partnerName);

    partnerSelect.setCustomValidity(isValid ? "" : "Nhà cung cấp không hợp lệ hoặc không còn hoạt động.");
    if (!isValid) {
        partnerSelect.reportValidity();
    }
    return isValid;
}

function createPartnerBloomFilter(partnerSelect) {
    var partnerNames = [];
    if (partnerSelect) {
        Array.prototype.forEach.call(partnerSelect.options, function (option) {
            if (!option.value) {
                return;
            }
            var partnerName = option.getAttribute("data-name") || option.textContent || "";
            var normalized = normalizePartnerName(partnerName);
            if (normalized) {
                partnerNames.push(normalized);
            }
        });
    }

    var uniqueNames = Array.from(new Set(partnerNames));
    var bitSize = Math.max(1, Math.ceil((Math.max(1, uniqueNames.length) * -Math.log(0.01)) / (Math.log(2) * Math.log(2))));
    var hashFunctions = Math.max(1, Math.ceil((bitSize / Math.max(1, uniqueNames.length)) * Math.log(2)));
    var bits = new Uint8Array(bitSize);

    uniqueNames.forEach(function (name) {
        addToBloom(bits, bitSize, hashFunctions, name);
    });

    return {
        validate: function (value) {
            var normalized = normalizePartnerName(value);
            if (!normalized) {
                return false;
            }
            if (!mightContain(bits, bitSize, hashFunctions, normalized)) {
                return false;
            }
            return uniqueNames.indexOf(normalized) !== -1;
        }
    };
}

function normalizePartnerName(value) {
    if (!value) {
        return null;
    }
    var normalized = String(value).trim().toLowerCase();
    if (!normalized) {
        return null;
    }
    if (normalized.normalize) {
        normalized = normalized.normalize("NFD").replace(/[\u0300-\u036f]/g, "");
    }
    normalized = normalized.replace(/[^\p{L}\p{N}]+/gu, " ").trim().replace(/\s+/g, " ");
    return normalized || null;
}

function addToBloom(bits, bitSize, hashFunctions, value) {
    for (var i = 0; i < hashFunctions; i++) {
        bits[indexFor(value, i, bitSize)] = 1;
    }
}

function mightContain(bits, bitSize, hashFunctions, value) {
    for (var i = 0; i < hashFunctions; i++) {
        if (!bits[indexFor(value, i, bitSize)]) {
            return false;
        }
    }
    return true;
}

function indexFor(value, iteration, bitSize) {
    var h1 = stringHash(value);
    var h2 = rotateLeft(h1, 16) ^ 0x5bd1e995;
    var combined = (h1 >>> 0) + (iteration * (h2 >>> 0));
    return (combined & 0x7fffffff) % bitSize;
}

function stringHash(value) {
    var hash = 0;
    for (var i = 0; i < value.length; i++) {
        hash = ((hash * 31) + value.charCodeAt(i)) | 0;
    }
    return hash;
}

function rotateLeft(value, bits) {
    return (value << bits) | (value >>> (32 - bits));
}
