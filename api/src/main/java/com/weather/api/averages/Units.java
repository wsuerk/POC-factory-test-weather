package com.weather.api.averages;

/** The units an answer is given in, with the label for each metric. */
enum Units {
  IMPERIAL("imperial", "°F", "in", "mph"),
  METRIC("metric", "°C", "mm", "km/h");

  static final String HUMIDITY_LABEL = "%";

  private final String code;
  private final String temperatureLabel;
  private final String rainfallLabel;
  private final String windLabel;

  Units(String code, String temperatureLabel, String rainfallLabel, String windLabel) {
    this.code = code;
    this.temperatureLabel = temperatureLabel;
    this.rainfallLabel = rainfallLabel;
    this.windLabel = windLabel;
  }

  String code() {
    return code;
  }

  String temperatureLabel() {
    return temperatureLabel;
  }

  String rainfallLabel() {
    return rainfallLabel;
  }

  String windLabel() {
    return windLabel;
  }
}
