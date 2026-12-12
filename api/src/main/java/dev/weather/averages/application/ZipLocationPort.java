package dev.weather.averages.application;

import dev.weather.averages.domain.Location;
import dev.weather.averages.domain.ZipCode;
import java.util.Optional;

/** Outbound port: where a zip code's centre point comes from. */
public interface ZipLocationPort {

    /** The zip code's centre point, or empty when the zip code is not a known US zip code. */
    Optional<Location> locate(ZipCode zip);
}
