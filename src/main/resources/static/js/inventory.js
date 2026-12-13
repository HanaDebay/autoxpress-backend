// Inventory page: the "Adjust stock" pop-up.
// The Adjust button of each table row carries the product's id, name and current stock.

const adjustForm = document.getElementById("adjustForm");
const adjustProductId = document.getElementById("adjustProductId");
const adjustProductName = document.getElementById("adjustProductName");
const adjustCurrentStock = document.getElementById("adjustCurrentStock");
const adjustmentType = document.getElementById("adjustmentType");
const adjustQuantity = document.getElementById("adjustQuantity");

let currentStock = 0;

// Removing stock cannot be more than what is in stock.
// (The server checks this again, because the browser cannot be trusted.)
function updateQuantityLimit() {
    if (adjustmentType.value === "ADJUSTMENT_OUT") {
        adjustQuantity.max = currentStock;
    } else {
        adjustQuantity.removeAttribute("max");
    }
}

// "Adjust" button: empty the form, then fill in the product that was clicked
for (const button of document.querySelectorAll(".adjust-button")) {
    button.addEventListener("click", function () {
        adjustForm.reset();
        adjustProductId.value = button.dataset.productId;
        adjustProductName.textContent = button.dataset.productName;
        currentStock = parseInt(button.dataset.stock, 10);
        adjustCurrentStock.textContent = currentStock;
        updateQuantityLimit();
    });
}

adjustmentType.addEventListener("change", updateQuantityLimit);