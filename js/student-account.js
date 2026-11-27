const accountPanel = document.getElementById("student-account-panel");
const profileForm = document.getElementById("student-profile-form");
const sessionMessage = document.getElementById("session-message");
const passwordChangeNotice = document.getElementById("password-change-notice");
const accountMessage = document.getElementById("account-message");
const logoutButton = document.getElementById("logout-button");
let currentAccount = null;

function showMessage(element, text, kind) {
    element.textContent = text;
    element.className = `message${kind ? ` ${kind}` : ""}`;
}

function setProfileFields(account) {
    profileForm.elements.studentId.value = account.studentId;
    profileForm.elements.username.value = account.username;
    profileForm.elements.fullName.value = account.fullName;
    profileForm.elements.grade.value = account.grade || "";
    profileForm.elements.track.value = account.track || "";
    profileForm.elements.section.value = account.section || "";
    profileForm.elements.newPassword.required = account.mustChangePassword;
    profileForm.elements.confirmPassword.required = account.mustChangePassword;
    passwordChangeNotice.hidden = !account.mustChangePassword;
}

async function loadAccount() {
    try {
        currentAccount = await window.attendanceAuth.requestJson("/api/student/account");
        accountPanel.hidden = false;
        setProfileFields(currentAccount);
        showMessage(sessionMessage, `Signed in as ${currentAccount.username}.`, "success");
    } catch (error) {
        showMessage(
            sessionMessage,
            `${error.message} Sign in from login-student.html, then return to this page.`,
            "error"
        );
    }
}

profileForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    const formData = new FormData(profileForm);
    const newPassword = formData.get("newPassword");
    const confirmPassword = formData.get("confirmPassword");
    if (newPassword && newPassword !== confirmPassword) {
        showMessage(accountMessage, "The new passwords do not match.", "error");
        return;
    }

    const submitButton = profileForm.querySelector('button[type="submit"]');
    submitButton.disabled = true;
    showMessage(accountMessage, "Saving account changes...", "");
    try {
        const updatedAccount = await window.attendanceAuth.requestJson("/api/student/account", {
            method: "PUT",
            body: {
                fullName: formData.get("fullName"),
                currentPassword: formData.get("currentPassword"),
                newPassword: newPassword || null
            }
        });
        currentAccount = updatedAccount;
        let sessionUpdated = true;

        try {
            const loggedInUser = JSON.parse(sessionStorage.getItem("loggedInUser") || "{}");
            sessionStorage.setItem("loggedInUser", JSON.stringify({
                ...loggedInUser,
                name: updatedAccount.fullName
            }));
        } catch (storageError) {
            showMessage(
                accountMessage,
                `Account saved, but this browser session could not be updated: ${storageError.message}`,
                "error"
            );
            sessionUpdated = false;
        }
        setProfileFields(updatedAccount);
        profileForm.elements.currentPassword.value = "";
        profileForm.elements.newPassword.value = "";
        profileForm.elements.confirmPassword.value = "";
        if (sessionUpdated) {
            showMessage(accountMessage, "Account updated.", "success");
        }
        if (!updatedAccount.mustChangePassword && sessionUpdated) {
            window.setTimeout(() => window.location.replace("student-dashboard.html"), 700);
        }
    } catch (error) {
        showMessage(accountMessage, error.message, "error");
        profileForm.elements.currentPassword.value = "";
        profileForm.elements.newPassword.value = "";
        profileForm.elements.confirmPassword.value = "";
    } finally {
        submitButton.disabled = false;
    }
});

logoutButton.addEventListener("click", async () => {
    logoutButton.disabled = true;
    try {
        await window.attendanceAuth.logout();
        sessionStorage.removeItem("loggedInUser");
        window.location.replace("login-student.html");
    } catch (error) {
        showMessage(accountMessage, `Could not sign out: ${error.message}`, "error");
        logoutButton.disabled = false;
    }
});

loadAccount();
