package dev.weather.averages.adapters.in;

import dev.weather.averages.domain.InvalidInputException;
import dev.weather.averages.domain.NoWeatherDataException;
import dev.weather.averages.domain.WeatherSourceUnavailableException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Maps the averages feature's errors to HTTP problem responses. */
@RestControllerAdvice(assignableTypes = AveragesController.class)
public class AveragesErrorHandler {

    @ExceptionHandler(InvalidInputException.class)
    public ProblemDetail invalidInput(InvalidInputException exception) {
        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "Invalid input", "One or more fields are invalid.");
        problem.setProperty("errors", exception.errors());
        return problem;
    }

    @ExceptionHandler(NoWeatherDataException.class)
    public ProblemDetail noWeatherData(NoWeatherDataException exception) {
        return problem(HttpStatus.NOT_FOUND, "No weather data", exception.getMessage());
    }

    @ExceptionHandler(WeatherSourceUnavailableException.class)
    public ProblemDetail weatherSourceUnavailable(WeatherSourceUnavailableException exception) {
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "Weather source unavailable", exception.getMessage());
    }

    private static ProblemDetail problem(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        return problem;
    }
}
