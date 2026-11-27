const adminSidebar = document.querySelector(".sidebar");
const adminMenuButton = document.querySelector(".menu");
const adminMenuText = document.querySelector(".text");

if (adminSidebar && adminMenuButton && adminMenuText) {
    const mobileNavigation = window.matchMedia("(max-width: 620px)");

    adminMenuText.setAttribute("role", "button");
    adminMenuText.setAttribute("tabindex", "0");

    function updateAdminMenuAccessibility() {
        const isClosed = adminSidebar.classList.contains("close");
        adminMenuButton.setAttribute("aria-expanded", String(!isClosed));
        adminMenuButton.setAttribute("aria-label", isClosed ? "Open sidebar" : "Close sidebar");
    }

    function syncAdminSidebarWithViewport(event) {
        adminSidebar.classList.toggle("close", event.matches);
        updateAdminMenuAccessibility();
    }

    function toggleAdminMenu() {
        adminSidebar.classList.toggle("close");
        updateAdminMenuAccessibility();
    }

    function handleMenuTextKeydown(event) {
        if (event.key === "Enter" || event.key === " ") {
            event.preventDefault();
            toggleAdminMenu();
        }
    }

    adminSidebar.classList.toggle("close", mobileNavigation.matches);
    updateAdminMenuAccessibility();
    adminMenuButton.addEventListener("click", toggleAdminMenu);
    adminMenuText.addEventListener("click", toggleAdminMenu);
    adminMenuText.addEventListener("keydown", handleMenuTextKeydown);
    if (typeof mobileNavigation.addEventListener === "function") {
        mobileNavigation.addEventListener("change", syncAdminSidebarWithViewport);
    } else {
        mobileNavigation.addListener(syncAdminSidebarWithViewport);
    }
}
