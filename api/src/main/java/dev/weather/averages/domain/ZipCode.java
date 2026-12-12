package dev.weather.averages.domain;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A well-formed 5-digit US zip code. */
public record ZipCode(String value) {

    public static final String FORMAT_MESSAGE = "Zip code must be a 5-digit US zip code.";
    public static final String UNKNOWN_MESSAGE = "Zip code is not a known US zip code.";

    private static final Pattern FORM = Pattern.compile("(\\d{5})(-\\d{4})?");

    /** Parses {@code 12345} or ZIP+4 {@code 12345-6789}, ignoring spaces around it. */
    public static Optional<ZipCode> parse(String raw) {
        if (raw == null) {
            return Optional.empty();
        }
        Matcher matcher = FORM.matcher(raw.strip());
        if (!matcher.matches()) {
            return Optional.empty();
        }
        return Optional.of(new ZipCode(matcher.group(1)));
    }
}
