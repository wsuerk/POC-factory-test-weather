package com.weather.api.averages;

import static com.weather.api.averages.AveragesCalls.DEGREES_F;
import static com.weather.api.averages.AveragesCalls.assertAverage;
import static com.weather.api.averages.AveragesCalls.assertOk;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** SC0012: surrounding spaces are removed and ZIP+4 is cut to its first five digits. */
class Sc0012ZipPlusFourWithSpacesTest extends AveragesApiTestSupport {

  @Test
  void SC0012_api_trimsAndCutsZipPlusFourToTheFiveDigitZip() {
    stubNewYorkSevenFullDays();
    AveragesCalls.Response plain = call("10001", "7", null);
    assertEquals(200, plain.status(), plain.body());
    STUB.reset();
    stubNewYorkSevenFullDays();

    AveragesCalls.Response response = call(" 10001-1234 ", "7", null);

    assertOk(response, "10001", "imperial", "2026-11-27", "2026-12-03");
    assertAverage(response, "temperature", 46.7, DEGREES_F);
    assertAverage(response, "humidity", 68.9, "%");
    assertEquals(plain.root(), response.root(), "the same answer as for 10001");
    assertEquals(1, STUB.geocodingRequests().size(), "one geocoding request: " + STUB.requests());
    assertEquals("10001", STUB.geocodingRequests().get(0).param("name"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"10001-1234", " 10001", "10001 ", "  10001  ", "10001-0000"})
  void SC0012_api_acceptsZipPlusFourAndSurroundingWhitespace(String zip) {
    stubNewYorkSevenFullDays();

    AveragesCalls.Response response = call(zip, "7", null);

    assertOk(response, "10001", "imperial", "2026-11-27", "2026-12-03");
    assertAverage(response, "wind", 9.5, "mph");
    assertEquals("10001", STUB.geocodingRequests().get(0).param("name"));
  }
}
