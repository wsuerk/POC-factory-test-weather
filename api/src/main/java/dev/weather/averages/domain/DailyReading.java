package dev.weather.averages.domain;

import java.time.LocalDate;

/** One day's readings. A {@code null} value is a missing reading. */
public record DailyReading(LocalDate date, Double temperature, Double rainfall, Double wind, Double humidity) {

    /** This day's reading of a measurement, or {@code null} when it is missing. */
    public Double valueOf(Measurement measurement) {
        return switch (measurement) {
            case TEMPERATURE -> temperature;
            case RAINFALL -> rainfall;
            case WIND -> wind;
            case HUMIDITY -> humidity;
        };
    }
}
