package dev.weather.greeting.domain;

/** A greeting for one name: the example feature's pure model. */
public record Greeting(String message) {

    public static Greeting forName(String template, String name) {
        if (name == null || name.isBlank()) {
            throw new InvalidNameException("name must not be blank");
        }
        return new Greeting(template.formatted(name.strip()));
    }
}
