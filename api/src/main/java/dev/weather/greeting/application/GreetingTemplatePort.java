package dev.weather.greeting.application;

/** Outbound port: where the greeting template comes from. */
public interface GreetingTemplatePort {

    String template();
}
