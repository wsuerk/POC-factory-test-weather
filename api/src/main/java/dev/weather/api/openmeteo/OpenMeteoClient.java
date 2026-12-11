package dev.weather.api.openmeteo;

import dev.weather.api.location.Location;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.Map;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** Fetches daily readings from Open-Meteo's forecast endpoint. Nothing is cached. */
@Component
@EnableConfigurationProperties(OpenMeteoProperties.class)
public class OpenMeteoClient {

  static final String DAILY =
      "temperature_2m_mean,precipitation_sum,wind_speed_10m_mean,relative_humidity_2m_mean";

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private final OpenMeteoProperties properties;
  private final HttpClient http;

  OpenMeteoClient(OpenMeteoProperties properties) {
    this.properties = properties;
    this.http = HttpClient.newBuilder().connectTimeout(properties.timeout()).build();
  }

  /**
   * Fetches the daily readings for a place and period.
   *
   * @param location the place
   * @param start the first day
   * @param end the last day
   * @param units the unit system to answer in
   * @return the readings that came back, keyed by date
   * @throws SourceUnavailableException when Open-Meteo can't be reached or answers badly
   */
  public DailyReadings fetch(Location location, LocalDate start, LocalDate end, UnitSystem units) {
    URI uri = UriComponentsBuilder.fromUriString(properties.baseUrl())
        .path("/v1/forecast")
        .queryParam("latitude", location.latitude())
        .queryParam("longitude", location.longitude())
        .queryParam("daily", DAILY)
        .queryParam("start_date", start.toString())
        .queryParam("end_date", end.toString())
        .queryParam("timezone", "auto")
        .queryParam("temperature_unit", units.temperatureUnit)
        .queryParam("wind_speed_unit", units.windSpeedUnit)
        .queryParam("precipitation_unit", units.precipitationUnit)
        .encode()
        .build()
        .toUri();
    HttpRequest request = HttpRequest.newBuilder(uri).timeout(properties.timeout()).GET().build();
    HttpResponse<String> response;
    try {
      response = http.send(request, HttpResponse.BodyHandlers.ofString());
    } catch (IOException e) {
      throw new SourceUnavailableException("Open-Meteo request failed", e);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new SourceUnavailableException("Open-Meteo request interrupted", e);
    }
    if (response.statusCode() / 100 != 2) {
      throw new SourceUnavailableException("Open-Meteo answered " + response.statusCode());
    }
    JsonNode body;
    try {
      body = MAPPER.readTree(response.body());
    } catch (JacksonException e) {
      throw new SourceUnavailableException("Open-Meteo answered with something other than JSON",
          e);
    }
    return read(body == null ? null : body.path("daily"));
  }

  private static DailyReadings read(JsonNode daily) {
    JsonNode time = daily == null ? null : daily.path("time");
    return new DailyReadings(column(time, daily, "temperature_2m_mean"),
        column(time, daily, "precipitation_sum"),
        column(time, daily, "wind_speed_10m_mean"),
        column(time, daily, "relative_humidity_2m_mean"));
  }

  private static Map<LocalDate, BigDecimal> column(JsonNode time, JsonNode daily, String name) {
    Map<LocalDate, BigDecimal> values = new HashMap<>();
    if (time == null || !time.isArray()) {
      return values;
    }
    JsonNode readings = daily.path(name);
    if (!readings.isArray()) {
      return values;
    }
    for (int i = 0; i < time.size() && i < readings.size(); i++) {
      JsonNode reading = readings.get(i);
      LocalDate date = date(time.get(i));
      if (date != null && reading != null && reading.isNumber()) {
        values.putIfAbsent(date, reading.decimalValue());
      }
    }
    return values;
  }

  private static LocalDate date(JsonNode node) {
    if (node == null || !node.isString()) {
      return null;
    }
    try {
      return LocalDate.parse(node.asString());
    } catch (DateTimeParseException e) {
      return null;
    }
  }
}
