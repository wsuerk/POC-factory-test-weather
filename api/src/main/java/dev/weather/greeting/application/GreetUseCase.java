package dev.weather.greeting.application;

import dev.weather.greeting.domain.Greeting;
import org.springframework.stereotype.Service;

/** Use case: greet one name. */
@Service
public class GreetUseCase {

    private final GreetingTemplatePort templates;

    public GreetUseCase(GreetingTemplatePort templates) {
        this.templates = templates;
    }

    public Greeting greet(String name) {
        return Greeting.forName(templates.template(), name);
    }
}
