// Chart instances
let importChart = null;
let exportChart = null;
let trendChart = null;

// Destroy old charts before creating new ones
function destroyCharts() {
    if (importChart) importChart.destroy();
    if (exportChart) exportChart.destroy();
    if (trendChart) trendChart.destroy();
}

function getChartElements() {
    const filterType = document.getElementById('filterType');
    const importCanvas = document.getElementById('importChart');
    const exportCanvas = document.getElementById('exportChart');
    const trendCanvas = document.getElementById('trendChart');

    if (!filterType || !importCanvas || !exportCanvas || !trendCanvas) {
        return null;
    }

    if (typeof Chart === 'undefined') {
        console.error('Chart.js is not loaded.');
        return null;
    }

    return { filterType, importCanvas, exportCanvas, trendCanvas };
}

// Load chart data from API
async function loadChartData() {
    try {
        const elements = getChartElements();
        if (!elements) {
            return;
        }

        const filterType = elements.filterType.value;

        const response = await fetch(`/api/dashboard/chart-data?filterType=${filterType}`, {
            method: 'GET',
            headers: {
                'Content-Type': 'application/json'
            }
        });

        if (!response.ok) {
            console.error('Error loading chart data:', response.statusText);
            return;
        }

        const data = await response.json();

        // Destroy old charts
        destroyCharts();

        // Create new charts
        createImportChart(data.labels, data.importData);
        createExportChart(data.labels, data.exportData);
        createTrendChart(data.labels, data.importData, data.exportData, data.trendData);

    } catch (error) {
        console.error('Error loading chart data:', error);
    }
}

// Create Import Chart
function createImportChart(labels, data) {
    const ctx = document.getElementById('importChart').getContext('2d');

    importChart = new Chart(ctx, {
        type: 'bar',
        data: {
            labels: labels,
            datasets: [{
                label: 'Số lượng nhập (kg)',
                data: data,
                backgroundColor: 'rgba(75, 192, 75, 0.7)',
                borderColor: 'rgba(75, 192, 75, 1)',
                borderWidth: 1,
                borderRadius: 4
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            plugins: {
                legend: {
                    display: true,
                    position: 'top'
                },
                tooltip: {
                    callbacks: {
                        label: function(context) {
                            return 'Nhập: ' + context.parsed.y + ' kg';
                        }
                    }
                }
            },
            scales: {
                y: {
                    beginAtZero: true,
                    title: {
                        display: true,
                        text: 'Số lượng (kg)'
                    }
                }
            }
        }
    });
}

// Create Export Chart
function createExportChart(labels, data) {
    const ctx = document.getElementById('exportChart').getContext('2d');

    exportChart = new Chart(ctx, {
        type: 'bar',
        data: {
            labels: labels,
            datasets: [{
                label: 'Số lượng xuất (kg)',
                data: data,
                backgroundColor: 'rgba(255, 165, 0, 0.7)',
                borderColor: 'rgba(255, 165, 0, 1)',
                borderWidth: 1,
                borderRadius: 4
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            plugins: {
                legend: {
                    display: true,
                    position: 'top'
                },
                tooltip: {
                    callbacks: {
                        label: function(context) {
                            return 'Xuất: ' + context.parsed.y + ' kg';
                        }
                    }
                }
            },
            scales: {
                y: {
                    beginAtZero: true,
                    title: {
                        display: true,
                        text: 'Số lượng (kg)'
                    }
                }
            }
        }
    });
}

// Create Trend Chart (combined import and export)
function createTrendChart(labels, importData, exportData, trendData) {
    const ctx = document.getElementById('trendChart').getContext('2d');

    trendChart = new Chart(ctx, {
        type: 'line',
        data: {
            labels: labels,
            datasets: [
                {
                    label: 'Nhập kho (kg)',
                    data: importData,
                    borderColor: 'rgba(75, 192, 75, 1)',
                    backgroundColor: 'rgba(75, 192, 75, 0.1)',
                    borderWidth: 2,
                    tension: 0.4,
                    fill: true,
                    pointBackgroundColor: 'rgba(75, 192, 75, 1)',
                    pointBorderColor: '#fff',
                    pointBorderWidth: 2,
                    pointRadius: 4
                },
                {
                    label: 'Xuất kho (kg)',
                    data: exportData,
                    borderColor: 'rgba(255, 165, 0, 1)',
                    backgroundColor: 'rgba(255, 165, 0, 0.1)',
                    borderWidth: 2,
                    tension: 0.4,
                    fill: true,
                    pointBackgroundColor: 'rgba(255, 165, 0, 1)',
                    pointBorderColor: '#fff',
                    pointBorderWidth: 2,
                    pointRadius: 4
                },
                {
                    label: 'Tổng hợp (kg)',
                    data: trendData,
                    borderColor: 'rgba(54, 162, 235, 1)',
                    backgroundColor: 'rgba(54, 162, 235, 0.1)',
                    borderWidth: 2,
                    borderDash: [5, 5],
                    tension: 0.4,
                    fill: false,
                    pointBackgroundColor: 'rgba(54, 162, 235, 1)',
                    pointBorderColor: '#fff',
                    pointBorderWidth: 2,
                    pointRadius: 4
                }
            ]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            plugins: {
                legend: {
                    display: true,
                    position: 'top'
                },
                tooltip: {
                    mode: 'index',
                    intersect: false,
                    callbacks: {
                        label: function(context) {
                            let label = context.dataset.label || '';
                            if (label) {
                                label += ': ';
                            }
                            if (context.parsed.y !== null) {
                                label += context.parsed.y + ' kg';
                            }
                            return label;
                        }
                    }
                }
            },
            scales: {
                y: {
                    beginAtZero: true,
                    title: {
                        display: true,
                        text: 'Số lượng (kg)'
                    }
                }
            }
        }
    });
}
