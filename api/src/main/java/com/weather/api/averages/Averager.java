package com.weather.api.averages;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

/** Works out the period's averages and messages from Open-Meteo's daily readings. */
final class Averager {

  /** The period had no readings at all. */
  static final class NoDataException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    NoDataException() {
      super("No readings for the period");
    }
  }

  /** The averages and the messages about gaps. */
  record Result(AveragesResponse.Averages averages, List<String> messages) {
  }

  private enum Metric {
    TEMPERATURE("Temperature", OpenMeteoClient.Daily::temperature),
    RAINFALL("Rainfall", OpenMeteoClient.Daily::rain),
    WIND("Wind", OpenMeteoClient.Daily::wind),
    HUMIDITY("Humidity", OpenMeteoClient.Daily::humidity);

    private final String name;
    private final Function<OpenMeteoClient.Daily, List<Double>> values;

    Metric(String name, Function<OpenMeteoClient.Daily, List<Double>> values) {
      this.name = name;
      this.values = values;
    }
  }

  private Averager() {
  }

  static Result average(OpenMeteoClient.Daily daily, LocalDate start, LocalDate end, Units units) {
    Map<String, Integer> indexByDate = new HashMap<>();
    if (daily != null && daily.time() != null) {
      for (int i = 0; i < daily.time().size(); i++) {
        indexByDate.putIfAbsent(daily.time().get(i), i);
      }
    }

    List<LocalDate> missingDays = new ArrayList<>();
    List<Integer> presentIndexes = new ArrayList<>();
    List<LocalDate> presentDates = new ArrayList<>();
    for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {
      Integer index = indexByDate.get(date.toString());
      if (index == null || allNull(daily, index)) {
        missingDays.add(date);
      } else {
        presentIndexes.add(index);
        presentDates.add(date);
      }
    }
    if (presentIndexes.isEmpty()) {
      throw new NoDataException();
    }

    List<String> messages = new ArrayList<>();
    if (!missingDays.isEmpty()) {
      messages.add("No readings for " + join(missingDays) + ".");
    }
    Map<Metric, Double> means = new HashMap<>();
    for (Metric metric : Metric.values()) {
      double sum = 0;
      int count = 0;
      List<LocalDate> gaps = new ArrayList<>();
      for (int i = 0; i < presentIndexes.size(); i++) {
        Double value = valueAt(metric.values.apply(daily), presentIndexes.get(i));
        if (value == null) {
          gaps.add(presentDates.get(i));
        } else {
          sum += value;
          count++;
        }
      }
      if (count == 0) {
        messages.add("No " + metric.name.toLowerCase(Locale.ROOT) + " readings were found for the period.");
        means.put(metric, null);
      } else {
        if (!gaps.isEmpty()) {
          messages.add(metric.name + " is missing for " + join(gaps) + ".");
        }
        means.put(metric, round(sum / count));
      }
    }

    AveragesResponse.Averages averages = new AveragesResponse.Averages(
        new AveragesResponse.Average(means.get(Metric.TEMPERATURE), units.temperatureLabel()),
        new AveragesResponse.Average(means.get(Metric.RAINFALL), units.rainfallLabel()),
        new AveragesResponse.Average(means.get(Metric.WIND), units.windLabel()),
        new AveragesResponse.Average(means.get(Metric.HUMIDITY), Units.HUMIDITY_LABEL));
    return new Result(averages, messages);
  }

  private static boolean allNull(OpenMeteoClient.Daily daily, int index) {
    for (Metric metric : Metric.values()) {
      if (valueAt(metric.values.apply(daily), index) != null) {
        return false;
      }
    }
    return true;
  }

  private static Double valueAt(List<Double> values, int index) {
    return values == null || index >= values.size() ? null : values.get(index);
  }

  private static double round(double mean) {
    return BigDecimal.valueOf(mean).setScale(1, RoundingMode.HALF_UP).doubleValue();
  }

  private static String join(List<LocalDate> dates) {
    return String.join(", ", dates.stream().map(LocalDate::toString).toList());
  }
}
