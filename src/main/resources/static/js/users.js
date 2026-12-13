// Users page: fills the pop-ups from the buttons in the table, and asks "are you sure?" before deactivating.

const createUserForm = document.getElementById("createUserForm");
const editUserForm = document.getElementById("editUserForm");
const resetUserForm = document.getElementById("resetUserForm");

// "Add user" button: start with an empty form
document.getElementById("newUserButton").addEventListener("click", function () {
    createUserForm.reset();
});

// "Edit" button: point the form at the user's address and fill in the current values
for (const button of document.querySelectorAll(".edit-user-button")) {
    button.addEventListener("click", function () {
        editUserForm.action = button.dataset.url;
        document.getElementById("editUsername").textContent = "(" + button.dataset.username + ")";
        document.getElementById("editFullName").value = button.dataset.fullName;
        document.getElementById("editRole").value = button.dataset.role;
    });
}

// "Reset password" button: empty the password box and point the form at the user's address
for (const button of document.querySelectorAll(".reset-user-button")) {
    button.addEventListener("click", function () {
        resetUserForm.reset();
        resetUserForm.action = button.dataset.url;
        document.getElementById("resetUsername").textContent = "(" + button.dataset.username + ")";
    });
}

// Any form with a data-confirm attribute asks a question first
for (const form of document.querySelectorAll("form[data-confirm]")) {
    form.addEventListener("submit", function (event) {
        if (!confirm(form.dataset.confirm)) {
            event.preventDefault();
        }
    });
}