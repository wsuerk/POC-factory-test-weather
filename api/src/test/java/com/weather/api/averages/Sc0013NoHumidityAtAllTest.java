package com.weather.api.averages;

import static com.weather.api.averages.AveragesCalls.DEGREES_F;
import static com.weather.api.averages.AveragesCalls.assertAverage;
import static com.weather.api.averages.AveragesCalls.assertMessages;
import static com.weather.api.averages.AveragesCalls.assertNullAverage;
import static com.weather.api.averages.AveragesCalls.assertOk;
import static com.weather.api.averages.OpenMeteoFixtures.HUMIDITY;
import static com.weather.api.averages.OpenMeteoFixtures.NEW_YORK_ZONE;
import static com.weather.api.averages.OpenMeteoFixtures.RAIN_IN;
import static com.weather.api.averages.OpenMeteoFixtures.TEMPERATURE_F;
import static com.weather.api.averages.OpenMeteoFixtures.WIND_MPH;
import static com.weather.api.averages.OpenMeteoFixtures.nulls;
import static com.weather.api.averages.OpenMeteoFixtures.withNulls;

import org.junit.jupiter.api.Test;

/** SC0013: a metric with no readings in the period is shown as null with a message. */
class Sc0013NoHumidityAtAllTest extends AveragesApiTestSupport {

  @Test
  void SC0013_api_showsHumidityAsUnavailableWhenNoDayHasIt() {
    STUB.geocodingReplies(200, OpenMeteoFixtures.newYork());
    STUB.forecastReplies(200, OpenMeteoFixtures.forecast(NEW_YORK_ZONE, OpenMeteoFixtures.sevenDays(),
        TEMPERATURE_F, RAIN_IN, WIND_MPH, nulls(7)));

    AveragesCalls.Response response = call("10001", "7", null);

    assertOk(response, "10001", "imperial", "2026-11-27", "2026-12-03");
    assertAverage(response, "temperature", 46.7, DEGREES_F);
    assertAverage(response, "rainfall", 0.2, "in");
    assertAverage(response, "wind", 9.5, "mph");
    assertNullAverage(response, "humidity", "%");
    assertMessages(response, "No humidity readings were found for the period.");
  }

  @Test
  void SC0013_api_reportsEachMetricWithNoReadingsInMetricOrderAfterMissingDays() {
    STUB.geocodingReplies(200, OpenMeteoFixtures.newYork());
    STUB.forecastReplies(200, OpenMeteoFixtures.forecast(NEW_YORK_ZONE, OpenMeteoFixtures.sevenDays(),
        withNulls(TEMPERATURE_F, 2), nulls(7), nulls(7), withNulls(HUMIDITY, 2)));

    AveragesCalls.Response response = call("10001", "7", null);

    assertOk(response, "10001", "imperial", "2026-11-27", "2026-12-03");
    assertAverage(response, "temperature", 46.1, DEGREES_F);
    assertNullAverage(response, "rainfall", "in");
    assertNullAverage(response, "wind", "mph");
    assertAverage(response, "humidity", 67.0, "%");
    assertMessages(response,
        "No readings for 2026-11-29.",
        "No rainfall readings were found for the period.",
        "No wind readings were found for the period.");
  }
}
