package dev.weather.averages.adapters.in;

import static org.assertj.core.api.Assertions.assertThat;

import dev.weather.averages.domain.InvalidInputException;
import dev.weather.averages.domain.NoWeatherDataException;
import dev.weather.averages.domain.WeatherSourceUnavailableException;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.ProblemDetail;

class AveragesErrorHandlerTest {

    private final AveragesErrorHandler handler = new AveragesErrorHandler();

    @Test
    void invalidInputIsABadRequestNamingEachInvalidField() {
        Map<String, String> errors = Map.of("zip", "Zip code is not a known US zip code.");

        ProblemDetail problem = handler.invalidInput(new InvalidInputException(errors));

        assertThat(problem.getStatus()).isEqualTo(400);
        assertThat(problem.getTitle()).isEqualTo("Invalid input");
        assertThat(problem.getDetail()).isEqualTo("One or more fields are invalid.");
        assertThat(problem.getProperties()).containsOnly(Map.entry("errors", errors));
    }

    @Test
    void noWeatherDataIsNotFoundWithoutErrors() {
        ProblemDetail problem = handler.noWeatherData(new NoWeatherDataException());

        assertThat(problem.getStatus()).isEqualTo(404);
        assertThat(problem.getTitle()).isEqualTo("No weather data");
        assertThat(problem.getDetail()).isEqualTo("No weather data is available for this location.");
        assertThat(problem.getProperties()).isNullOrEmpty();
    }

    @Test
    void anUnavailableWeatherSourceIsServiceUnavailableWithoutErrors() {
        ProblemDetail problem = handler.weatherSourceUnavailable(
                new WeatherSourceUnavailableException(new RuntimeException("timed out")));

        assertThat(problem.getStatus()).isEqualTo(503);
        assertThat(problem.getTitle()).isEqualTo("Weather source unavailable");
        assertThat(problem.getDetail()).isEqualTo("Weather data can't be fetched right now. Please try again later.");
        assertThat(problem.getProperties()).isNullOrEmpty();
    }
}
