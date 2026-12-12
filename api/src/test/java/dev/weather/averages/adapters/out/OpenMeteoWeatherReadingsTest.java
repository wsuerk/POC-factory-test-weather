package dev.weather.averages.adapters.out;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import dev.weather.averages.domain.DailyReading;
import dev.weather.averages.domain.Location;
import dev.weather.averages.domain.Units;
import dev.weather.averages.domain.WeatherReadings;
import dev.weather.averages.domain.WeatherSourceUnavailableException;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class OpenMeteoWeatherReadingsTest {

    private static final Location NEW_YORK_CITY = new Location(40.750636, -73.997177);
    private static final LocalDate FROM = LocalDate.parse("2026-12-04");
    private static final LocalDate TO = LocalDate.parse("2026-12-13");
    private static final Duration TIMEOUT = Duration.ofMillis(500);

    private HttpServer server;
    private final List<Map<String, String>> requests = new CopyOnWriteArrayList<>();
    private final CountDownLatch release = new CountDownLatch(1);
    private volatile int status = 200;
    private volatile String contentType = "application/json";
    private volatile String body = "{}";
    private volatile boolean hold;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/v1/forecast", this::handle);
        server.setExecutor(Executors.newCachedThreadPool());
        server.start();
    }

    @AfterEach
    void stopServer() {
        release.countDown();
        server.stop(0);
    }

    @Test
    void asksForTheDailyMeansInImperialUnitsAndTheLocalTimeZone() {
        body = forecast("\"America/New_York\"", """
                "time": ["2026-12-04"], "temperature_2m_mean": [46.7], "precipitation_sum": [0.0],
                "wind_speed_10m_mean": [5.1], "relative_humidity_2m_mean": [70]""");

        adapter(TIMEOUT).fetch(NEW_YORK_CITY, FROM, TO, Units.IMPERIAL);

        assertThat(requests).singleElement().satisfies(query -> assertThat(query)
                .containsEntry("latitude", "40.750636")
                .containsEntry("longitude", "-73.997177")
                .containsEntry("daily", "temperature_2m_mean,precipitation_sum,wind_speed_10m_mean,relative_humidity_2m_mean")
                .containsEntry("timezone", "auto")
                .containsEntry("start_date", "2026-12-04")
                .containsEntry("end_date", "2026-12-13")
                .containsEntry("temperature_unit", "fahrenheit")
                .containsEntry("wind_speed_unit", "mph")
                .containsEntry("precipitation_unit", "inch"));
    }

    @Test
    void asksForMetricUnits() {
        body = forecast("\"UTC\"", "\"time\": []");

        adapter(TIMEOUT).fetch(NEW_YORK_CITY, FROM, TO, Units.METRIC);

        assertThat(requests).singleElement().satisfies(query -> assertThat(query)
                .containsEntry("temperature_unit", "celsius")
                .containsEntry("wind_speed_unit", "kmh")
                .containsEntry("precipitation_unit", "mm"));
    }

    @Test
    void readsTheTimeZoneAndEachDaysReadingsWithNullsAsMissing() {
        body = forecast("\"America/New_York\"", """
                "time": ["2026-12-04", "2026-12-05"],
                "temperature_2m_mean": [46.7, null], "precipitation_sum": [0.0, 0.016],
                "wind_speed_10m_mean": [null, 5.2], "relative_humidity_2m_mean": [70, 73]""");

        WeatherReadings readings = adapter(TIMEOUT).fetch(NEW_YORK_CITY, FROM, TO, Units.IMPERIAL);

        assertThat(readings.zone()).isEqualTo(ZoneId.of("America/New_York"));
        assertThat(readings.days()).containsExactly(
                new DailyReading(LocalDate.parse("2026-12-04"), 46.7, 0.0, null, 70.0),
                new DailyReading(LocalDate.parse("2026-12-05"), null, 0.016, 5.2, 73.0));
    }

    @Test
    void treatsMissingOrShortArraysAsNoReading() {
        body = forecast("\"UTC\"", """
                "time": ["2026-12-04", "2026-12-05"], "temperature_2m_mean": [1.5], "unknown_field": [1, 2]""");

        WeatherReadings readings = adapter(TIMEOUT).fetch(NEW_YORK_CITY, FROM, TO, Units.IMPERIAL);

        assertThat(readings.days()).containsExactly(
                new DailyReading(LocalDate.parse("2026-12-04"), 1.5, null, null, null),
                new DailyReading(LocalDate.parse("2026-12-05"), null, null, null, null));
    }

    @Test
    void hasNoReadingsWithoutADailySection() {
        body = "{\"timezone\": \"UTC\"}";

        assertThat(adapter(TIMEOUT).fetch(NEW_YORK_CITY, FROM, TO, Units.IMPERIAL).days()).isEmpty();
    }

    @Test
    void hasNoReadingsWithoutATimeArray() {
        body = forecast("\"UTC\"", "\"temperature_2m_mean\": [1.5]");

        assertThat(adapter(TIMEOUT).fetch(NEW_YORK_CITY, FROM, TO, Units.IMPERIAL).days()).isEmpty();
    }

    @Test
    void callsTheSourceOnEveryFetch() {
        body = forecast("\"UTC\"", "\"time\": []");
        OpenMeteoWeatherReadings adapter = adapter(TIMEOUT);

        adapter.fetch(NEW_YORK_CITY, FROM, TO, Units.IMPERIAL);
        adapter.fetch(NEW_YORK_CITY, FROM, TO, Units.IMPERIAL);

        assertThat(requests).hasSize(2);
    }

    @Test
    void isUnavailableWhenTheSourceDoesNotAnswerInTime() {
        hold = true;
        long started = System.nanoTime();

        assertUnavailable(adapter(TIMEOUT));

        assertThat(Duration.ofNanos(System.nanoTime() - started)).isLessThan(Duration.ofSeconds(5));
    }

    @Test
    void isUnavailableWhenNothingListens() throws IOException {
        int port;
        try (ServerSocket socket = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
            port = socket.getLocalPort();
        }

        assertUnavailable(new OpenMeteoWeatherReadings(new OpenMeteoProperties("http://127.0.0.1:" + port, TIMEOUT)));
    }

    @Test
    void isUnavailableOnAnErrorStatus() {
        status = 500;
        body = "{\"error\": true}";

        assertUnavailable(adapter(TIMEOUT));
    }

    @Test
    void isUnavailableOnAClientErrorStatus() {
        status = 400;
        body = "{\"error\": true, \"reason\": \"bad request\"}";

        assertUnavailable(adapter(TIMEOUT));
    }

    @Test
    void isUnavailableOnABodyThatIsNotJson() {
        body = "<html>busy</html>";

        assertUnavailable(adapter(TIMEOUT));
    }

    @Test
    void isUnavailableOnAnUnexpectedContentType() {
        contentType = "text/plain";
        body = "busy";

        assertUnavailable(adapter(TIMEOUT));
    }

    @Test
    void isUnavailableOnAMalformedDate() {
        body = forecast("\"UTC\"", "\"time\": [\"yesterday\"]");

        assertUnavailable(adapter(TIMEOUT));
    }

    @Test
    void isUnavailableWithoutATimeZone() {
        body = "{\"daily\": {\"time\": []}}";

        assertUnavailable(adapter(TIMEOUT));
    }

    @Test
    void isUnavailableWithAnUnknownTimeZone() {
        body = forecast("\"Mars/Olympus_Mons\"", "\"time\": []");

        assertUnavailable(adapter(TIMEOUT));
    }

    @Test
    void isUnavailableWithAnEmptyBody() {
        contentType = "application/json";
        body = "";

        assertUnavailable(adapter(TIMEOUT));
    }

    private OpenMeteoWeatherReadings adapter(Duration timeout) {
        return new OpenMeteoWeatherReadings(new OpenMeteoProperties(
                "http://127.0.0.1:" + server.getAddress().getPort(), timeout));
    }

    private static void assertUnavailable(OpenMeteoWeatherReadings adapter) {
        assertThatThrownBy(() -> adapter.fetch(NEW_YORK_CITY, FROM, TO, Units.IMPERIAL))
                .isInstanceOf(WeatherSourceUnavailableException.class)
                .hasMessage("Weather data can't be fetched right now. Please try again later.");
    }

    private static String forecast(String timezone, String daily) {
        return "{\"latitude\": 40.75, \"timezone\": " + timezone + ", \"daily\": {" + daily + "}}";
    }

    private void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            requests.add(query(exchange.getRequestURI().getRawQuery()));
            if (hold) {
                release.await(10, TimeUnit.SECONDS);
            }
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", contentType);
            exchange.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(bytes);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (IOException e) {
            // The client gave up; nothing to answer.
        }
    }

    private static Map<String, String> query(String rawQuery) {
        Map<String, String> params = new LinkedHashMap<>();
        for (String pair : rawQuery.split("&")) {
            String[] parts = pair.split("=", 2);
            params.put(URLDecoder.decode(parts[0], StandardCharsets.UTF_8), URLDecoder.decode(parts[1], StandardCharsets.UTF_8));
        }
        return params;
    }
}
