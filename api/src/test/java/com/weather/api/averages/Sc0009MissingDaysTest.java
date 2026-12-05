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
import static com.weather.api.averages.OpenMeteoFixtures.only;
import static com.weather.api.averages.OpenMeteoFixtures.withNulls;

import java.util.List;
import org.junit.jupiter.api.Test;

/** SC0009: days with no readings are left out of the averages and named in a message. */
class Sc0009MissingDaysTest extends AveragesApiTestSupport {

  /** The SC0001 days except 2026-11-29 (index 2) and 2026-12-01 (index 4). */
  static final int[] KEPT = {0, 1, 3, 5, 6};

  @Test
  void SC0009_api_averagesTheOtherDaysWhenMissingDatesAreAbsentFromTheTimeArray() {
    STUB.geocodingReplies(200, OpenMeteoFixtures.newYork());
    STUB.forecastReplies(200, OpenMeteoFixtures.forecast(NEW_YORK_ZONE,
        List.of("2026-11-27", "2026-11-28", "2026-11-30", "2026-12-02", "2026-12-03"),
        only(TEMPERATURE_F, KEPT), only(RAIN_IN, KEPT), only(WIND_MPH, KEPT), only(HUMIDITY, KEPT)));

    AveragesCalls.Response response = call("10001", "7", null);

    assertAveragesOverTheFiveOtherDays(response);
  }

  @Test
  void SC0009_api_averagesTheOtherDaysWhenMissingDatesHaveAllValuesNull() {
    STUB.geocodingReplies(200, OpenMeteoFixtures.newYork());
    STUB.forecastReplies(200, OpenMeteoFixtures.forecast(NEW_YORK_ZONE, OpenMeteoFixtures.sevenDays(),
        withNulls(TEMPERATURE_F, 2, 4), withNulls(RAIN_IN, 2, 4), withNulls(WIND_MPH, 2, 4),
        withNulls(HUMIDITY, 2, 4)));

    AveragesCalls.Response response = call("10001", "7", null);

    assertAveragesOverTheFiveOtherDays(response);
  }

  @Test
  void SC0009_api_treatsAnAbsentDateAndAnAllNullDateAlikeInOneMessage() {
    int[] withoutNovember29 = {0, 1, 3, 4, 5, 6};
    STUB.geocodingReplies(200, OpenMeteoFixtures.newYork());
    STUB.forecastReplies(200, OpenMeteoFixtures.forecast(NEW_YORK_ZONE,
        List.of("2026-11-27", "2026-11-28", "2026-11-30", "2026-12-01", "2026-12-02", "2026-12-03"),
        only(withNulls(TEMPERATURE_F, 4), withoutNovember29), only(withNulls(RAIN_IN, 4), withoutNovember29),
        only(withNulls(WIND_MPH, 4), withoutNovember29), only(withNulls(HUMIDITY, 4), withoutNovember29)));

    AveragesCalls.Response response = call("10001", "7", null);

    assertAveragesOverTheFiveOtherDays(response);
  }

  @Test
  void SC0009_api_listsMissingDaysBeforeMissingMetricsWithoutRepeatingThem() {
    STUB.geocodingReplies(200, OpenMeteoFixtures.newYork());
    STUB.forecastReplies(200, OpenMeteoFixtures.forecast(NEW_YORK_ZONE, OpenMeteoFixtures.sevenDays(),
        withNulls(TEMPERATURE_F, 6), withNulls(RAIN_IN, 6), withNulls(WIND_MPH, 6), withNulls(HUMIDITY, 3, 6)));

    AveragesCalls.Response response = call("10001", "7", null);

    assertOk(response, "10001", "imperial", "2026-11-27", "2026-12-03");
    assertAverage(response, "temperature", 45.9, DEGREES_F);
    assertAverage(response, "rainfall", 0.2, "in");
    assertAverage(response, "wind", 9.2, "mph");
    assertAverage(response, "humidity", 69.8, "%");
    assertMessages(response, "No readings for 2026-12-03.", "Humidity is missing for 2026-11-30.");
  }

  private static void assertAveragesOverTheFiveOtherDays(AveragesCalls.Response response) {
    assertOk(response, "10001", "imperial", "2026-11-27", "2026-12-03");
    assertAverage(response, "temperature", 46.3, DEGREES_F);
    assertAverage(response, "rainfall", 0.1, "in");
    assertAverage(response, "wind", 9.3, "mph");
    assertAverage(response, "humidity", 67.2, "%");
    assertMessages(response, "No readings for 2026-11-29, 2026-12-01.");
  }
}
