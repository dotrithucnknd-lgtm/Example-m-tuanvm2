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
    var fieldWarehouse = document.getElementById("slcWarehouse");
    var fieldStatus = document.getElementById("slcStatusSelect");

    var locations = [];
    var tree = [];
    var selectedLocationId = null;
    var inventoryRows = [];
    var currentMode = null;

    if (!warehouseSelect || !form) {
        return;
    }

    warehouseSelect.addEventListener("change", function () {
        fieldWarehouse.value = warehouseSelect.value || "";
        loadData();
        if (currentMode === "create") {
            refreshGeneratedCode();
        }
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

    fieldWarehouse.addEventListener("change", function () {
        if (fieldWarehouse.value && warehouseSelect.value !== fieldWarehouse.value) {
            warehouseSelect.value = fieldWarehouse.value;
            loadData();
        }
        if (currentMode === "create") {
            refreshGeneratedCode();
        }
    });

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
        fieldWarehouse.disabled = false;
        currentMode = mode;

        if (mode === "edit") {
            var location = locations.find(function (loc) {
                return String(loc.id) === String(id);
            });
            if (!location) {
                showStatus("Không tìm thấy vị trí để chỉnh sửa.");
                return;
            }
            modalTitle.textContent = "Chỉnh sửa vị trí";
            fieldId.value = location.id;
            fieldCode.value = location.code || "";
            fieldName.value = location.name || location.code || "";
            fieldWarehouse.value = location.warehouseId || warehouseSelect.value || "";
            fieldStatus.value = location.status || "ACTIVE";
            fieldWarehouse.disabled = true;
        } else {
            modalTitle.textContent = "Thêm vị trí";
            refreshGeneratedCode();
        }

        modal.classList.add("is-open");
        modal.setAttribute("aria-hidden", "false");
    }

    function closeModal() {
        modal.classList.remove("is-open");
        modal.setAttribute("aria-hidden", "true");
        fieldWarehouse.disabled = false;
        currentMode = null;
    }

    function submitForm() {
        var payload = {
            code: fieldCode.value.trim(),
            name: fieldName.value.trim(),
            type: "ZONE",
            warehouseId: fieldWarehouse.value ? Number(fieldWarehouse.value) : null,
            parentId: null,
            status: fieldStatus.value
        };

        if (!payload.code) {
            showFormError("M?? v??? tr?? ch??a s???n s??ng. Vui l??ng ch???n kho.");
            return;
        }
        if (!payload.warehouseId) {
            showFormError("Vui l??ng ch???n kho.");
            return;
        }
        if (!payload.name) {
            payload.name = payload.code;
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
                showFormError(error.message || "Kh??ng th??? l??u v??? tr??.");
            });
    }


    function refreshGeneratedCode() {
        var warehouseId = fieldWarehouse.value || warehouseSelect.value;
        if (!warehouseId) {
            fieldCode.value = "";
            return;
        }
        fetchJson("/api/locations/next-code?warehouseId=" + encodeURIComponent(warehouseId))
            .then(function (data) {
                if (data && data.code) {
                    fieldCode.value = data.code;
                }
            })
            .catch(function (error) {
                console.error(error);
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
