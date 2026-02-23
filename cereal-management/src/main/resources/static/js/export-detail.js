document.addEventListener("DOMContentLoaded", function () {
    var confirmButtons = document.querySelectorAll(".exd-js-confirm");
    confirmButtons.forEach(function (btn) {
        btn.addEventListener("click", function (event) {
            var action = btn.getAttribute("data-action");
            var message = "Are you sure?";
            if (action === "submit") {
                message = "Submit this draft for approval?";
            } else if (action === "approve") {
                message = "Approve this export order?";
            } else if (action === "complete") {
                message = "Complete this export order? Inventory will be deducted.";
            }
            if (!window.confirm(message)) {
                event.preventDefault();
            }
        });
    });
});
