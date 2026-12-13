// Payments page: the "Record a payment" form.
// The amounts shown come from data-* attributes on the invoice options.
// The server checks the balance again when the form is sent.

const paymentForm = document.getElementById("paymentForm");

// Shows numbers with thousand separators, e.g. 1,520,000
function formatMoney(amount) {
    return amount.toLocaleString("en-US", { maximumFractionDigits: 2 });
}

function setupPaymentForm() {
    const saleSelect = document.getElementById("saleId");
    const summary = document.getElementById("invoiceSummary");
    const sumTotal = document.getElementById("sumTotal");
    const sumPaid = document.getElementById("sumPaid");
    const sumBalance = document.getElementById("sumBalance");
    const invoiceLink = document.getElementById("invoiceLink");
    const amountInput = document.getElementById("amountPaid");
    const payFullButton = document.getElementById("payFullButton");
    const amountError = document.getElementById("amountError");

    let balance = 0;

    // Shows the amounts of the invoice that is chosen
    function showSelectedInvoice() {
        const option = saleSelect.selectedOptions[0];
        amountError.classList.add("d-none");

        if (option.value === "") {
            summary.classList.add("d-none");
            balance = 0;
            amountInput.removeAttribute("max");
            payFullButton.disabled = true;
            return;
        }

        balance = parseFloat(option.dataset.balance);
        sumTotal.textContent = formatMoney(parseFloat(option.dataset.total));
        sumPaid.textContent = formatMoney(parseFloat(option.dataset.paid));
        sumBalance.textContent = formatMoney(balance);
        invoiceLink.href = paymentForm.dataset.salesUrl + "/" + option.value;
        summary.classList.remove("d-none");
        amountInput.max = balance; // the browser blocks a larger amount
        payFullButton.disabled = false;
    }

    // Choosing another invoice clears the amount, because the balance is different
    saleSelect.addEventListener("change", function () {
        amountInput.value = "";
        showSelectedInvoice();
    });

    // "Full balance" button fills the amount with everything that is still owed
    payFullButton.addEventListener("click", function () {
        amountInput.value = balance;
        amountError.classList.add("d-none");
    });

    // Last check before the form is sent (0.005 allows for rounding)
    paymentForm.addEventListener("submit", function (event) {
        const amount = parseFloat(amountInput.value) || 0;
        if (amount > balance + 0.005) {
            event.preventDefault();
            amountError.classList.remove("d-none");
        }
    });

    // An invoice may already be chosen (opened from the Credit page or the invoice page)
    showSelectedInvoice();
}

// The form is not on the page when every invoice is fully paid
if (paymentForm) {
    setupPaymentForm();
}