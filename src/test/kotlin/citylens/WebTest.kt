package citylens

import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class WebTest {
    private fun HttpServer.whileRunning(test: (String) -> Unit) {
        start()
        try {
            test("http://localhost:${address.port}")
        } finally {
            stop(0)
        }
    }

    private fun get(url: String): HttpResponse<String> = HttpClient.newHttpClient().use {
        it.send(HttpRequest.newBuilder(URI.create(url)).build(), HttpResponse.BodyHandlers.ofString())
    }

    @Test
    fun `sample page renders the report and serves only public assets`() {
        weatherServer(WeatherClient(null, mock = true), port = 0).whileRunning { url ->
            val page = get("$url/")
            assertEquals(200, page.statusCode())
            assertContains(page.body(), "Sample weather data")
            assertContains(page.body(), "data-icon=\"CLOUDY\"")
            assertContains(page.body(), "Overcast clouds")
            assertContains(page.body(), "10°C (feels like 9°C)")
            assertContains(page.body(), "5.14 m/s - Light breeze")
            assertEquals(page.body(), get("$url/index.php").body())
            for (path in listOf("/skycons/skycons.js", "/weather.js", "/styles.css", "/favicon.ico")) {
                assertEquals(200, get(url + path).statusCode(), path)
            }
            assertEquals(404, get("$url/data/response-example.json").statusCode())
        }
    }

    @Test
    fun `missing key returns a configuration hint instead of sample weather`() {
        weatherServer(WeatherClient(null), port = 0).whileRunning { url ->
            val page = get(url)
            assertEquals(503, page.statusCode())
            assertContains(page.body(), "OPENWEATHERMAP_API_KEY")
            assertFalse("Amsterdam" in page.body())
        }
    }

    @Test
    fun `live request uses metric units and encoded key and escapes weather text`() {
        val sample = checkNotNull(javaClass.getResource("/data/response-example.json")).readText()
        val upstream = HttpServer.create(InetSocketAddress("localhost", 0), 0)
        upstream.createContext("/weather") { exchange ->
            exchange.use {
                val expected = "id=2759794&lang=en&units=metric&APPID=test%26key"
                val status = if (it.requestURI.rawQuery == expected) 200 else 400
                val bytes = sample.replace("Amsterdam", "<Test City>").toByteArray()
                it.sendResponseHeaders(status, bytes.size.toLong())
                it.responseBody.write(bytes)
            }
        }
        upstream.whileRunning { host ->
            val client = WeatherClient("test&key", endpoint = "$host/weather")
            weatherServer(client, port = 0).whileRunning { url ->
                val page = get(url)
                assertEquals(200, page.statusCode())
                assertContains(page.body(), "&lt;Test City&gt;, US")
                assertContains(page.body(), "Real-time weather information")
                assertFalse("test&key" in page.body())
            }
        }
    }

    @Test
    fun `upstream errors do not expose the request or raw response`() {
        val upstream = HttpServer.create(InetSocketAddress("localhost", 0), 0)
        upstream.createContext("/") { exchange ->
            exchange.use {
                val bytes = "Invalid credential: private-key".toByteArray()
                it.sendResponseHeaders(401, bytes.size.toLong())
                it.responseBody.write(bytes)
            }
        }
        upstream.whileRunning { host ->
            val client = WeatherClient("private-key", endpoint = host)
            weatherServer(client, port = 0).whileRunning { url ->
                val page = get(url)
                assertEquals(502, page.statusCode())
                assertContains(page.body(), "HTTP 401")
                assertFalse("private-key" in page.body())
            }
        }
    }
}
