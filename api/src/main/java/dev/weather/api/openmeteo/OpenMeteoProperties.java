package dev.weather.api.openmeteo;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Where Open-Meteo is and how long to wait for it.
 *
 * @param baseUrl the service's base URL
 * @param timeout the connect and read timeout
 */
@ConfigurationProperties("weather.open-meteo")
public record OpenMeteoProperties(String baseUrl, Duration timeout) {
}
