package dev.weather.averages.domain;

import java.time.ZoneId;
import java.util.List;

/** The daily readings for a location, and the location's time zone. */
public record WeatherReadings(ZoneId zone, List<DailyReading> days) {

    public WeatherReadings {
        days = List.copyOf(days);
    }
}
