package main

import (
	"context"
	_ "embed"
	"encoding/json"
	"errors"
	"fmt"
	"io"
	"math"
	"net/http"
	"net/url"
	"time"
)

const (
	weatherURL = "https://api.openweathermap.org/data/2.5/weather"
	cityID     = "2759794"
)

//go:embed data/response-example.json
var sample []byte

type weather struct {
	City, Country, Description    string
	ID, Temp, FeelsLike, Humidity int
	WindSpeed                     float64
	Sample                        bool
}

type weatherSource func(context.Context) (weather, error)

func sampleWeather(context.Context) (weather, error) {
	w, err := parseWeather(sample)
	w.Sample = true
	return w, err
}

func openWeatherMap(endpoint, key string) weatherSource {
	client := &http.Client{Timeout: 10 * time.Second}
	query := url.Values{
		"id":    {cityID},
		"lang":  {"en"},
		"units": {"metric"},
		"APPID": {key},
	}.Encode()
	return func(ctx context.Context) (weather, error) {
		req, err := http.NewRequestWithContext(ctx, http.MethodGet, endpoint+"?"+query, nil)
		if err != nil {
			return weather{}, errors.New("could not create OpenWeatherMap request")
		}
		resp, err := client.Do(req)
		if err != nil {
			// The HTTP error can contain the full URL, including the API key.
			return weather{}, errors.New("could not reach OpenWeatherMap")
		}
		defer resp.Body.Close()
		if resp.StatusCode != http.StatusOK {
			return weather{}, fmt.Errorf("OpenWeatherMap returned HTTP %d", resp.StatusCode)
		}
		body, err := io.ReadAll(io.LimitReader(resp.Body, 1<<20))
		if err != nil {
			return weather{}, errors.New("could not read OpenWeatherMap response")
		}
		return parseWeather(body)
	}
}

func parseWeather(body []byte) (weather, error) {
	// Pointers distinguish missing measurements from zeroes.
	var data struct {
		Name    string
		Sys     struct{ Country string }
		Weather []struct {
			ID          int
			Description string
		}
		Main struct {
			Temp      *float64
			FeelsLike *float64 `json:"feels_like"`
			Humidity  *int
		}
		Wind struct{ Speed *float64 }
	}
	if err := json.Unmarshal(body, &data); err != nil {
		return weather{}, errors.New("invalid OpenWeatherMap response")
	}
	if len(data.Weather) == 0 || data.Weather[0].Description == "" ||
		data.Name == "" || data.Sys.Country == "" || data.Main.Temp == nil ||
		data.Main.FeelsLike == nil || data.Main.Humidity == nil || data.Wind.Speed == nil {
		return weather{}, errors.New("no weather data available")
	}
	return weather{
		City:        data.Name,
		Country:     data.Sys.Country,
		Description: data.Weather[0].Description,
		ID:          data.Weather[0].ID,
		Temp:        int(math.Round(*data.Main.Temp)),
		FeelsLike:   int(math.Round(*data.Main.FeelsLike)),
		Humidity:    *data.Main.Humidity,
		WindSpeed:   *data.Wind.Speed,
	}, nil
}

func (w weather) WindCondition() string {
	switch {
	case w.WindSpeed < 1:
		return "almost no wind"
	case w.WindSpeed <= 10:
		return "light breeze"
	case w.WindSpeed <= 20:
		return "moderate wind"
	case w.WindSpeed <= 30:
		return "strong wind"
	default:
		return "storm outside"
	}
}

func (w weather) Icon() string {
	id := w.ID
	switch {
	case id >= 200 && id < 300:
		return "THUNDER"
	case id >= 300 && id < 400, id >= 611 && id <= 613:
		return "SLEET"
	case id == 511, id >= 600 && id < 700:
		return "SNOW"
	case id >= 500 && id < 600:
		return "RAIN"
	case id == 781:
		return "WIND"
	case id >= 700 && id < 800:
		return "FOG"
	case id == 800:
		return "CLEAR_DAY"
	case id == 803 || id == 804:
		return "CLOUDY"
	default:
		return "PARTLY_CLOUDY_DAY"
	}
}
