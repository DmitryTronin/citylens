const skycons = new Skycons({
    monochrome: false,
    colors: {
        main: "#667eea",
        sun: "#f59e0b",
        moon: "#e5e7eb",
        fog: "#9ca3af",
        fogbank: "#d1d5db",
        light_cloud: "#647faa",
        cloud: "#64748b",
        dark_cloud: "#6b7280",
        thunder: "#7c3aed",
        snow: "#3b82f6",
        hail: "#60a5fa",
        sleet: "#60a5fa",
        wind: "#9ca3af",
        leaf: "#10b981",
        rain: "#3b82f6"
    }
});
const canvas = document.getElementById("weather-icon");
skycons.add(canvas, canvas.dataset.icon);
skycons.play();
