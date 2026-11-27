const studentForm = document.querySelector("#student-login-form");
const adminForm = document.querySelector("#admin-login-form");

if (studentForm) {
    sessionStorage.removeItem("loggedInUser");
}

function showLoginError(form, message) {
    const error = form.querySelector("#login-error");
    error.textContent = message;
}

function handleLogin(form, mode) {
    if (!form) {
        return;
    }

    const submitButton = form.querySelector('[type="submit"]');
    const passwordInput = form.querySelector('[type="password"]');
    if (window.location.protocol === "file:") {
        submitButton.disabled = true;
        showLoginError(form, "Open this page with VS Code Live Server (Go Live).");
        return;
    }

    form.addEventListener("submit", async (event) => {
        event.preventDefault();
        showLoginError(form, "Signing in...");
        submitButton.disabled = true;
        const formData = new FormData(form);
        const credential = mode === "student"
            ? formData.get("studentId")
            : formData.get("username");

        try {
            const account = await window.attendanceAuth.requestJson("/api/auth/login", {
                method: "POST",
                body: {
                    username: credential,
                    password: formData.get("password")
                }
            });
            const isStudentLogin = mode === "student";
            if ((account.authority === "ROLE_STUDENT") !== isStudentLogin) {
                try {
                    await window.attendanceAuth.logout();
                } catch (logoutError) {
                    throw new Error(
                        `Use the correct login page. Sign-out also failed: ${logoutError.message}`
                    );
                }
                throw new Error(
                    isStudentLogin
                        ? "Admin accounts must sign in from the Admin Login page."
                        : "Student accounts must sign in from the Student Login page."
                );
            }

            form.reset();
            if (isStudentLogin) {
                sessionStorage.setItem("loggedInUser", JSON.stringify({
                    role: "student",
                    studentId: account.studentId,
                    name: account.fullName,
                    username: account.username
                }));
                window.location.replace(
                    account.mustChangePassword ? "student-account.html" : "student-dashboard.html"
                );
            } else {
                sessionStorage.removeItem("loggedInUser");
                const destination = account.mustChangePassword
                    ? "admin-account.html"
                    : account.authority === "ROLE_MASTER_ADMIN"
                        ? "admin-student-accounts.html"
                        : "admin-dashboard.html";
                window.location.replace(destination);
            }
        } catch (error) {
            showLoginError(form, error.message);
            passwordInput.value = "";
        } finally {
            submitButton.disabled = false;
        }
    });
}

handleLogin(adminForm, "admin");
handleLogin(studentForm, "student");
