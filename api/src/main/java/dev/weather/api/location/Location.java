package dev.weather.api.location;

/**
 * A point on the map.
 *
 * @param latitude degrees north
 * @param longitude degrees east
 */
public record Location(double latitude, double longitude) {
}
