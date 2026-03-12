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

    var partnerSelect = document.getElementById("partnerId");
    var warehouseSelect = document.getElementById("warehouseId");
    var destinationCountrySelect = document.getElementById("destinationCountry");
    var transportModeSelect = document.getElementById("transportMode");
    var cargoTypeSelect = document.getElementById("cargoType");
    var docGrid = document.getElementById("docGrid");

    var parseImportBtn = document.getElementById("parseImportBtn");
    var importFileInput = document.getElementById("importFile");
    var importFormatSelect = document.getElementById("importFormat");
    var mappingBox = document.getElementById("mappingBox");

    var currentStep = 0;
    var parsedRecords = [];
    var parsedHeaders = [];

    if (!form || !rowsContainer || !addRowBtn || !steps.length) {
        return;
    }

    if (exportDateInput && !exportDateInput.value) {
        exportDateInput.valueAsDate = new Date();
    }

    renderStep();
    bindMasterPrefill();
    bindRowMetadata(rowsContainer.querySelector(".efc-row"));
    refreshRequiredDocs();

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
            if (currentStep === 3) {
                renderReview();
            }
            renderStep();
        });
    }

    [destinationCountrySelect, transportModeSelect, cargoTypeSelect].forEach(function (select) {
        if (!select) {
            return;
        }
        select.addEventListener("change", refreshRequiredDocs);
    });

    if (parseImportBtn) {
        parseImportBtn.addEventListener("click", handleFileParse);
    }

    form.addEventListener("click", function (event) {
        var submitBtn = event.target.closest("[data-submit-mode]");
        if (!submitBtn) {
            return;
        }
        if (!validateStep(0) || !validateStep(1) || !validateStep(2)) {
            event.preventDefault();
            return;
        }
        renderReview();
        var mode = submitBtn.getAttribute("data-submit-mode");
        form.action = mode === "submit" ? "/export/submit" : "/export/draft";
    });

    form.addEventListener("submit", function (event) {
        if (!validateStep(0) || !validateStep(1) || !validateStep(2)) {
            event.preventDefault();
        }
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

    function validateStep(stepIndex) {
        if (stepIndex === 0) {
            var requiredIds = ["partnerId", "warehouseId", "exportDate", "destinationCountry", "transportMode", "incoterm", "cargoType"];
            for (var i = 0; i < requiredIds.length; i++) {
                var field = document.getElementById(requiredIds[i]);
                if (!field || !field.value) {
                    alert("Vui lòng nhập đầy đủ các trường bắt buộc ở bước Thông tin chung.");
                    return false;
                }
            }
            return true;
        }
        if (stepIndex === 1) {
            return validateRows(rowsContainer);
        }
        if (stepIndex === 2) {
            var requiredDocs = getRequiredDocs();
            for (var j = 0; j < requiredDocs.length; j++) {
                var checkbox = docGrid.querySelector('input[data-doc="' + requiredDocs[j] + '"]');
                if (!checkbox || !checkbox.checked) {
                    alert("Vui lòng hoàn thiện chứng từ bắt buộc: " + toDocLabel(requiredDocs[j]));
                    return false;
                }
            }
            return true;
        }
        return true;
    }

    function bindMasterPrefill() {
        if (partnerSelect) {
            partnerSelect.addEventListener("change", function () {
                var selected = partnerSelect.options[partnerSelect.selectedIndex];
                setText("partnerNamePreview", selected ? selected.getAttribute("data-name") : "-");
                setText("partnerStatusPreview", selected ? selected.getAttribute("data-status") : "-");
            });
        }
        if (warehouseSelect) {
            warehouseSelect.addEventListener("change", function () {
                var selected = warehouseSelect.options[warehouseSelect.selectedIndex];
                setText("warehouseNamePreview", selected ? selected.getAttribute("data-name") : "-");
                setText("warehouseAddressPreview", selected ? selected.getAttribute("data-address") : "-");
                setText("warehouseConditionPreview", selected ? selected.getAttribute("data-condition") : "-");
            });
        }
    }

    function bindRowMetadata(row) {
        if (!row) {
            return;
        }
        var productSelect = row.querySelector('select[name="productIds"]');
        if (!productSelect) {
            return;
        }
        productSelect.addEventListener("change", function () {
            var selected = productSelect.options[productSelect.selectedIndex];
            setInputValue(row, ".efc-meta-category", selected ? selected.getAttribute("data-category") : "");
            setInputValue(row, ".efc-meta-origin", selected ? selected.getAttribute("data-origin") : "");
            setInputValue(row, ".efc-meta-unit", selected ? selected.getAttribute("data-unit") : "");
        });
    }

    function refreshRequiredDocs() {
        var required = getRequiredDocs();
        var items = docGrid.querySelectorAll(".efc-doc-item");
        items.forEach(function (item) {
            var checkbox = item.querySelector("input[type='checkbox']");
            var code = checkbox ? checkbox.getAttribute("data-doc") : "";
            item.classList.toggle("is-required", required.includes(code));
        });
        var hint = document.getElementById("requiredDocsHint");
        if (hint) {
            hint.textContent = "Chứng từ bắt buộc: " + required.map(function (doc) {
                return toDocLabel(doc);
            }).join(", ");
        }
    }

    function getRequiredDocs() {
        var country = (destinationCountrySelect && destinationCountrySelect.value) || "";
        var mode = (transportModeSelect && transportModeSelect.value) || "";
        var cargo = (cargoTypeSelect && cargoTypeSelect.value) || "";
        var required = ["COMMERCIAL_INVOICE", "PACKING_LIST"];
        if (country && country !== "VN") {
            required.push("COO");
        }
        if (mode === "AIR" || cargo === "PROCESSED") {
            required.push("SLI");
        }
        if (country === "US" || mode === "SEA") {
            required.push("EEI_AES");
        }
        return required;
    }

    function renderReview() {
        var rowCount = rowsContainer.querySelectorAll(".efc-row").length;
        var totalQty = 0;
        rowsContainer.querySelectorAll('input[name="quantities"]').forEach(function (input) {
            totalQty += Number(input.value || 0);
        });
        var checkedDocs = Array.from(docGrid.querySelectorAll("input[type='checkbox']:checked"))
            .map(function (checkbox) { return checkbox.getAttribute("data-doc"); });

        reviewSummary.innerHTML =
            "<p><strong>Đối tác:</strong> " + safe(partnerSelect.value) + "</p>" +
            "<p><strong>Kho xuất:</strong> " + safe(warehouseSelect.value) + "</p>" +
            "<p><strong>Quốc gia đích:</strong> " + safe(destinationCountrySelect.value) + "</p>" +
            "<p><strong>Phương thức vận chuyển:</strong> " + safe(transportModeSelect.value) + "</p>" +
            "<p><strong>Loại hàng:</strong> " + safe(cargoTypeSelect.value) + "</p>" +
            "<p><strong>Số dòng:</strong> " + rowCount + " | <strong>Tổng số lượng:</strong> " + totalQty + "</p>" +
            "<p><strong>Chứng từ đã chọn:</strong> " + (checkedDocs.length ? checkedDocs.map(toDocLabel).join(", ") : "Chưa chọn") + "</p>";
    }

    function handleFileParse() {
        var file = importFileInput.files && importFileInput.files[0];
        if (!file) {
            alert("Vui lòng chọn file CSV hoặc XML.");
            return;
        }
        var format = (importFormatSelect.value || "csv").toLowerCase();
        var reader = new FileReader();
        reader.onload = function (event) {
            var content = String(event.target.result || "");
            if (format === "xml") {
                parseXml(content);
            } else {
                parseCsv(content);
            }
            renderMappingUI();
        };
        reader.readAsText(file);
    }

    function parseCsv(content) {
        var lines = content.split(/\r?\n/).filter(function (line) { return line.trim(); });
        if (lines.length < 2) {
            throw new Error("File CSV không có dữ liệu dòng hàng.");
        }
        parsedHeaders = lines[0].split(",").map(function (header) { return header.trim(); });
        parsedRecords = lines.slice(1).map(function (line) {
            var cols = line.split(",");
            var record = {};
            parsedHeaders.forEach(function (header, index) {
                record[header] = (cols[index] || "").trim();
            });
            return record;
        });
    }

    function parseXml(content) {
        var xml = new DOMParser().parseFromString(content, "application/xml");
        var items = Array.from(xml.querySelectorAll("item"));
        if (!items.length) {
            throw new Error("File XML không có thẻ <item>.");
        }
        var first = items[0];
        parsedHeaders = Array.from(first.children).map(function (node) { return node.tagName; });
        parsedRecords = items.map(function (itemNode) {
            var record = {};
            Array.from(itemNode.children).forEach(function (child) {
                record[child.tagName] = (child.textContent || "").trim();
            });
            return record;
        });
    }

    function renderMappingUI() {
        mappingBox.innerHTML = "";
        if (!parsedHeaders.length || !parsedRecords.length) {
            return;
        }

        mappingBox.innerHTML =
            createMapRow("Cột mã sản phẩm", "mapProductId") +
            createMapRow("Cột số lượng", "mapQuantity") +
            "<button type='button' id='applyMappingBtn' class='efc-btn efc-btn-primary'>Import dòng hàng</button>";

        autoSelectMapping();

        var applyBtn = document.getElementById("applyMappingBtn");
        applyBtn.addEventListener("click", function () {
            var productCol = document.getElementById("mapProductId").value;
            var qtyCol = document.getElementById("mapQuantity").value;
            if (!productCol || !qtyCol) {
                alert("Vui lòng map đủ cột mã sản phẩm và số lượng.");
                return;
            }
            importMappedRows(productCol, qtyCol);
        });
    }

    function createMapRow(label, id) {
        var options = ["<option value=''>Chọn cột</option>"]
            .concat(parsedHeaders.map(function (header) {
                return "<option value='" + safeAttr(header) + "'>" + safe(header) + "</option>";
            }));
        return "<div class='efc-map-row'><label>" + label + "</label><select id='" + id + "'>" + options.join("") + "</select></div>";
    }

    function autoSelectMapping() {
        var mapProduct = document.getElementById("mapProductId");
        var mapQty = document.getElementById("mapQuantity");
        if (!mapProduct || !mapQty) {
            return;
        }
        parsedHeaders.forEach(function (header) {
            var normalized = header.toLowerCase();
            if (!mapProduct.value && (normalized.includes("productid") || normalized.includes("product_id"))) {
                mapProduct.value = header;
            }
            if (!mapQty.value && normalized.includes("quantity")) {
                mapQty.value = header;
            }
        });
    }

    function importMappedRows(productCol, qtyCol) {
        var firstRow = rowsContainer.querySelector(".efc-row");
        if (!firstRow) {
            return;
        }
        rowsContainer.innerHTML = "";
        parsedRecords.forEach(function (record, index) {
            var row = firstRow.cloneNode(true);
            var productSelect = row.querySelector('select[name="productIds"]');
            var qtyInput = row.querySelector('input[name="quantities"]');

            if (productSelect) {
                productSelect.value = String(record[productCol] || "");
                productSelect.dispatchEvent(new Event("change"));
            }
            if (qtyInput) {
                qtyInput.value = String(record[qtyCol] || "");
            }
            rowsContainer.appendChild(row);
            bindRowMetadata(row);
        });
        updateIndexes(rowsContainer);
        alert("Đã import " + parsedRecords.length + " dòng từ file.");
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

    function toDocLabel(code) {
        var labels = {
            COMMERCIAL_INVOICE: "Hóa đơn thương mại",
            PACKING_LIST: "Phiếu đóng gói",
            COO: "Giấy chứng nhận xuất xứ (COO)",
            SLI: "Chỉ dẫn giao hàng của chủ hàng (SLI)",
            EEI_AES: "EEI / AES"
        };
        return labels[code] || code;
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

    function safeAttr(value) {
        return String(value || "")
            .replaceAll("\"", "&quot;")
            .replaceAll("'", "&#39;");
    }
});
