package dev.weather.greeting.domain;

/** The name given for a greeting is not usable. */
public class InvalidNameException extends RuntimeException {

    public InvalidNameException(String message) {
        super(message);
    }
}
