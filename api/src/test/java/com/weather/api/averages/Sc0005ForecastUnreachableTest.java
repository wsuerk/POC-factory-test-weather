package com.weather.api.averages;

import static com.weather.api.averages.AveragesCalls.assertServiceUnavailable;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.MockMvc;

/** SC0005: geocoding succeeds but the forecast can't be reached, so the answer is 503 with no averages. */
@SpringBootTest
@AutoConfigureMockMvc
class Sc0005ForecastUnreachableTest {

  static final OpenMeteoStub GEOCODING = OpenMeteoStub.start();
  static final String FORECAST_URL = UnreachableLoopback.baseUrl();

  @TestBean
  Clock clock;

  @Autowired
  MockMvc mockMvc;

  static Clock clock() {
    return Clock.fixed(Instant.parse("2026-12-04T17:00:00Z"), ZoneOffset.UTC);
  }

  @DynamicPropertySource
  static void openMeteoBaseUrls(DynamicPropertyRegistry registry) {
    registry.add("open-meteo.geocoding-base-url", GEOCODING::baseUrl);
    registry.add("open-meteo.forecast-base-url", () -> FORECAST_URL);
  }

  @Test
  void SC0005_api_returnsServiceUnavailableWhenTheForecastCannotBeReached() {
    GEOCODING.reset();
    GEOCODING.geocodingReplies(200, OpenMeteoFixtures.newYork());
    GEOCODING.forecastReplies(200, OpenMeteoFixtures.sevenFullDays());

    AveragesCalls.Response response = AveragesCalls.call(mockMvc, "10001", "7", null);

    assertServiceUnavailable(response);
    assertEquals(1, GEOCODING.geocodingRequests().size(), "geocoding was asked: " + GEOCODING.requests());
    assertEquals(0, GEOCODING.forecastRequests().size(), "the forecast went to the unreachable address");
  }
}
