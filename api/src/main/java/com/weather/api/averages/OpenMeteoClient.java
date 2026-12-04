package com.weather.api.averages;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Calls the Open-Meteo geocoding and forecast services. Nothing it fetches is kept. */
@Component
class OpenMeteoClient {

  static final String DAILY_FIELDS =
      "temperature_2m_mean,rain_sum,wind_speed_10m_mean,relative_humidity_2m_mean";
  static final String US = "US";

  private final RestClient geocoding;
  private final RestClient forecast;

  OpenMeteoClient(@Value("${open-meteo.geocoding-base-url}") String geocodingBaseUrl,
      @Value("${open-meteo.forecast-base-url}") String forecastBaseUrl) {
    this.geocoding = RestClient.create(geocodingBaseUrl);
    this.forecast = RestClient.create(forecastBaseUrl);
  }

  /** Thrown when a call to Open-Meteo fails: no connection, a non-2xx status or a body that can't be read. */
  static final class UnavailableException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    UnavailableException(String message, Throwable cause) {
      super(message, cause);
    }
  }

  /** Where a zip code is. */
  record Location(double latitude, double longitude, String timezone) {
  }

  /** The daily readings; each list holds a value or null per date in {@code time}. */
  @JsonIgnoreProperties(ignoreUnknown = true)
  record Daily(
      List<String> time,
      @JsonProperty("temperature_2m_mean") List<Double> temperature,
      @JsonProperty("rain_sum") List<Double> rain,
      @JsonProperty("wind_speed_10m_mean") List<Double> wind,
      @JsonProperty("relative_humidity_2m_mean") List<Double> humidity) {
  }

  @JsonIgnoreProperties(ignoreUnknown = true)
  record ForecastAnswer(Daily daily) {
  }

  @JsonIgnoreProperties(ignoreUnknown = true)
  record Place(
      Double latitude,
      Double longitude,
      String timezone,
      @JsonProperty("country_code") String countryCode,
      List<String> postcodes) {

    boolean matches(String zipCode) {
      return US.equals(countryCode) && postcodes != null && postcodes.contains(zipCode);
    }
  }

  @JsonIgnoreProperties(ignoreUnknown = true)
  record GeocodingAnswer(List<Place> results) {
  }

  /** The first US place listing the zip code, or empty if the zip code doesn't exist. */
  Optional<Location> locate(String zipCode) {
    GeocodingAnswer answer;
    try {
      answer = geocoding.get()
          .uri(uri -> uri.path("/v1/search")
              .queryParam("name", zipCode)
              .queryParam("countryCode", US)
              .queryParam("count", 10)
              .build())
          .retrieve()
          .body(GeocodingAnswer.class);
    } catch (RestClientException e) {
      throw new UnavailableException("Geocoding failed", e);
    }
    if (answer == null || answer.results() == null) {
      return Optional.empty();
    }
    Optional<Place> place = answer.results().stream()
        .filter(p -> p != null && p.matches(zipCode))
        .findFirst();
    if (place.isEmpty()) {
      return Optional.empty();
    }
    Place found = place.get();
    if (found.latitude() == null || found.longitude() == null || found.timezone() == null) {
      throw new UnavailableException("Geocoding answer is incomplete", null);
    }
    return Optional.of(new Location(found.latitude(), found.longitude(), found.timezone()));
  }

  /** The daily readings for the period, or null if the answer has none. */
  Daily daily(Location location, LocalDate start, LocalDate end, Units units) {
    ForecastAnswer answer;
    try {
      answer = forecast.get()
          .uri(uri -> {
            uri.path("/v1/forecast")
                .queryParam("latitude", location.latitude())
                .queryParam("longitude", location.longitude())
                .queryParam("timezone", location.timezone())
                .queryParam("start_date", start.toString())
                .queryParam("end_date", end.toString())
                .queryParam("daily", DAILY_FIELDS);
            if (units == Units.IMPERIAL) {
              uri.queryParam("temperature_unit", "fahrenheit")
                  .queryParam("wind_speed_unit", "mph")
                  .queryParam("precipitation_unit", "inch");
            }
            return uri.build();
          })
          .retrieve()
          .body(ForecastAnswer.class);
    } catch (RestClientException e) {
      throw new UnavailableException("Forecast failed", e);
    }
    return answer == null ? null : answer.daily();
  }
}
