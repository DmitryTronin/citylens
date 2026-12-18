package main

import (
	"context"
	"errors"
	"flag"
	"fmt"
	"io"
	"log"
	"net/http"
	"os"
	"path/filepath"
	"runtime"
	"strings"
	"time"
	_ "time/tzdata"
)

func main() {
	if err := run(os.Args[1:]); err != nil {
		fmt.Fprintln(os.Stderr, "Error:", err)
		os.Exit(1)
	}
}

func run(args []string) error {
	command := "serve"
	if len(args) > 0 && !strings.HasPrefix(args[0], "-") {
		command, args = args[0], args[1:]
	}

	flags := flag.NewFlagSet("citylens", flag.ExitOnError)
	flags.Usage = func() {
		fmt.Fprintln(flags.Output(), "Usage: citylens [serve [-addr localhost:8001] [-mock] | cli [-mock] | time | version]")
		flags.PrintDefaults()
	}
	var addr string
	var mock bool
	switch command {
	case "serve":
		flags.StringVar(&addr, "addr", "localhost:8001", "HTTP listen address")
		fallthrough
	case "cli":
		flags.BoolVar(&mock, "mock", false, "use the bundled sample response")
	case "time", "version":
	default:
		flags.Usage()
		return fmt.Errorf("unknown command %q", command)
	}
	flags.Parse(args)
	if flags.NArg() > 0 {
		return fmt.Errorf("unexpected argument %q", flags.Arg(0))
	}

	switch command {
	case "version":
		fmt.Println(runtime.Version())
		return nil
	case "time":
		return printTimes(time.Now())
	}

	var fetch weatherSource = sampleWeather
	if !mock {
		key := strings.TrimSpace(os.Getenv("OPENWEATHERMAP_API_KEY"))
		if key == "" {
			return errors.New("set OPENWEATHERMAP_API_KEY for live weather or use -mock for sample data")
		}
		fetch = openWeatherMap(weatherURL, key)
	}
	if command == "cli" {
		return runCLI(fetch, os.Stdout, "logs/weather.log")
	}

	server := &http.Server{
		Addr:              addr,
		Handler:           routes(fetch),
		ReadHeaderTimeout: 5 * time.Second,
	}
	log.Printf("CityLens Weather at http://%s", addr)
	return server.ListenAndServe()
}

func printTimes(now time.Time) error {
	for _, city := range []string{"Amsterdam", "Moscow"} {
		loc, err := time.LoadLocation("Europe/" + city)
		if err != nil {
			return err
		}
		fmt.Printf("Time in %s: %s\n", city, now.In(loc).Format(time.DateTime))
	}
	return nil
}

func runCLI(fetch weatherSource, out io.Writer, logPath string) error {
	if err := os.MkdirAll(filepath.Dir(logPath), 0755); err != nil {
		return err
	}
	file, err := os.OpenFile(logPath, os.O_CREATE|os.O_APPEND|os.O_WRONLY, 0644)
	if err != nil {
		return err
	}
	defer file.Close()
	logMessage := func(message string) {
		fmt.Fprintf(file, "[%s] %s\n", time.Now().Format(time.DateTime), message)
	}

	logMessage("Starting weather fetch")
	w, err := fetch(context.Background())
	if err != nil {
		logMessage("Error: " + err.Error())
		return err
	}
	logMessage(fmt.Sprintf("Displaying weather for %s, %s: %s, %d°C", w.City, w.Country, w.Description, w.Temp))
	_, err = fmt.Fprintf(out, `Location: %s, %s
Current weather: %s
Temperature: %d°C (feels like %d°C)
Humidity: %d%%
Wind: %v m/s - %s
`, w.City, w.Country, w.Description, w.Temp, w.FeelsLike, w.Humidity, w.WindSpeed, w.WindCondition())
	return err
}
