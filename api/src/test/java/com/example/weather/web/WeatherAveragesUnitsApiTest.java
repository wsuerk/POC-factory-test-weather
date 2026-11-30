package com.example.weather.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.servlet.ResultActions;

class WeatherAveragesUnitsApiTest extends WeatherAveragesApiTestSupport {

	@BeforeEach
	void stubAWorkingSource() {
		// Even with a working source, unrecognised units must be rejected without falling back or calling it.
		GEOCODING.respondWith(200, OpenMeteoFixtures.geocodingResult());
		FORECAST.respondWith(request -> new OpenMeteoStub.StubResponse(200,
			new OpenMeteoFixtures.Readings(firstDayOf(7),
				new Double[] {40.0, 41.0, 42.0, 43.0, 44.0, 45.0, 46.0},
				new Double[] {60.0, 61.0, 62.0, 63.0, 64.0, 65.0, 66.0},
				new Double[] {5.0, 6.0, 7.0, 8.0, 9.0, 10.0, 11.0},
				new Double[] {0.1, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0}).toJson(request)));
	}

	@ParameterizedTest
	@ValueSource(strings = {"kelvin", "Metric", "IMPERIAL", "standard", "si", "imperial ", "fahrenheit"})
	void SC0055_api_rejectsUnrecognisedUnitsWithoutFallingBackOrCallingOpenMeteo(String units) throws Exception {
		ResultActions result = mockMvc.perform(get(ENDPOINT).param("zip", ZIP).param("days", "7").param("units", units));

		result.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.units").doesNotExist());
		expectError(result, "invalid_units", "unit", "recogni");
		assertOpenMeteoNotCalled();
	}
}
