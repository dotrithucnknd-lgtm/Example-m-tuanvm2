document.addEventListener("DOMContentLoaded", function () {
    const searchInput = document.getElementById("userSearchInput");
    const roleFilter = document.getElementById("roleFilter");
    const statusFilter = document.getElementById("statusFilter");
    const rows = document.querySelectorAll("#usersTable tbody tr[data-role]");

    if (!searchInput || !roleFilter || !statusFilter || rows.length === 0) {
        return;
    }

    const applyFilters = () => {
        const keyword = searchInput.value.trim().toLowerCase();
        const role = roleFilter.value;
        const status = statusFilter.value;

        rows.forEach((row) => {
            const rowText = row.innerText.toLowerCase();
            const rowRole = row.getAttribute("data-role");
            const rowStatus = row.getAttribute("data-status");

            const matchKeyword = rowText.includes(keyword);
            const matchRole = !role || rowRole === role;
            const matchStatus = !status || rowStatus === status;

            row.style.display = matchKeyword && matchRole && matchStatus ? "" : "none";
        });
    };

    searchInput.addEventListener("input", applyFilters);
    roleFilter.addEventListener("change", applyFilters);
    statusFilter.addEventListener("change", applyFilters);
});
