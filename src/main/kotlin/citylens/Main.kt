package citylens

import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption.APPEND
import java.nio.file.StandardOpenOption.CREATE
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.io.path.createDirectories
import kotlin.system.exitProcess

private const val USAGE = "Usage: citylens [serve|cli] [--mock] | time | version"
private val timestamp = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

fun main(args: Array<String>) {
    val mock = "--mock" in args
    val client = WeatherClient(System.getenv("OPENWEATHERMAP_API_KEY"), mock)
    when (args.toList()) {
        emptyList<String>(), listOf("serve"), listOf("serve", "--mock"), listOf("--mock") -> {
            val server = weatherServer(client)
            server.start()
            println("CityLens Weather at http://localhost:${server.address.port}/")
        }
        listOf("cli"), listOf("cli", "--mock") -> exitProcess(runCli(client))
        listOf("time") -> {
            val now = Instant.now()
            for (city in listOf("Amsterdam", "Moscow")) {
                println("Time in $city: ${timestamp.format(now.atZone(ZoneId.of("Europe/$city")))}")
            }
        }
        listOf("version") -> println("Kotlin ${KotlinVersion.CURRENT} on Java ${Runtime.version()}")
        listOf("--help") -> println(USAGE)
        else -> {
            System.err.println(USAGE)
            exitProcess(2)
        }
    }
}

fun Weather.cliReport() = """
    Location: $location
    Current weather: ${condition.description}
    Temperature: $temperature
    Humidity: ${main.humidity}%
    Wind: ${wind.speedText} - ${wind.description}
""".trimIndent()

fun runCli(client: WeatherClient, logFile: Path = Path.of("logs/weather.log")): Int {
    fun log(message: String) {
        val time = timestamp.format(Instant.now().atZone(ZoneId.systemDefault()))
        try {
            logFile.parent?.createDirectories()
            Files.writeString(logFile, "[$time] $message\n", CREATE, APPEND)
        } catch (_: IOException) {
            System.err.println("Could not write to $logFile.")
        }
    }

    log(if (client.mock) "Loading sample weather" else "Starting weather fetch for city ID: $CITY_ID")
    return try {
        val weather = client.fetch()
        log("Displaying weather for ${weather.location}: ${weather.condition.description}, ${weather.temperature}")
        if (client.mock) println("Sample weather data")
        println(weather.cliReport())
        0
    } catch (e: WeatherException) {
        log("Error: ${e.message}")
        System.err.println("Error: ${e.message}")
        1
    }
}
