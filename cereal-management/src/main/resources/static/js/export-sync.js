document.addEventListener("DOMContentLoaded", function () {
    var consoleEl = document.getElementById("xsyncConsole");
    var exportIdInput = document.getElementById("xsyncExportId");
    var assigneeInput = document.getElementById("xsyncAssigneeId");
    var runBtn = document.getElementById("xsyncRunBtn");
    var assignSelfBtn = document.getElementById("xsyncAssignSelfBtn");
    var assignBtn = document.getElementById("xsyncAssignBtn");
    var shipBtn = document.getElementById("xsyncShipBtn");
    var openBtn = document.getElementById("xsyncOpenBtn");
    var searchInput = document.getElementById("xsyncSearchInput");
    var searchBtn = document.getElementById("xsyncSearchBtn");
    var clearBtn = document.getElementById("xsyncClearBtn");
    var searchBody = document.getElementById("xsyncSearchBody");
    var searchCount = document.getElementById("xsyncSearchCount");
    var recentList = document.getElementById("xsyncRecentList");
    var alertBox = document.getElementById("xsyncAlert");
    var alertBody = document.getElementById("xsyncAlertBody");
    var alertCount = document.getElementById("xsyncAlertCount");
    var infoCode = document.getElementById("xsyncInfoCode");
    var infoStatus = document.getElementById("xsyncInfoStatus");
    var infoPartner = document.getElementById("xsyncInfoPartner");
    var infoWarehouse = document.getElementById("xsyncInfoWarehouse");
    var infoCreator = document.getElementById("xsyncInfoCreator");
    var infoAssignee = document.getElementById("xsyncInfoAssignee");
    var assigneeNameTag = document.getElementById("xsyncAssigneeName");
    var infoUpdated = document.getElementById("xsyncInfoUpdated");
    var lookupTimer = null;

    if (!consoleEl) {
        return;
    }

    updateOpenLink();

    if (exportIdInput) {
        exportIdInput.addEventListener("input", function () {
            updateOpenLink();
            scheduleLookup();
        });
    }

    if (assigneeInput) {
        assigneeInput.addEventListener("input", function () {
            if (!assigneeNameTag) {
                return;
            }
            var val = getPositiveInt(assigneeInput);
            assigneeNameTag.textContent = val ? ("ID #" + val) : "Chưa có";
        });
    }

    loadRecentOrders();
    loadExpiryAlerts();

    if (searchBtn) {
        searchBtn.addEventListener("click", function () {
            searchExportOrders();
        });
    }

    if (searchInput) {
        searchInput.addEventListener("keydown", function (event) {
            if (event.key === "Enter") {
                event.preventDefault();
                searchExportOrders();
            }
        });
    }

    if (clearBtn) {
        clearBtn.addEventListener("click", function () {
            clearAll();
        });
    }

    if (runBtn) {
        runBtn.addEventListener("click", function () {
            var exportId = getPositiveInt(exportIdInput);
            if (!exportId) {
                writeConsole("Vui lòng nhập ID đơn xuất để chạy workflow.");
                return;
            }
            var payload = {
                assigneeUserId: getOptionalInt(assigneeInput)
            };
            writeConsole("Đang chạy workflow cho đơn #" + exportId + "...");
            fetch("/api/exports/" + exportId + "/management/run", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                credentials: "same-origin",
                body: JSON.stringify(payload)
            })
                .then(handleFetch)
                .then(function (data) {
                    var executed = data.executedChecks || [];
                    var skipped = data.skippedChecks || [];
                    var message = [
                        "Đã chạy workflow cho đơn #" + exportId + ".",
                        "Trạng thái mới: " + (data.status || "-") + ".",
                        "Checks đã chạy: " + (executed.length ? executed.join(", ") : "Không có") + ".",
                        "Checks bỏ qua: " + (skipped.length ? skipped.join(", ") : "Không có") + "."
                    ].join("\n");
                    writeConsole(message);
                    loadExportInfo(exportId);
                })
                .catch(function (error) {
                    writeConsole("Lỗi khi chạy workflow: " + error.message);
                });
        });
    }

    if (shipBtn) {
        shipBtn.addEventListener("click", function () {
            var exportId = getPositiveInt(exportIdInput);
            if (!exportId) {
                writeConsole("Vui lòng nhập ID đơn xuất để đánh dấu đã giao.");
                return;
            }
            writeConsole("Đang cập nhật trạng thái giao hàng cho đơn #" + exportId + "...");
            fetch("/api/exports/" + exportId + "/management/ship", {
                method: "POST",
                credentials: "same-origin"
            })
                .then(handleFetch)
                .then(function (data) {
                    var message = "Đã đánh dấu đã giao cho đơn #" + exportId + ". Trạng thái: " + (data.status || "-") + ".";
                    writeConsole(message);
                    loadExportInfo(exportId);
                })
                .catch(function (error) {
                    writeConsole("Lỗi khi cập nhật giao hàng: " + error.message);
                });
        });
    }

    if (assignBtn) {
        assignBtn.addEventListener("click", function () {
            var exportId = getPositiveInt(exportIdInput);
            var assigneeId = getPositiveInt(assigneeInput);
            if (!exportId) {
                writeConsole("Vui lòng nhập ID đơn xuất để gán người xử lý.");
                return;
            }
            if (!assigneeId) {
                writeConsole("Vui lòng nhập ID người xử lý để gán.");
                return;
            }
            writeConsole("Đang gán người xử lý cho đơn #" + exportId + "...");
            fetch("/api/exports/" + exportId + "/assign", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                credentials: "same-origin",
                body: JSON.stringify({ assigneeUserId: assigneeId })
            })
                .then(handleFetch)
                .then(function (data) {
                    writeConsole("Đã gán người xử lý cho đơn #" + exportId + ".");
                    applySyncInfo(data);
                })
                .catch(function (error) {
                    writeConsole("Lỗi khi gán người xử lý: " + error.message);
                });
        });
    }

    if (assignSelfBtn) {
        assignSelfBtn.addEventListener("click", function () {
            var exportId = getPositiveInt(exportIdInput);
            if (!exportId) {
                writeConsole("Vui lòng nhập ID đơn xuất để gán cho tôi.");
                return;
            }
            writeConsole("Đang gán đơn #" + exportId + " cho tài khoản hiện tại...");
            fetch("/api/exports/" + exportId + "/assign-self", {
                method: "POST",
                credentials: "same-origin"
            })
                .then(handleFetch)
                .then(function (data) {
                    writeConsole("Đã gán đơn #" + exportId + " cho bạn.");
                    applySyncInfo(data);
                })
                .catch(function (error) {
                    writeConsole("Lỗi khi gán cho tôi: " + error.message);
                });
        });
    }

    function scheduleLookup() {
        if (lookupTimer) {
            clearTimeout(lookupTimer);
        }
        lookupTimer = setTimeout(function () {
            var exportId = getPositiveInt(exportIdInput);
            if (!exportId) {
                clearInfo();
                return;
            }
            loadExportInfo(exportId);
        }, 350);
    }

    function loadExportInfo(exportId) {
        fetch("/api/exports/" + exportId + "/sync-info", { credentials: "same-origin" })
            .then(handleFetch)
            .then(function (data) {
                applySyncInfo(data);
            })
            .catch(function (error) {
                clearInfo();
                writeConsole("Không tìm thấy đơn hoặc không có quyền: " + error.message);
            });
    }

    function applySyncInfo(data) {
        if (!data) {
            clearInfo();
            return;
        }
        if (infoCode) {
            infoCode.textContent = data.exportCode || ("#" + (data.id || "-"));
        }
        if (infoStatus) {
            var rawStatus = data.status || "-";
            infoStatus.textContent = statusLabel(rawStatus);
            updateStatusClass(rawStatus);
        }
        if (infoPartner) {
            infoPartner.textContent = data.partnerName || "-";
        }
        if (infoWarehouse) {
            infoWarehouse.textContent = data.warehouseName || "-";
        }
        if (infoCreator) {
            infoCreator.textContent = data.createdBy || "-";
        }
        if (infoAssignee) {
            if (data.assigneeUsername && data.assigneeUserId) {
                infoAssignee.textContent = data.assigneeUsername + " (#" + data.assigneeUserId + ")";
            } else if (data.assigneeUserId) {
                infoAssignee.textContent = "User #" + data.assigneeUserId;
            } else {
                infoAssignee.textContent = "-";
            }
        }
        if (assigneeNameTag) {
            if (data.assigneeUsername && data.assigneeUserId) {
                assigneeNameTag.textContent = data.assigneeUsername;
            } else if (data.assigneeUserId) {
                assigneeNameTag.textContent = "User #" + data.assigneeUserId;
            } else {
                assigneeNameTag.textContent = "Chưa có";
            }
        }
        if (assigneeInput) {
            assigneeInput.value = data.assigneeUserId || "";
        }
        if (infoUpdated) {
            infoUpdated.textContent = "Cập nhật lúc " + formatTime(new Date());
        }
    }

    function handleFetch(response) {
        if (!response.ok) {
            return response.text().then(function (text) {
                throw new Error(text || ("HTTP " + response.status));
            });
        }
        return response.json();
    }

    function updateOpenLink() {
        if (!openBtn) {
            return;
        }
        var exportId = getPositiveInt(exportIdInput);
        if (!exportId) {
            openBtn.setAttribute("href", "#");
            return;
        }
        openBtn.setAttribute("href", "/exports/" + exportId);
    }

    function searchExportOrders() {
        if (!searchInput || !searchBody) {
            return;
        }
        var keyword = String(searchInput.value || "").trim();
        if (!keyword) {
            renderSearchResults([]);
            writeConsole("Nhập mã đơn hoặc đối tác để tìm nhanh.");
            return;
        }
        writeConsole("Đang tìm đơn theo từ khóa: " + keyword + "...");
        fetch("/api/exports?search=" + encodeURIComponent(keyword) + "&page=0&size=5&sortField=createdDate&sortDirection=desc", {
            credentials: "same-origin"
        })
            .then(handleFetch)
            .then(function (data) {
                var items = data && data.content ? data.content : [];
                renderSearchResults(items);
            })
            .catch(function (error) {
                renderSearchResults([]);
                writeConsole("Không thể tìm đơn: " + error.message);
            });
    }

    function renderSearchResults(items) {
        if (!searchBody) {
            return;
        }
        if (!items || !items.length) {
            searchBody.innerHTML = "<tr><td class='xsync-empty' colspan='4'>Không có kết quả phù hợp.</td></tr>";
            if (searchCount) {
                searchCount.textContent = "0";
            }
            return;
        }
        var rows = items.map(function (item) {
            var id = item.id || "";
            var code = item.exportCode || "-";
            var status = statusLabel(item.status || "-");
            return "<tr>" +
                "<td>" + id + "</td>" +
                "<td>" + escapeHtml(code) + "</td>" +
                "<td>" + escapeHtml(status) + "</td>" +
                "<td><button type='button' class='xsync-btn xsync-btn-ghost xsync-btn-small xsync-pick' data-id='" + id + "'>Chọn</button></td>" +
                "</tr>";
        });
        searchBody.innerHTML = rows.join("");
        if (searchCount) {
            searchCount.textContent = String(items.length);
        }
        searchBody.querySelectorAll(".xsync-pick").forEach(function (btn) {
            btn.addEventListener("click", function () {
                var id = btn.getAttribute("data-id");
                if (exportIdInput) {
                    exportIdInput.value = id;
                    updateOpenLink();
                    loadExportInfo(id);
                }
            });
        });
    }

    function loadRecentOrders() {
        if (!recentList) {
            return;
        }
        fetch("/api/exports?page=0&size=5&sortField=createdDate&sortDirection=desc", { credentials: "same-origin" })
            .then(handleFetch)
            .then(function (data) {
                var items = data && data.content ? data.content : [];
                renderRecent(items);
            })
            .catch(function () {
                renderRecent([]);
            });
    }

    function loadExpiryAlerts() {
        if (!alertBox || !alertBody) {
            return;
        }
        fetch("/api/exports/alerts/expiry?days=30&limit=5", { credentials: "same-origin" })
            .then(handleFetch)
            .then(function (data) {
                renderExpiryAlerts(Array.isArray(data) ? data : []);
            })
            .catch(function () {
                renderExpiryAlerts([]);
            });
    }

    function renderExpiryAlerts(items) {
        if (!alertBox || !alertBody) {
            return;
        }
        if (!items || !items.length) {
            alertBox.classList.add("xsync-alert-hidden");
            if (alertCount) {
                alertCount.textContent = "0";
            }
            return;
        }
        alertBox.classList.remove("xsync-alert-hidden");
        if (alertCount) {
            alertCount.textContent = String(items.length);
        }
        var today = new Date();
        today.setHours(0, 0, 0, 0);
        var rows = items.map(function (item) {
            var expiryText = item.expiryDate ? String(item.expiryDate) : "-";
            var daysLeft = item.expiryDate ? calcDaysLeft(item.expiryDate, today) : null;
            var daysLabel = daysLeft === null
                ? "Không rõ hạn"
                : (daysLeft === 0 ? "Hết hạn hôm nay" : "Còn " + daysLeft + " ngày");
            var title = (item.productCode ? item.productCode + " - " : "") + (item.productName || "");
            var batch = item.batchCode ? ("Lô " + item.batchCode) : "Không rõ lô";
            var warehouse = item.warehouseName ? ("Kho " + item.warehouseName) : "Kho không rõ";
            var qty = item.quantity != null ? ("SL " + item.quantity) : "SL -";
            return "<div class='xsync-alert-item'>" +
                "<div class='xsync-alert-main'>" +
                "<strong>" + escapeHtml(title) + "</strong>" +
                "<div class='xsync-alert-meta'>" + escapeHtml(batch) + " • " + escapeHtml(warehouse) + " • " + escapeHtml(qty) + "</div>" +
                "</div>" +
                "<div class='xsync-alert-date'>" + escapeHtml(daysLabel) + "<span>" + escapeHtml(expiryText) + "</span></div>" +
                "</div>";
        });
        alertBody.innerHTML = rows.join("");
    }

    function renderRecent(items) {
        if (!recentList) {
            return;
        }
        if (!items || !items.length) {
            recentList.innerHTML = "<span class='xsync-empty'>Chưa có dữ liệu gần đây.</span>";
            return;
        }
        var buttons = items.map(function (item) {
            var id = item.id || "";
            var code = item.exportCode || ("#" + id);
            return "<button type='button' class='xsync-recent-btn' data-id='" + id + "'>" + escapeHtml(code) + "</button>";
        });
        recentList.innerHTML = buttons.join("");
        recentList.querySelectorAll(".xsync-recent-btn").forEach(function (btn) {
            btn.addEventListener("click", function () {
                var id = btn.getAttribute("data-id");
                if (exportIdInput) {
                    exportIdInput.value = id;
                    updateOpenLink();
                    loadExportInfo(id);
                }
            });
        });
    }

    function clearInfo() {
        if (infoCode) {
            infoCode.textContent = "-";
        }
        if (infoStatus) {
            infoStatus.textContent = "-";
            updateStatusClass(null);
        }
        if (infoPartner) {
            infoPartner.textContent = "-";
        }
        if (infoWarehouse) {
            infoWarehouse.textContent = "-";
        }
        if (infoCreator) {
            infoCreator.textContent = "-";
        }
        if (infoAssignee) {
            infoAssignee.textContent = "-";
        }
        if (assigneeNameTag) {
            assigneeNameTag.textContent = "Chưa có";
        }
        if (assigneeInput) {
            assigneeInput.value = "";
        }
        if (infoUpdated) {
            infoUpdated.textContent = "Chưa cập nhật";
        }
    }

    function calcDaysLeft(dateStr, today) {
        var exp = new Date(dateStr + "T00:00:00");
        if (Number.isNaN(exp.getTime())) {
            return null;
        }
        var diff = Math.ceil((exp - today) / 86400000);
        return diff < 0 ? 0 : diff;
    }

    function clearAll() {
        if (searchInput) {
            searchInput.value = "";
        }
        if (exportIdInput) {
            exportIdInput.value = "";
        }
        if (assigneeInput) {
            assigneeInput.value = "";
        }
        renderSearchResults([]);
        clearInfo();
        updateOpenLink();
        writeConsole("Đã xóa dữ liệu trên màn hình.");
    }

    function getPositiveInt(input) {
        if (!input || !input.value) {
            return null;
        }
        var value = parseInt(input.value, 10);
        if (Number.isNaN(value) || value <= 0) {
            return null;
        }
        return value;
    }

    function getOptionalInt(input) {
        if (!input || !input.value) {
            return null;
        }
        var value = parseInt(input.value, 10);
        if (Number.isNaN(value) || value <= 0) {
            return null;
        }
        return value;
    }

    function writeConsole(message) {
        var now = new Date();
        var time = now.toLocaleTimeString("vi-VN", {
            hour: "2-digit",
            minute: "2-digit",
            second: "2-digit"
        });
        consoleEl.textContent = "[" + time + "] " + message;
    }

    function formatTime(date) {
        return date.toLocaleTimeString("vi-VN", {
            hour: "2-digit",
            minute: "2-digit",
            second: "2-digit"
        });
    }

    function statusLabel(status) {
        var labels = {
            DRAFT: "Bản nháp",
            PENDING_APPROVAL: "Chờ duyệt",
            PENDING_IMPORT: "Chờ nhập hàng",
            APPROVED: "Chờ xuất kho",
            READY_TO_SHIP: "Chờ xuất kho",
            IN_TRANSIT: "Chờ xuất kho",
            COMPLETED: "Hoàn tất",
            CANCELLED: "Đã hủy"
        };
        return labels[status] || status;
    }

    function updateStatusClass(status) {
        if (!infoStatus) {
            return;
        }
        infoStatus.className = "xsync-status";
        var normalized = status || "";
        if (normalized === "DRAFT") {
            infoStatus.classList.add("xsync-status--draft");
        } else if (normalized === "PENDING_APPROVAL" || normalized === "PENDING_IMPORT") {
            infoStatus.classList.add("xsync-status--pending");
        } else if (normalized === "APPROVED" || normalized === "READY_TO_SHIP" || normalized === "IN_TRANSIT") {
            infoStatus.classList.add("xsync-status--approved");
        } else if (normalized === "COMPLETED") {
            infoStatus.classList.add("xsync-status--completed");
        } else if (normalized === "CANCELLED") {
            infoStatus.classList.add("xsync-status--cancelled");
        }
    }

    function escapeHtml(value) {
        return String(value)
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/\"/g, "&quot;")
            .replace(/'/g, "&#39;");
    }
});
