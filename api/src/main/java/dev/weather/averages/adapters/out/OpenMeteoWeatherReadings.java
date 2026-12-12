package dev.weather.averages.adapters.out;

import dev.weather.averages.application.WeatherReadingsPort;
import dev.weather.averages.domain.Location;
import dev.weather.averages.domain.Units;
import dev.weather.averages.domain.WeatherReadings;
import dev.weather.averages.domain.WeatherSourceUnavailableException;
import java.net.http.HttpClient;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.ZoneId;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Outbound adapter: fetches daily readings from Open-Meteo's {@code /v1/forecast} on every call, with no caching.
 * Connection failures, timeouts, error replies and unreadable bodies all become
 * {@link WeatherSourceUnavailableException}.
 */
@Component
public class OpenMeteoWeatherReadings implements WeatherReadingsPort {

    static final String DAILY = "temperature_2m_mean,precipitation_sum,wind_speed_10m_mean,relative_humidity_2m_mean";

    private final RestClient restClient;

    public OpenMeteoWeatherReadings(OpenMeteoProperties properties) {
        HttpClient httpClient = HttpClient.newBuilder().connectTimeout(properties.timeout()).build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.timeout());
        this.restClient = RestClient.builder()
                .baseUrl(properties.baseUrl())
                .requestFactory(requestFactory)
                .build();
    }

    @Override
    public WeatherReadings fetch(Location location, LocalDate from, LocalDate to, Units units) {
        try {
            OpenMeteoForecast forecast = restClient.get()
                    .uri(uri -> uri.path("/v1/forecast")
                            .queryParam("latitude", location.latitude())
                            .queryParam("longitude", location.longitude())
                            .queryParam("daily", DAILY)
                            .queryParam("timezone", "auto")
                            .queryParam("start_date", from)
                            .queryParam("end_date", to)
                            .queryParam("temperature_unit", units == Units.METRIC ? "celsius" : "fahrenheit")
                            .queryParam("wind_speed_unit", units == Units.METRIC ? "kmh" : "mph")
                            .queryParam("precipitation_unit", units == Units.METRIC ? "mm" : "inch")
                            .build())
                    .retrieve()
                    .body(OpenMeteoForecast.class);
            return toReadings(forecast);
        } catch (RestClientException | DateTimeException e) {
            throw new WeatherSourceUnavailableException(e);
        }
    }

    private static WeatherReadings toReadings(OpenMeteoForecast forecast) {
        if (forecast == null || forecast.timezone() == null) {
            throw new WeatherSourceUnavailableException(new IllegalStateException("Open-Meteo gave no time zone"));
        }
        return new WeatherReadings(ZoneId.of(forecast.timezone()), forecast.readings());
    }
}
