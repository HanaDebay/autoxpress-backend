// Clinic page: the "New job" form with optional service lines.
// The totals shown here are only a convenience; the server calculates the real ones.

const jobForm = document.getElementById("jobForm");
const serviceRows = document.getElementById("serviceRows");
const serviceRowTemplate = document.getElementById("serviceRowTemplate");
const jobTotalText = document.getElementById("jobTotal");
const newJobButton = document.getElementById("newJobButton");
const addServiceButton = document.getElementById("addServiceButton");

// Shows numbers with thousand separators, e.g. 55,000
function formatMoney(amount) {
    return amount.toLocaleString("en-US", { maximumFractionDigits: 2 });
}

// Adds one empty service line by copying the <template>
function addServiceRow() {
    serviceRows.appendChild(serviceRowTemplate.content.cloneNode(true));
    renumberRows();
    updateTotals();
}

// Spring reads a list from field names like services[0].clinicServiceId, services[1].clinicServiceId ...
// The numbers must have no gaps, so they are rewritten after every add or remove.
// The line total box has no name: it is never sent to the server.
function renumberRows() {
    const rows = serviceRows.querySelectorAll(".service-row");
    for (let index = 0; index < rows.length; index++) {
        rows[index].querySelector(".service-select").name = "services[" + index + "].clinicServiceId";
        rows[index].querySelector(".service-quantity").name = "services[" + index + "].quantity";
        rows[index].querySelector(".service-charge").name = "services[" + index + "].charge";
    }
}

// Line total = charge x quantity. Job total = sum of the line totals.
// An empty charge box means "use the standard charge of the chosen service".
function updateTotals() {
    let jobTotal = 0;
    const rows = serviceRows.querySelectorAll(".service-row");
    for (const row of rows) {
        const option = row.querySelector(".service-select").selectedOptions[0];
        const quantity = parseFloat(row.querySelector(".service-quantity").value) || 0;
        const standardCharge = parseFloat(option.dataset.charge) || 0;
        const typedCharge = parseFloat(row.querySelector(".service-charge").value);
        const charge = isNaN(typedCharge) ? standardCharge : typedCharge;

        const lineTotal = charge * quantity;
        row.querySelector(".service-total").value = lineTotal > 0 ? formatMoney(lineTotal) : "";
        jobTotal += lineTotal;
    }
    jobTotalText.textContent = formatMoney(jobTotal);
}

// "New job" button: start with an empty form and no service lines
newJobButton.addEventListener("click", function () {
    jobForm.reset();
    serviceRows.innerHTML = "";
    updateTotals();
});

addServiceButton.addEventListener("click", addServiceRow);

// Choosing a service shows its standard charge in the charge box
serviceRows.addEventListener("change", function (event) {
    if (event.target.classList.contains("service-select")) {
        const row = event.target.closest(".service-row");
        const option = event.target.selectedOptions[0];
        const chargeBox = row.querySelector(".service-charge");
        chargeBox.placeholder = option.dataset.charge
            ? formatMoney(parseFloat(option.dataset.charge))
            : "Standard";
    }
    updateTotals();
});

// Typing a quantity or a charge recalculates the totals
serviceRows.addEventListener("input", updateTotals);

// Remove button on a service line
serviceRows.addEventListener("click", function (event) {
    const removeButton = event.target.closest(".remove-service-button");
    if (removeButton) {
        removeButton.closest(".service-row").remove();
        renumberRows();
        updateTotals();
    }
});