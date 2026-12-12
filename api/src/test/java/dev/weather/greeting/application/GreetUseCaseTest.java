package dev.weather.greeting.application;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class GreetUseCaseTest {

    @Test
    void greetsWithTheTemplateFromThePort() {
        GreetUseCase useCase = new GreetUseCase(() -> "Howdy %s");

        assertThat(useCase.greet("Ada").message()).isEqualTo("Howdy Ada");
    }
}
