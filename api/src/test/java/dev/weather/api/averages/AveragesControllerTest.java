package dev.weather.api.averages;

import static dev.weather.api.averages.AveragesApi.assertAttribution;
import static dev.weather.api.averages.AveragesApi.assertAverage;
import static org.assertj.core.api.Assertions.assertThat;

import dev.weather.api.averages.AveragesApi.Reply;
import dev.weather.api.averages.OpenMeteoStub.Received;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.JsonNode;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(FixedClockConfig.class)
class AveragesControllerTest {

  static final OpenMeteoStub STUB = OpenMeteoStub.start();

  static final List<String> WEEK = List.of("2026-12-04", "2026-12-05", "2026-12-06",
      "2026-12-07", "2026-12-08", "2026-12-09", "2026-12-10");

  static final Set<String> DAILY = Set.of("temperature_2m_mean", "precipitation_sum",
      "wind_speed_10m_mean", "relative_humidity_2m_mean");

  @Value("${local.server.port}")
  int port;

  @DynamicPropertySource
  static void openMeteo(DynamicPropertyRegistry registry) {
    registry.add("weather.open-meteo.base-url", STUB::baseUrl);
  }

  @BeforeEach
  void resetStub() {
    STUB.reset();
  }

  private static String weekOfReadings() {
    return OpenMeteoStub.daily(WEEK,
        List.of(40.0, 42.5, 45.1, 50.3, 48.2, 44.4, 46.0),
        List.of(0.0, 0.12, 0.35, 0.0, 0.05, 0.2, 0.01),
        List.of(5.7, 7.6, 10.2, 3.3, 8.8, 6.1, 9.0),
        List.of(73.0, 78.0, 65.0, 80.0, 59.0, 70.0, 68.0));
  }

  private static String thirtyDaysOfReadings() {
    List<String> dates = new ArrayList<>();
    List<Double> temperature = new ArrayList<>();
    List<Double> rainfall = new ArrayList<>();
    List<Double> wind = new ArrayList<>();
    List<Double> humidity = new ArrayList<>();
    LocalDate first = LocalDate.parse("2026-11-11");
    for (int i = 0; i < 30; i++) {
      dates.add(first.plusDays(i).toString());
      temperature.add(2.0 + i * 0.2 + (i == 0 ? 0.33 : 0.0));
      rainfall.add(i % 3 == 0 ? 1.7 : 0.0);
      wind.add(10.0 + i * 0.5 + (i == 29 ? 1.0 : 0.0));
      humidity.add(60.0 + i % 7);
    }
    return OpenMeteoStub.daily(dates, temperature, rainfall, wind, humidity);
  }

  private static Set<String> dailyNames(Received request) {
    return Arrays.stream(request.params().getOrDefault("daily", "").split(","))
        .map(String::trim).collect(Collectors.toSet());
  }

  @Test
  void returnsImperialAveragesForTheSevenDaysEndingYesterday() {
    STUB.respond(200, weekOfReadings());

    Reply reply = AveragesApi.get(port, "zip=10001&days=7");

    assertThat(reply.status()).isEqualTo(200);
    assertThat(reply.contentType()).startsWith("application/json");
    JsonNode body = reply.json();
    assertThat(body.path("zip").asString()).isEqualTo("10001");
    assertThat(body.path("units").asString()).isEqualTo("imperial");
    assertThat(body.path("days").asInt()).isEqualTo(7);
    assertThat(body.path("startDate").asString()).isEqualTo("2026-12-04");
    assertThat(body.path("endDate").asString()).isEqualTo("2026-12-10");
    JsonNode averages = body.path("averages");
    assertAverage(averages.path("temperature"), "45.2", "°F", 7);
    assertAverage(averages.path("rainfall"), "0.10", "in", 7);
    assertAverage(averages.path("wind"), "7.2", "mph", 7);
    assertAverage(averages.path("humidity"), "70.4", "%", 7);
    assertThat(body.path("missingData").isArray()).isTrue();
    assertThat(body.path("missingData").size()).isZero();
    assertAttribution(body);
  }

  @Test
  void asksOpenMeteoOnceForImperialDailyReadingsAtTheZipCentre() {
    STUB.respond(200, weekOfReadings());

    Reply reply = AveragesApi.get(port, "zip=10001&days=7");

    assertThat(reply.status()).isEqualTo(200);
    assertThat(STUB.received()).hasSize(1);
    Received request = STUB.received().get(0);
    assertThat(request.path()).isEqualTo("/v1/forecast");
    assertThat(Double.parseDouble(request.params().get("latitude"))).isEqualTo(40.750636);
    assertThat(Double.parseDouble(request.params().get("longitude"))).isEqualTo(-73.997177);
    assertThat(dailyNames(request)).isEqualTo(DAILY);
    assertThat(request.params())
        .containsEntry("start_date", "2026-12-04")
        .containsEntry("end_date", "2026-12-10")
        .containsEntry("timezone", "auto")
        .containsEntry("temperature_unit", "fahrenheit")
        .containsEntry("wind_speed_unit", "mph")
        .containsEntry("precipitation_unit", "inch");
  }

  @Test
  void treatsExplicitImperialUnitsLikeTheDefault() {
    STUB.respond(200, weekOfReadings());

    Reply reply = AveragesApi.get(port, "zip=10001&days=7&units=imperial");

    assertThat(reply.status()).isEqualTo(200);
    assertThat(reply.json().path("units").asString()).isEqualTo("imperial");
    assertAverage(reply.json().path("averages").path("temperature"), "45.2", "°F", 7);
    assertThat(STUB.received()).hasSize(1);
    assertThat(STUB.received().get(0).params()).containsEntry("temperature_unit", "fahrenheit");
  }

  @Test
  void returnsMetricAveragesForThirtyDays() {
    STUB.respond(200, thirtyDaysOfReadings());

    Reply reply = AveragesApi.get(port, "zip=90210&days=30&units=metric");

    assertThat(reply.status()).isEqualTo(200);
    assertThat(reply.contentType()).startsWith("application/json");
    JsonNode body = reply.json();
    assertThat(body.path("zip").asString()).isEqualTo("90210");
    assertThat(body.path("units").asString()).isEqualTo("metric");
    assertThat(body.path("days").asInt()).isEqualTo(30);
    assertThat(body.path("startDate").asString()).isEqualTo("2026-11-11");
    assertThat(body.path("endDate").asString()).isEqualTo("2026-12-10");
    JsonNode averages = body.path("averages");
    assertAverage(averages.path("temperature"), "4.9", "°C", 30);
    assertAverage(averages.path("rainfall"), "0.57", "mm", 30);
    assertAverage(averages.path("wind"), "17.3", "km/h", 30);
    assertAverage(averages.path("humidity"), "62.8", "%", 30);
    assertThat(body.path("missingData").isArray()).isTrue();
    assertThat(body.path("missingData").size()).isZero();
    assertAttribution(body);
  }

  @Test
  void asksOpenMeteoForMetricReadingsOverThirtyDays() {
    STUB.respond(200, thirtyDaysOfReadings());

    Reply reply = AveragesApi.get(port, "zip=90210&days=30&units=metric");

    assertThat(reply.status()).isEqualTo(200);
    assertThat(STUB.received()).hasSize(1);
    Received request = STUB.received().get(0);
    assertThat(request.path()).isEqualTo("/v1/forecast");
    assertThat(Double.parseDouble(request.params().get("latitude"))).isEqualTo(34.100517);
    assertThat(Double.parseDouble(request.params().get("longitude"))).isEqualTo(-118.41463);
    assertThat(dailyNames(request)).isEqualTo(DAILY);
    assertThat(request.params())
        .containsEntry("start_date", "2026-11-11")
        .containsEntry("end_date", "2026-12-10")
        .containsEntry("timezone", "auto")
        .containsEntry("temperature_unit", "celsius")
        .containsEntry("wind_speed_unit", "kmh")
        .containsEntry("precipitation_unit", "mm");
  }

  @Test
  void coversJustYesterdayForOneDay() {
    STUB.respond(200, OpenMeteoStub.daily(List.of("2026-12-10"),
        List.of(41.26), List.of(0.033), List.of(6.04), List.of(71.0)));

    Reply reply = AveragesApi.get(port, "zip=10001&days=1");

    assertThat(reply.status()).isEqualTo(200);
    assertThat(reply.json().path("startDate").asString()).isEqualTo("2026-12-10");
    assertThat(reply.json().path("endDate").asString()).isEqualTo("2026-12-10");
    assertAverage(reply.json().path("averages").path("temperature"), "41.3", "°F", 1);
    assertAverage(reply.json().path("averages").path("rainfall"), "0.03", "in", 1);
    assertAverage(reply.json().path("averages").path("wind"), "6.0", "mph", 1);
    assertAverage(reply.json().path("averages").path("humidity"), "71.0", "%", 1);
    assertThat(STUB.received()).hasSize(1);
    assertThat(STUB.received().get(0).params())
        .containsEntry("start_date", "2026-12-10")
        .containsEntry("end_date", "2026-12-10");
  }

  @Test
  void acceptsZipsFromPuertoRicoAndAmericanSamoa() {
    for (String zip : List.of("00601", "96799")) {
      STUB.reset();
      STUB.respond(200, weekOfReadings());

      Reply reply = AveragesApi.get(port, "zip=" + zip + "&days=7");

      assertThat(reply.status()).as("status for %s", zip).isEqualTo(200);
      assertThat(reply.json().path("zip").asString()).as("zip echo").isEqualTo(zip);
      assertThat(STUB.received()).as("upstream calls for %s", zip).hasSize(1);
    }
  }

  @Test
  void fetchesFreshReadingsOnEveryRequest() {
    STUB.respond(200, weekOfReadings());
    Reply first = AveragesApi.get(port, "zip=10001&days=7");
    STUB.respond(200, OpenMeteoStub.daily(WEEK,
        List.of(30.0, 30.0, 30.0, 30.0, 30.0, 30.0, 30.0),
        List.of(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0),
        List.of(4.0, 4.0, 4.0, 4.0, 4.0, 4.0, 4.0),
        List.of(50.0, 50.0, 50.0, 50.0, 50.0, 50.0, 50.0)));

    Reply second = AveragesApi.get(port, "zip=10001&days=7");

    assertThat(first.status()).isEqualTo(200);
    assertThat(second.status()).isEqualTo(200);
    assertThat(STUB.received()).hasSize(2);
    assertAverage(first.json().path("averages").path("temperature"), "45.2", "°F", 7);
    assertAverage(second.json().path("averages").path("temperature"), "30.0", "°F", 7);
  }
}
