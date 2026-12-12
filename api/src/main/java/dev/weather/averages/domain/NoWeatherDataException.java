package dev.weather.averages.domain;

/** No measurement has a reading on any day of the period. */
public class NoWeatherDataException extends RuntimeException {

    public static final String MESSAGE = "No weather data is available for this location.";

    public NoWeatherDataException() {
        super(MESSAGE);
    }
}
