package dev.weather.api.averages;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/** Fixes "now" at 2026-12-11T22:00Z, which is 11:00 on 2026-12-11 in Pago Pago. */
@TestConfiguration(proxyBeanMethods = false)
class FixedClockConfig {

  static final Instant NOW = Instant.parse("2026-12-11T22:00:00Z");

  @Bean
  @Primary
  Clock fixedTestClock() {
    return Clock.fixed(NOW, ZoneOffset.UTC);
  }
}
