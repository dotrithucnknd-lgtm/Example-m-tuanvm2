document.addEventListener("DOMContentLoaded", function () {
    var warehouseSelect = document.getElementById("slcWarehouseSelect");
    var addBtn = document.getElementById("slcAddBtn");
    var statusEl = document.getElementById("slcStatus");
    var treeEl = document.getElementById("slcTree");
    var inventoryBody = document.getElementById("slcInventoryBody");
    var selectedLabel = document.getElementById("slcSelectedLocation");
    var editSelectedBtn = document.getElementById("slcEditSelected");
    var deleteSelectedBtn = document.getElementById("slcDeleteSelected");

    var modal = document.getElementById("slcModal");
    var modalClose = document.getElementById("slcModalClose");
    var cancelBtn = document.getElementById("slcCancelBtn");
    var modalTitle = document.getElementById("slcModalTitle");
    var form = document.getElementById("slcForm");
    var formError = document.getElementById("slcFormError");

    var fieldId = document.getElementById("slcId");
    var fieldCode = document.getElementById("slcCode");
    var fieldName = document.getElementById("slcName");
    var fieldType = document.getElementById("slcType");
    var fieldWarehouse = document.getElementById("slcWarehouse");
    var fieldParent = document.getElementById("slcParent");
    var fieldStatus = document.getElementById("slcStatusSelect");
    var generateBtn = document.getElementById("slcGenerateCode");
    var parentField = document.getElementById("slcParentField");
    var parentHelp = document.getElementById("slcParentHelp");

    var locations = [];
    var tree = [];
    var selectedLocationId = null;
    var inventoryRows = [];

    if (!warehouseSelect || !form) {
        return;
    }

    warehouseSelect.addEventListener("change", function () {
        fieldWarehouse.value = warehouseSelect.value || "";
        loadData();
    });

    addBtn.addEventListener("click", function () {
        if (!warehouseSelect.value) {
            showStatus("Vui lòng chọn kho trước khi thêm vị trí.");
            return;
        }
        openModal("create");
    });

    if (editSelectedBtn) {
        editSelectedBtn.addEventListener("click", function () {
            if (selectedLocationId) {
                openModal("edit", selectedLocationId);
            }
        });
    }

    if (deleteSelectedBtn) {
        deleteSelectedBtn.addEventListener("click", function () {
            if (selectedLocationId) {
                confirmDelete(selectedLocationId);
            }
        });
    }

    modalClose.addEventListener("click", closeModal);
    cancelBtn.addEventListener("click", closeModal);
    modal.addEventListener("click", function (event) {
        if (event.target === modal) {
            closeModal();
        }
    });

    fieldType.addEventListener("change", function () {
        updateParentOptions();
        suggestCodeIfEmpty();
    });

    fieldParent.addEventListener("change", function () {
        suggestCodeIfEmpty();
    });
    fieldWarehouse.addEventListener("change", function () {
        if (fieldWarehouse.value && warehouseSelect.value !== fieldWarehouse.value) {
            warehouseSelect.value = fieldWarehouse.value;
            loadData();
        } else {
            updateParentOptions();
            suggestCodeIfEmpty();
        }
    });

    if (generateBtn) {
        generateBtn.addEventListener("click", function () {
            fieldCode.value = buildSuggestedCode() || fieldCode.value;
        });
    }

    form.addEventListener("submit", function (event) {
        event.preventDefault();
        submitForm();
    });

    if (warehouseSelect.value) {
        fieldWarehouse.value = warehouseSelect.value;
    }
    loadData();

    function loadData() {
        var warehouseId = warehouseSelect.value;
        if (!warehouseId) {
            locations = [];
            tree = [];
            selectedLocationId = null;
            inventoryRows = [];
            if (selectedLabel) {
                selectedLabel.textContent = "Chọn vị trí ở cây bên trái";
            }
            if (editSelectedBtn) {
                editSelectedBtn.disabled = true;
            }
            if (deleteSelectedBtn) {
                deleteSelectedBtn.disabled = true;
            }
            renderInventory();
            renderTree();
            return;
        }
        showStatus("Đang tải dữ liệu...");
        Promise.all([
            fetchJson("/api/locations?warehouseId=" + encodeURIComponent(warehouseId)),
            fetchJson("/api/locations/tree?warehouseId=" + encodeURIComponent(warehouseId))
        ])
            .then(function (values) {
                locations = values[0] || [];
                tree = values[1] || [];
                if (!selectedLocationId || !locations.find(function (loc) { return String(loc.id) === String(selectedLocationId); })) {
                    selectedLocationId = null;
                    inventoryRows = [];
                    if (selectedLabel) {
                        selectedLabel.textContent = "Chọn vị trí ở cây bên trái";
                    }
                    if (editSelectedBtn) {
                        editSelectedBtn.disabled = true;
                    }
                    if (deleteSelectedBtn) {
                        deleteSelectedBtn.disabled = true;
                    }
                }
                renderInventory();
                renderTree();
                updateParentOptions();
                showStatus("Đã tải " + locations.length + " vị trí.");
            })
            .catch(function (error) {
                console.error(error);
                showStatus("Không thể tải dữ liệu. Vui lòng thử lại.");
            });
    }

    function renderInventory() {
        if (!inventoryBody) {
            return;
        }
        if (!inventoryRows.length) {
            inventoryBody.innerHTML = "<tr><td class='slc-empty' colspan='4'>Chọn vị trí để xem tồn kho.</td></tr>";
            return;
        }
        var rows = inventoryRows.map(function (row) {
            var product = escapeHtml(row.productName || "-");
            var batch = escapeHtml(row.batchCode || "-");
            var qty = row.quantity != null ? row.quantity : "-";
            var expiry = formatDate(row.expiryDate);
            return "<tr>" +
                "<td>" + product + "</td>" +
                "<td>" + batch + "</td>" +
                "<td>" + qty + "</td>" +
                "<td>" + expiry + "</td>" +
                "</tr>";
        });
        inventoryBody.innerHTML = rows.join("");
    }

    function selectLocation(id) {
        if (!id) {
            return;
        }
        selectedLocationId = id;
        highlightSelectedNode(id);
        var location = locations.find(function (loc) {
            return String(loc.id) === String(id);
        });
        if (selectedLabel) {
            selectedLabel.textContent = location
                ? (location.code + " (" + (location.type || "-") + ")")
                : "Đang xem vị trí #" + id;
        }
        if (editSelectedBtn) {
            editSelectedBtn.disabled = !location;
        }
        if (deleteSelectedBtn) {
            deleteSelectedBtn.disabled = !location;
        }
        loadInventory(id);
    }

    function highlightSelectedNode(id) {
        treeEl.querySelectorAll(".slc-tree-item").forEach(function (item) {
            item.classList.toggle("is-selected", item.getAttribute("data-id") === String(id));
        });
    }

    function loadInventory(id) {
        inventoryRows = [];
        renderInventory();
        fetchJson("/api/locations/" + encodeURIComponent(id) + "/inventory")
            .then(function (data) {
                inventoryRows = data || [];
                renderInventory();
            })
            .catch(function (error) {
                console.error(error);
                inventoryRows = [];
                renderInventory();
            });
    }

    function renderTree() {
        if (!treeEl) {
            return;
        }
        if (!tree.length) {
            treeEl.innerHTML = "<div class='slc-empty'>Chưa có dữ liệu cây.</div>";
            return;
        }
        treeEl.innerHTML = buildTreeHtml(tree);
        treeEl.querySelectorAll(".slc-tree-item").forEach(function (item) {
            item.addEventListener("click", function () {
                var id = item.getAttribute("data-id");
                selectLocation(id);
            });
        });
        if (selectedLocationId) {
            highlightSelectedNode(selectedLocationId);
        }
    }

    function buildTreeHtml(nodes) {
        var html = "<ul class='slc-tree-list'>";
        nodes.forEach(function (node) {
            var label = escapeHtml(node.code || "-");
            var type = node.type ? node.type.toUpperCase() : "-";
            var badgeClass = type === "ZONE" ? "slc-badge-zone" : "slc-badge-shelf";
            html += "<li>" +
                "<div class='slc-tree-item' data-id='" + node.id + "'>" +
                "<span class='slc-tree-code'>" + label + "</span>" +
                "<span class='slc-badge " + badgeClass + "'>" + escapeHtml(type) + "</span>" +
                "</div>";
            if (node.children && node.children.length) {
                html += buildTreeHtml(node.children);
            }
            html += "</li>";
        });
        html += "</ul>";
        return html;
    }

    function openModal(mode, id) {
        formError.classList.remove("is-visible");
        formError.textContent = "";
        form.reset();
        fieldId.value = "";
        fieldWarehouse.value = warehouseSelect.value || "";
        fieldStatus.value = "ACTIVE";

        if (mode === "edit") {
            var location = locations.find(function (loc) {
                return String(loc.id) === String(id);
            });
            if (!location) {
                showStatus("Không tìm thấy vị trí để chỉnh sửa.");
                return;
            }
            modalTitle.textContent = "Edit Location";
            fieldId.value = location.id;
            fieldCode.value = location.code || "";
            fieldName.value = location.name || location.code || "";
            fieldType.value = location.type || "";
            fieldWarehouse.value = location.warehouseId || warehouseSelect.value || "";
            fieldParent.setAttribute("data-current", location.parentId || "");
            fieldStatus.value = location.status || "ACTIVE";
        } else {
            modalTitle.textContent = "Add Location";
        }

        updateParentOptions();
        modal.classList.add("is-open");
        modal.setAttribute("aria-hidden", "false");
    }

    function closeModal() {
        modal.classList.remove("is-open");
        modal.setAttribute("aria-hidden", "true");
    }

    function updateParentOptions() {
        if (!fieldParent) {
            return;
        }
        var warehouseId = fieldWarehouse.value || warehouseSelect.value;
        var type = fieldType.value;
        var currentId = fieldId.value;

        var allowedParentType = type === "SHELF" ? "ZONE" : null;
        var descendants = currentId ? getDescendantIds(Number(currentId)) : new Set();

        var options = ["<option value=''>Không có</option>"];
        var parentCount = 0;
        locations.forEach(function (loc) {
            if (!warehouseId || String(loc.warehouseId) !== String(warehouseId)) {
                return;
            }
            if (!allowedParentType) {
                return;
            }
            if (loc.type !== allowedParentType) {
                return;
            }
            if (currentId && String(loc.id) === String(currentId)) {
                return;
            }
            if (descendants.has(loc.id)) {
                return;
            }
            parentCount += 1;
            options.push("<option value='" + loc.id + "'>" + escapeHtml(loc.code) + "</option>");
        });

        fieldParent.innerHTML = options.join("");
        fieldParent.disabled = !allowedParentType;
        if (parentField) {
            parentField.classList.toggle("slc-hidden", !allowedParentType);
        }
        if (parentHelp) {
            if (!allowedParentType) {
                parentHelp.textContent = "ZONE không có cha.";
            } else if (parentCount === 0) {
                parentHelp.textContent = "Chưa có vị trí cha phù hợp trong kho này. Hãy tạo " +
                    (allowedParentType === "ZONE" ? "ZONE" : "SHELF") + " trước.";
            } else {
                parentHelp.textContent = "SHELF phải thuộc ZONE.";
            }
        }
        var currentParent = fieldParent.getAttribute("data-current");
        if (allowedParentType && currentParent) {
            fieldParent.value = currentParent;
            fieldParent.removeAttribute("data-current");
        } else {
            fieldParent.value = "";
        }
    }

    function suggestCodeIfEmpty() {
        if (!fieldCode.value || !fieldCode.value.trim()) {
            var suggested = buildSuggestedCode();
            if (suggested) {
                fieldCode.value = suggested;
            }
        }
    }

    function buildSuggestedCode() {
        var type = fieldType.value;
        var warehouseId = fieldWarehouse.value || warehouseSelect.value;
        if (!type || !warehouseId) {
            return "";
        }
        if (type === "ZONE") {
            var zoneCount = locations.filter(function (loc) {
                return loc.type === "ZONE" && String(loc.warehouseId) === String(warehouseId);
            }).length;
            return "ZONE-" + pad2(zoneCount + 1);
        }
        var parentId = fieldParent.value;
        if (!parentId) {
            return "";
        }
        var parent = locations.find(function (loc) {
            return String(loc.id) === String(parentId);
        });
        if (!parent) {
            return "";
        }
        var suffix = "SHELF";
        var siblingCount = locations.filter(function (loc) {
            return String(loc.parentId) === String(parentId) && loc.type === type;
        }).length;
        return parent.code + "-" + suffix + "-" + pad2(siblingCount + 1);
    }

    function pad2(number) {
        return number < 10 ? "0" + number : String(number);
    }

    function submitForm() {
        var payload = {
            code: fieldCode.value.trim(),
            name: fieldName.value.trim(),
            type: fieldType.value,
            warehouseId: fieldWarehouse.value ? Number(fieldWarehouse.value) : null,
            parentId: fieldParent.value ? Number(fieldParent.value) : null,
            status: fieldStatus.value
        };

        if (!payload.code) {
            showFormError("Mã vị trí là bắt buộc.");
            return;
        }
        if (!payload.type) {
            showFormError("Vui lòng chọn loại vị trí.");
            return;
        }
        if (!payload.warehouseId) {
            showFormError("Vui lòng chọn kho.");
            return;
        }
        if (payload.type === "ZONE") {
            payload.parentId = null;
        }
        if (payload.type === "SHELF" && !payload.parentId) {
            showFormError("Vui lòng chọn vị trí cha.");
            return;
        }
        if (!payload.name) {
            payload.name = payload.code;
        }

        var parent = locations.find(function (loc) {
            return String(loc.id) === String(payload.parentId);
        });
        if (payload.type === "SHELF" && parent && parent.type !== "ZONE") {
            showFormError("SHELF phải thuộc ZONE.");
            return;
        }

        var method = fieldId.value ? "PUT" : "POST";
        var url = "/api/locations" + (fieldId.value ? "/" + fieldId.value : "");

        fetch(url, {
            method: method,
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(payload),
            credentials: "same-origin"
        })
            .then(handleFetch)
            .then(function () {
                closeModal();
                loadData();
            })
            .catch(function (error) {
                showFormError(error.message || "Không thể lưu vị trí.");
            });
    }

    function confirmDelete(id) {
        if (!confirm("Bạn có chắc chắn muốn xóa vị trí này?")) {
            return;
        }
        fetch("/api/locations/" + encodeURIComponent(id), {
            method: "DELETE",
            credentials: "same-origin"
        })
            .then(handleFetch)
            .then(function () {
                loadData();
            })
            .catch(function (error) {
                showStatus(error.message || "Không thể xóa vị trí.");
            });
    }

    function showStatus(message) {
        if (statusEl) {
            statusEl.textContent = message || "";
        }
    }

    function showFormError(message) {
        formError.textContent = message;
        formError.classList.add("is-visible");
    }

    function fetchJson(url) {
        return fetch(url, { credentials: "same-origin" }).then(handleFetch);
    }

    function handleFetch(response) {
        if (!response.ok) {
            return response.text().then(function (text) {
                var message = text || ("HTTP " + response.status);
                try {
                    var parsed = JSON.parse(text);
                    if (parsed && parsed.message) {
                        message = parsed.message;
                    }
                } catch (e) {
                    // ignore parse error
                }
                throw new Error(message);
            });
        }
        if (response.status === 204) {
            return {};
        }
        return response.json();
    }

    function formatDate(value) {
        if (!value) {
            return "-";
        }
        var date = new Date(value);
        if (Number.isNaN(date.getTime())) {
            return value;
        }
        return date.toLocaleDateString("vi-VN");
    }

    function escapeHtml(value) {
        return String(value || "")
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/\"/g, "&quot;")
            .replace(/'/g, "&#39;");
    }

    function getDescendantIds(id) {
        var result = new Set();
        var node = findNode(tree, id);
        if (!node) {
            return result;
        }
        collect(node, result);
        return result;
    }

    function findNode(nodes, id) {
        for (var i = 0; i < nodes.length; i++) {
            var node = nodes[i];
            if (String(node.id) === String(id)) {
                return node;
            }
            if (node.children && node.children.length) {
                var found = findNode(node.children, id);
                if (found) {
                    return found;
                }
            }
        }
        return null;
    }

    function collect(node, set) {
        if (!node.children) {
            return;
        }
        node.children.forEach(function (child) {
            set.add(child.id);
            collect(child, set);
        });
    }
});
