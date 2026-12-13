// Dashboard: draws the "last 7 days" bar chart with Chart.js.
// chartLabels and chartValues are written into the page by the template (th:inline="javascript").

const weekChartCanvas = document.getElementById("weekChart");

if (weekChartCanvas) {
    new Chart(weekChartCanvas, {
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