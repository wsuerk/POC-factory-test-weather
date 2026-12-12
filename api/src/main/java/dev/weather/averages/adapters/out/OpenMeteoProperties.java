package dev.weather.averages.adapters.out;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Where Open-Meteo is and how long to wait for it.
 *
 * @param baseUrl the service's base URL, without the {@code /v1/forecast} path
 * @param timeout used as both the connect and the read timeout
 */
@ConfigurationProperties("open-meteo")
public record OpenMeteoProperties(String baseUrl, Duration timeout) {
}
