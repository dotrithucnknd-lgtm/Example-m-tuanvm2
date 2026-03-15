document.addEventListener("DOMContentLoaded", function () {
    var statusCardsEl = document.getElementById("xmgStatusCards");
    var refreshBtn = document.getElementById("xmgRefreshBtn");

    var statusOrder = [
        "DRAFT",
        "PENDING_APPROVAL",
        "READY_TO_SHIP",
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
                var status = card.getAttribute("data-status");
                window.location.href = "/exports?status=" + encodeURIComponent(status);
            });
        });
    }

    function statusLabel(status) {
        var labels = {
            DRAFT: "Bản nháp",
            PENDING_APPROVAL: "Chờ duyệt",
            READY_TO_SHIP: "Chờ xuất kho",
            COMPLETED: "Hoàn tất"
        };
        return labels[status] || status;
    }
});
