document.addEventListener("DOMContentLoaded", function () {
    var statusCardsEl = document.getElementById("xmgStatusCards");
    var refreshBtn = document.getElementById("xmgRefreshBtn");
    var createdBody = document.getElementById("xmgCreatedBody");
    var processingBody = document.getElementById("xmgProcessingBody");
    var completedBody = document.getElementById("xmgCompletedBody");
    var todayBody = document.getElementById("xmgTodayBody");
    var isPartner = document.body && document.body.dataset && document.body.dataset.partner === "true";

    var statusOrder = [
        "DRAFT",
        "PENDING_APPROVAL",
        "PENDING_IMPORT",
        "APPROVED",
        "COMPLETED"
    ];

    if (!statusCardsEl || !refreshBtn) {
        return;
    }

    refreshBtn.addEventListener("click", function () {
        loadSummary();
    });

    loadSummary();

    function loadSummary() {
        fetch("/api/exports/management/summary", { credentials: "same-origin" })
            .then(handleFetch)
            .then(function (data) {
                renderStatusCards(data.statusCounts || {});
                renderOrderLists(data || {});
            })
            .catch(function (error) {
                console.error("Loi tai tong quan:", error);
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
                if (isPartner) {
                    return;
                }
                var status = card.getAttribute("data-status");
                window.location.href = "/exports?status=" + encodeURIComponent(status);
            });
        });
    }

    function renderOrderLists(data) {
        renderOrderTable(createdBody, data.createdOrders, "Chưa có đơn đã tạo.");
        renderOrderTable(processingBody, data.processingOrders, "Chưa có đơn đang xử lý.");
        renderOrderTable(completedBody, data.completedOrders, "Chưa có đơn hoàn tất.");
        renderOrderTable(todayBody, data.todayOrders, "Hôm nay chưa có đơn.");
    }

    function renderOrderTable(bodyEl, orders, emptyText) {
        if (!bodyEl) {
            return;
        }
        if (!orders || !orders.length) {
            bodyEl.innerHTML = "<tr><td class='xmg-empty' colspan='4'>" + escapeHtml(emptyText) + "</td></tr>";
            return;
        }

        var rows = orders.map(function (order) {
            var code = escapeHtml(order.exportCode || ("#" + order.id));
            var partner = escapeHtml(order.partner || "-");
            var status = statusLabel(order.status);
            var createdAt = formatDateTime(order.createdDate);
            var isDraft = order.status === "DRAFT";
            var link = (isPartner && isDraft)
                ? "/export/" + encodeURIComponent(order.id) + "/edit"
                : "/exports/" + encodeURIComponent(order.id);
            return "<tr>" +
                "<td><a href='" + link + "'>" + code + "</a></td>" +
                "<td>" + partner + "</td>" +
                "<td>" + escapeHtml(status) + "</td>" +
                "<td>" + escapeHtml(createdAt) + "</td>" +
                "</tr>";
        });
        bodyEl.innerHTML = rows.join("");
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

    function formatDateTime(value) {
        if (!value) {
            return "-";
        }
        var date = new Date(value);
        if (Number.isNaN(date.getTime())) {
            return value;
        }
        return date.toLocaleString("vi-VN", {
            year: "numeric",
            month: "2-digit",
            day: "2-digit",
            hour: "2-digit",
            minute: "2-digit"
        });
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
