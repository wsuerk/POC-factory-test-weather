package com.example.weather.source;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.net.http.HttpClient;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

// Fetches locations and readings from Open-Meteo. Nothing is kept between calls.
@Component
public class OpenMeteoClient {

	static final String HOURLY = "temperature_2m,relative_humidity_2m,wind_speed_10m";
	static final String DAILY = "precipitation_sum";

	private final RestClient geocoding;
	private final RestClient forecast;

	public OpenMeteoClient(@Value("${weather.open-meteo.geocoding-base-url}") String geocodingBaseUrl,
		@Value("${weather.open-meteo.forecast-base-url}") String forecastBaseUrl) {
		HttpClient httpClient = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1)
			.connectTimeout(Duration.ofSeconds(5)).build();
		JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
		requestFactory.setReadTimeout(Duration.ofSeconds(10));
		this.geocoding = RestClient.builder().baseUrl(geocodingBaseUrl).requestFactory(requestFactory).build();
		this.forecast = RestClient.builder().baseUrl(forecastBaseUrl).requestFactory(requestFactory).build();
	}

	// Resolves a US zip code to a location, or empty when Open-Meteo finds no US place for it.
	public Optional<Location> locate(String zip) {
		GeocodingResponse response = call(() -> geocoding.get()
			.uri(uri -> uri.path("/v1/search")
				.queryParam("name", zip)
				.queryParam("countryCode", "US")
				.queryParam("count", 1)
				.queryParam("format", "json")
				.build())
			.retrieve()
			.body(GeocodingResponse.class));
		if (response == null || response.results() == null) {
			return Optional.empty();
		}
		return response.results().stream()
			.filter(result -> result.latitude() != null && result.longitude() != null)
			.findFirst()
			.map(result -> new Location(result.latitude(), result.longitude(), result.timezone()));
	}

	// Fetches the readings for a location from the first to the last day, both included.
	public Readings readings(Location location, LocalDate firstDay, LocalDate lastDay, UnitSystem units) {
		ForecastResponse response = call(() -> forecast.get()
			.uri(uri -> uri.path("/v1/forecast")
				.queryParam("latitude", location.latitude())
				.queryParam("longitude", location.longitude())
				.queryParam("start_date", firstDay)
				.queryParam("end_date", lastDay)
				.queryParam("hourly", HOURLY)
				.queryParam("daily", DAILY)
				.queryParam("temperature_unit", units.temperatureParam())
				.queryParam("precipitation_unit", units.precipitationParam())
				.queryParam("wind_speed_unit", units.windParam())
				.queryParam("timezone", location.zone().getId())
				.build())
			.retrieve()
			.body(ForecastResponse.class));
		Hourly hourly = response == null || response.hourly() == null ? Hourly.EMPTY : response.hourly();
		Daily daily = response == null || response.daily() == null ? Daily.EMPTY : response.daily();
		return new Readings(orEmpty(hourly.temperature()), orEmpty(hourly.humidity()), orEmpty(hourly.wind()),
			orEmpty(daily.rainfall()));
	}

	private static <T> T call(Supplier<T> call) {
		try {
			return call.get();
		} catch (RestClientException e) {
			throw new SourceUnavailableException(e);
		}
	}

	private static List<Double> orEmpty(List<Double> values) {
		return values == null ? List.of() : values;
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	record GeocodingResponse(List<GeocodingResult> results) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	record GeocodingResult(Double latitude, Double longitude, String timezone) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	record ForecastResponse(Hourly hourly, Daily daily) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	record Hourly(@JsonProperty("temperature_2m") List<Double> temperature,
		@JsonProperty("relative_humidity_2m") List<Double> humidity,
		@JsonProperty("wind_speed_10m") List<Double> wind) {

		static final Hourly EMPTY = new Hourly(null, null, null);
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	record Daily(@JsonProperty("precipitation_sum") List<Double> rainfall) {

		static final Daily EMPTY = new Daily(null);
	}
}
