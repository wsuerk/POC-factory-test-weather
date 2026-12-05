package com.weather.api.averages;

import static com.weather.api.averages.AveragesCalls.DEGREES_F;
import static com.weather.api.averages.AveragesCalls.assertAverage;
import static com.weather.api.averages.AveragesCalls.assertMessages;
import static com.weather.api.averages.AveragesCalls.assertOk;
import static com.weather.api.averages.OpenMeteoFixtures.HUMIDITY;
import static com.weather.api.averages.OpenMeteoFixtures.NEW_YORK_ZONE;
import static com.weather.api.averages.OpenMeteoFixtures.RAIN_IN;
import static com.weather.api.averages.OpenMeteoFixtures.TEMPERATURE_F;
import static com.weather.api.averages.OpenMeteoFixtures.WIND_MPH;
import static com.weather.api.averages.OpenMeteoFixtures.withNulls;

import org.junit.jupiter.api.Test;

/** SC0010: a metric missing on some days is averaged over the days that have it and named in a message. */
class Sc0010MissingHumidityOnOneDayTest extends AveragesApiTestSupport {

  @Test
  void SC0010_api_averagesHumidityOverTheSixDaysThatHaveIt() {
    STUB.geocodingReplies(200, OpenMeteoFixtures.newYork());
    STUB.forecastReplies(200, OpenMeteoFixtures.forecast(NEW_YORK_ZONE, OpenMeteoFixtures.sevenDays(),
        TEMPERATURE_F, RAIN_IN, WIND_MPH, withNulls(HUMIDITY, 3)));

    AveragesCalls.Response response = call("10001", "7", null);

    assertOk(response, "10001", "imperial", "2026-11-27", "2026-12-03");
    assertAverage(response, "temperature", 46.7, DEGREES_F);
    assertAverage(response, "rainfall", 0.2, "in");
    assertAverage(response, "wind", 9.5, "mph");
    assertAverage(response, "humidity", 70.7, "%");
    assertMessages(response, "Humidity is missing for 2026-11-30.");
  }

  @Test
  void SC0010_api_namesEachMetricMissingOnSomeDaysInMetricOrder() {
    STUB.geocodingReplies(200, OpenMeteoFixtures.newYork());
    STUB.forecastReplies(200, OpenMeteoFixtures.forecast(NEW_YORK_ZONE, OpenMeteoFixtures.sevenDays(),
        withNulls(TEMPERATURE_F, 5), withNulls(RAIN_IN, 0, 4), withNulls(WIND_MPH, 3), withNulls(HUMIDITY, 1)));

    AveragesCalls.Response response = call("10001", "7", null);

    assertOk(response, "10001", "imperial", "2026-11-27", "2026-12-03");
    assertAverage(response, "temperature", 46.8, DEGREES_F);
    assertAverage(response, "rainfall", 0.2, "in");
    assertAverage(response, "wind", 10.0, "mph");
    assertAverage(response, "humidity", 68.5, "%");
    assertMessages(response,
        "Temperature is missing for 2026-12-02.",
        "Rainfall is missing for 2026-11-27, 2026-12-01.",
        "Wind is missing for 2026-11-30.",
        "Humidity is missing for 2026-11-28.");
  }
}
