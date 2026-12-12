package dev.weather.greeting.adapters.in;

import static org.assertj.core.api.Assertions.assertThat;

import dev.weather.greeting.application.GreetUseCase;
import org.junit.jupiter.api.Test;

class GreetingControllerTest {

    @Test
    void returnsTheUseCasesGreeting() {
        GreetingController controller = new GreetingController(new GreetUseCase(() -> "Hello, %s!"));

        assertThat(controller.greeting("Ada").message()).isEqualTo("Hello, Ada!");
    }
}
