document.addEventListener("DOMContentLoaded", function () {
    bindSubmitConfirm();
    bindActionLoading();
    bindTabs();

    function bindSubmitConfirm() {
        var confirmButtons = document.querySelectorAll(".exd-js-confirm");
        confirmButtons.forEach(function (btn) {
            btn.addEventListener("click", function (event) {
                var action = btn.getAttribute("data-action");
                var message = "Bạn có chắc chắn muốn thực hiện thao tác này?";
                if (action === "submit") {
                    message = "Sau khi gửi duyệt, bạn không thể chỉnh sửa đơn. Bạn có chắc muốn tiếp tục?";
                } else if (action === "approve") {
                    message = "Bạn có chắc muốn kiểm tra tồn kho và phân luồng đơn?";
                } else if (action === "reject") {
                    message = "Bạn có chắc muốn từ chối đơn xuất này?";
                } else if (action === "complete") {
                    message = "Bạn có chắc muốn hoàn tất đơn xuất? Tồn kho sẽ bị trừ.";
                } else if (action === "cancel") {
                    message = "Bạn có chắc muốn hủy đơn xuất? Đơn sẽ không được xử lý tiếp.";
                }
                if (!window.confirm(message)) {
                    event.preventDefault();
                }
            });
        });
    }

    function bindActionLoading() {
        var actionForms = document.querySelectorAll(".exd-action-form");
        actionForms.forEach(function (form) {
            form.addEventListener("submit", function () {
                var button = form.querySelector("button[type='submit']");
                if (!button || button.disabled) {
                    return;
                }
                var loadingText = button.getAttribute("data-loading-text") || "Đang xử lý...";
                if (!button.getAttribute("data-original-text")) {
                    button.setAttribute("data-original-text", button.textContent.trim());
                }
                setGlobalLoading(true);
                button.textContent = loadingText;
                button.disabled = true;
                button.classList.add("exd-btn-disabled");
            });
        });
    }

    function bindTabs() {
        var tabButtons = document.querySelectorAll(".exd-tab-btn");
        var tabPanels = document.querySelectorAll(".exd-tab-panel");
        if (!tabButtons.length || !tabPanels.length) {
            return;
        }

        tabButtons.forEach(function (button) {
            button.addEventListener("click", function () {
                var tab = button.getAttribute("data-tab");

                tabButtons.forEach(function (btn) {
                    btn.classList.remove("is-active");
                });
                button.classList.add("is-active");

                tabPanels.forEach(function (panel) {
                    var isMatch = panel.getAttribute("data-panel") === tab;
                    panel.classList.toggle("is-active", isMatch);
                });
            });
        });
    }

    function setGlobalLoading(isLoading) {
        var loadingEl = document.getElementById("exdLoading");
        var buttons = document.querySelectorAll(".exd-action-form button[type='submit']");
        buttons.forEach(function (btn) {
            if (btn !== document.activeElement) {
                btn.disabled = !!isLoading;
                btn.classList.toggle("exd-btn-disabled", !!isLoading);
            }
        });
        if (loadingEl) {
            loadingEl.textContent = isLoading ? "Đang xử lý, vui lòng chờ..." : "";
        }
    }
});
