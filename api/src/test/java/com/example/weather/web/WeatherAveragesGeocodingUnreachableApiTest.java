package com.example.weather.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/** Open-Meteo's geocoding service can't be reached: its base URL points at a local port nobody listens on. */
@SpringBootTest
class WeatherAveragesGeocodingUnreachableApiTest {

	static final String GEOCODING_URL = OpenMeteoStub.closedPortBaseUrl();
	static final OpenMeteoStub FORECAST = OpenMeteoStub.start();

	@DynamicPropertySource
	static void openMeteoBaseUrls(DynamicPropertyRegistry registry) {
		registry.add("weather.open-meteo.geocoding-base-url", () -> GEOCODING_URL);
		registry.add("weather.open-meteo.forecast-base-url", FORECAST::baseUrl);
	}

	@Autowired
	private WebApplicationContext context;

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
		FORECAST.reset();
		FORECAST.respondWith(request -> new OpenMeteoStub.StubResponse(200,
			OpenMeteoFixtures.Readings.allNull(WeatherAveragesApiTestSupport.firstDayOf(7), 7).toJson(request)));
	}

	@Test
	void SC0054_api_returnsSourceUnavailableWhenGeocodingCannotBeReached() throws Exception {
		ResultActions result = mockMvc.perform(get(WeatherAveragesApiTestSupport.ENDPOINT)
			.param("zip", "10001").param("days", "7"));

		result.andExpect(status().isServiceUnavailable());
		WeatherAveragesApiTestSupport.expectError(result, "source_unavailable", "unavailable");
	}
}
