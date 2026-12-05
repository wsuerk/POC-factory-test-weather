package com.weather.api.averages;

import static com.weather.api.averages.AveragesCalls.ZIP_PROBLEM;
import static com.weather.api.averages.AveragesCalls.assertBadRequest;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

/** SC0003: a missing or malformed zip code is rejected before Open-Meteo is called. */
class Sc0003InvalidZipTest extends AveragesApiTestSupport {

  @ParameterizedTest
  @NullSource
  @ValueSource(strings = {"1234", "ABCDE", "123456", "10001-12"})
  void SC0003_api_rejectsAMissingOrMalformedZipWithoutCallingOpenMeteo(String zip) {
    stubNewYorkSevenFullDays();

    AveragesCalls.Response response = call(zip, "7", null);

    assertBadRequest(response, ZIP_PROBLEM);
    assertEquals(List.of(), STUB.requests(), "Open-Meteo is not called");
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "   ", "1000A", "10001-12345", "10001-123A", "10001 1234", "10001--1234", "-1234",
      "1 0001", "10001-"})
  void SC0003_api_rejectsOtherZipsThatAreNotFiveDigitsOrZipPlusFour(String zip) {
    stubNewYorkSevenFullDays();

    AveragesCalls.Response response = call(zip, "7", null);

    assertBadRequest(response, ZIP_PROBLEM);
    assertEquals(List.of(), STUB.requests(), "Open-Meteo is not called");
  }
}
