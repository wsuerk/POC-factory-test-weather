package dev.weather.averages.application;

import dev.weather.averages.domain.Location;
import dev.weather.averages.domain.Units;
import dev.weather.averages.domain.WeatherReadings;
import java.time.LocalDate;

/** Outbound port: where daily weather readings come from. */
public interface WeatherReadingsPort {

    /**
     * The location's time zone and its daily readings from {@code from} to {@code to}, in the given units.
     *
     * @throws dev.weather.averages.domain.WeatherSourceUnavailableException when the source can't give an answer
     */
    WeatherReadings fetch(Location location, LocalDate from, LocalDate to, Units units);
}
