package com.weather.api.averages;

import static com.weather.api.averages.AveragesCalls.DAYS_PROBLEM;
import static com.weather.api.averages.AveragesCalls.DEGREES_F;
import static com.weather.api.averages.AveragesCalls.assertAverage;
import static com.weather.api.averages.AveragesCalls.assertBadRequest;
import static com.weather.api.averages.AveragesCalls.assertMessages;
import static com.weather.api.averages.AveragesCalls.assertOk;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

/** SC0006: a missing or out-of-range day count is rejected before Open-Meteo is called. */
class Sc0006InvalidDaysTest extends AveragesApiTestSupport {

  @ParameterizedTest
  @NullSource
  @ValueSource(strings = {"0", "31", "abc"})
  void SC0006_api_rejectsAMissingOrOutOfRangeDayCountWithoutCallingOpenMeteo(String days) {
    stubNewYorkSevenFullDays();

    AveragesCalls.Response response = call("10001", days, null);

    assertBadRequest(response, DAYS_PROBLEM);
    assertEquals(List.of(), STUB.requests(), "Open-Meteo is not called");
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "-1", "-7", "1.5", "7.0", "1e1", "100", "99999999999", "seven", "0x7"})
  void SC0006_api_rejectsOtherDayCountsThatAreNotWholeNumbersFromOneToThirty(String days) {
    stubNewYorkSevenFullDays();

    AveragesCalls.Response response = call("10001", days, null);

    assertBadRequest(response, DAYS_PROBLEM);
    assertEquals(List.of(), STUB.requests(), "Open-Meteo is not called");
  }

  @Test
  void SC0006_api_acceptsOneDayAsTheSmallestPeriod() {
    STUB.geocodingReplies(200, OpenMeteoFixtures.newYork());
    STUB.forecastReplies(200, OpenMeteoFixtures.forecast(OpenMeteoFixtures.NEW_YORK_ZONE,
        List.of("2026-12-03"), new Double[] {51.5}, new Double[] {0.27}, new Double[] {11.3}, new Double[] {75.0}));

    AveragesCalls.Response response = call("10001", "1", null);

    assertOk(response, "10001", "imperial", "2026-12-03", "2026-12-03");
    assertAverage(response, "temperature", 51.5, DEGREES_F);
    assertAverage(response, "rainfall", 0.3, "in");
    assertAverage(response, "wind", 11.3, "mph");
    assertAverage(response, "humidity", 75.0, "%");
    assertMessages(response);
    assertEquals("2026-12-03", STUB.forecastRequests().get(0).param("start_date"));
    assertEquals("2026-12-03", STUB.forecastRequests().get(0).param("end_date"));
  }
}
