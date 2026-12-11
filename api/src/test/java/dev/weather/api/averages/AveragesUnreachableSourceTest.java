package dev.weather.api.averages;

import static org.assertj.core.api.Assertions.assertThat;

import dev.weather.api.averages.AveragesApi.Reply;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(FixedClockConfig.class)
class AveragesUnreachableSourceTest {

  static final String CLOSED_BASE_URL = "http://127.0.0.1:" + closedPort();

  @Value("${local.server.port}")
  int port;

  @DynamicPropertySource
  static void openMeteo(DynamicPropertyRegistry registry) {
    registry.add("weather.open-meteo.base-url", () -> CLOSED_BASE_URL);
  }

  private static int closedPort() {
    try (ServerSocket socket = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
      return socket.getLocalPort();
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  @Test
  void returnsSourceUnavailableWhenTheSourceCannotBeReached() {
    Reply reply = AveragesApi.get(port, "zip=10001&days=7");

    AveragesSourceUnavailableTest.assertSourceUnavailable(reply, CLOSED_BASE_URL);
    assertThat(reply.json().path("message").asString("")).doesNotContain("Connection refused");
  }
}
