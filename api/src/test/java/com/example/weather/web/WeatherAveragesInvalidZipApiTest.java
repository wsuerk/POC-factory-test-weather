package com.example.weather.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.servlet.ResultActions;

class WeatherAveragesInvalidZipApiTest extends WeatherAveragesApiTestSupport {

	@BeforeEach
	void stubAWorkingSource() {
		// Even with a working source, an invalid zip must be rejected without calling it.
		GEOCODING.respondWith(200, OpenMeteoFixtures.geocodingResult());
		FORECAST.respondWith(request -> new OpenMeteoStub.StubResponse(200,
			OpenMeteoFixtures.Readings.allNull(firstDayOf(7), 7).toJson(request)));
	}

	@ParameterizedTest
	@ValueSource(strings = {"1234", "ABCDE", "123456", "", " 10001", "10001 ", "1000A", "10001-1234", "١٢٣٤٥"})
	void SC0052_api_rejectsAZipThatIsNotFiveAsciiDigitsWithoutCallingOpenMeteo(String zip) throws Exception {
		ResultActions result = mockMvc.perform(get(ENDPOINT).param("zip", zip).param("days", "7"));

		result.andExpect(status().isBadRequest());
		expectError(result, "invalid_zip", "zip", "invalid");
		assertOpenMeteoNotCalled();
	}

	@Test
	void SC0052_api_rejectsAMissingZipWithoutCallingOpenMeteo() throws Exception {
		ResultActions result = mockMvc.perform(get(ENDPOINT).param("days", "7"));

		result.andExpect(status().isBadRequest());
		expectError(result, "invalid_zip", "zip", "invalid");
		assertOpenMeteoNotCalled();
	}

	@Test
	void SC0052_api_rejectsAnInvalidZipEvenWithMetricUnits() throws Exception {
		ResultActions result = mockMvc.perform(get(ENDPOINT).param("zip", "ABCDE").param("days", "30").param("units", "metric"));

		result.andExpect(status().isBadRequest());
		expectError(result, "invalid_zip", "zip", "invalid");
		assertOpenMeteoNotCalled();
	}
}
