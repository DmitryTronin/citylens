<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <link rel="icon" href="favicon.ico" type="image/x-icon">
    <title>CityLens Weather</title>
    <script>
        (function () {
            const saved = localStorage.getItem('theme');
            const prefersDark = window.matchMedia('(prefers-color-scheme: dark)').matches;
            const theme = saved || (prefersDark ? 'dark' : 'light');
            document.documentElement.setAttribute('data-theme', theme);
        })();
    </script>
    <style>
        @import url('https://fonts.googleapis.com/css2?family=Inter:wght@300;400;500;600;700&display=swap');

        :root {
            --bg-gradient: linear-gradient(135deg, #f8fafc 0%, #e2e8f0 100%);
            --text-primary: #2d3748;
            --text-heading: #1e293b;
            --text-muted: #64748b;
            --text-label: #4a5568;
            --card-bg: rgba(255, 255, 255, 0.95);
            --card-border: rgba(255, 255, 255, 0.2);
            --card-shadow: 0 20px 40px rgba(0, 0, 0, 0.1);
            --icon-bg: linear-gradient(135deg, #f7fafc 0%, #edf2f7 100%);
            --icon-shadow: 0 8px 16px rgba(0, 0, 0, 0.1);
            --divider: rgba(0, 0, 0, 0.05);
            --toggle-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
        }

        [data-theme="dark"] {
            --bg-gradient: linear-gradient(135deg, #0f172a 0%, #1e293b 100%);
            --text-primary: #e2e8f0;
            --text-heading: #f8fafc;
            --text-muted: #94a3b8;
            --text-label: #cbd5e1;
            --card-bg: rgba(30, 41, 59, 0.9);
            --card-border: rgba(255, 255, 255, 0.08);
            --card-shadow: 0 20px 40px rgba(0, 0, 0, 0.4);
            --icon-bg: linear-gradient(135deg, #1e293b 0%, #334155 100%);
            --icon-shadow: 0 8px 16px rgba(0, 0, 0, 0.3);
            --divider: rgba(255, 255, 255, 0.08);
            --toggle-shadow: 0 4px 12px rgba(0, 0, 0, 0.3);
        }
        
        * {
            margin: 0;
            padding: 0;
            box-sizing: border-box;
        }
        
        body {
            font-family: 'Inter', -apple-system, BlinkMacSystemFont, 'Segoe UI', sans-serif;
            background: var(--bg-gradient);
            min-height: 100vh;
            padding: 20px;
            color: var(--text-primary);
            transition: background 0.3s ease, color 0.3s ease;
        }
        
        .container {
            max-width: 500px;
            margin: 0 auto;
            padding-top: 40px;
        }
        
        .app-header {
            text-align: center;
            margin-bottom: 30px;
        }
        
        h1 {
            color: var(--text-heading);
            font-size: 2.5rem;
            font-weight: 600;
            margin-bottom: 8px;
            text-shadow: none;
        }
        
        .subtitle {
            color: var(--text-muted);
            font-size: 1.1rem;
            font-weight: 300;
        }

        .theme-toggle {
            margin-top: 14px;
            padding: 8px 16px;
            border-radius: 999px;
            border: 1px solid var(--card-border);
            background: var(--card-bg);
            color: var(--text-primary);
            font-family: inherit;
            font-size: 0.85rem;
            font-weight: 500;
            cursor: pointer;
            box-shadow: var(--toggle-shadow);
            transition: background 0.3s ease, color 0.3s ease, border-color 0.3s ease, transform 0.15s ease;
        }

        .theme-toggle:hover {
            transform: translateY(-1px);
        }
        
        .weather-card {
            background: var(--card-bg);
            backdrop-filter: blur(20px);
            border-radius: 24px;
            padding: 30px;
            box-shadow: var(--card-shadow);
            border: 1px solid var(--card-border);
            transition: background 0.3s ease, border-color 0.3s ease, box-shadow 0.3s ease;
        }
        
        .weather-icon-container {
            display: flex;
            justify-content: center;
            margin-bottom: 24px;
        }
        
        canvas#weather-icon {
            border-radius: 16px;
            background: var(--icon-bg);
            padding: 16px;
            box-shadow: var(--icon-shadow);
            transition: background 0.3s ease, box-shadow 0.3s ease;
        }
        
        .weather-info {
            font-size: 16px;
            line-height: 1.6;
        }
        
        .weather-info p {
            margin: 12px 0;
            display: flex;
            justify-content: space-between;
            align-items: center;
            padding: 8px 0;
            border-bottom: 1px solid var(--divider);
        }
        
        .weather-info p:last-child {
            border-bottom: none;
        }
        
        .weather-label {
            font-weight: 500;
            color: var(--text-label);
            text-transform: uppercase;
            font-size: 0.9rem;
            letter-spacing: 0.5px;
        }
        
        .weather-value {
            font-weight: 600;
            color: var(--text-primary);
        }
        
        .footer {
            text-align: center;
            margin-top: 30px;
            color: var(--text-muted);
            font-size: 0.9rem;
        }
        
        @media (max-width: 768px) {
            .container {
                padding-top: 20px;
            }
            
            h1 {
                font-size: 2rem;
            }
            
            .weather-card {
                margin: 0 10px;
                padding: 24px 20px;
            }
        }
    </style>
    <script src="skycons/skycons.js"></script>
</head>
<body>
    <div class="container">
        <div class="app-header">
            <h1>CityLens Weather</h1>
            <p class="subtitle">Real-time weather information</p>
            <button id="theme-toggle" class="theme-toggle" type="button" aria-label="Toggle dark mode">
                🌙 Dark
            </button>
        </div>
        
        <div class="weather-card">
            <div class="weather-icon-container">
                <canvas id="weather-icon" width="96" height="96"></canvas>
            </div>
            <div class="weather-info">
                <?php include 'src/weather.php'; ?>
            </div>
        </div>
        
        <div class="footer">
            Powered by OpenWeatherMap
        </div>
    </div>
    <script>
        const skycons = new Skycons({
            monochrome: false,
            colors: {
                main: "#667eea",       // Modern purple-blue
                sun: "#f59e0b",        // Modern amber for the sun
                moon: "#e5e7eb",       // Modern gray for the moon
                fog: "#9ca3af",        // Modern gray for fog
                fogbank: "#d1d5db",    // Light gray for fogbank
                light_cloud: "#f3f4f6", // Very light gray for light clouds
                cloud: "#d1d5db",      // Light gray for clouds
                dark_cloud: "#6b7280", // Dark gray for dark clouds
                thunder: "#7c3aed",    // Modern purple for thunder
                snow: "#f3f4f6",       // Very light gray for snow
                hail: "#60a5fa",       // Modern blue for hail
                sleet: "#60a5fa",      // Modern blue for sleet
                wind: "#9ca3af",       // Modern gray for wind
                leaf: "#10b981",       // Modern emerald for leaf
                rain: "#3b82f6"        // Modern blue for rain
            }
        });
        const weatherCondition = "<?php echo $weatherIcon; ?>"; // PHP variable for icon
        skycons.add("weather-icon", Skycons[weatherCondition]);
        skycons.play();

        const toggleBtn = document.getElementById('theme-toggle');

        function syncToggleLabel(theme) {
            const isDark = theme === 'dark';
            toggleBtn.textContent = isDark ? '☀️ Light' : '🌙 Dark';
            toggleBtn.setAttribute('aria-pressed', String(isDark));
        }

        syncToggleLabel(document.documentElement.getAttribute('data-theme'));

        toggleBtn.addEventListener('click', () => {
            const current = document.documentElement.getAttribute('data-theme');
            const next = current === 'dark' ? 'light' : 'dark';
            document.documentElement.setAttribute('data-theme', next);
            localStorage.setItem('theme', next);
            syncToggleLabel(next);
        });
    </script>
</body>
</html>
