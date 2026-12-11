package dev.weather.api.averages;

import dev.weather.api.openmeteo.UnitSystem;
import java.util.Map;

/** The caller's units choice, with the unit shown for each measurement. */
enum Units {
  IMPERIAL("imperial", UnitSystem.IMPERIAL,
      Map.of(Measurement.TEMPERATURE, "°F", Measurement.RAINFALL, "in",
          Measurement.WIND, "mph", Measurement.HUMIDITY, "%")),
  METRIC("metric", UnitSystem.METRIC,
      Map.of(Measurement.TEMPERATURE, "°C", Measurement.RAINFALL, "mm",
          Measurement.WIND, "km/h", Measurement.HUMIDITY, "%"));

  final String code;
  final UnitSystem system;
  private final Map<Measurement, String> labels;

  Units(String code, UnitSystem system, Map<Measurement, String> labels) {
    this.code = code;
    this.system = system;
    this.labels = labels;
  }

  String unitOf(Measurement measurement) {
    return labels.get(measurement);
  }

  /** Finds the units with this exact code, or null when there is none. */
  static Units fromCode(String code) {
    for (Units units : values()) {
      if (units.code.equals(code)) {
        return units;
      }
    }
    return null;
  }
}
