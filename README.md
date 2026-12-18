# CityLens Weather

CityLens displays current weather from OpenWeatherMap in a browser or a terminal.
The Go binary includes the page template, Skycons animations, favicon, and sample
data. It uses only the Go standard library.

## Try it with sample data

Install Go 1.22 or later and run these commands from the repository root.

```sh
go run . cli -mock
go run . serve -mock
```

Open [localhost:8001](http://localhost:8001/) to see the weather card. The
original `/index.php` URL also works. Stop the server with Ctrl+C.

Both commands read the bundled [sample response](data/response-example.json)
for Amsterdam, US. Sample mode requires no API key and makes no weather requests.

## Get live weather

Set `OPENWEATHERMAP_API_KEY` in your environment using your
[OpenWeatherMap API key](https://openweathermap.org/api). This replaces the
original application's `config.php` setting. Choose either command below.

```sh
go run . cli
go run . serve
```

Live requests use Amsterdam, Netherlands (city ID `2759794`), English
descriptions, and metric units. Refresh the page or rerun the CLI to update
the report. The CLI appends timestamped entries to `logs/weather.log` in
the current working directory.

## Other commands

| Command | Purpose |
| --- | --- |
| `go run .` | Start the live web server on `localhost:8001` |
| `go run . serve -addr localhost:8080` | Choose a listen address |
| `go run . time` | Print local times in Amsterdam and Moscow |
| `go run . version` | Print the Go runtime version |
| `go build .` | Build the standalone `citylens` executable |
| `go test ./...` | Run the tests without an API key |

The executable accepts the same commands and flags, for example
`./citylens cli -mock`.
