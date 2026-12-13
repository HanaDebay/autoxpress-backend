// Import page: the "New import" form with several product lines.
// Totals shown here are only a convenience; the server calculates the real ones.

const importForm = document.getElementById("importForm");
const supplierSelect = document.getElementById("supplierId");
const countryInput = document.getElementById("countryOfOrigin");
const importDateInput = document.getElementById("importDate");
const itemRows = document.getElementById("itemRows");
const itemRowTemplate = document.getElementById("itemRowTemplate");
const batchTotalText = document.getElementById("batchTotal");
const itemsError = document.getElementById("itemsError");
const newImportButton = document.getElementById("newImportButton");
const addItemButton = document.getElementById("addItemButton");

// Shows numbers with thousand separators, e.g. 2,000,000
function formatMoney(amount) {
    return amount.toLocaleString("en-US", { maximumFractionDigits: 2 });
}

// Today's date as yyyy-MM-dd, the format a date box uses
function todayAsText() {
    return new Date().toLocaleDateString("en-CA");
}

// Adds one empty product line by copying the <template>
function addItemRow() {
    itemRows.appendChild(itemRowTemplate.content.cloneNode(true));
    itemsError.classList.add("d-none");
    renumberRows();
}

// Spring reads a list from field names like items[0].productId, items[1].productId ...
// The numbers must have no gaps, so they are rewritten after every add or remove.
function renumberRows() {
    const rows = itemRows.querySelectorAll(".item-row");
    for (let index = 0; index < rows.length; index++) {
        rows[index].querySelector(".item-product").name = "items[" + index + "].productId";
        rows[index].querySelector(".item-quantity").name = "items[" + index + "].quantity";
        rows[index].querySelector(".item-cost").name = "items[" + index + "].unitPurchaseCost";
        rows[index].querySelector(".item-price").name = "items[" + index + "].unitSellingPrice";
    }
}

// Line total = quantity x unit cost. Batch total = sum of the line totals.
function updateTotals() {
    let batchTotal = 0;
    const rows = itemRows.querySelectorAll(".item-row");
    for (const row of rows) {
        const quantity = parseFloat(row.querySelector(".item-quantity").value) || 0;
        const cost = parseFloat(row.querySelector(".item-cost").value) || 0;
        const lineTotal = quantity * cost;
        row.querySelector(".item-total").value = lineTotal > 0 ? formatMoney(lineTotal) : "";
        batchTotal += lineTotal;
    }
    batchTotalText.textContent = formatMoney(batchTotal);
}

// "New import" button: start with an empty form, today's date and one product line
newImportButton.addEventListener("click", function () {
    importForm.reset();
    itemRows.innerHTML = "";
    importDateInput.value = todayAsText();
    importDateInput.max = todayAsText(); // an import cannot be dated in the future
    addItemRow();
    updateTotals();
});

addItemButton.addEventListener("click", addItemRow);

// Choosing a supplier fills in its country (it can still be changed)
supplierSelect.addEventListener("change", function () {
    const selectedOption = supplierSelect.selectedOptions[0];
    countryInput.value = selectedOption.dataset.country || "";
});

// Typing in any quantity or cost box recalculates the totals.
// One listener on the container covers every line, including lines added later.
itemRows.addEventListener("input", updateTotals);

itemRows.addEventListener("change", function (event) {
    // Choosing a product suggests its current selling price (the box is optional)
    if (event.target.classList.contains("item-product")) {
        const row = event.target.closest(".item-row");
        const priceInput = row.querySelector(".item-price");
        const selectedOption = event.target.selectedOptions[0];
        if (priceInput.value === "" && selectedOption.dataset.price) {
            priceInput.value = selectedOption.dataset.price;
        }
    }
});

// Remove button on a product line
itemRows.addEv
entListener("click", function (event) {
    const removeButton = event.target.closest(".remove-item-button");
    if (removeButton) {
        removeButton.closest(".item-row").remove();
        renumberRows();
        updateTotals();
    }
});

// A batch needs at least one product
importForm.addEventListener("submit", function (event) {
    if (itemRows.children.length === 0) {
        event.preventDefault();
        itemsError.classList.remove("d-none");
    }
});