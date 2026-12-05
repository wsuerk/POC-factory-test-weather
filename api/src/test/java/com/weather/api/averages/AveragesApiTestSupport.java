package com.weather.api.averages;

import java.time.Clock;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Boots the app with both Open-Meteo base URLs pointing at one shared loopback stub and with the app's
 * {@link Clock} replaced by a clock each test sets. Every subclass shares one application context.
 */
@SpringBootTest
@AutoConfigureMockMvc
abstract class AveragesApiTestSupport {

  /** SC0001's "now": 2026-12-04 in New York. */
  static final Instant NEW_YORK_NOW = Instant.parse("2026-12-04T17:00:00Z");

  static final OpenMeteoStub STUB = OpenMeteoStub.start();
  static final SettableClock CLOCK = new SettableClock(NEW_YORK_NOW);

  @TestBean
  Clock clock;

  @Autowired
  MockMvc mockMvc;

  static Clock clock() {
    return CLOCK;
  }

  @DynamicPropertySource
  static void openMeteoBaseUrls(DynamicPropertyRegistry registry) {
    registry.add("open-meteo.geocoding-base-url", STUB::baseUrl);
    registry.add("open-meteo.forecast-base-url", STUB::baseUrl);
  }

  @BeforeEach
  void resetStubAndClock() {
    STUB.reset();
    CLOCK.set(NEW_YORK_NOW);
  }

  AveragesCalls.Response call(String zip, String days, String units) {
    return AveragesCalls.call(mockMvc, zip, days, units);
  }

  /** Sets up SC0001: 10001 in New York with all four readings on all seven days. */
  void stubNewYorkSevenFullDays() {
    STUB.geocodingReplies(200, OpenMeteoFixtures.newYork());
    STUB.forecastReplies(200, OpenMeteoFixtures.sevenFullDays());
  }
}
