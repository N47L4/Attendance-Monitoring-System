document.querySelectorAll(
    '.nav-links a[href="index.html"], .nav-links a[href="login-student.html"]'
).forEach((link) => {
    link.addEventListener("click", async (event) => {
        event.preventDefault();
        try {
            await window.attendanceAuth.logout();
            sessionStorage.removeItem("loggedInUser");
            window.location.replace(link.getAttribute("href"));
        } catch (error) {
            window.alert(`Could not sign out: ${error.message}`);
        }
    });
});
