const passwordPanel = document.getElementById("password-panel");
const passwordForm = document.getElementById("admin-password-form");
const sessionMessage = document.getElementById("session-message");
const passwordMessage = document.getElementById("password-message");
let signedInAdmin = null;

function showMessage(element, text, kind) {
    element.textContent = text;
    element.className = `message${kind ? ` ${kind}` : ""}`;
}

function getAdminDestination() {
    return signedInAdmin.authority === "ROLE_MASTER_ADMIN"
        ? "admin-student-accounts.html"
        : "admin-dashboard.html";
}

async function loadAdminAccount() {
    try {
        signedInAdmin = await window.attendanceAuth.requestJson("/api/auth/me");
        if (signedInAdmin.authority === "ROLE_STUDENT") {
            window.location.replace("login-student.html");
            return;
        }
        if (!signedInAdmin.mustChangePassword) {
            window.location.replace(getAdminDestination());
            return;
        }
        passwordPanel.hidden = false;
        showMessage(sessionMessage, `Signed in as ${signedInAdmin.username}.`, "success");
    } catch (error) {
        showMessage(
            sessionMessage,
            `${error.message} Sign in from the Admin Login page, then return here.`,
            "error"
        );
    }
}

passwordForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    const newPassword = passwordForm.elements.newPassword.value;
    if (newPassword !== passwordForm.elements.confirmPassword.value) {
        showMessage(passwordMessage, "The new passwords do not match.", "error");
        return;
    }

    const submitButton = passwordForm.querySelector('button[type="submit"]');
    submitButton.disabled = true;
    showMessage(passwordMessage, "Updating password...", "");
    try {
        await window.attendanceAuth.requestJson("/api/admin/account/password", {
            method: "PUT",
            body: {
                currentPassword: passwordForm.elements.currentPassword.value,
                newPassword
            }
        });
        passwordForm.reset();
        signedInAdmin.mustChangePassword = false;
        showMessage(passwordMessage, "Password updated. Opening your dashboard...", "success");
        window.setTimeout(() => window.location.replace(getAdminDestination()), 700);
    } catch (error) {
        passwordForm.elements.currentPassword.value = "";
        passwordForm.elements.newPassword.value = "";
        passwordForm.elements.confirmPassword.value = "";
        showMessage(passwordMessage, error.message, "error");
    } finally {
        submitButton.disabled = false;
    }
});

loadAdminAccount();
