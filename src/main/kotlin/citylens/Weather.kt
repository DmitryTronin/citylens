package citylens

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.math.RoundingMode

@Serializable
data class Weather(
    val name: String,
    val sys: Location,
    @SerialName("weather") val conditions: List<Condition>,
    val main: Measurements,
    val wind: Wind,
) {
    @Serializable
    data class Location(val country: String)

    @Serializable
    data class Condition(val id: Int, val description: String) {
        val icon: String
            get() = when (id) {
                in 200..299 -> "THUNDER"
                in 300..399, in 611..613 -> "SLEET"
                511 -> "SNOW"
                in 500..599 -> "RAIN"
                in 600..699 -> "SNOW"
                781 -> "WIND"
                in 700..799 -> "FOG"
                800 -> "CLEAR_DAY"
                803, 804 -> "CLOUDY"
                else -> "PARTLY_CLOUDY_DAY"
            }
    }

    @Serializable
    data class Measurements(
        val temp: Double,
        @SerialName("feels_like") val feelsLike: Double,
        val humidity: Int,
    )

    @Serializable
    data class Wind(val speed: Double) {
        val description: String
            get() = when {
                speed < 1 -> "almost no wind"
                speed <= 10 -> "light breeze"
                speed <= 20 -> "moderate wind"
                speed <= 30 -> "strong wind"
                else -> "storm outside"
            }

        val speedText: String get() = "${speed.toBigDecimal().stripTrailingZeros().toPlainString()} m/s"
    }

    val condition: Condition get() = conditions.first()
    val location: String get() = "$name, ${sys.country}"
    val temperature: String get() = "${degrees(main.temp)} (feels like ${degrees(main.feelsLike)})"

    private fun degrees(value: Double) = "${value.toBigDecimal().setScale(0, RoundingMode.HALF_UP)}°C"
}

private val json = Json { ignoreUnknownKeys = true }

fun parseWeather(response: String): Weather {
    val report = try {
        json.decodeFromString<Weather>(response)
    } catch (_: IllegalArgumentException) {
        throw WeatherException("Invalid weather data received from OpenWeatherMap.")
    }
    if (report.conditions.firstOrNull()?.description.isNullOrBlank()) {
        throw WeatherException("No weather data available.")
    }
    return report
}
