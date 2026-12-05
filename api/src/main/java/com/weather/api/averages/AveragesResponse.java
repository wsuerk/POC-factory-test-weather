package com.weather.api.averages;

import java.util.List;

/** A 200 answer. Members serialize in declaration order, so {@code attribution} is last. */
record AveragesResponse(
    String zipCode,
    String units,
    String startDate,
    String endDate,
    Averages averages,
    List<String> messages,
    String attribution) {

  static final String ATTRIBUTION = "Weather data by Open-Meteo.com (https://open-meteo.com/), "
      + "licensed under CC BY 4.0 (https://creativecommons.org/licenses/by/4.0/).";

  /** One average: a value rounded to one decimal place (null when there were no readings) and its unit. */
  record Average(Double value, String unit) {
  }

  record Averages(Average temperature, Average rainfall, Average wind, Average humidity) {
  }

  /** An error answer. */
  record Error(String message) {
  }

  /** A 400 answer. */
  record BadRequest(String message, List<String> problems) {
  }
}
