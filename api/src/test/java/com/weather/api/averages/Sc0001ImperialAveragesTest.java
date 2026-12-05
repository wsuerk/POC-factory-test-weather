package com.weather.api.averages;

import static com.weather.api.averages.AveragesCalls.DEGREES_F;
import static com.weather.api.averages.AveragesCalls.assertAverage;
import static com.weather.api.averages.AveragesCalls.assertInOrder;
import static com.weather.api.averages.AveragesCalls.assertMessages;
import static com.weather.api.averages.AveragesCalls.assertOk;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** SC0001: imperial averages for the seven full days ending yesterday in New York. */
class Sc0001ImperialAveragesTest extends AveragesApiTestSupport {

  @Test
  void SC0001_api_returnsImperialAveragesForTheSevenFullDaysEndingYesterday() {
    stubNewYorkSevenFullDays();

    AveragesCalls.Response response = call("10001", "7", null);

    assertOk(response, "10001", "imperial", "2026-11-27", "2026-12-03");
    assertAverage(response, "temperature", 46.7, DEGREES_F);
    assertAverage(response, "rainfall", 0.2, "in");
    assertAverage(response, "wind", 9.5, "mph");
    assertAverage(response, "humidity", 68.9, "%");
    assertMessages(response);
  }

  @Test
  void SC0001_api_membersAppearInTheSpecifiedOrder() {
    stubNewYorkSevenFullDays();

    AveragesCalls.Response response = call("10001", "7", null);

    assertEquals(200, response.status(), response.body());
    assertInOrder(response.body(),
        "zipCode", "units", "startDate", "endDate", "averages", "messages", "attribution");
    assertInOrder(response.body(), "temperature", "rainfall", "wind", "humidity");
    assertInOrder(response.body(), "value", "unit");
  }

  @Test
  void SC0001_api_looksUpTheZipCodeWithOpenMeteoGeocoding() {
    stubNewYorkSevenFullDays();

    AveragesCalls.Response response = call("10001", "7", null);

    assertEquals(200, response.status(), response.body());
    List<OpenMeteoStub.Request> lookups = STUB.geocodingRequests();
    assertEquals(1, lookups.size(), "one geocoding request: " + STUB.requests());
    OpenMeteoStub.Request lookup = lookups.get(0);
    assertEquals("10001", lookup.param("name"));
    assertEquals("US", lookup.param("countryCode"));
    assertEquals("10", lookup.param("count"));
  }

  @Test
  void SC0001_api_asksTheForecastForThoseDatesInTheLocationTimezoneInImperialUnits() {
    stubNewYorkSevenFullDays();

    AveragesCalls.Response response = call("10001", "7", null);

    assertEquals(200, response.status(), response.body());
    List<OpenMeteoStub.Request> fetches = STUB.forecastRequests();
    assertEquals(1, fetches.size(), "one forecast request: " + STUB.requests());
    OpenMeteoStub.Request fetch = fetches.get(0);
    assertCoordinates(fetch, OpenMeteoFixtures.NEW_YORK_LATITUDE, OpenMeteoFixtures.NEW_YORK_LONGITUDE);
    assertEquals("America/New_York", fetch.param("timezone"));
    assertEquals("2026-11-27", fetch.param("start_date"));
    assertEquals("2026-12-03", fetch.param("end_date"));
    assertDailyFields(fetch);
    assertEquals("fahrenheit", fetch.param("temperature_unit"));
    assertEquals("mph", fetch.param("wind_speed_unit"));
    assertEquals("inch", fetch.param("precipitation_unit"));
  }

  @Test
  void SC0001_api_usesTheFirstUsResultWhosePostcodesContainTheZip() {
    STUB.geocodingReplies(200, OpenMeteoFixtures.geocoding(
        OpenMeteoFixtures.place("New York Mills", 46.5, -95.4, "US", "America/Chicago"),
        OpenMeteoFixtures.place("Toronto", 43.7, -79.4, "CA", "America/Toronto", "10001"),
        OpenMeteoFixtures.place("Chelsea", 40.1, -75.2, "US", "America/Denver", "10011", "10012"),
        OpenMeteoFixtures.place("New York", OpenMeteoFixtures.NEW_YORK_LATITUDE,
            OpenMeteoFixtures.NEW_YORK_LONGITUDE, "US", "America/New_York", "10118", "10001"),
        OpenMeteoFixtures.place("Manhattan", 41.9, -87.6, "US", "America/Chicago", "10001")));
    STUB.forecastReplies(200, OpenMeteoFixtures.sevenFullDays());

    AveragesCalls.Response response = call("10001", "7", null);

    assertOk(response, "10001", "imperial", "2026-11-27", "2026-12-03");
    assertEquals(1, STUB.forecastRequests().size(), "one forecast request: " + STUB.requests());
    OpenMeteoStub.Request fetch = STUB.forecastRequests().get(0);
    assertCoordinates(fetch, OpenMeteoFixtures.NEW_YORK_LATITUDE, OpenMeteoFixtures.NEW_YORK_LONGITUDE);
    assertEquals("America/New_York", fetch.param("timezone"));
  }

  @Test
  void SC0001_api_fetchesFreshReadingsOnEveryRequest() {
    stubNewYorkSevenFullDays();

    AveragesCalls.Response first = call("10001", "7", null);
    AveragesCalls.Response second = call("10001", "7", null);

    assertEquals(200, first.status(), first.body());
    assertEquals(200, second.status(), second.body());
    assertEquals(2, STUB.geocodingRequests().size(), "geocoding on every request: " + STUB.requests());
    assertEquals(2, STUB.forecastRequests().size(), "forecast on every request: " + STUB.requests());
  }

  static void assertCoordinates(OpenMeteoStub.Request fetch, double latitude, double longitude) {
    assertNotNull(fetch.param("latitude"), "latitude is sent");
    assertNotNull(fetch.param("longitude"), "longitude is sent");
    assertEquals(latitude, Double.parseDouble(fetch.param("latitude")), 1e-6, "latitude");
    assertEquals(longitude, Double.parseDouble(fetch.param("longitude")), 1e-6, "longitude");
  }

  static void assertDailyFields(OpenMeteoStub.Request fetch) {
    List<String> daily = fetch.params().get("daily");
    assertNotNull(daily, "daily is sent: " + fetch);
    Set<String> fields = daily.stream().flatMap(value -> Arrays.stream(value.split(",")))
        .map(String::trim).collect(Collectors.toSet());
    assertEquals(Set.of("temperature_2m_mean", "rain_sum", "wind_speed_10m_mean", "relative_humidity_2m_mean"),
        fields, "daily fields");
    assertFalse(fields.contains("precipitation_sum"), "rainfall is rain only");
    assertTrue(fields.contains("rain_sum"), "rainfall is rain_sum");
  }
}
