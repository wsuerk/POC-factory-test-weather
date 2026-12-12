package dev.weather.averages.domain;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** One or more request fields are invalid: each invalid field's name mapped to a plain-words message. */
public class InvalidInputException extends RuntimeException {

    private final Map<String, String> errors;

    public InvalidInputException(Map<String, String> errors) {
        super("Invalid fields: " + errors.keySet());
        this.errors = new LinkedHashMap<>(errors);
    }

    public Map<String, String> errors() {
        return Collections.unmodifiableMap(errors);
    }
}
