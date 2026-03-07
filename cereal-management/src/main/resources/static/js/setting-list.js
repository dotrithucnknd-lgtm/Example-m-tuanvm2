document.addEventListener("DOMContentLoaded", function () {
    const searchInput = document.getElementById("searchInput");
    const groupFilter = document.getElementById("groupFilter");
    const rows = document.querySelectorAll("#settingsTable tbody tr[data-group]");

    if (!searchInput || !groupFilter || rows.length === 0) {
        return;
    }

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
});
