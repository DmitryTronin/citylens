package citylens

import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class WeatherTest {
    private val sample = WeatherClient(apiKey = null, mock = true)

    @Test
    fun `sample CLI report includes metric values and rounds temperatures`() {
        assertEquals(
            """
            Location: Amsterdam, US
            Current weather: overcast clouds
            Temperature: 10°C (feels like 9°C)
            Humidity: 57%
            Wind: 5.14 m/s - light breeze
            """.trimIndent(),
            sample.fetch().cliReport(),
        )
    }

    @Test
    fun `half degrees round away from zero`() {
        val report = sample.fetch().copy(main = Weather.Measurements(-1.5, 2.5, 50))
        assertEquals("-2°C (feels like 3°C)", report.temperature)
    }

    @Test
    fun `wind descriptions match the original boundaries`() {
        val expectations = mapOf(
            0.99 to "almost no wind",
            1.0 to "light breeze",
            10.0 to "light breeze",
            10.01 to "moderate wind",
            20.0 to "moderate wind",
            20.01 to "strong wind",
            30.0 to "strong wind",
            30.01 to "storm outside",
        )
        expectations.forEach { (speed, description) ->
            assertEquals(description, Weather.Wind(speed).description, "Speed $speed")
        }
        assertEquals("10 m/s", Weather.Wind(10.0).speedText)
    }

    @Test
    fun `weather IDs map to Skycons including freezing rain sleet and tornado`() {
        val expectations = mapOf(
            "THUNDER" to listOf(200, 232),
            "SLEET" to listOf(300, 321, 611, 612, 613),
            "RAIN" to listOf(500, 531),
            "SNOW" to listOf(511, 600, 622),
            "WIND" to listOf(781),
            "FOG" to listOf(701, 741),
            "CLEAR_DAY" to listOf(800),
            "PARTLY_CLOUDY_DAY" to listOf(801, 802, 999),
            "CLOUDY" to listOf(803, 804),
        )
        expectations.forEach { (icon, codes) ->
            codes.forEach { assertEquals(icon, Weather.Condition(it, "test").icon, "Weather ID $it") }
        }
    }

    @Test
    fun `malformed and incomplete responses fail cleanly`() {
        val emptyConditions = """
            {"name":"City","sys":{"country":"NL"},"weather":[],
             "main":{"temp":10,"feels_like":9,"humidity":75},"wind":{"speed":2}}
        """.trimIndent()
        for (body in listOf("invalid", "{}", emptyConditions)) {
            assertFailsWith<WeatherException> { parseWeather(body) }
        }
    }

    @Test
    fun `CLI creates and appends to the log and returns failure for missing configuration`(@TempDir dir: Path) {
        val log = dir.resolve("logs/weather.log")
        assertEquals(0, runCli(sample, log))
        assertEquals(1, runCli(WeatherClient(apiKey = null), log))
        val contents = log.readText()
        assertContains(contents, "Displaying weather for Amsterdam, US")
        assertContains(contents, "Error: Set OPENWEATHERMAP_API_KEY")
    }
}
