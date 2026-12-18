package main

import (
	"context"
	"net/http"
	"net/http/httptest"
	"strings"
	"testing"
)

func TestOpenWeatherMap(t *testing.T) {
	const key = "test key+/&"
	server := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		q := r.URL.Query()
		if r.Method != http.MethodGet || r.URL.Path != "/data/2.5/weather" ||
			q.Get("id") != "2759794" || q.Get("units") != "metric" ||
			q.Get("lang") != "en" || q.Get("APPID") != key {
			t.Errorf("unexpected request: %s %s", r.Method, r.URL)
		}
		w.Write(sample)
	}))
	defer server.Close()

	fetch := openWeatherMap(server.URL+"/data/2.5/weather", key)
	got, err := fetch(context.Background())
	if err != nil {
		t.Fatal(err)
	}
	want := weather{
		City: "Amsterdam", Country: "US", Description: "overcast clouds",
		ID: 804, Temp: 10, FeelsLike: 9, Humidity: 57, WindSpeed: 5.14,
	}
	if got != want {
		t.Errorf("got %+v, want %+v", got, want)
	}
}

func TestOpenWeatherMapErrors(t *testing.T) {
	const key = "test-secret"
	server := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		http.Error(w, key, http.StatusUnauthorized)
	}))
	defer server.Close()
	fetch := openWeatherMap(server.URL, key)
	if _, err := fetch(context.Background()); err == nil || !strings.Contains(err.Error(), "401") || strings.Contains(err.Error(), key) {
		t.Errorf("expected HTTP 401 without credentials, got %v", err)
	}
	ctx, cancel := context.WithCancel(context.Background())
	cancel()
	if _, err := fetch(ctx); err == nil || strings.Contains(err.Error(), key) {
		t.Errorf("expected request failure without credentials, got %v", err)
	}
}

func TestParseWeather(t *testing.T) {
	const input = `{
		"name":"Amsterdam","sys":{"country":"NL"},
		"weather":[{"id":800,"description":"clear sky"}],
		"main":{"temp":0.5,"feels_like":-1.5,"humidity":0},
		"wind":{"speed":0}
	}`
	w, err := parseWeather([]byte(input))
	if err != nil || w.Temp != 1 || w.FeelsLike != -2 || w.Humidity != 0 || w.WindSpeed != 0 {
		t.Errorf("unexpected rounding or zero values: %+v, %v", w, err)
	}

	for _, body := range []string{
		`{`, `{"weather":[]}`, input + "trailing data",
		strings.Replace(input, `"speed":0`, `"speed":null`, 1),
		strings.Replace(input, "clear sky", "", 1),
	} {
		if _, err := parseWeather([]byte(body)); err == nil {
			t.Errorf("accepted invalid response %s", body)
		}
	}
}

func TestWindCondition(t *testing.T) {
	for speed, want := range map[float64]string{
		0.99: "almost no wind", 1: "light breeze", 10: "light breeze",
		10.01: "moderate wind", 20: "moderate wind", 20.01: "strong wind",
		30: "strong wind", 30.01: "storm outside",
	} {
		if got := (weather{WindSpeed: speed}).WindCondition(); got != want {
			t.Errorf("wind %v: got %q, want %q", speed, got, want)
		}
	}
}

func TestIcon(t *testing.T) {
	for id, want := range map[int]string{
		200: "THUNDER", 300: "SLEET", 500: "RAIN", 511: "SNOW",
		600: "SNOW", 611: "SLEET", 612: "SLEET", 613: "SLEET", 614: "SNOW",
		701: "FOG", 741: "FOG", 781: "WIND", 800: "CLEAR_DAY",
		801: "PARTLY_CLOUDY_DAY", 802: "PARTLY_CLOUDY_DAY", 803: "CLOUDY",
		804: "CLOUDY", 999: "PARTLY_CLOUDY_DAY",
	} {
		if got := (weather{ID: id}).Icon(); got != want {
			t.Errorf("id %d: got %q, want %q", id, got, want)
		}
	}
}
