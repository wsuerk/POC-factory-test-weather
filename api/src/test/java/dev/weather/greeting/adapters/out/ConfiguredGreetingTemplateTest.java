package dev.weather.greeting.adapters.out;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ConfiguredGreetingTemplateTest {

    @Test
    void returnsTheConfiguredTemplate() {
        assertThat(new ConfiguredGreetingTemplate("Hey %s").template()).isEqualTo("Hey %s");
    }
}
