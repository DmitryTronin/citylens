package citylens

import java.io.IOException
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

const val CITY_ID = "2759794"

open class WeatherException(override val message: String) : Exception(message)

class MissingApiKey : WeatherException("Set OPENWEATHERMAP_API_KEY or start CityLens with --mock for sample data.")

class WeatherClient(
    private val apiKey: String?,
    val mock: Boolean = false,
    private val endpoint: String = "https://api.openweathermap.org/data/2.5/weather",
) {
    private val http by lazy {
        HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()
    }

    fun fetch(): Weather {
        if (mock) {
            val sample = checkNotNull(javaClass.getResource("/data/response-example.json"))
            return parseWeather(sample.readText())
        }
        if (apiKey.isNullOrBlank()) throw MissingApiKey()

        val key = URLEncoder.encode(apiKey, Charsets.UTF_8)
        val uri = URI.create("$endpoint?id=$CITY_ID&lang=en&units=metric&APPID=$key")
        val request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(10)).build()
        val response = try {
            http.send(request, HttpResponse.BodyHandlers.ofString())
        } catch (_: IOException) {
            throw WeatherException("Could not reach OpenWeatherMap.")
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
            throw WeatherException("Weather request interrupted.")
        }

        if (response.statusCode() != 200) {
            throw WeatherException("OpenWeatherMap returned HTTP ${response.statusCode()}.")
        }
        return parseWeather(response.body())
    }
}
