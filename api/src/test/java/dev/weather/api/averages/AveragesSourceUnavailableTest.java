package dev.weather.api.averages;

import static org.assertj.core.api.Assertions.assertThat;

import dev.weather.api.averages.AveragesApi.Reply;
import java.time.Duration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = "weather.open-meteo.timeout=1s")
@Import(FixedClockConfig.class)
class AveragesSourceUnavailableTest {

  static final OpenMeteoStub STUB = OpenMeteoStub.start();

  @Value("${local.server.port}")
  int port;

  @DynamicPropertySource
  static void openMeteo(DynamicPropertyRegistry registry) {
    registry.add("weather.open-meteo.base-url", STUB::baseUrl);
  }

  @BeforeEach
  void resetStub() {
    STUB.reset();
  }

  @AfterEach
  void releaseHeldRequests() {
    STUB.reset();
  }

  /** Checks the 503 source-unavailable answer, with plain words and no averages. */
  static void assertSourceUnavailable(Reply reply, String upstreamBaseUrl) {
    assertThat(reply.status()).isEqualTo(503);
    assertThat(reply.json().path("error").asString()).isEqualTo("source-unavailable");
    String message = reply.json().path("message").asString("");
    assertThat(message).isNotBlank();
    assertThat(message).doesNotContainIgnoringCase("exception");
    assertThat(message).doesNotContain("java.", "dev.weather", "\tat ", "127.0.0.1",
        upstreamBaseUrl);
    assertThat(reply.json().has("averages")).isFalse();
  }

  @Test
  void returnsSourceUnavailableWhenTheSourceDoesNotAnswerInTime() {
    STUB.hang();
    long started = System.nanoTime();

    Reply reply = AveragesApi.get(port, "zip=10001&days=7");

    Duration took = Duration.ofNanos(System.nanoTime() - started);
    assertSourceUnavailable(reply, STUB.baseUrl());
    assertThat(took).isLessThan(Duration.ofSeconds(6));
    assertThat(STUB.received()).hasSize(1);
  }

  @Test
  void returnsSourceUnavailableWhenTheSourceAnswersWithServerError() {
    STUB.respond(500, "{\"error\":true,\"reason\":\"Internal error\"}");

    assertSourceUnavailable(AveragesApi.get(port, "zip=10001&days=7"), STUB.baseUrl());
    assertThat(STUB.received()).hasSize(1);
  }

  @Test
  void returnsSourceUnavailableWhenTheSourceRejectsTheRequest() {
    STUB.respond(400, "{\"error\":true,\"reason\":\"Cannot initialize WeatherVariable\"}");

    assertSourceUnavailable(AveragesApi.get(port, "zip=10001&days=7"), STUB.baseUrl());
  }

  @Test
  void returnsSourceUnavailableWhenTheSourceSendsSomethingOtherThanJson() {
    STUB.respond(200, "<html><body>Service temporarily down</body></html>");

    assertSourceUnavailable(AveragesApi.get(port, "zip=10001&days=7"), STUB.baseUrl());
  }
}
