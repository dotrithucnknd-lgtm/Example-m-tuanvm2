document.addEventListener("DOMContentLoaded", function () {
    var form = document.getElementById("exportFilterForm");
    if (!form) {
        return;
    }

    var pageInput = form.querySelector('input[name="page"]');
    var autoSubmitFields = form.querySelectorAll(".js-submit-on-change");

    autoSubmitFields.forEach(function (field) {
        field.addEventListener("change", function () {
            if (pageInput) {
                pageInput.value = "0";
            }
            form.submit();
        });
    });
});
