package dev.weather.api.averages;

import static org.assertj.core.api.Assertions.assertThat;

import dev.weather.api.averages.AveragesApi.Reply;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AveragesPeriodTest {

  static final OpenMeteoStub STUB = OpenMeteoStub.start();

  @Value("${local.server.port}")
  int port;

  @DynamicPropertySource
  static void openMeteo(DynamicPropertyRegistry registry) {
    registry.add("weather.open-meteo.base-url", STUB::baseUrl);
  }

  /** 09:00 UTC on 2026-12-12 is still 22:00 on 2026-12-11 in Pago Pago. */
  @TestConfiguration(proxyBeanMethods = false)
  static class EarlyUtcMorningClock {

    @Bean
    @Primary
    Clock fixedTestClock() {
      return Clock.fixed(Instant.parse("2026-12-12T09:00:00Z"), ZoneOffset.UTC);
    }
  }

  @BeforeEach
  void resetStub() {
    STUB.reset();
  }

  @Test
  void takesTodayFromThePagoPagoCalendar() {
    STUB.respond(200, OpenMeteoStub.daily(
        List.of("2026-12-04", "2026-12-05", "2026-12-06", "2026-12-07", "2026-12-08",
            "2026-12-09", "2026-12-10"),
        List.of(40.0, 42.5, 45.1, 50.3, 48.2, 44.4, 46.0),
        List.of(0.0, 0.12, 0.35, 0.0, 0.05, 0.2, 0.01),
        List.of(5.7, 7.6, 10.2, 3.3, 8.8, 6.1, 9.0),
        List.of(73.0, 78.0, 65.0, 80.0, 59.0, 70.0, 68.0)));

    Reply reply = AveragesApi.get(port, "zip=10001&days=7");

    assertThat(reply.status()).isEqualTo(200);
    assertThat(reply.json().path("startDate").asString()).isEqualTo("2026-12-04");
    assertThat(reply.json().path("endDate").asString()).isEqualTo("2026-12-10");
    assertThat(STUB.received()).hasSize(1);
    assertThat(STUB.received().get(0).params())
        .containsEntry("start_date", "2026-12-04")
        .containsEntry("end_date", "2026-12-10");
  }
}
