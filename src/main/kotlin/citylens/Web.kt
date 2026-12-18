package citylens

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import kotlinx.html.*
import kotlinx.html.stream.createHTML
import java.net.InetSocketAddress
import java.util.concurrent.Executors

private val assets = mapOf(
    "/favicon.ico" to "image/x-icon",
    "/styles.css" to "text/css",
    "/skycons/skycons.js" to "text/javascript",
    "/weather.js" to "text/javascript",
)

fun weatherServer(client: WeatherClient, port: Int = 8001): HttpServer {
    val server = HttpServer.create(InetSocketAddress("localhost", port), 0)
    server.executor = Executors.newVirtualThreadPerTaskExecutor()
    server.createContext("/") { exchange ->
        exchange.use { it.handleRequest(client) }
    }
    return server
}

private fun HttpExchange.handleRequest(client: WeatherClient) {
    val path = requestURI.path
    when {
        requestMethod != "GET" && requestMethod != "HEAD" -> {
            responseHeaders.set("Allow", "GET, HEAD")
            respond(405, "text/plain", "Method not allowed".toByteArray())
        }
        path in assets -> {
            val asset = checkNotNull(WeatherClient::class.java.getResource(path))
            respond(200, assets.getValue(path), asset.readBytes())
        }
        path == "/" || path == "/index.php" -> serveWeather(client)
        else -> respond(404, "text/plain", "Not found".toByteArray())
    }
}

private fun HttpExchange.serveWeather(client: WeatherClient) {
    responseHeaders.set("Cache-Control", "no-store")
    val type = "text/html; charset=utf-8"
    try {
        val weather = client.fetch()
        val html = page(client.mock) { report(weather) }
        respond(200, type, html.toByteArray())
    } catch (e: WeatherException) {
        val status = if (e is MissingApiKey) 503 else 502
        val html = page(client.mock) {
            p {
                role = "alert"
                +e.message
            }
        }
        respond(status, type, html.toByteArray())
    }
}

private fun HttpExchange.respond(status: Int, type: String, content: ByteArray) {
    responseHeaders.set("Content-Type", type)
    if (requestMethod == "HEAD") {
        responseHeaders.set("Content-Length", content.size.toString())
        sendResponseHeaders(status, -1)
    } else {
        sendResponseHeaders(status, content.size.toLong())
        responseBody.write(content)
    }
}

private fun page(mock: Boolean, content: DIV.() -> Unit): String =
    "<!DOCTYPE html>\n" + createHTML().html {
        lang = "en"
        head {
            meta(charset = "UTF-8")
            meta(name = "viewport", content = "width=device-width, initial-scale=1.0")
            link(rel = "icon", href = "/favicon.ico", type = "image/x-icon")
            link(rel = "stylesheet", href = "/styles.css")
            title { +"CityLens Weather" }
        }
        body {
            main("container") {
                header("app-header") {
                    h1 { +"CityLens Weather" }
                    p("subtitle") {
                        if (mock) +"Sample weather data" else +"Real-time weather information"
                    }
                }
                div("weather-card", content)
                footer("footer") { +"Powered by OpenWeatherMap" }
            }
        }
    }

private fun DIV.report(weather: Weather) {
    div("weather-icon-container") {
        canvas {
            id = "weather-icon"
            width = "96"
            height = "96"
            attributes["data-icon"] = weather.condition.icon
        }
    }
    div("weather-info") {
        row("Location", weather.location)
        row("Condition", weather.condition.description.replaceFirstChar { it.uppercase() })
        row("Temperature", weather.temperature)
        row("Humidity", "${weather.main.humidity}%")
        row("Wind", "${weather.wind.speedText} - ${weather.wind.description.replaceFirstChar { it.uppercase() }}")
    }
    script(src = "/skycons/skycons.js") {}
    script(src = "/weather.js") {}
}

private fun DIV.row(label: String, value: String) {
    p {
        span("weather-label") { +label }
        span("weather-value") { +value }
    }
}
