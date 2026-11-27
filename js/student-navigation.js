const studentSidebar = document.querySelector(".sidebar");
const studentMenuButton = document.querySelector(".menu");
const studentMenuText = document.querySelector(".text");

if (studentSidebar && studentMenuButton && studentMenuText) {
    const mobileNavigation = window.matchMedia("(max-width: 620px)");

    studentMenuButton.setAttribute("role", "button");
    studentMenuButton.setAttribute("tabindex", "0");
    studentMenuText.setAttribute("role", "button");
    studentMenuText.setAttribute("tabindex", "0");

    function updateStudentMenuAccessibility() {
        const isClosed = studentSidebar.classList.contains("close");
        studentMenuButton.setAttribute("aria-expanded", String(!isClosed));
        studentMenuButton.setAttribute("aria-label", isClosed ? "Open sidebar" : "Close sidebar");
    }

    function syncStudentSidebarWithViewport(event) {
        studentSidebar.classList.toggle("close", event.matches);
        updateStudentMenuAccessibility();
    }

    function toggleStudentMenu() {
        studentSidebar.classList.toggle("close");
        updateStudentMenuAccessibility();
    }

    function handleMenuKeydown(event) {
        if (event.key === "Enter" || event.key === " ") {
            event.preventDefault();
            toggleStudentMenu();
        }
    }

    studentSidebar.classList.toggle("close", mobileNavigation.matches);
    updateStudentMenuAccessibility();
    studentMenuButton.addEventListener("click", toggleStudentMenu);
    studentMenuButton.addEventListener("keydown", handleMenuKeydown);
    studentMenuText.addEventListener("click", toggleStudentMenu);
    studentMenuText.addEventListener("keydown", handleMenuKeydown);
    if (typeof mobileNavigation.addEventListener === "function") {
        mobileNavigation.addEventListener("change", syncStudentSidebarWithViewport);
    } else {
        mobileNavigation.addListener(syncStudentSidebarWithViewport);
    }
}
