package dev.weather.greeting.adapters.out;

import dev.weather.greeting.application.GreetingTemplatePort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Outbound adapter: reads the greeting template from the app's settings. */
@Component
public class ConfiguredGreetingTemplate implements GreetingTemplatePort {

    private final String template;

    public ConfiguredGreetingTemplate(@Value("${greeting.template:Hello, %s!}") String template) {
        this.template = template;
    }

    @Override
    public String template() {
        return template;
    }
}
