package com.weather.api.averages;

import static com.weather.api.averages.AveragesCalls.assertServiceUnavailable;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.MockMvc;

/** SC0005: geocoding can't be reached, so the answer is 503 and the forecast is never asked. */
@SpringBootTest
@AutoConfigureMockMvc
class Sc0005GeocodingUnreachableTest {

  static final OpenMeteoStub FORECAST = OpenMeteoStub.start();
  static final String GEOCODING_URL = UnreachableLoopback.baseUrl();

  @TestBean
  Clock clock;

  @Autowired
  MockMvc mockMvc;

  static Clock clock() {
    return Clock.fixed(Instant.parse("2026-12-04T17:00:00Z"), ZoneOffset.UTC);
  }

  @DynamicPropertySource
  static void openMeteoBaseUrls(DynamicPropertyRegistry registry) {
    registry.add("open-meteo.geocoding-base-url", () -> GEOCODING_URL);
    registry.add("open-meteo.forecast-base-url", FORECAST::baseUrl);
  }

  @Test
  void SC0005_api_returnsServiceUnavailableWhenGeocodingCannotBeReached() {
    FORECAST.reset();
    FORECAST.geocodingReplies(200, OpenMeteoFixtures.newYork());
    FORECAST.forecastReplies(200, OpenMeteoFixtures.sevenFullDays());

    AveragesCalls.Response response = AveragesCalls.call(mockMvc, "10001", "7", null);

    assertServiceUnavailable(response);
    assertEquals(List.of(), FORECAST.requests(), "no forecast request after geocoding fails");
  }
}
