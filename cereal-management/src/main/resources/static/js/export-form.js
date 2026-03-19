document.addEventListener("DOMContentLoaded", function () {
    var form = document.getElementById("exportForm");
    var rowsContainer = document.getElementById("productRows");
    var addRowBtn = document.getElementById("addRowBtn");
    var exportDateInput = document.getElementById("exportDate");
    var steps = document.querySelectorAll("#efcSteps li");
    var panels = document.querySelectorAll(".efc-step-panel");
    var prevStepBtn = document.getElementById("prevStepBtn");
    var nextStepBtn = document.getElementById("nextStepBtn");
    var reviewSummary = document.getElementById("reviewSummary");
    var totalKgEl = document.getElementById("efcTotalKg");
    var totalBaoEl = document.getElementById("efcTotalBao");
    var totalThungEl = document.getElementById("efcTotalThung");
    var loadingEl = document.getElementById("efcLoading");

    var partnerSelect = document.getElementById("partnerId");
    var warehouseSelect = document.getElementById("warehouseId");
    var destinationCountrySelect = document.getElementById("destinationCountry");
    var transportModeSelect = document.getElementById("transportMode");
    var cargoTypeSelect = document.getElementById("cargoType");

    var currentStep = 0;
    var pendingSubmitButton = null;

    if (!form || !rowsContainer || !addRowBtn || !steps.length) {
        return;
    }

    if (exportDateInput && !exportDateInput.value) {
        exportDateInput.valueAsDate = new Date();
    }

    if (destinationCountrySelect && !destinationCountrySelect.value) {
        destinationCountrySelect.value = "VN";
    }

    var partnerFilter = createPartnerBloomFilter(partnerSelect);

    renderStep();
    bindStepTabs();
    bindMasterPrefill();
    refreshMasterPrefill();
    bindReactiveUpdates();
    rowsContainer.querySelectorAll(".efc-row").forEach(function (row) {
        bindRowMetadata(row);
    });
    updateIndexes(rowsContainer);
    updateTotals();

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
        bindRowMetadata(clone);
        updateIndexes(rowsContainer);
        updateTotals();
        renderReviewIfActive();
    });

    rowsContainer.addEventListener("click", function (event) {
        var target = event.target;
        if (!target.classList.contains("efc-remove-btn")) {
            return;
        }
        var rows = rowsContainer.querySelectorAll(".efc-row");
        if (rows.length <= 1) {
            alert("Đơn xuất phải có ít nhất một dòng sản phẩm.");
            return;
        }
        var row = target.closest(".efc-row");
        if (row) {
            row.remove();
            updateIndexes(rowsContainer);
            updateTotals();
            renderReviewIfActive();
        }
    });

    if (prevStepBtn) {
        prevStepBtn.addEventListener("click", function () {
            currentStep = Math.max(0, currentStep - 1);
            renderStep();
        });
    }

    if (nextStepBtn) {
        nextStepBtn.addEventListener("click", function () {
            if (!validateStep(currentStep)) {
                return;
            }
            currentStep = Math.min(steps.length - 1, currentStep + 1);
            if (currentStep === 2) {
                renderReview();
            }
            renderStep();
        });
    }

    form.addEventListener("click", function (event) {
        var submitBtn = event.target.closest("[data-submit-mode]");
        if (!submitBtn) {
            return;
        }
        if (!validateStep(0) || !validateStep(1)) {
            event.preventDefault();
            return;
        }
        renderReview();
        var mode = submitBtn.getAttribute("data-submit-mode");
        if (mode === "submit") {
            var confirmText = "Sau khi gửi duyệt, bạn không thể chỉnh sửa đơn. Bạn có chắc muốn tiếp tục?";
            if (!window.confirm(confirmText)) {
                event.preventDefault();
                return;
            }
        }
        form.action = mode === "submit" ? "/export/submit" : "/export/draft";
        pendingSubmitButton = submitBtn;
    });

    form.addEventListener("submit", function (event) {
        if (!validateStep(0) || !validateStep(1)) {
            event.preventDefault();
            return;
        }
        setLoadingState(true);
    });

    function renderStep() {
        steps.forEach(function (step, index) {
            step.classList.toggle("is-active", index <= currentStep);
        });
        panels.forEach(function (panel, index) {
            panel.classList.toggle("is-active", index === currentStep);
        });
        if (prevStepBtn) {
            prevStepBtn.disabled = currentStep === 0;
        }
        if (nextStepBtn) {
            nextStepBtn.style.display = currentStep === steps.length - 1 ? "none" : "inline-flex";
        }
    }

    function bindStepTabs() {
        steps.forEach(function (step, index) {
            step.addEventListener("click", function () {
                if (index > currentStep) {
                    for (var i = currentStep; i < index; i++) {
                        if (!validateStep(i)) {
                            return;
                        }
                    }
                }
                currentStep = index;
                if (currentStep === 2) {
                    renderReview();
                }
                renderStep();
            });
        });
    }

    function bindReactiveUpdates() {
        var inputs = [
            partnerSelect,
            warehouseSelect,
            destinationCountrySelect,
            transportModeSelect,
            cargoTypeSelect,
            exportDateInput
        ].filter(Boolean);

        inputs.forEach(function (input) {
            input.addEventListener("change", function () {
                if (input === partnerSelect) {
                    validatePartnerSelection(partnerSelect, partnerFilter);
                }
                renderReviewIfActive();
            });
        });
    }

    function validateStep(stepIndex) {
        if (stepIndex === 0) {
            var requiredIds = ["partnerId", "warehouseId", "exportDate", "destinationCountry", "transportMode", "cargoType"];
            for (var i = 0; i < requiredIds.length; i++) {
                var field = document.getElementById(requiredIds[i]);
                if (!field || !field.value) {
                    alert("Vui lòng nhập đầy đủ các trường bắt buộc ở bước Thông tin chung.");
                    return false;
                }
            }
            if (!validatePartnerSelection(partnerSelect, partnerFilter)) {
                return false;
            }
            return true;
        }
        if (stepIndex === 1) {
            return validateRows(rowsContainer);
        }
        return true;
    }

    function bindMasterPrefill() {
        if (partnerSelect) {
            partnerSelect.addEventListener("change", function () {
                updatePartnerPreview();
            });
        }
        if (warehouseSelect) {
            warehouseSelect.addEventListener("change", function () {
                updateWarehousePreview();
            });
        }
    }

    function refreshMasterPrefill() {
        updatePartnerPreview();
        updateWarehousePreview();
    }

    function updatePartnerPreview() {
        if (!partnerSelect) {
            return;
        }
        var selected = partnerSelect.options[partnerSelect.selectedIndex];
        setText("partnerNamePreview", selected ? selected.getAttribute("data-name") : "-");
        setText("partnerStatusPreview", selected ? selected.getAttribute("data-status") : "-");
    }

    function updateWarehousePreview() {
        if (!warehouseSelect) {
            return;
        }
        var selected = warehouseSelect.options[warehouseSelect.selectedIndex];
        setText("warehouseNamePreview", selected ? selected.getAttribute("data-name") : "-");
        setText("warehouseAddressPreview", selected ? selected.getAttribute("data-address") : "-");
        setText("warehouseConditionPreview", selected ? selected.getAttribute("data-condition") : "-");
    }

    function bindRowMetadata(row) {
        if (!row) {
            return;
        }
        var productSelect = row.querySelector('select[name="productIds"]');
        var quantityInput = row.querySelector('input[name="quantities"]');
        if (!productSelect) {
            return;
        }
        productSelect.addEventListener("change", function () {
            var selected = productSelect.options[productSelect.selectedIndex];
            setInputValue(row, ".efc-meta-category", selected ? selected.getAttribute("data-category") : "");
            setInputValue(row, ".efc-meta-origin", selected ? selected.getAttribute("data-origin") : "");
            setInputValue(row, ".efc-meta-unit", selected ? selected.getAttribute("data-unit") : "");
            updateTotals();
        });
        if (quantityInput) {
            quantityInput.addEventListener("input", function () {
                updateTotals();
                renderReviewIfActive();
            });
        }
    }

    function renderReview() {
        var rowCount = rowsContainer.querySelectorAll(".efc-row").length;
        var totals = computeTotals();
        var partnerName = getSelectedText(partnerSelect);
        var warehouseName = getSelectedText(warehouseSelect);
        var exportDate = exportDateInput && exportDateInput.value
                ? formatDate(exportDateInput.value)
                : "-";

        reviewSummary.innerHTML =
            "<p><strong>Đối tác:</strong> " + safe(partnerName) + "</p>" +
            "<p><strong>Kho xuất:</strong> " + safe(warehouseName) + "</p>" +
            "<p><strong>Ngày xuất:</strong> " + safe(exportDate) + "</p>" +
            "<p><strong>Quốc gia đích:</strong> " + safe(destinationCountrySelect.value) + "</p>" +
            "<p><strong>Phương thức vận chuyển:</strong> " + safe(transportModeSelect.value) + "</p>" +
            "<p><strong>Loại hàng:</strong> " + safe(cargoTypeSelect.value) + "</p>" +
            "<p><strong>Số dòng:</strong> " + rowCount +
            " | <strong>Tổng:</strong> " + formatNumber(totals.kg) + " kg" +
            " / " + formatNumber(totals.bao) + " bao" +
            " / " + formatNumber(totals.thung) + " thùng</p>";
    }

    function renderReviewIfActive() {
        if (currentStep === 2) {
            renderReview();
        }
    }

    function updateIndexes(container) {
        var rows = container.querySelectorAll(".efc-row");
        rows.forEach(function (row, index) {
            var indexCell = row.querySelector(".efc-index");
            if (indexCell) {
                indexCell.textContent = String(index + 1);
            }
        });
    }

    function updateTotals() {
        var totals = computeTotals();
        if (totalKgEl) {
            totalKgEl.textContent = formatNumber(totals.kg);
        }
        if (totalBaoEl) {
            totalBaoEl.textContent = formatNumber(totals.bao);
        }
        if (totalThungEl) {
            totalThungEl.textContent = formatNumber(totals.thung);
        }
    }

    function computeTotals() {
        var totalKg = 0;
        var rows = rowsContainer.querySelectorAll(".efc-row");
        rows.forEach(function (row) {
            var quantityInput = row.querySelector('input[name="quantities"]');
            var qty = Number(quantityInput ? quantityInput.value : 0);
            if (!qty || qty <= 0) {
                return;
            }
            var unit = getRowUnit(row);
            var factor = unitFactor(unit);
            totalKg += qty * factor;
        });
        return {
            kg: totalKg,
            bao: totalKg / 10,
            thung: totalKg / 100
        };
    }

    function getRowUnit(row) {
        var unitInput = row.querySelector(".efc-meta-unit");
        if (unitInput && unitInput.value) {
            return unitInput.value;
        }
        var productSelect = row.querySelector('select[name="productIds"]');
        if (!productSelect) {
            return "";
        }
        var selected = productSelect.options[productSelect.selectedIndex];
        return selected ? selected.getAttribute("data-unit") : "";
    }

    function unitFactor(unit) {
        var norm = normalizeUnit(unit);
        if (norm === "KG" || norm === "KGS") {
            return 1;
        }
        if (norm === "BAO") {
            return 10;
        }
        if (norm.startsWith("THUNG")) {
            return 100;
        }
        return 1;
    }

    function normalizeUnit(value) {
        if (!value) {
            return "";
        }
        var normalized = value.toString().trim().toUpperCase();
        if (normalized.normalize) {
            normalized = normalized.normalize("NFD").replace(/[\u0300-\u036f]/g, "");
        }
        return normalized.replace(/\s+/g, "");
    }

    function formatNumber(value) {
        var numberValue = Number(value);
        if (!isFinite(numberValue)) {
            return "0";
        }
        var rounded = Math.round(numberValue * 100) / 100;
        return rounded.toLocaleString("vi-VN", { maximumFractionDigits: 2 });
    }

    function formatDate(value) {
        if (!value) {
            return "-";
        }
        var parts = value.split("-");
        if (parts.length !== 3) {
            return value;
        }
        return parts[2] + "/" + parts[1] + "/" + parts[0];
    }

    function validateRows(container) {
        var rows = container.querySelectorAll(".efc-row");
        if (!rows.length) {
            alert("Đơn xuất phải có ít nhất một dòng sản phẩm.");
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
                alert("Số lượng ở dòng " + (i + 1) + " phải lớn hơn 0.");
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

    function getSelectedText(select) {
        if (!select) {
            return "";
        }
        if (!select.value) {
            return "-";
        }
        var option = select.options[select.selectedIndex];
        if (!option) {
            return "";
        }
        return option.getAttribute("data-name") || option.textContent || "";
    }

    function setLoadingState(isLoading) {
        var buttons = form.querySelectorAll("button[type='submit']");
        buttons.forEach(function (btn) {
            btn.disabled = !!isLoading;
            btn.classList.toggle("efc-btn-disabled", !!isLoading);
        });

        if (pendingSubmitButton && isLoading) {
            var loadingText = pendingSubmitButton.getAttribute("data-loading-text") || "Đang xử lý...";
            if (!pendingSubmitButton.getAttribute("data-original-text")) {
                pendingSubmitButton.setAttribute("data-original-text", pendingSubmitButton.textContent.trim());
            }
            pendingSubmitButton.textContent = loadingText;
        }

        if (loadingEl) {
            loadingEl.textContent = isLoading ? "Đang xử lý, vui lòng chờ..." : "";
        }
    }

    function setText(id, value) {
        var el = document.getElementById(id);
        if (el) {
            el.textContent = value || "-";
        }
    }

    function setInputValue(row, selector, value) {
        var input = row.querySelector(selector);
        if (input) {
            input.value = value || "";
        }
    }

    function safe(value) {
        return String(value || "")
            .replaceAll("&", "&amp;")
            .replaceAll("<", "&lt;")
            .replaceAll(">", "&gt;");
    }
});
