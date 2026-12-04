package com.weather.api.averages;

import static com.weather.api.averages.AveragesCalls.assertNoData;
import static com.weather.api.averages.OpenMeteoFixtures.NEW_YORK_ZONE;
import static com.weather.api.averages.OpenMeteoFixtures.nulls;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

/** SC0011: the zip code is found but Open-Meteo has no readings at all for the period. */
class Sc0011NoReadingsAtAllTest extends AveragesApiTestSupport {

  @Test
  void SC0011_api_returnsNoDataFoundWhenEveryValueIsNull() {
    STUB.geocodingReplies(200, OpenMeteoFixtures.newYork());
    STUB.forecastReplies(200, OpenMeteoFixtures.forecast(NEW_YORK_ZONE, OpenMeteoFixtures.sevenDays(),
        nulls(7), nulls(7), nulls(7), nulls(7)));

    AveragesCalls.Response response = call("10001", "7", null);

    assertNoData(response);
    assertEquals(1, STUB.forecastRequests().size(), "the forecast was asked: " + STUB.requests());
  }

  @Test
  void SC0011_api_returnsNoDataFoundWhenTheTimeArrayIsEmpty() {
    STUB.geocodingReplies(200, OpenMeteoFixtures.newYork());
    STUB.forecastReplies(200, OpenMeteoFixtures.forecast(NEW_YORK_ZONE, List.of(),
        nulls(0), nulls(0), nulls(0), nulls(0)));

    AveragesCalls.Response response = call("10001", "7", null);

    assertNoData(response);
  }

  @Test
  void SC0011_api_returnsNoDataFoundWhenTheOnlyDatesReturnedHaveAllValuesNull() {
    STUB.geocodingReplies(200, OpenMeteoFixtures.newYork());
    STUB.forecastReplies(200, OpenMeteoFixtures.forecast(NEW_YORK_ZONE, List.of("2026-11-28", "2026-12-02"),
        nulls(2), nulls(2), nulls(2), nulls(2)));

    AveragesCalls.Response response = call("10001", "7", null);

    assertNoData(response);
  }
}
