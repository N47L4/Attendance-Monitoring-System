const logoutConfirmationDialog = document.createElement("dialog");
logoutConfirmationDialog.className = "logout-confirmation";
logoutConfirmationDialog.setAttribute("aria-labelledby", "logout-confirmation-title");
logoutConfirmationDialog.innerHTML = `
    <h2 id="logout-confirmation-title">Confirm logout</h2>
    <p>Are you sure you want to log out?</p>
    <div class="logout-confirmation-actions">
        <button class="logout-cancel" type="button" value="cancel">Cancel</button>
        <button class="logout-confirm" type="button" value="confirm">Confirm</button>
    </div>
`;
document.body.append(logoutConfirmationDialog);

logoutConfirmationDialog.querySelector(".logout-cancel").addEventListener("click", () => {
    logoutConfirmationDialog.close("cancel");
});
logoutConfirmationDialog.querySelector(".logout-confirm").addEventListener("click", () => {
    logoutConfirmationDialog.close("confirm");
});

window.confirmLogout = () => new Promise((resolve) => {
    logoutConfirmationDialog.returnValue = "";
    logoutConfirmationDialog.addEventListener(
        "close",
        () => resolve(logoutConfirmationDialog.returnValue === "confirm"),
        { once: true }
    );
    logoutConfirmationDialog.showModal();
});

document.querySelectorAll(
    '.nav-links a[href="index.html"], .nav-links a[href="login-student.html"]'
).forEach((link) => {
    link.addEventListener("click", async (event) => {
        event.preventDefault();
        if (!await window.confirmLogout()) {
            return;
        }
        try {
            await window.attendanceAuth.logout();
            sessionStorage.removeItem("loggedInUser");
            window.location.replace(link.getAttribute("href"));
        } catch (error) {
            window.alert(`Could not sign out: ${error.message}`);
        }
    });
});
