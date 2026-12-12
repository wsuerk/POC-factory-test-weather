package dev.weather.averages.domain;

import java.util.Optional;
import java.util.regex.Pattern;

/** How many full days, ending yesterday, the caller asks for: a whole number from 1 to 30. */
public record DayCount(int value) {

    public static final String INVALID_MESSAGE = "Days must be a whole number from 1 to 30.";
    public static final int MIN = 1;
    public static final int MAX = 30;

    private static final Pattern WHOLE_NUMBER = Pattern.compile("\\d{1,2}");

    /** Parses the required days value; anything but a whole number from 1 to 30 is empty. */
    public static Optional<DayCount> parse(String raw) {
        if (raw == null || !WHOLE_NUMBER.matcher(raw.strip()).matches()) {
            return Optional.empty();
        }
        int value = Integer.parseInt(raw.strip());
        if (value < MIN || value > MAX) {
            return Optional.empty();
        }
        return Optional.of(new DayCount(value));
    }
}
