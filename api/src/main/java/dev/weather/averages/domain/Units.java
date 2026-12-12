package dev.weather.averages.domain;

import java.util.Locale;
import java.util.Optional;

/** The unit system the caller asks for. Open-Meteo answers in it, so values are never converted. */
public enum Units {
    IMPERIAL("°F", "in", "mph"),
    METRIC("°C", "mm", "km/h");

    public static final String INVALID_MESSAGE = "Units must be imperial or metric.";

    private final String temperatureUnit;
    private final String rainfallUnit;
    private final String windUnit;

    Units(String temperatureUnit, String rainfallUnit, String windUnit) {
        this.temperatureUnit = temperatureUnit;
        this.rainfallUnit = rainfallUnit;
        this.windUnit = windUnit;
    }

    /** Parses the optional units value: missing means imperial; otherwise imperial or metric in any case. */
    public static Optional<Units> parse(String raw) {
        if (raw == null) {
            return Optional.of(IMPERIAL);
        }
        for (Units units : values()) {
            if (units.value().equalsIgnoreCase(raw)) {
                return Optional.of(units);
            }
        }
        return Optional.empty();
    }

    /** The normalised, lower-case name. */
    public String value() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The unit a measurement's values are in under this system. */
    public String unitOf(Measurement measurement) {
        return switch (measurement) {
            case TEMPERATURE -> temperatureUnit;
            case RAINFALL -> rainfallUnit;
            case WIND -> windUnit;
            case HUMIDITY -> "%";
        };
    }
}
