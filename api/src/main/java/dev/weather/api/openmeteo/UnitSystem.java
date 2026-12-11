package dev.weather.api.openmeteo;

/** The unit systems Open-Meteo is asked to answer in, with their query parameter values. */
public enum UnitSystem {
  IMPERIAL("fahrenheit", "mph", "inch"),
  METRIC("celsius", "kmh", "mm");

  final String temperatureUnit;
  final String windSpeedUnit;
  final String precipitationUnit;

  UnitSystem(String temperatureUnit, String windSpeedUnit, String precipitationUnit) {
    this.temperatureUnit = temperatureUnit;
    this.windSpeedUnit = windSpeedUnit;
    this.precipitationUnit = precipitationUnit;
  }
}
