document.addEventListener("DOMContentLoaded", function () {
    const searchInput = document.getElementById("searchInput");
    const groupFilter = document.getElementById("groupFilter");
    const rows = document.querySelectorAll("#settingsTable tbody tr[data-group]");
    const deleteForms = document.querySelectorAll(".delete-form");

    if (searchInput && groupFilter && rows.length) {
        const applyFilters = () => {
            const keyword = searchInput.value.trim().toLowerCase();
            const group = groupFilter.value;

            rows.forEach((row) => {
                const rowText = row.innerText.toLowerCase();
                const rowGroup = row.getAttribute("data-group");
                const matchKeyword = rowText.includes(keyword);
                const matchGroup = !group || rowGroup === group;
                row.style.display = matchKeyword && matchGroup ? "" : "none";
            });
        };

        searchInput.addEventListener("input", applyFilters);
        groupFilter.addEventListener("change", applyFilters);
    }

    if (deleteForms.length) {
        deleteForms.forEach((form) => {
            form.addEventListener("submit", (event) => {
                const key = form.getAttribute("data-key");
                const label = key ? `\"${key}\"` : "n\u00e0y";
                if (!confirm(`B\u1ea1n c\u00f3 ch\u1eafc ch\u1eafn mu\u1ed1n x\u00f3a c\u00e0i \u0111\u1eb7t ${label}?`)) {
                    event.preventDefault();
                }
            });
        });
    }
});
