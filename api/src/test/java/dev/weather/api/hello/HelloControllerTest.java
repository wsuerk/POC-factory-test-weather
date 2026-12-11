package dev.weather.api.hello;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class HelloControllerTest {

  @Test
  void returnsTheGreeting() {
    assertThat(new HelloController().hello()).isEqualTo("Hello from Weather");
  }
}
