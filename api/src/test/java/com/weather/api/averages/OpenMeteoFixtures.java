package com.weather.api.averages;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/** Builds Open-Meteo geocoding and forecast bodies shaped like the live services' answers. */
final class OpenMeteoFixtures {

  static final String NEW_YORK_ZONE = "America/New_York";
  static final double NEW_YORK_LATITUDE = 40.74838;
  static final double NEW_YORK_LONGITUDE = -73.99657;

  static final String SEATTLE_ZONE = "America/Los_Angeles";
  static final double SEATTLE_LATITUDE = 47.61038;
  static final double SEATTLE_LONGITUDE = -122.33621;

  /** SC0001's seven days, 2026-11-27 to 2026-12-03, in imperial units. */
  static final Double[] TEMPERATURE_F = {40.1, 45.3, 50.2, 48.7, 44.9, 46.0, 51.5};
  static final Double[] RAIN_IN = {0.00, 0.12, 0.51, 0.05, 0.00, 0.24, 0.25};
  static final Double[] WIND_MPH = {8.6, 12.1, 9.9, 6.5, 10.2, 7.8, 11.3};
  static final Double[] HUMIDITY = {63.0, 71.0, 80.0, 58.0, 66.0, 69.0, 75.0};

  private OpenMeteoFixtures() {
  }

  /** Consecutive ISO dates starting at {@code first}. */
  static List<String> dates(String first, int count) {
    LocalDate start = LocalDate.parse(first);
    List<String> dates = new ArrayList<>();
    for (int i = 0; i < count; i++) {
      dates.add(start.plusDays(i).toString());
    }
    return dates;
  }

  /** The seven SC0001 dates. */
  static List<String> sevenDays() {
    return dates("2026-11-27", 7);
  }

  /** One geocoding entry. Pass no postcodes to leave the {@code postcodes} member out. */
  static String place(String name, double latitude, double longitude, String countryCode, String timezone,
      String... postcodes) {
    StringBuilder json = new StringBuilder();
    json.append("{\"id\":").append(Math.abs((name + countryCode).hashCode()))
        .append(",\"name\":\"").append(name).append('"')
        .append(",\"latitude\":").append(latitude)
        .append(",\"longitude\":").append(longitude)
        .append(",\"elevation\":20.0,\"feature_code\":\"PPL\"")
        .append(",\"country_code\":\"").append(countryCode).append('"')
        .append(",\"timezone\":\"").append(timezone).append('"');
    if (postcodes.length > 0) {
      json.append(",\"postcodes\":[")
          .append(Arrays.stream(postcodes).map(p -> "\"" + p + "\"").collect(Collectors.joining(",")))
          .append(']');
    }
    json.append(",\"country\":\"United States\"}");
    return json.toString();
  }

  /** A geocoding answer holding the given entries in order. */
  static String geocoding(String... places) {
    return "{\"results\":[" + String.join(",", places) + "],\"generationtime_ms\":0.7}";
  }

  /** The geocoding answer for 10001 in New York. */
  static String newYork() {
    return geocoding(place("New York", NEW_YORK_LATITUDE, NEW_YORK_LONGITUDE, "US", NEW_YORK_ZONE,
        "10001", "10118", "10119"));
  }

  /** The geocoding answer for 98101 in Seattle. */
  static String seattle() {
    return geocoding(place("Seattle", SEATTLE_LATITUDE, SEATTLE_LONGITUDE, "US", SEATTLE_ZONE,
        "98101", "98104"));
  }

  /** A forecast answer whose {@code daily} block lists the given dates and one value (or null) per date. */
  static String forecast(String timezone, List<String> dates, Double[] temperature, Double[] rain, Double[] wind,
      Double[] humidity) {
    return "{\"latitude\":40.75,\"longitude\":-74.0,\"generationtime_ms\":0.2,\"utc_offset_seconds\":-18000,"
        + "\"timezone\":\"" + timezone + "\",\"timezone_abbreviation\":\"GMT-5\",\"elevation\":20.0,"
        + "\"daily_units\":{\"time\":\"iso8601\",\"temperature_2m_mean\":\"\\u00b0F\",\"rain_sum\":\"inch\","
        + "\"wind_speed_10m_mean\":\"mp/h\",\"relative_humidity_2m_mean\":\"%\"},"
        + "\"daily\":{\"time\":[" + dates.stream().map(d -> "\"" + d + "\"").collect(Collectors.joining(","))
        + "],\"temperature_2m_mean\":" + numbers(temperature)
        + ",\"rain_sum\":" + numbers(rain)
        + ",\"wind_speed_10m_mean\":" + numbers(wind)
        + ",\"relative_humidity_2m_mean\":" + numbers(humidity)
        + "}}";
  }

  /** The SC0001 forecast: all four readings on all seven days. */
  static String sevenFullDays() {
    return forecast(NEW_YORK_ZONE, sevenDays(), TEMPERATURE_F, RAIN_IN, WIND_MPH, HUMIDITY);
  }

  /** A copy of {@code values} with the given indexes set to null. */
  static Double[] withNulls(Double[] values, int... indexes) {
    Double[] copy = values.clone();
    for (int index : indexes) {
      copy[index] = null;
    }
    return copy;
  }

  /** A copy of {@code values} keeping only the given indexes, in that order. */
  static Double[] only(Double[] values, int... indexes) {
    Double[] kept = new Double[indexes.length];
    for (int i = 0; i < indexes.length; i++) {
      kept[i] = values[indexes[i]];
    }
    return kept;
  }

  /** {@code count} nulls. */
  static Double[] nulls(int count) {
    return new Double[count];
  }

  private static String numbers(Double[] values) {
    return Arrays.stream(values).map(v -> v == null ? "null" : v.toString())
        .collect(Collectors.joining(",", "[", "]"));
  }
}
