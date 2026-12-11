package dev.weather.api.openmeteo;

/** Open-Meteo could not be reached, timed out, or answered badly. */
public class SourceUnavailableException extends RuntimeException {

  SourceUnavailableException(String message, Throwable cause) {
    super(message, cause);
  }

  SourceUnavailableException(String message) {
    super(message);
  }
}
