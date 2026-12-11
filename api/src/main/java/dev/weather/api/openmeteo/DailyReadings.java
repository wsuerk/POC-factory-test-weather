package dev.weather.api.openmeteo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

/**
 * Daily readings from Open-Meteo, keyed by date. A date without a reading is absent from its map.
 *
 * @param temperature daily mean temperature
 * @param rainfall daily precipitation total
 * @param wind daily mean wind speed
 * @param humidity daily mean relative humidity
 */
public record DailyReadings(Map<LocalDate, BigDecimal> temperature,
    Map<LocalDate, BigDecimal> rainfall, Map<LocalDate, BigDecimal> wind,
    Map<LocalDate, BigDecimal> humidity) {
}
