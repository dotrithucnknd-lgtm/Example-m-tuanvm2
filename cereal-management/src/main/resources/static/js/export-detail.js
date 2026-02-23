document.addEventListener("DOMContentLoaded", function () {
    var confirmButtons = document.querySelectorAll(".exd-js-confirm");
    confirmButtons.forEach(function (btn) {
        btn.addEventListener("click", function (event) {
            var action = btn.getAttribute("data-action");
            var message = action === "approve"
                    ? "Approve this export order?"
                    : "Complete this export order? Inventory will be deducted.";
            if (!window.confirm(message)) {
                event.preventDefault();
            }
        });
    });
});
