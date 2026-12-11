package dev.weather.api.averages;

import java.util.List;

/** Error bodies for {@code GET /averages}. None of them carries averages. */
final class ErrorResponse {

  static final String NO_DATA_MESSAGE = "No weather data is available for this location.";
  static final String SOURCE_UNAVAILABLE_MESSAGE =
      "Weather data can't be fetched right now. Please try again later.";

  private ErrorResponse() {
  }

  /** A plain error: a fixed code and a plain-words message. */
  record Plain(String error, String message) {
  }

  /** The invalid-input error, with one entry per invalid field. */
  record InvalidInput(String error, String message, List<FieldError> fieldErrors) {
  }

  /** What is wrong with one request parameter. */
  record FieldError(String field, String message) {
  }
}
