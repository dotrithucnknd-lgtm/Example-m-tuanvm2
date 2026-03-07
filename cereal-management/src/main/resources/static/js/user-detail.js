document.addEventListener("DOMContentLoaded", function () {
    const modal = document.getElementById("passwordModal");
    const openBtn = document.getElementById("openPasswordModal");
    const closeBtn = document.getElementById("closePasswordModal");
    const passwordForm = document.getElementById("passwordForm");
    const newPassword = document.getElementById("newPassword");
    const confirmPassword = document.getElementById("confirmPassword");
    const passwordError = document.getElementById("passwordError");

    if (!modal || !openBtn || !closeBtn || !passwordForm) {
        return;
    }

    openBtn.addEventListener("click", () => {
        modal.classList.add("show");
    });

    closeBtn.addEventListener("click", () => {
        modal.classList.remove("show");
        passwordError.textContent = "";
        passwordForm.reset();
    });

    modal.addEventListener("click", (event) => {
        if (event.target === modal) {
            modal.classList.remove("show");
            passwordError.textContent = "";
            passwordForm.reset();
        }
    });

    passwordForm.addEventListener("submit", (event) => {
        if (newPassword.value !== confirmPassword.value) {
            event.preventDefault();
            passwordError.textContent = "Confirm password must match.";
        }
    });
});
