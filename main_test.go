package main

import (
	"context"
	"errors"
	"net/http"
	"net/http/httptest"
	"os"
	"path/filepath"
	"strings"
	"testing"
)

func unavailable(context.Context) (weather, error) {
	return weather{}, errors.New("upstream unavailable")
}

func TestCLI(t *testing.T) {
	path := filepath.Join(t.TempDir(), "logs", "weather.log")
	var out strings.Builder
	if err := runCLI(sampleWeather, &out, path); err != nil {
		t.Fatal(err)
	}
	const report = `Location: Amsterdam, US
Current weather: overcast clouds
Temperature: 10°C (feels like 9°C)
Humidity: 57%
Wind: 5.14 m/s - light breeze
`
	if out.String() != report {
		t.Errorf("unexpected report: %q", out.String())
	}
	out.Reset()
	if err := runCLI(unavailable, &out, path); err == nil || out.Len() != 0 {
		t.Errorf("expected only an error, got %q, %v", out.String(), err)
	}
	data, err := os.ReadFile(path)
	if err != nil {
		t.Fatal(err)
	}
	if !strings.Contains(string(data), "Displaying weather for Amsterdam, US") ||
		!strings.Contains(string(data), "Error: upstream unavailable") {
		t.Errorf("missing log entries: %s", data)
	}
}

func TestMissingKey(t *testing.T) {
	t.Setenv("OPENWEATHERMAP_API_KEY", " ")
	for _, command := range []string{"serve", "cli"} {
		if err := run([]string{command}); err == nil || !strings.Contains(err.Error(), "OPENWEATHERMAP_API_KEY") {
			t.Errorf("expected API key instructions for %s, got %v", command, err)
		}
	}
}

func TestWeatherPage(t *testing.T) {
	handler := routes(sampleWeather)
	for _, path := range []string{"/", "/index.php"} {
		rec := httptest.NewRecorder()
		handler.ServeHTTP(rec, httptest.NewRequest(http.MethodGet, path, nil))
		if rec.Code != http.StatusOK {
			t.Fatalf("%s: status %d", path, rec.Code)
		}
		for _, text := range []string{
			"Sample weather data", "Amsterdam, US", "Overcast clouds",
			"10°C (feels like 9°C)", "57%", "5.14 m/s - Light breeze",
			`const weatherCondition = "CLOUDY";`,
		} {
			if !strings.Contains(rec.Body.String(), text) {
				t.Errorf("%s: missing %q", path, text)
			}
		}
	}
}

func TestPageEscapingAndFailure(t *testing.T) {
	handler := routes(func(context.Context) (weather, error) {
		return weather{City: "<b>City</b>", Description: "clear sky"}, nil
	})
	rec := httptest.NewRecorder()
	handler.ServeHTTP(rec, httptest.NewRequest(http.MethodGet, "/", nil))
	if !strings.Contains(rec.Body.String(), "&lt;b&gt;City&lt;/b&gt;") {
		t.Error("city name wasn't escaped")
	}

	rec = httptest.NewRecorder()
	routes(unavailable).ServeHTTP(rec, httptest.NewRequest(http.MethodGet, "/", nil))
	if rec.Code != http.StatusBadGateway || !strings.Contains(rec.Body.String(), "No weather data available") ||
		strings.Contains(rec.Body.String(), "skycons.play()") {
		t.Errorf("expected a 502 page without animation, got status %d", rec.Code)
	}
}

func TestStaticRoutes(t *testing.T) {
	handler := routes(unavailable)
	for path, status := range map[string]int{
		"/skycons/skycons.js": 200, "/favicon.ico": 200,
		"/logs/weather.log": 404, "/data/response-example.json": 404,
	} {
		rec := httptest.NewRecorder()
		handler.ServeHTTP(rec, httptest.NewRequest(http.MethodGet, path, nil))
		if rec.Code != status || rec.Body.Len() == 0 {
			t.Errorf("%s: status %d, body size %d", path, rec.Code, rec.Body.Len())
		}
	}
}
