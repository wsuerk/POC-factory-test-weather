package com.example.weather.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.servlet.ResultActions;

class WeatherAveragesSourceUnavailableApiTest extends WeatherAveragesApiTestSupport {

	private static String bodyFor(int status) {
		return status == 429 ? OpenMeteoFixtures.rateLimited() : OpenMeteoFixtures.serverError();
	}

	private static void expectSourceUnavailable(ResultActions result) throws Exception {
		result.andExpect(status().isServiceUnavailable());
		expectError(result, "source_unavailable", "unavailable");
	}

	@ParameterizedTest
	@ValueSource(ints = {500, 502, 503, 504, 429})
	void SC0054_api_returnsSourceUnavailableWhenGeocodingFails(int openMeteoStatus) throws Exception {
		GEOCODING.respondWith(openMeteoStatus, bodyFor(openMeteoStatus));
		FORECAST.respondWith(request -> new OpenMeteoStub.StubResponse(200,
			OpenMeteoFixtures.Readings.allNull(firstDayOf(7), 7).toJson(request)));

		expectSourceUnavailable(mockMvc.perform(get(ENDPOINT).param("zip", ZIP).param("days", "7")));
	}

	@ParameterizedTest
	@ValueSource(ints = {500, 502, 503, 504, 429})
	void SC0054_api_returnsSourceUnavailableWhenTheReadingsRequestFails(int openMeteoStatus) throws Exception {
		GEOCODING.respondWith(200, OpenMeteoFixtures.geocodingResult());
		FORECAST.respondWith(openMeteoStatus, bodyFor(openMeteoStatus));

		expectSourceUnavailable(mockMvc.perform(get(ENDPOINT).param("zip", ZIP).param("days", "7")));
	}

	@ParameterizedTest
	@ValueSource(ints = {500, 429})
	void SC0054_api_returnsSourceUnavailableForMetricRequestsToo(int openMeteoStatus) throws Exception {
		GEOCODING.respondWith(200, OpenMeteoFixtures.geocodingResult());
		FORECAST.respondWith(openMeteoStatus, bodyFor(openMeteoStatus));

		expectSourceUnavailable(mockMvc.perform(get(ENDPOINT).param("zip", ZIP).param("days", "30").param("units", "metric")));
	}
}
