package dev.weather.api.averages;

import dev.weather.api.averages.AveragesResponse.Average;
import dev.weather.api.openmeteo.DailyReadings;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/** Works out each measurement's average over the days in the period that have a reading. */
final class AveragesCalculator {

  /** The averages and the plain-words notes about missing readings. */
  record Result(Map<Measurement, Average> averages, List<String> missingData) {

    boolean hasAnyData() {
      return averages.values().stream().anyMatch(Average::available);
    }
  }

  private AveragesCalculator() {
  }

  static Result calculate(DailyReadings readings, LocalDate start, LocalDate end, Units units) {
    List<LocalDate> period = start.datesUntil(end.plusDays(1)).toList();
    Map<Measurement, Average> averages = new EnumMap<>(Measurement.class);
    List<String> notes = new ArrayList<>();
    for (Measurement measurement : Measurement.values()) {
      Map<LocalDate, BigDecimal> values = measurement.readingsIn(readings);
      BigDecimal sum = BigDecimal.ZERO;
      List<LocalDate> missing = new ArrayList<>();
      for (LocalDate date : period) {
        BigDecimal value = values.get(date);
        if (value == null) {
          missing.add(date);
        } else {
          sum = sum.add(value);
        }
      }
      int days = period.size() - missing.size();
      String unit = units.unitOf(measurement);
      if (days == 0) {
        averages.put(measurement, new Average(null, unit, 0, false));
        notes.add("No " + measurement.displayName.toLowerCase(Locale.ROOT)
            + " readings are available for this period.");
      } else {
        BigDecimal mean = sum.divide(BigDecimal.valueOf(days), measurement.scale,
            RoundingMode.HALF_UP);
        averages.put(measurement, new Average(mean, unit, days, true));
        if (!missing.isEmpty()) {
          notes.add(measurement.displayName + " readings are missing for "
              + missing.stream().map(LocalDate::toString).collect(Collectors.joining(", "))
              + ".");
        }
      }
    }
    return new Result(averages, notes);
  }
}
