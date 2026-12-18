package main

import (
	"embed"
	"html/template"
	"log"
	"net/http"
	"unicode"
	"unicode/utf8"
)

//go:embed index.html
var page string

//go:embed favicon.ico skycons/skycons.js skycons/index.html
var assets embed.FS

func capitalize(s string) string {
	if s == "" {
		return s
	}
	r, size := utf8.DecodeRuneInString(s)
	return string(unicode.ToUpper(r)) + s[size:]
}

var weatherPage = template.Must(template.New("weather").Funcs(template.FuncMap{
	"capitalize": capitalize,
}).Parse(page))

func routes(fetch weatherSource) http.Handler {
	mux := http.NewServeMux()
	static := http.FileServerFS(assets)
	mux.Handle("GET /favicon.ico", static)
	mux.Handle("GET /skycons/", static)

	showWeather := func(w http.ResponseWriter, r *http.Request) {
		w.Header().Set("Content-Type", "text/html; charset=utf-8")
		current, err := fetch(r.Context())
		if err != nil {
			log.Printf("Weather fetch failed: %v", err)
			w.WriteHeader(http.StatusBadGateway)
			err = weatherPage.Execute(w, nil)
		} else {
			err = weatherPage.Execute(w, current)
		}
		if err != nil {
			log.Printf("Rendering weather page: %v", err)
		}
	}
	mux.HandleFunc("GET /{$}", showWeather)
	mux.HandleFunc("GET /index.php", showWeather)
	return mux
}
