document.addEventListener("DOMContentLoaded", function () {
    bindSubmitConfirm();
    bindTabs();

    function bindSubmitConfirm() {
        var confirmButtons = document.querySelectorAll(".exd-js-confirm");
        confirmButtons.forEach(function (btn) {
            btn.addEventListener("click", function (event) {
                var action = btn.getAttribute("data-action");
                var message = "Bạn có chắc chắn muốn thực hiện thao tác này?";
                if (action === "submit") {
                    message = "Bạn có chắc muốn gửi đơn này sang bước duyệt?";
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
});
