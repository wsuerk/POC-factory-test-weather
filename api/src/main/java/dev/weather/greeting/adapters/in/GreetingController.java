package dev.weather.greeting.adapters.in;

import dev.weather.greeting.application.GreetUseCase;
import dev.weather.greeting.domain.Greeting;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Thin web adapter: maps GET /greeting to the use case. */
@RestController
public class GreetingController {

    private final GreetUseCase greetUseCase;

    public GreetingController(GreetUseCase greetUseCase) {
        this.greetUseCase = greetUseCase;
    }

    @GetMapping("/greeting")
    public Greeting greeting(@RequestParam(defaultValue = "World") String name) {
        return greetUseCase.greet(name);
    }
}
