package com.example.weather.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

class WeatherAveragesImperialApiTest extends WeatherAveragesApiTestSupport {

	/**
	 * Seven days. Means: temperature 289/7 = 41.29 -> 41.3, humidity 449/7 = 64.14 -> 64.1, wind 68/7 = 9.71 -> 9.7,
	 * rainfall (daily totals) 0.60/7 = 0.0857 -> 0.09 in. A mean of the hourly rainfall would give 0.00.
	 */
	private static OpenMeteoFixtures.Readings sevenDays() {
		return new OpenMeteoFixtures.Readings(firstDayOf(7),
			new Double[] {40.0, 42.0, 41.0, 39.0, 43.0, 44.0, 40.0},
			new Double[] {60.0, 62.0, 64.0, 66.0, 68.0, 70.0, 59.0},
			new Double[] {8.0, 10.0, 9.0, 12.0, 11.0, 9.0, 9.0},
			new Double[] {0.0, 0.24, 0.0, 0.12, 0.0, 0.0, 0.24});
	}

	private static void expectSevenDayImperialAverages(ResultActions result) throws Exception {
		result.andExpect(status().isOk())
			.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
			.andExpect(jsonPath("$.zip").value(ZIP))
			.andExpect(jsonPath("$.days").value(7))
			.andExpect(jsonPath("$.startDate").value(firstDayOf(7).toString()))
			.andExpect(jsonPath("$.endDate").value(yesterday().toString()))
			.andExpect(jsonPath("$.units").value("imperial"));
		expectAverage(result, "temperature", 41.3, "°F");
		expectAverage(result, "rainfall", 0.09, "in");
		expectAverage(result, "wind", 9.7, "mph");
		expectAverage(result, "humidity", 64.1, "%");
	}

	@Test
	void SC0050_api_returnsImperialAveragesForTheSevenDaysEndingYesterdayWhenNoUnitsAreGiven() throws Exception {
		stubLocationWithReadings(sevenDays());

		ResultActions result = mockMvc.perform(get(ENDPOINT).param("zip", ZIP).param("days", "7"));

		expectSevenDayImperialAverages(result);
	}

	@Test
	void SC0050_api_asksOpenMeteoForFahrenheitInchesAndMphOverTheSevenFullDaysEndingYesterday() throws Exception {
		stubLocationWithReadings(sevenDays());

		mockMvc.perform(get(ENDPOINT).param("zip", ZIP).param("days", "7")).andExpect(status().isOk());

		OpenMeteoStub.RecordedRequest readings = onlyRequest(FORECAST);
		assertReadingsRequestedFor(readings, 7);
		assertThat(readings.param("temperature_unit")).as("temperature_unit").isEqualTo("fahrenheit");
		assertThat(readings.param("precipitation_unit")).as("precipitation_unit").isEqualTo("inch");
		assertThat(readings.param("wind_speed_unit")).as("wind_speed_unit").isEqualTo("mph");
	}

	@Test
	void SC0050_api_resolvesTheZipThroughUsOnlyGeocodingAndFetchesReadingsForThoseCoordinates() throws Exception {
		stubLocationWithReadings(sevenDays());

		mockMvc.perform(get(ENDPOINT).param("zip", ZIP).param("days", "7")).andExpect(status().isOk());

		assertGeocodedUsZip(onlyRequest(GEOCODING), ZIP);
		assertReadingsRequestedFor(onlyRequest(FORECAST), 7);
	}

	@Test
	void SC0050_api_treatsExplicitImperialUnitsLikeTheDefault() throws Exception {
		stubLocationWithReadings(sevenDays());

		ResultActions result = mockMvc.perform(get(ENDPOINT).param("zip", ZIP).param("days", "7").param("units", "imperial"));

		expectSevenDayImperialAverages(result);
		OpenMeteoStub.RecordedRequest readings = onlyRequest(FORECAST);
		assertThat(readings.param("temperature_unit")).isEqualTo("fahrenheit");
		assertThat(readings.param("precipitation_unit")).isEqualTo("inch");
		assertThat(readings.param("wind_speed_unit")).isEqualTo("mph");
	}

	/**
	 * One day of each measure is null. Means of the rest: temperature 248/6 = 41.33 -> 41.3, humidity 388/6 = 64.67
	 * -> 64.7, wind 56/6 = 9.33 -> 9.3, rainfall 0.60/6 = 0.10 in. Counting nulls as zero would give 35.4, 55.4, 8.0
	 * and 0.09.
	 */
	@Test
	void SC0050_api_leavesNullReadingsOutOfEachAverage() throws Exception {
		stubLocationWithReadings(new OpenMeteoFixtures.Readings(firstDayOf(7),
			new Double[] {40.0, 42.0, null, 39.0, 43.0, 44.0, 40.0},
			new Double[] {61.0, null, 64.0, 66.0, 68.0, 70.0, 59.0},
			new Double[] {8.0, 10.0, 9.0, null, 11.0, 9.0, 9.0},
			new Double[] {0.0, 0.24, 0.12, 0.0, null, 0.0, 0.24}));

		ResultActions result = mockMvc.perform(get(ENDPOINT).param("zip", ZIP).param("days", "7"));

		result.andExpect(status().isOk());
		expectAverage(result, "temperature", 41.3, "°F");
		expectAverage(result, "humidity", 64.7, "%");
		expectAverage(result, "wind", 9.3, "mph");
		expectAverage(result, "rainfall", 0.10, "in");
	}

	/**
	 * Rainfall falls on one day only: 0.5 in over seven days = 0.0714 -> 0.07 in (two decimals for inches). One
	 * decimal would give 0.1; a mean of hourly readings would give 0.00.
	 */
	@Test
	void SC0050_api_averagesRainfallOverDailyTotalsAndRoundsInchesToTwoDecimals() throws Exception {
		stubLocationWithReadings(new OpenMeteoFixtures.Readings(firstDayOf(7),
			new Double[] {50.0, 50.0, 50.0, 50.0, 50.0, 50.0, 51.0},
			new Double[] {70.0, 70.0, 70.0, 70.0, 70.0, 70.0, 71.0},
			new Double[] {5.0, 5.0, 5.0, 5.0, 5.0, 5.0, 6.0},
			new Double[] {0.5, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0}));

		ResultActions result = mockMvc.perform(get(ENDPOINT).param("zip", ZIP).param("days", "7"));

		result.andExpect(status().isOk());
		expectAverage(result, "rainfall", 0.07, "in");
		expectAverage(result, "temperature", 50.1, "°F");
		expectAverage(result, "humidity", 70.1, "%");
		expectAverage(result, "wind", 5.1, "mph");
	}

	@Test
	void SC0050_api_fetchesFreshReadingsFromOpenMeteoForEveryRequest() throws Exception {
		stubLocationWithReadings(sevenDays());

		expectSevenDayImperialAverages(mockMvc.perform(get(ENDPOINT).param("zip", ZIP).param("days", "7")));
		expectSevenDayImperialAverages(mockMvc.perform(get(ENDPOINT).param("zip", ZIP).param("days", "7")));

		assertThat(GEOCODING.requests()).as("geocoding requests").hasSize(2);
		assertThat(FORECAST.requests()).as("readings requests").hasSize(2);
	}
}
