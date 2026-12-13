// Sales report: draws the "sales per day" bar chart with Chart.js.
// chartLabels and chartValues are written into the page by the template (th:inline="javascript").

const salesChartCanvas = document.getElementById("salesChart");

// The chart exists only when there are sales in the period
if (salesChartCanvas && chartLabels.length > 0) {
    new Chart(salesChartCanvas, {
        type: "bar",
        data: {
            labels: chartLabels,
            datasets: [{
                label: "Sales (UGX)",
                data: chartValues,
                backgroundColor: "#F57C00"
            }]
        },
        options: {
            plugins: { legend: { display: false } },
            scales: { y: { beginAtZero: true } }
        }
    });
}