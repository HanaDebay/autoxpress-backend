// Sidebar: slides in on small screens, collapses to icons on large screens
const sidebar = document.getElementById("sidebar");
const sidebarBackdrop = document.getElementById("sidebarBackdrop");
const menuButton = document.getElementById("menuButton");
const sidebarToggle = document.getElementById("sidebarToggle");

// Must match the breakpoint used in responsive.css
function isSmallScreen() {
    return window.innerWidth < 992;
}

function toggleSidebar() {
    if (isSmallScreen()) {
        sidebar.classList.toggle("open");
        if (sidebarBackdrop) {
            sidebarBackdrop.classList.toggle("show");
        }
    } else {
        const collapsed = document.body.classList.toggle("sidebar-collapsed");
        try {
            localStorage.setItem("sidebarCollapsed", collapsed ? "yes" : "no");
        } catch (e) { }
    }
}

// Only pages that have a sidebar (not the public home page) need this
if (sidebar) {
    if (sidebarToggle) {
        sidebarToggle.addEventListener("click", toggleSidebar);
    }
    if (menuButton) {
        menuButton.addEventListener("click", toggleSidebar);
    }
    if (sidebarBackdrop) {
        sidebarBackdrop.addEventListener("click", toggleSidebar);
    }
    try {
        if (localStorage.getItem("sidebarCollapsed") === "yes") {
            document.body.classList.add("sidebar-collapsed");
        }
    } catch (e) { }
}

// Show today's date in the top bar
const todayDate = document.getElementById("todayDate");
if (todayDate) {
    todayDate.textContent =
        new Date().toLocaleDateString("en-GB", { day: "2-digit", month: "short", year: "numeric" });
}