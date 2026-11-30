package com.example.weather.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

class WeatherAveragesNoDataApiTest extends WeatherAveragesApiTestSupport {

	private static void expectNoData(ResultActions result) throws Exception {
		result.andExpect(status().isNotFound());
		expectError(result, "no_data", "data", "different location");
	}

	@Test
	void SC0053_api_returnsNoDataWhenGeocodingFindsNoUsLocation() throws Exception {
		GEOCODING.respondWith(200, OpenMeteoFixtures.geocodingNoResults());
		FORECAST.respondWith(request -> new OpenMeteoStub.StubResponse(200,
			OpenMeteoFixtures.Readings.allNull(firstDayOf(7), 7).toJson(request)));

		expectNoData(mockMvc.perform(get(ENDPOINT).param("zip", "00000").param("days", "7")));
	}

	@Test
	void SC0053_api_returnsNoDataWhenGeocodingReturnsAnEmptyResultList() throws Exception {
		GEOCODING.respondWith(200, OpenMeteoFixtures.geocodingEmptyResults());
		FORECAST.respondWith(request -> new OpenMeteoStub.StubResponse(200,
			OpenMeteoFixtures.Readings.allNull(firstDayOf(7), 7).toJson(request)));

		expectNoData(mockMvc.perform(get(ENDPOINT).param("zip", "00000").param("days", "7")));
	}

	@Test
	void SC0053_api_returnsNoDataWhenOpenMeteoReturnsEmptyReadings() throws Exception {
		stubLocationWithReadings(OpenMeteoFixtures.Readings.empty(firstDayOf(7)));

		expectNoData(mockMvc.perform(get(ENDPOINT).param("zip", ZIP).param("days", "7")));
	}

	@Test
	void SC0053_api_returnsNoDataWhenEveryReadingIsNull() throws Exception {
		stubLocationWithReadings(OpenMeteoFixtures.Readings.allNull(firstDayOf(7), 7));

		expectNoData(mockMvc.perform(get(ENDPOINT).param("zip", ZIP).param("days", "7")));
	}

	@Test
	void SC0053_api_returnsNoDataForMetricRequestsToo() throws Exception {
		stubLocationWithReadings(OpenMeteoFixtures.Readings.allNull(firstDayOf(30), 30));

		expectNoData(mockMvc.perform(get(ENDPOINT).param("zip", ZIP).param("days", "30").param("units", "metric")));
	}
}
