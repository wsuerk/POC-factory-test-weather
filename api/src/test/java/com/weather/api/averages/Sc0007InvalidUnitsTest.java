package com.weather.api.averages;

import static com.weather.api.averages.AveragesCalls.UNITS_PROBLEM;
import static com.weather.api.averages.AveragesCalls.assertBadRequest;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** SC0007: a units value other than imperial or metric is rejected before Open-Meteo is called. */
class Sc0007InvalidUnitsTest extends AveragesApiTestSupport {

  @Test
  void SC0007_api_rejectsKelvinWithoutCallingOpenMeteo() {
    stubNewYorkSevenFullDays();

    AveragesCalls.Response response = call("10001", "7", "kelvin");

    assertBadRequest(response, UNITS_PROBLEM);
    assertEquals(List.of(), STUB.requests(), "Open-Meteo is not called");
  }

  @ParameterizedTest
  @ValueSource(strings = {"celsius", "fahrenheit", "metrics", "si", "us", "KELVIN"})
  void SC0007_api_rejectsOtherUnitsValues(String units) {
    stubNewYorkSevenFullDays();

    AveragesCalls.Response response = call("10001", "7", units);

    assertBadRequest(response, UNITS_PROBLEM);
    assertEquals(List.of(), STUB.requests(), "Open-Meteo is not called");
  }
}
