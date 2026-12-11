package dev.weather.api.averages;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.MissingNode;

/** Calls the running API's averages endpoint over HTTP and reads its JSON answer. */
final class AveragesApi {

  /** The API's answer: status, content type and parsed body (a missing node if not JSON). */
  record Reply(int status, String contentType, JsonNode json) {
  }

  private static final HttpClient CLIENT =
      HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
  private static final ObjectMapper MAPPER = new ObjectMapper();

  private AveragesApi() {
  }

  /** Sends {@code GET /averages?<query>} to the app on the given port. */
  static Reply get(int port, String query) {
    HttpRequest request = HttpRequest.newBuilder(
            URI.create("http://127.0.0.1:" + port + "/averages?" + query))
        .timeout(Duration.ofSeconds(30))
        .GET()
        .build();
    try {
      HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
      return new Reply(response.statusCode(),
          response.headers().firstValue("Content-Type").orElse(""), parse(response.body()));
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException(e);
    }
  }

  private static JsonNode parse(String body) {
    try {
      JsonNode node = MAPPER.readTree(body);
      return node == null ? MissingNode.getInstance() : node;
    } catch (JacksonException e) {
      return MissingNode.getInstance();
    }
  }

  /** Checks one available average: its rounded value, unit and day count. */
  static void assertAverage(JsonNode average, String value, String unit, int days) {
    assertThat(average.path("available").isBoolean() && average.path("available").asBoolean())
        .as("available").isTrue();
    assertThat(average.path("value").isNumber()).as("value is a number: %s", average).isTrue();
    assertThat(average.path("value").decimalValue()).as("value").isEqualByComparingTo(value);
    assertThat(average.path("unit").asString()).as("unit").isEqualTo(unit);
    assertThat(average.path("days").asInt(-1)).as("days").isEqualTo(days);
  }

  /** Checks the Open-Meteo credit that every successful answer carries. */
  static void assertAttribution(JsonNode body) {
    JsonNode attribution = body.path("attribution");
    assertThat(attribution.path("text").asString("")).contains("Open-Meteo");
    assertThat(attribution.path("url").asString("")).isEqualTo("https://open-meteo.com/");
    assertThat(attribution.path("licence").asString("")).isEqualTo("CC BY 4.0");
  }
}
