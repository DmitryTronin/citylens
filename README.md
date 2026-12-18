# CityLens Weather

CityLens is a Kotlin/JVM weather app with a web page and a command-line report. Both use the same OpenWeatherMap client, temperature rounding and wind descriptions. The web page uses the bundled Skycons library for animated icons.

## Try it with sample data

Install **JDK 21** and run the following commands from the repository root. The Gradle wrapper downloads Gradle and dependencies on the first build. On Windows, use `gradlew.bat` in place of `./gradlew`.

```sh
./gradlew -q run --args="serve --mock"
```

Open [CityLens at localhost:8001](http://localhost:8001/) and stop the server with Ctrl+C. To print the same report in a terminal, run

```sh
./gradlew -q run --args="cli --mock"
```

The `--mock` option reads a bundled sample for Amsterdam, US from `data/response-example.json`. It makes no weather API requests and labels the report as sample data.

## Live weather

Set `OPENWEATHERMAP_API_KEY` in the environment of the process that starts CityLens. Use your [OpenWeatherMap API key](https://openweathermap.org/api). If you previously used `config.php`, move the key to the environment. The Kotlin app does not read PHP configuration.

```sh
# Start the web server
./gradlew -q run

# Print one weather report
./gradlew -q run --args=cli
```

Live requests use city ID `2759794` (Amsterdam, Netherlands), English descriptions and metric units. Each page load or CLI invocation fetches the current conditions. The CLI appends messages to `logs/weather.log` in the working directory and exits with status 1 if the weather request fails.

## Build and test

```sh
./gradlew clean build
```

Tests use the bundled sample and a local HTTP server. They require no API key. The build produces `build/distributions/citylens.zip` with launch scripts and runtime dependencies. Extract the archive and run `citylens/bin/citylens serve --mock` or `citylens/bin/citylens cli --mock` with Java 21. Use `citylens/bin/citylens.bat` on Windows.

The launcher also accepts `time` to show local times in Amsterdam and Moscow, and `version` to print the Kotlin and Java versions.
