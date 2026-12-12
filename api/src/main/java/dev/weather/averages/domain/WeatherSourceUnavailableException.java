package dev.weather.averages.domain;

/** The weather source can't be reached, didn't answer in time, or gave an answer that can't be used. */
public class WeatherSourceUnavailableException extends RuntimeException {

    public static final String MESSAGE = "Weather data can't be fetched right now. Please try again later.";

    public WeatherSourceUnavailableException(Throwable cause) {
        super(MESSAGE, cause);
    }
}
