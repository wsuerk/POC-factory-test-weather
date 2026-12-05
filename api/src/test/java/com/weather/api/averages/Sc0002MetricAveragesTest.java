package com.weather.api.averages;

import static com.weather.api.averages.AveragesCalls.DEGREES_C;
import static com.weather.api.averages.AveragesCalls.DEGREES_F;
import static com.weather.api.averages.AveragesCalls.assertAverage;
import static com.weather.api.averages.AveragesCalls.assertMessages;
import static com.weather.api.averages.AveragesCalls.assertOk;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** SC0002: metric averages for thirty days in Seattle, where it is still 4 December when UTC is on the 5th. */
class Sc0002MetricAveragesTest extends AveragesApiTestSupport {

  /** 03:00 UTC on 5 December is 19:00 on 4 December in Seattle. */
  static final Instant SEATTLE_NOW = Instant.parse("2026-12-05T03:00:00Z");

  static final Double[] TEMPERATURE_C = {4.0, 6.4, 4.8, 7.2, 5.7, 4.2, 6.5, 5.0, 7.4, 5.9, 4.3, 6.7, 5.2, 7.6, 6.0,
      4.5, 6.9, 5.4, 7.7, 6.2, 4.7, 7.1, 5.5, 4.0, 6.4, 4.8, 7.2, 5.7, 4.2, 6.5};
  static final Double[] RAIN_MM = {0.0, 2.8, 5.6, 2.1, 4.9, 1.4, 4.2, 0.7, 3.5, 0.0, 2.8, 5.6, 2.1, 4.9, 1.4,
      4.2, 0.7, 3.5, 0.0, 2.8, 5.6, 2.1, 4.9, 1.4, 4.2, 0.7, 3.5, 0.0, 2.8, 5.6};
  static final Double[] WIND_KMH = {9.0, 18.9, 13.5, 23.4, 18.0, 12.6, 22.5, 17.1, 11.7, 21.6, 16.2, 10.8, 20.7,
      15.3, 9.9, 19.8, 14.4, 9.0, 18.9, 13.5, 23.4, 18.0, 12.6, 22.5, 17.1, 11.7, 21.6, 16.2, 10.8, 20.7};
  static final Double[] HUMIDITY = {50.0, 79.0, 67.0, 55.0, 84.0, 72.0, 60.0, 89.0, 77.0, 65.0, 53.0, 82.0, 70.0,
      58.0, 87.0, 75.0, 63.0, 51.0, 80.0, 68.0, 56.0, 85.0, 73.0, 61.0, 90.0, 78.0, 66.0, 54.0, 83.0, 71.0};

  @BeforeEach
  void stubSeattleThirtyDays() {
    CLOCK.set(SEATTLE_NOW);
    STUB.geocodingReplies(200, OpenMeteoFixtures.seattle());
    STUB.forecastReplies(200, OpenMeteoFixtures.forecast(OpenMeteoFixtures.SEATTLE_ZONE,
        OpenMeteoFixtures.dates("2026-11-04", 30), TEMPERATURE_C, RAIN_MM, WIND_KMH, HUMIDITY));
  }

  @Test
  void SC0002_api_returnsMetricAveragesForThirtyDaysWithUnitsInAnyCase() {
    AveragesCalls.Response response = call("98101", "30", "METRIC");

    assertOk(response, "98101", "metric", "2026-11-04", "2026-12-03");
    assertAverage(response, "temperature", 5.8, DEGREES_C);
    assertAverage(response, "rainfall", 2.8, "mm");
    assertAverage(response, "wind", 16.4, "km/h");
    assertAverage(response, "humidity", 70.1, "%");
    assertMessages(response);
  }

  @Test
  void SC0002_api_asksTheForecastInTheLocationTimezoneWithNoUnitParameters() {
    AveragesCalls.Response response = call("98101", "30", "METRIC");

    assertEquals(200, response.status(), response.body());
    assertEquals(1, STUB.geocodingRequests().size(), "one geocoding request: " + STUB.requests());
    assertEquals("98101", STUB.geocodingRequests().get(0).param("name"));
    assertEquals(1, STUB.forecastRequests().size(), "one forecast request: " + STUB.requests());
    OpenMeteoStub.Request fetch = STUB.forecastRequests().get(0);
    Sc0001ImperialAveragesTest.assertCoordinates(fetch, OpenMeteoFixtures.SEATTLE_LATITUDE,
        OpenMeteoFixtures.SEATTLE_LONGITUDE);
    assertEquals("America/Los_Angeles", fetch.param("timezone"));
    assertEquals("2026-11-04", fetch.param("start_date"));
    assertEquals("2026-12-03", fetch.param("end_date"));
    Sc0001ImperialAveragesTest.assertDailyFields(fetch);
    assertFalse(fetch.has("temperature_unit"), "no temperature_unit: " + fetch);
    assertFalse(fetch.has("wind_speed_unit"), "no wind_speed_unit: " + fetch);
    assertFalse(fetch.has("precipitation_unit"), "no precipitation_unit: " + fetch);
  }

  @ParameterizedTest
  @ValueSource(strings = {"metric", "Metric", "mEtRiC"})
  void SC0002_api_acceptsMetricInAnyLetterCase(String units) {
    AveragesCalls.Response response = call("98101", "30", units);

    assertOk(response, "98101", "metric", "2026-11-04", "2026-12-03");
    assertAverage(response, "temperature", 5.8, DEGREES_C);
    assertAverage(response, "wind", 16.4, "km/h");
  }

  @ParameterizedTest
  @ValueSource(strings = {"imperial", "IMPERIAL", "Imperial"})
  void SC0002_api_acceptsImperialInAnyLetterCase(String units) {
    CLOCK.set(NEW_YORK_NOW);
    stubNewYorkSevenFullDays();

    AveragesCalls.Response response = call("10001", "7", units);

    assertOk(response, "10001", "imperial", "2026-11-27", "2026-12-03");
    assertAverage(response, "temperature", 46.7, DEGREES_F);
    assertAverage(response, "rainfall", 0.2, "in");
    assertEquals(1, STUB.forecastRequests().size(), "one forecast request: " + STUB.requests());
    assertEquals("fahrenheit", STUB.forecastRequests().get(0).param("temperature_unit"));
    assertEquals("inch", STUB.forecastRequests().get(0).param("precipitation_unit"));
    assertEquals("mph", STUB.forecastRequests().get(0).param("wind_speed_unit"));
  }
}
