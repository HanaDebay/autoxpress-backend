// Used by every list page that has an add/edit pop-up (#entityModal)
// and a delete confirmation pop-up (#deleteModal).
// The buttons in the table carry the data the pop-ups need in data-xxx attributes.

const entityForm = document.getElementById("entityForm");
const entityModalTitle = document.getElementById("entityModalTitle");

// "Add" button: empty the form and point it at the "create" URL
for (const button of document.querySelectorAll(".add-button")) {
    button.addEventListener("click", function () {
        entityForm.reset();
        entityForm.action = button.dataset.url;
        entityModalTitle.textContent = button.dataset.title;
    });
}

// "Edit" button: point the form at the "update" URL and fill in the current values
for (const button of document.querySelectorAll(".edit-button")) {
    button.addEventListener("click", function () {
        entityForm.reset();
        entityForm.action = button.dataset.url;
        entityModalTitle.textContent = button.dataset.title;

        // Every form field whose name matches a data-xxx attribute of the button is filled.
        // Example: data-phone="0700123456" fills the field name="phone".
        for (const field of entityForm.elements) {
            if (field.name && button.dataset[field.name] !== undefined) {
                field.value = button.dataset[field.name];
            }
        }
    });
}

// "Delete" button: show the name and point the confirmation form at the "delete" URL
const deleteForm = document.getElementById("deleteForm");
const deleteName = document.getElementById("deleteName");

for (const button of document.querySelectorAll(".delete-button")) {
    button.addEventListener("click", function () {
        deleteForm.action = button.dataset.url;
        deleteName.textContent = button.dataset.name;
    });
}