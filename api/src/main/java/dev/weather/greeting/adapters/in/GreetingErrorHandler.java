package dev.weather.greeting.adapters.in;

import dev.weather.greeting.domain.InvalidNameException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Maps the greeting feature's errors to HTTP problem responses. */
@RestControllerAdvice(assignableTypes = GreetingController.class)
public class GreetingErrorHandler {

    @ExceptionHandler(InvalidNameException.class)
    public ProblemDetail invalidName(InvalidNameException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
    }
}
