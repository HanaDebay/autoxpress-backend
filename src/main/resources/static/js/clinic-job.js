// Job page: the payment form helper and the "are you sure?" questions.

// Payment form: limit the amount to the balance, and a "Full balance" button.
// The server checks the balance again when the form is sent.
const paymentForm = document.getElementById("paymentForm");

if (paymentForm) {
    const balance = parseFloat(paymentForm.dataset.balance) || 0;
    const amountInput = document.getElementById("amountPaid");
    const payFullButton = document.getElementById("payFullButton");
    const amountError = document.getElementById("amountError");

    amountInput.max = balance; // the browser blocks a larger amount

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
}

// Any form with a data-confirm attribute asks a question first (cancelling a job, removing a service)
for (const form of document.querySelectorAll("form[data-confirm]")) {
    form.addEventListener("submit", function (event) {
        if (!confirm(form.dataset.confirm)) {
            event.preventDefault();
        }
    });
}