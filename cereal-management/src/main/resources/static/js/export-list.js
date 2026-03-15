document.addEventListener("DOMContentLoaded", function () {
    var form = document.getElementById("exportFilterForm");
    if (!form) {
        return;
    }

    var pageInput = form.querySelector('input[name="page"]');
    var autoSubmitFields = document.querySelectorAll(".js-auto-submit");

    autoSubmitFields.forEach(function (field) {
        field.addEventListener("change", function () {
            if (pageInput) {
                pageInput.value = "0";
            }
            form.submit();
        });
    });

    var checkAll = document.getElementById("checkAllRows");
    var selectedCount = document.getElementById("selectedCount");
    var rowChecks = document.querySelectorAll(".row-check");
    var bulkBar = document.getElementById("bulkBar");

    if (checkAll) {
        checkAll.addEventListener("change", function () {
            var checked = checkAll.checked;
            rowChecks.forEach(function (rowCheck) {
                rowCheck.checked = checked;
            });
            updateSelectedCount();
        });
    }

    rowChecks.forEach(function (rowCheck) {
        rowCheck.addEventListener("change", updateSelectedCount);
    });
    updateSelectedCount();

    function updateSelectedCount() {
        if (!selectedCount) {
            return;
        }
        var selected = 0;
        rowChecks.forEach(function (rowCheck) {
            if (rowCheck.checked) {
                selected++;
            }
        });
        selectedCount.textContent = selected + " dòng đã chọn";
        if (bulkBar) {
            bulkBar.classList.toggle("is-active", selected > 0);
        }
    }
});
