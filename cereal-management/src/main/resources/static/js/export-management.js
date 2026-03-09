document.addEventListener("DOMContentLoaded", function () {
    var statusCardsEl = document.getElementById("xmgStatusCards");
    var blockedBodyEl = document.getElementById("xmgBlockedBody");
    var workloadListEl = document.getElementById("xmgWorkloadList");
    var consoleEl = document.getElementById("xmgConsole");
    var refreshBtn = document.getElementById("xmgRefreshBtn");
    var workflowForm = document.getElementById("xmgWorkflowForm");
    var shipBtn = document.getElementById("xmgShipBtn");
    var issuesBtn = document.getElementById("xmgIssuesBtn");
    var orderIdInput = document.getElementById("xmgOrderId");
    var assigneeInput = document.getElementById("xmgAssigneeId");
    var slaInput = document.getElementById("xmgSlaHours");

    var statusOrder = [
        "DRAFT",
        "SCREENING",
        "LICENSE_CHECK",
        "CUSTOMS_FILING",
        "APPROVED",
        "BLOCKED",
        "SHIPPED"
    ];

    if (!statusCardsEl || !workflowForm || !consoleEl) {
        return;
    }

    refreshBtn.addEventListener("click", function () {
        loadSummary();
    });

    workflowForm.addEventListener("submit", function (event) {
        event.preventDefault();
        var payload = {
            assigneeUserId: toNumber(assigneeInput.value),
            slaHours: toNumber(slaInput.value)
        };
        callApi(
            "/api/exports/" + orderIdInput.value + "/management/run",
            "POST",
            payload,
            "Chạy workflow thành công"
        ).then(loadSummary);
    });

    shipBtn.addEventListener("click", function () {
        callApi(
            "/api/exports/" + orderIdInput.value + "/management/ship",
            "POST",
            null,
            "Đánh dấu đã giao thành công"
        ).then(loadSummary);
    });

    issuesBtn.addEventListener("click", function () {
        callApi(
            "/api/exports/" + orderIdInput.value + "/management/issues",
            "GET",
            null,
            "Đã tải ngoại lệ"
        );
    });

    loadSummary();

    function loadSummary() {
        fetch("/api/exports/management/summary", { credentials: "same-origin" })
            .then(handleFetch)
            .then(function (data) {
                renderStatusCards(data.statusCounts || {});
                renderBlockedQueue(data.blockedQueue || []);
                renderWorkload(data.workloadByAssignee || []);
                writeConsole("Đã làm mới dữ liệu tổng quan.");
            })
            .catch(function (error) {
                writeConsole("Lỗi tải tổng quan: " + error.message);
            });
    }

    function callApi(url, method, payload, successLabel) {
        var options = {
            method: method,
            credentials: "same-origin",
            headers: {
                "Content-Type": "application/json"
            }
        };
        if (payload) {
            options.body = JSON.stringify(payload);
        }
        return fetch(url, options)
            .then(handleFetch)
            .then(function (data) {
                writeConsole(successLabel + ":\n" + JSON.stringify(data, null, 2));
                return data;
            })
            .catch(function (error) {
                writeConsole("Lỗi API: " + error.message);
                throw error;
            });
    }

    function handleFetch(response) {
        if (!response.ok) {
            return response.text().then(function (text) {
                throw new Error(text || ("HTTP " + response.status));
            });
        }
        return response.json();
    }

    function renderStatusCards(statusCounts) {
        var html = "";
        statusOrder.forEach(function (status) {
            var count = statusCounts[status] || 0;
            html += "<button type='button' class='xmg-status-card' data-status='" + status + "'>" +
                "<div class='xmg-status-name'>" + statusLabel(status) + "</div>" +
                "<div class='xmg-status-count'>" + count + "</div>" +
                "</button>";
        });
        statusCardsEl.innerHTML = html;
        statusCardsEl.querySelectorAll(".xmg-status-card").forEach(function (card) {
            card.addEventListener("click", function () {
                var status = card.getAttribute("data-status");
                window.location.href = "/exports?status=" + encodeURIComponent(status);
            });
        });
    }

    function renderBlockedQueue(items) {
        if (!items.length) {
            blockedBodyEl.innerHTML = "<tr><td class='xmg-empty' colspan='4'>Không có đơn bị chặn.</td></tr>";
            return;
        }
        blockedBodyEl.innerHTML = items.map(function (item) {
            var due = item.slaDueAt ? new Date(item.slaDueAt) : null;
            var overdue = due && due.getTime() < Date.now();
            var dueText = due ? due.toLocaleString() : "-";
            return "<tr>" +
                "<td><a href='/exports/" + item.exportOrderId + "'>" + safe(item.exportCode) + "</a></td>" +
                "<td>" + safe(item.reasonCode) + "</td>" +
                "<td>" + safe(item.assigneeUsername || ("User#" + item.assigneeUserId)) + "</td>" +
                "<td class='" + (overdue ? "xmg-overdue" : "") + "'>" + dueText + "</td>" +
                "</tr>";
        }).join("");
    }

    function renderWorkload(items) {
        if (!items.length) {
            workloadListEl.innerHTML = "<li class='xmg-empty'>Không có tồn đọng ngoại lệ.</li>";
            return;
        }
        workloadListEl.innerHTML = items.map(function (item) {
            return "<li class='xmg-workload-item'>" +
                "<div>" +
                "<div class='xmg-workload-name'>" + safe(item.assigneeUsername || ("User#" + item.assigneeUserId)) + "</div>" +
                "<div class='xmg-note'>Mã: " + safe(String(item.assigneeUserId)) + "</div>" +
                "</div>" +
                "<div class='xmg-workload-count'>" + safe(String(item.openIssueCount)) + "</div>" +
                "</li>";
        }).join("");
    }

    function safe(value) {
        return (value || "").toString()
            .replaceAll("&", "&amp;")
            .replaceAll("<", "&lt;")
            .replaceAll(">", "&gt;")
            .replaceAll("\"", "&quot;")
            .replaceAll("'", "&#39;");
    }

    function writeConsole(message) {
        var timestamp = new Date().toLocaleTimeString();
        consoleEl.textContent = "[" + timestamp + "] " + message;
    }

    function toNumber(value) {
        var numberValue = Number(value);
        return Number.isFinite(numberValue) ? numberValue : null;
    }

    function statusLabel(status) {
        var labels = {
            DRAFT: "Bản nháp",
            SCREENING: "Sàng lọc",
            LICENSE_CHECK: "Kiểm tra giấy phép",
            CUSTOMS_FILING: "Khai báo hải quan",
            APPROVED: "Đã duyệt",
            BLOCKED: "Bị chặn",
            SHIPPED: "Đã giao",
            COMPLETED: "Hoàn tất"
        };
        return labels[status] || status;
    }
});

