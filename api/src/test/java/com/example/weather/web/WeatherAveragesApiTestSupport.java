package com.example.weather.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.closeTo;
import static org.hamcrest.Matchers.containsStringIgnoringCase;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import org.assertj.core.data.Offset;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * Runs the whole app with both Open-Meteo services (geocoding and readings) replaced by local stubs. The base URLs
 * are set through the configuration properties {@code weather.open-meteo.geocoding-base-url} and
 * {@code weather.open-meteo.forecast-base-url}.
 */
@SpringBootTest
abstract class WeatherAveragesApiTestSupport {

	static final String ENDPOINT = "/api/weather/averages";
	static final String ZIP = "10001";

	static final OpenMeteoStub GEOCODING = OpenMeteoStub.start();
	static final OpenMeteoStub FORECAST = OpenMeteoStub.start();

	@DynamicPropertySource
	static void openMeteoBaseUrls(DynamicPropertyRegistry registry) {
		registry.add("weather.open-meteo.geocoding-base-url", GEOCODING::baseUrl);
		registry.add("weather.open-meteo.forecast-base-url", FORECAST::baseUrl);
	}

	@Autowired
	private WebApplicationContext context;

	MockMvc mockMvc;

	@BeforeEach
	void setUpMockMvcAndStubs() {
		mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
		GEOCODING.reset();
		FORECAST.reset();
	}

	/** Today in UTC, the time zone of the stubbed location. */
	static LocalDate today() {
		return LocalDate.now(ZoneOffset.UTC);
	}

	/** First day of the period of {@code days} full days ending yesterday. */
	static LocalDate firstDayOf(int days) {
		return today().minusDays(days);
	}

	static LocalDate yesterday() {
		return today().minusDays(1);
	}

	/** Makes geocoding find the test location and the readings service answer with {@code readings}. */
	static void stubLocationWithReadings(OpenMeteoFixtures.Readings readings) {
		GEOCODING.respondWith(200, OpenMeteoFixtures.geocodingResult());
		FORECAST.respondWith(request -> new OpenMeteoStub.StubResponse(200, readings.toJson(request)));
	}

	static OpenMeteoStub.RecordedRequest onlyRequest(OpenMeteoStub stub) {
		List<OpenMeteoStub.RecordedRequest> requests = stub.requests();
		assertThat(requests).as("requests received by the stub").hasSize(1);
		return requests.get(0);
	}

	static void assertOpenMeteoNotCalled() {
		assertThat(GEOCODING.requests()).as("geocoding requests").isEmpty();
		assertThat(FORECAST.requests()).as("readings requests").isEmpty();
	}

	static void assertReadingsRequestedFor(OpenMeteoStub.RecordedRequest readings, int days) {
		assertThat(readings.param("start_date")).as("start_date").isEqualTo(firstDayOf(days).toString());
		assertThat(readings.param("end_date")).as("end_date").isEqualTo(yesterday().toString());
		assertThat(readings.param("latitude")).as("latitude").isNotNull();
		assertThat(Double.parseDouble(readings.param("latitude"))).as("latitude")
			.isCloseTo(OpenMeteoFixtures.LATITUDE, Offset.offset(1e-6));
		assertThat(readings.param("longitude")).as("longitude").isNotNull();
		assertThat(Double.parseDouble(readings.param("longitude"))).as("longitude")
			.isCloseTo(OpenMeteoFixtures.LONGITUDE, Offset.offset(1e-6));
	}

	static void assertGeocodedUsZip(OpenMeteoStub.RecordedRequest geocoding, String zip) {
		assertThat(geocoding.param("name")).as("geocoding name").isEqualTo(zip);
		assertThat(geocoding.param("countryCode")).as("geocoding countryCode").isEqualTo("US");
	}

	static void expectAverage(ResultActions result, String measure, double average, String unit) throws Exception {
		result.andExpect(jsonPath("$." + measure + ".average").value(closeTo(average, 1e-9)))
			.andExpect(jsonPath("$." + measure + ".unit").value(unit));
	}

	static void expectError(ResultActions result, String code, String... messageWords) throws Exception {
		result.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
			.andExpect(jsonPath("$.error").value(code))
			.andExpect(jsonPath("$.message").isString());
		for (String word : messageWords) {
			result.andExpect(jsonPath("$.message").value(containsStringIgnoringCase(word)));
		}
		expectNoAverages(result);
	}

	static void expectNoAverages(ResultActions result) throws Exception {
		result.andExpect(jsonPath("$.temperature").doesNotExist())
			.andExpect(jsonPath("$.rainfall").doesNotExist())
			.andExpect(jsonPath("$.wind").doesNotExist())
			.andExpect(jsonPath("$.humidity").doesNotExist());
	}
}
