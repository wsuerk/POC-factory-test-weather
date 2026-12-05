package com.weather.api.averages;

import static com.weather.api.averages.AveragesCalls.DAYS_PROBLEM;
import static com.weather.api.averages.AveragesCalls.UNITS_PROBLEM;
import static com.weather.api.averages.AveragesCalls.ZIP_PROBLEM;
import static com.weather.api.averages.AveragesCalls.assertBadRequest;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

/** SC0008: every invalid parameter is reported in one 400 body, in the order zip, days, units. */
class Sc0008AllParametersInvalidTest extends AveragesApiTestSupport {

  @Test
  void SC0008_api_listsTheZipDaysAndUnitsProblemsInOneBody() {
    stubNewYorkSevenFullDays();

    AveragesCalls.Response response = call("ABCDE", "0", "kelvin");

    assertBadRequest(response, ZIP_PROBLEM, DAYS_PROBLEM, UNITS_PROBLEM);
    assertEquals(ZIP_PROBLEM + " " + DAYS_PROBLEM + " " + UNITS_PROBLEM, response.read("$.message"));
    assertEquals(List.of(), STUB.requests(), "Open-Meteo is not called");
  }

  @Test
  void SC0008_api_listsTheZipAndUnitsProblemsWhenDaysIsValid() {
    stubNewYorkSevenFullDays();

    AveragesCalls.Response response = call("1234", "7", "kelvin");

    assertBadRequest(response, ZIP_PROBLEM, UNITS_PROBLEM);
    assertEquals(List.of(), STUB.requests(), "Open-Meteo is not called");
  }

  @Test
  void SC0008_api_listsTheDaysAndUnitsProblemsWhenZipIsValid() {
    stubNewYorkSevenFullDays();

    AveragesCalls.Response response = call("10001", "31", "kelvin");

    assertBadRequest(response, DAYS_PROBLEM, UNITS_PROBLEM);
    assertEquals(List.of(), STUB.requests(), "Open-Meteo is not called");
  }

  @Test
  void SC0008_api_listsTheZipAndDaysProblemsWhenUnitsIsAbsent() {
    stubNewYorkSevenFullDays();

    AveragesCalls.Response response = call(null, null, null);

    assertBadRequest(response, ZIP_PROBLEM, DAYS_PROBLEM);
    assertEquals(List.of(), STUB.requests(), "Open-Meteo is not called");
  }

  @Test
  void SC0008_api_listsTheZipAndDaysProblemsWhenUnitsIsValid() {
    stubNewYorkSevenFullDays();

    AveragesCalls.Response response = call("123456", "abc", "METRIC");

    assertBadRequest(response, ZIP_PROBLEM, DAYS_PROBLEM);
    assertEquals(List.of(), STUB.requests(), "Open-Meteo is not called");
  }
}
