package dev.weather.api.averages;

import java.math.BigDecimal;
import java.util.List;

/** The 200 answer to {@code GET /averages}. */
record AveragesResponse(String zip, String units, int days, String startDate, String endDate,
    Averages averages, List<String> missingData, Attribution attribution) {

  /** The four whole-period averages. */
  record Averages(Average temperature, Average rainfall, Average wind, Average humidity) {
  }

  /** One average; value is null and available false when there were no readings. */
  record Average(BigDecimal value, String unit, int days, boolean available) {
  }

  /** The credit Open-Meteo's CC BY 4.0 licence requires. */
  record Attribution(String text, String url, String licence) {

    static final Attribution OPEN_METEO = new Attribution("Weather data by Open-Meteo.com",
        "https://open-meteo.com/", "CC BY 4.0");
  }
}
