package dev.weather.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Starts the Weather API. */
@SpringBootApplication
public class WeatherApiApplication {

  /**
   * Runs the application.
   *
   * @param args command-line arguments
   */
  public static void main(String[] args) {
    SpringApplication.run(WeatherApiApplication.class, args);
  }
}
