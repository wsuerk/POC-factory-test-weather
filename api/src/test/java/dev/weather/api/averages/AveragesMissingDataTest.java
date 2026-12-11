package dev.weather.api.averages;

import static dev.weather.api.averages.AveragesApi.assertAttribution;
import static dev.weather.api.averages.AveragesApi.assertAverage;
import static org.assertj.core.api.Assertions.assertThat;

import dev.weather.api.averages.AveragesApi.Reply;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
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
class AveragesMissingDataTest {

  static final OpenMeteoStub STUB = OpenMeteoStub.start();

  static final String NO_DATA = "No weather data is available for this location.";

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

  private static List<String> notes(JsonNode body) {
    assertThat(body.path("missingData").isArray()).as("missingData is an array").isTrue();
    List<String> notes = new ArrayList<>();
    body.path("missingData").forEach(note -> notes.add(note.asString("")));
    return notes;
  }

  private static String noteAbout(List<String> notes, String measurement) {
    List<String> matching = notes.stream()
        .filter(note -> note.toLowerCase().contains(measurement)).toList();
    assertThat(matching).as("notes naming %s in %s", measurement, notes).hasSize(1);
    return matching.get(0);
  }

  private static List<Double> nulls(int count) {
    return Arrays.asList(new Double[count]);
  }

  private void assertNoData(Reply reply) {
    assertThat(reply.status()).isEqualTo(404);
    assertThat(reply.json().path("error").asString()).isEqualTo("no-data");
    assertThat(reply.json().path("message").asString()).isEqualTo(NO_DATA);
    assertThat(reply.json().has("averages")).isFalse();
  }

  @Test
  void averagesEachMeasurementOverTheDaysThatHaveReadings() {
    // 12-06 and 12-08 are absent; 12-03 and 12-11 fall outside the period and must be ignored.
    STUB.respond(200, OpenMeteoStub.daily(
        List.of("2026-12-03", "2026-12-04", "2026-12-05", "2026-12-07", "2026-12-09",
            "2026-12-10", "2026-12-11"),
        Arrays.asList(999.0, 40.1, null, 50.3, 44.4, 46.1, 999.0),
        List.of(99.0, 0.10, 0.25, 0.0, 0.4, 0.07, 99.0),
        List.of(999.0, 5.5, 6.6, 7.7, 8.8, 9.0, 999.0),
        nulls(7)));

    Reply reply = AveragesApi.get(port, "zip=10001&days=7");

    assertThat(reply.status()).isEqualTo(200);
    JsonNode body = reply.json();
    assertThat(body.path("days").asInt()).isEqualTo(7);
    assertThat(body.path("startDate").asString()).isEqualTo("2026-12-04");
    assertThat(body.path("endDate").asString()).isEqualTo("2026-12-10");
    JsonNode averages = body.path("averages");
    assertAverage(averages.path("temperature"), "45.2", "°F", 4);
    assertAverage(averages.path("rainfall"), "0.16", "in", 5);
    assertAverage(averages.path("wind"), "7.5", "mph", 5);
    assertAttribution(body);
  }

  @Test
  void reportsMeasurementWithNoReadingsAsUnavailable() {
    STUB.respond(200, OpenMeteoStub.daily(
        List.of("2026-12-04", "2026-12-05", "2026-12-07", "2026-12-09", "2026-12-10"),
        Arrays.asList(40.1, null, 50.3, 44.4, 46.1),
        List.of(0.10, 0.25, 0.0, 0.4, 0.07),
        List.of(5.5, 6.6, 7.7, 8.8, 9.0),
        nulls(5)));

    Reply reply = AveragesApi.get(port, "zip=10001&days=7");

    assertThat(reply.status()).isEqualTo(200);
    JsonNode humidity = reply.json().path("averages").path("humidity");
    assertThat(humidity.has("value")).as("humidity has a value key").isTrue();
    assertThat(humidity.path("value").isNull()).as("humidity value is null").isTrue();
    assertThat(humidity.path("available").isBoolean()).isTrue();
    assertThat(humidity.path("available").asBoolean()).isFalse();
    assertThat(humidity.path("days").asInt(-1)).isZero();
    assertThat(humidity.path("unit").asString()).isEqualTo("%");
    assertAttribution(reply.json());
  }

  @Test
  void listsEachMissingDayAndMeasurementInPlainWords() {
    STUB.respond(200, OpenMeteoStub.daily(
        List.of("2026-12-04", "2026-12-05", "2026-12-07", "2026-12-09", "2026-12-10"),
        Arrays.asList(40.1, null, 50.3, 44.4, 46.1),
        List.of(0.10, 0.25, 0.0, 0.4, 0.07),
        List.of(5.5, 6.6, 7.7, 8.8, 9.0),
        nulls(5)));

    Reply reply = AveragesApi.get(port, "zip=10001&days=7");

    assertThat(reply.status()).isEqualTo(200);
    List<String> notes = notes(reply.json());
    assertThat(notes).hasSize(4);
    assertThat(noteAbout(notes, "temperature"))
        .contains("2026-12-05", "2026-12-06", "2026-12-08")
        .doesNotContain("2026-12-04", "2026-12-07", "2026-12-09", "2026-12-10");
    assertThat(noteAbout(notes, "rainfall"))
        .contains("2026-12-06", "2026-12-08")
        .doesNotContain("2026-12-05", "2026-12-04", "2026-12-10");
    assertThat(noteAbout(notes, "wind"))
        .contains("2026-12-06", "2026-12-08")
        .doesNotContain("2026-12-05", "2026-12-04", "2026-12-10");
    assertThat(noteAbout(notes, "humidity")).isNotBlank();
  }

  @Test
  void listsOnlyTheMeasurementsThatHaveGaps() {
    STUB.respond(200, OpenMeteoStub.daily(
        List.of("2026-12-04", "2026-12-05", "2026-12-06", "2026-12-07", "2026-12-08",
            "2026-12-09", "2026-12-10"),
        List.of(40.0, 42.5, 45.1, 50.3, 48.2, 44.4, 46.0),
        List.of(0.0, 0.12, 0.35, 0.0, 0.05, 0.2, 0.01),
        Arrays.asList(5.7, 7.6, 10.2, null, 8.8, 6.1, 9.0),
        List.of(73.0, 78.0, 65.0, 80.0, 59.0, 70.0, 68.0)));

    Reply reply = AveragesApi.get(port, "zip=10001&days=7");

    assertThat(reply.status()).isEqualTo(200);
    List<String> notes = notes(reply.json());
    assertThat(notes).hasSize(1);
    assertThat(notes.get(0).toLowerCase()).contains("wind");
    assertThat(notes.get(0)).contains("2026-12-07");
    JsonNode averages = reply.json().path("averages");
    assertAverage(averages.path("wind"), "7.9", "mph", 6);
    assertAverage(averages.path("temperature"), "45.2", "°F", 7);
    assertAverage(averages.path("humidity"), "70.4", "%", 7);
  }

  @Test
  void reportsNoDataWhenNoMeasurementHasAnyReading() {
    STUB.respond(200, OpenMeteoStub.daily(
        List.of("2026-12-04", "2026-12-05", "2026-12-06", "2026-12-07", "2026-12-08",
            "2026-12-09", "2026-12-10"),
        nulls(7), nulls(7), nulls(7), nulls(7)));

    assertNoData(AveragesApi.get(port, "zip=10001&days=7"));
  }

  @Test
  void reportsNoDataWhenReadingsFallOnlyOutsideThePeriod() {
    STUB.respond(200, OpenMeteoStub.daily(List.of("2026-12-02", "2026-12-11"),
        List.of(40.0, 41.0), List.of(0.1, 0.2), List.of(5.0, 6.0), List.of(70.0, 71.0)));

    assertNoData(AveragesApi.get(port, "zip=10001&days=7"));
  }

  @Test
  void reportsNoDataWhenTheSourceSendsNoDailyReadings() {
    STUB.respond(200, "{\"latitude\":40.75,\"longitude\":-74.0}");
    assertNoData(AveragesApi.get(port, "zip=10001&days=7"));

    STUB.respond(200, OpenMeteoStub.daily(List.of(), List.of(), List.of(), List.of(), List.of()));
    assertNoData(AveragesApi.get(port, "zip=10001&days=7"));
  }
}
