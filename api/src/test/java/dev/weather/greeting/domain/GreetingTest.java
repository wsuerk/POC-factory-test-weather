package dev.weather.greeting.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class GreetingTest {

    @Test
    void fillsTheTemplateWithTheStrippedName() {
        assertThat(Greeting.forName("Hi %s", "  Ada ").message()).isEqualTo("Hi Ada");
    }

    @Test
    void rejectsABlankName() {
        assertThatThrownBy(() -> Greeting.forName("Hi %s", "  "))
                .isInstanceOf(InvalidNameException.class)
                .hasMessage("name must not be blank");
    }

    @Test
    void rejectsAMissingName() {
        assertThatThrownBy(() -> Greeting.forName("Hi %s", null)).isInstanceOf(InvalidNameException.class);
    }
}
