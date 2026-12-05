package com.weather.api.averages;

import static com.weather.api.averages.AveragesCalls.assertNoData;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

/** SC0004: a well-formed zip code that geocoding doesn't know gives 404 and no forecast request. */
class Sc0004UnknownZipTest extends AveragesApiTestSupport {

  @Test
  void SC0004_api_returnsNoDataFoundWhenGeocodingHasNoResults() {
    STUB.geocodingReplies(200, "{\"generationtime_ms\":0.05}");
    STUB.forecastReplies(200, OpenMeteoFixtures.sevenFullDays());

    AveragesCalls.Response response = call("00000", "7", null);

    assertNoData(response);
    assertEquals(1, STUB.geocodingRequests().size(), "the zip code is looked up: " + STUB.requests());
    assertEquals("00000", STUB.geocodingRequests().get(0).param("name"));
    assertEquals(List.of(), STUB.forecastRequests(), "no forecast request");
  }

  @Test
  void SC0004_api_returnsNoDataFoundWhenGeocodingResultsAreEmpty() {
    STUB.geocodingReplies(200, "{\"results\":[],\"generationtime_ms\":0.05}");
    STUB.forecastReplies(200, OpenMeteoFixtures.sevenFullDays());

    AveragesCalls.Response response = call("00000", "7", null);

    assertNoData(response);
    assertEquals(List.of(), STUB.forecastRequests(), "no forecast request");
  }

  @Test
  void SC0004_api_returnsNoDataFoundWhenNoUsResultListsTheZip() {
    STUB.geocodingReplies(200, OpenMeteoFixtures.geocoding(
        OpenMeteoFixtures.place("Somewhere", 45.0, -75.0, "CA", "America/Toronto", "00000"),
        OpenMeteoFixtures.place("Elsewhere", 40.0, -80.0, "US", "America/New_York", "00001", "00002"),
        OpenMeteoFixtures.place("Nowhere", 41.0, -81.0, "US", "America/New_York")));
    STUB.forecastReplies(200, OpenMeteoFixtures.sevenFullDays());

    AveragesCalls.Response response = call("00000", "7", null);

    assertNoData(response);
    assertEquals(List.of(), STUB.forecastRequests(), "no forecast request");
  }
}
