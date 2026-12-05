package com.weather.api.averages;

import static com.weather.api.averages.AveragesCalls.assertServiceUnavailable;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** SC0005: a failed geocoding or forecast call gives 503 with no averages. */
class Sc0005UpstreamFailureTest extends AveragesApiTestSupport {

  static final String ERROR_BODY = "{\"error\":true,\"reason\":\"Internal error\"}";

  @ParameterizedTest
  @ValueSource(ints = {500, 502, 503, 400, 404, 429})
  void SC0005_api_returnsServiceUnavailableWhenGeocodingFails(int status) {
    STUB.geocodingReplies(status, ERROR_BODY);
    STUB.forecastReplies(200, OpenMeteoFixtures.sevenFullDays());

    AveragesCalls.Response response = call("10001", "7", null);

    assertServiceUnavailable(response);
    assertEquals(List.of(), STUB.forecastRequests(), "no forecast request after geocoding fails");
  }

  @ParameterizedTest
  @ValueSource(strings = {"not json", "<html><body>Bad gateway</body></html>", "{\"results\":[{\"latitude\":"})
  void SC0005_api_returnsServiceUnavailableWhenTheGeocodingBodyCannotBeRead(String body) {
    STUB.geocodingReplies(200, body);
    STUB.forecastReplies(200, OpenMeteoFixtures.sevenFullDays());

    AveragesCalls.Response response = call("10001", "7", null);

    assertServiceUnavailable(response);
  }

  @ParameterizedTest
  @ValueSource(ints = {500, 502, 503, 400, 429})
  void SC0005_api_returnsServiceUnavailableWhenTheForecastFails(int status) {
    STUB.geocodingReplies(200, OpenMeteoFixtures.newYork());
    STUB.forecastReplies(status, ERROR_BODY);

    AveragesCalls.Response response = call("10001", "7", null);

    assertServiceUnavailable(response);
    assertEquals(1, STUB.forecastRequests().size(), "the forecast was asked: " + STUB.requests());
  }

  @ParameterizedTest
  @ValueSource(strings = {"not json", "<html><body>Bad gateway</body></html>", "{\"daily\":{\"time\":["})
  void SC0005_api_returnsServiceUnavailableWhenTheForecastBodyCannotBeRead(String body) {
    STUB.geocodingReplies(200, OpenMeteoFixtures.newYork());
    STUB.forecastReplies(200, body);

    AveragesCalls.Response response = call("10001", "7", null);

    assertServiceUnavailable(response);
  }
}
