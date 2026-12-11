package dev.weather.api.averages;

import dev.weather.api.openmeteo.DailyReadings;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.function.Function;

/** The four averaged measurements, with their display name and rounding. */
enum Measurement {
  TEMPERATURE("Temperature", 1, DailyReadings::temperature),
  RAINFALL("Rainfall", 2, DailyReadings::rainfall),
  WIND("Wind", 1, DailyReadings::wind),
  HUMIDITY("Humidity", 1, DailyReadings::humidity);

  final String displayName;
  final int scale;
  private final Function<DailyReadings, Map<LocalDate, BigDecimal>> column;

  Measurement(String displayName, int scale,
      Function<DailyReadings, Map<LocalDate, BigDecimal>> column) {
    this.displayName = displayName;
    this.scale = scale;
    this.column = column;
  }

  Map<LocalDate, BigDecimal> readingsIn(DailyReadings readings) {
    return column.apply(readings);
  }
}
