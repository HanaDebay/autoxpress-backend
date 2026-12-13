// Sales page: the "New sale" form with several product lines.
// The totals shown here are only a convenience; the server uses the real prices and checks the stock.

const saleForm = document.getElementById("saleForm");
const itemRows = document.getElementById("itemRows");
const itemRowTemplate = document.getElementById("itemRowTemplate");
const saleTotalText = document.getElementById("saleTotal");
const saleBalanceText = document.getElementById("saleBalance");
const itemsError = document.getElementById("itemsError");
const paidError = document.getElementById("paidError");
const paidInput = document.getElementById("initialPaymentAmount");
const methodSelect = document.getElementById("initialPaymentMethod");
const newSaleButton = document.getElementById("newSaleButton");
const addItemButton = document.getElementById("addItemButton");

// Shows numbers with thousand separators, e.g. 1,400,000
function formatMoney(amount) {
    return amount.toLocaleString("en-US", { maximumFractionDigits: 2 });
}

// Adds one empty product line by copying the <template>
function addItemRow() {
    itemRows.appendChild(itemRowTemplate.content.cloneNode(true));
    itemsError.classList.add("d-none");
    renumberRows();
}

// Spring reads a list from field names like items[0].productId, items[1].productId ...
// The numbers must have no gaps, so they are rewritten after every add or remove.
// The unit price and line total boxes have no name: they are never sent to the server.
function renumberRows() {
    const rows = itemRows.querySelectorAll(".item-row");
    for (let index = 0; index < rows.length; index++) {
        rows[index].querySelector(".item-product").name = "items[" + index + "].productId";
        rows[index].querySelector(".item-quantity").name = "items[" + index + "].quantity";
    }
}

// Line total = unit price x quantity. Sale total = sum of the line totals.
// Balance = sale total - amount paid now.
function updateTotals() {
    let saleTotal = 0;
    const rows = itemRows.querySelectorAll(".item-row");
    for (const row of rows) {
        const unitPrice = parseFloat(row.querySelector(".item-price").dataset.value) || 0;
        const quantity = parseFloat(row.querySelector(".item-quantity").value) || 0;
        const lineTotal = unitPrice * quantity;
        row.querySelector(".item-total").value = lineTotal > 0 ? formatMoney(lineTotal) : "";
        saleTotal += lineTotal;
    }

    const paidNow = parseFloat(paidInput.value) || 0;
    saleTotalText.textContent = formatMoney(saleTotal);
    saleBalanceText.textContent = formatMoney(Math.max(saleTotal - paidNow, 0));

    // A payment method is needed as soon as an amount is typed
    methodSelect.required = paidNow > 0;
    paidError.classList.add("d-none");
}

// "New sale" button: start with an empty form and one product line
newSaleButton.addEventListener("click", function () {
    saleForm.reset();
    itemRows.innerHTML = "";
    itemsError.classList.add("d-none");
    addItemRow();
    updateTotals();
});

addItemButton.addEventListener("click", addItemRow);

// Choosing a product shows its price and limits the quantity to the stock
itemRows.addEventListener("change", function (event) {
    if (!event.target.classList.contains("item-product")) {
        return;
    }
    const row = event.target.closest(".item-row");
    const priceBox = row.querySelector(".item-price");
    const quantityBox = row.querySelector(".item-quantity");
    const option = event.target.selectedOptions[0];

    if (option.value === "") {
        priceBox.value = "";
        priceBox.dataset.value = "";
        quantityBox.removeAttribute("max");
    } else {
        const price = parseFloat(option.dataset.price);
        priceBox.dataset.value = price;
        priceBox.value = formatMoney(price);
        quantityBox.max = option.dataset.stock;
        if (quantityBox.value === "") {
            quantityBox.value = 1;
        }
    }
    updateTotals();
});

// Typing a quantity or an amount recalculates the totals
itemRows.addEventListener("input", updateTotals);
paidInput.addEventListener("input", updateTotals);

// Remove button on a product line
itemRows.addEventListener("click", function (event) {
    const removeButton = event.target.closest(".remove-item-button");
    if (removeButton) {
        removeButton.closest(".item-row").remove();
        renumberRows();
        updateTotals();
    }
});

// Last checks before the form is sent
saleForm.addEventListener("submit", function (event) {
    // A sale needs at least one product
    if (itemRows.children.length === 0) {
        event.preventDefault();
        itemsError.classList.remove("d-none");
        return;
    }

    // The amount paid now cannot be more than the total (0.005 allows for rounding)
    const saleTotal = parseFloat(saleTotalText.textContent.replace(/,/g, "")) || 0;
    const paidNow = parseFloat(paidInput.value) || 0;
    if (paidNow > saleTotal + 0.005) {
        event.preventDefault();
        paidError.classList.remove("d-none");
    }
});