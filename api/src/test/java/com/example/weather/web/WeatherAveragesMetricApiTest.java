package com.example.weather.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

class WeatherAveragesMetricApiTest extends WeatherAveragesApiTestSupport {

	/**
	 * Thirty days. Temperature 3 + (i % 7): sum 175 -> 5.83 -> 5.8 °C. Humidity 50 + 5 * (i % 4): sum 1715 -> 57.17
	 * -> 57.2 %. Wind 10 + (i % 8): sum 399 -> 13.3 km/h. Rainfall 4.8 mm on every fourth day (8 days): 38.4 / 30 =
	 * 1.28 -> 1.3 mm.
	 */
	private static OpenMeteoFixtures.Readings thirtyDays() {
		Double[] temperature = new Double[30];
		Double[] humidity = new Double[30];
		Double[] wind = new Double[30];
		Double[] rainfall = new Double[30];
		for (int i = 0; i < 30; i++) {
			temperature[i] = 3.0 + (i % 7);
			humidity[i] = 50.0 + 5.0 * (i % 4);
			wind[i] = 10.0 + (i % 8);
			rainfall[i] = i % 4 == 0 ? 4.8 : 0.0;
		}
		return new OpenMeteoFixtures.Readings(firstDayOf(30), temperature, humidity, wind, rainfall);
	}

	@Test
	void SC0051_api_returnsMetricAveragesForTheThirtyDaysEndingYesterday() throws Exception {
		stubLocationWithReadings(thirtyDays());

		ResultActions result = mockMvc.perform(get(ENDPOINT).param("zip", ZIP).param("days", "30").param("units", "metric"));

		result.andExpect(status().isOk())
			.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
			.andExpect(jsonPath("$.zip").value(ZIP))
			.andExpect(jsonPath("$.days").value(30))
			.andExpect(jsonPath("$.startDate").value(firstDayOf(30).toString()))
			.andExpect(jsonPath("$.endDate").value(yesterday().toString()))
			.andExpect(jsonPath("$.units").value("metric"));
		expectAverage(result, "temperature", 5.8, "°C");
		expectAverage(result, "rainfall", 1.3, "mm");
		expectAverage(result, "wind", 13.3, "km/h");
		expectAverage(result, "humidity", 57.2, "%");
	}

	@Test
	void SC0051_api_asksOpenMeteoForCelsiusMillimetresAndKmhOverTheThirtyFullDaysEndingYesterday() throws Exception {
		stubLocationWithReadings(thirtyDays());

		mockMvc.perform(get(ENDPOINT).param("zip", ZIP).param("days", "30").param("units", "metric"))
			.andExpect(status().isOk());

		OpenMeteoStub.RecordedRequest readings = onlyRequest(FORECAST);
		assertReadingsRequestedFor(readings, 30);
		// Open-Meteo's defaults are Celsius, millimetres and km/h, so the parameters may be left out.
		assertThat(readings.param("temperature_unit")).as("temperature_unit").isIn(null, "celsius");
		assertThat(readings.param("precipitation_unit")).as("precipitation_unit").isIn(null, "mm");
		assertThat(readings.param("wind_speed_unit")).as("wind_speed_unit").isIn(null, "kmh");
	}

	@Test
	void SC0051_api_resolvesTheZipThroughUsOnlyGeocodingForMetricRequests() throws Exception {
		stubLocationWithReadings(thirtyDays());

		mockMvc.perform(get(ENDPOINT).param("zip", "94103").param("days", "30").param("units", "metric"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.zip").value("94103"));

		assertGeocodedUsZip(onlyRequest(GEOCODING), "94103");
		assertReadingsRequestedFor(onlyRequest(FORECAST), 30);
	}
}
