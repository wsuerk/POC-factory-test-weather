package dev.weather.averages;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.offset;
import static org.hamcrest.Matchers.aMapWithSize;
import static org.hamcrest.Matchers.closeTo;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.blankOrNullString;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.weather.averages.it.DailyReadings;
import dev.weather.averages.it.DailyReadings.Reading;
import dev.weather.averages.it.FixedClockConfig;
import dev.weather.averages.it.OpenMeteoStub;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.test.web.servlet.ResultActions;

/**
 * {@code GET /averages} end to end, with Open-Meteo replaced by a local stub and the clock fixed at
 * {@link FixedClockConfig#NOW}: 2026-12-12 in UTC, still 2026-12-11 in New York (zip 10001).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(FixedClockConfig.class)
class AveragesApiIT {

    private static final OpenMeteoStub STUB = OpenMeteoStub.start();

    private static final String NEW_YORK = "America/New_York";
    private static final LocalDate NEW_YORK_TODAY = LocalDate.parse("2026-12-11");
    private static final LocalDate NEW_YORK_YESTERDAY = NEW_YORK_TODAY.minusDays(1);
    private static final LocalDate STUB_FIRST_DATE = LocalDate.parse("2026-10-20");
    private static final LocalDate STUB_LAST_DATE = LocalDate.parse("2026-12-14");

    private static final String ZIP_FORMAT_MESSAGE = "Zip code must be a 5-digit US zip code.";
    private static final String ZIP_UNKNOWN_MESSAGE = "Zip code is not a known US zip code.";
    private static final String DAYS_MESSAGE = "Days must be a whole number from 1 to 30.";
    private static final String UNITS_MESSAGE = "Units must be imperial or metric.";
    private static final String ATTRIBUTION_TEXT = "Weather data by Open-Meteo.com, licensed under CC BY 4.0.";
    private static final String ATTRIBUTION_URL = "https://open-meteo.com/";
    private static final String NO_DATA_MESSAGE = "No weather data is available for this location.";
    private static final String SOURCE_UNAVAILABLE_MESSAGE = "Weather data can't be fetched right now. Please try again later.";
    private static final double PRECISION = 1e-9;

    @Autowired
    private MockMvc mockMvc;

    @DynamicPropertySource
    static void openMeteo(DynamicPropertyRegistry registry) {
        registry.add("open-meteo.base-url", STUB::baseUrl);
        registry.add("open-meteo.timeout", () -> "1s");
    }

    @BeforeEach
    void readingsOnEveryDay() {
        STUB.reset();
        STUB.respondWith(DailyReadings.everyDay(STUB_FIRST_DATE, STUB_LAST_DATE).toJson(NEW_YORK));
    }

    @AfterEach
    void releaseTheStub() {
        STUB.releaseHeldAnswers();
    }

    @Test
    void returnsImperialAveragesForSevenDaysEndingYesterdayByDefault() throws Exception {
        LocalDate start = NEW_YORK_YESTERDAY.minusDays(6);

        mockMvc.perform(get("/averages").param("zip", "10001").param("days", "7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.startDate").value(start.toString()))
                .andExpect(jsonPath("$.endDate").value(NEW_YORK_YESTERDAY.toString()))
                .andExpect(jsonPath("$.days").value(7))
                .andExpect(jsonPath("$.units").value("imperial"))
                .andExpect(jsonPath("$.averages.temperature.value")
                        .value(closeTo(mean(start, Reading::temperature), PRECISION), Double.class))
                .andExpect(jsonPath("$.averages.temperature.unit").value("°F"))
                .andExpect(jsonPath("$.averages.temperature.days").value(7))
                .andExpect(jsonPath("$.averages.temperature.available").value(true))
                .andExpect(jsonPath("$.averages.rainfall.value").value(closeTo(mean(start, Reading::rainfall), PRECISION), Double.class))
                .andExpect(jsonPath("$.averages.rainfall.unit").value("in"))
                .andExpect(jsonPath("$.averages.rainfall.days").value(7))
                .andExpect(jsonPath("$.averages.rainfall.available").value(true))
                .andExpect(jsonPath("$.averages.wind.value").value(closeTo(mean(start, Reading::wind), PRECISION), Double.class))
                .andExpect(jsonPath("$.averages.wind.unit").value("mph"))
                .andExpect(jsonPath("$.averages.wind.days").value(7))
                .andExpect(jsonPath("$.averages.wind.available").value(true))
                .andExpect(jsonPath("$.averages.humidity.value").value(closeTo(mean(start, Reading::humidity), PRECISION), Double.class))
                .andExpect(jsonPath("$.averages.humidity.unit").value("%"))
                .andExpect(jsonPath("$.averages.humidity.days").value(7))
                .andExpect(jsonPath("$.averages.humidity.available").value(true))
                .andExpect(jsonPath("$.missingData").value(nullValue()))
                .andExpect(jsonPath("$.attribution.text").value(ATTRIBUTION_TEXT))
                .andExpect(jsonPath("$.attribution.url").value(ATTRIBUTION_URL));
    }

    @Test
    void asksOpenMeteoForImperialUnitsInTheLocationsTimeZone() throws Exception {
        mockMvc.perform(get("/averages").param("zip", "10001").param("days", "7"))
                .andExpect(status().isOk());

        Map<String, String> query = onlyStubRequest();
        assertThat(Double.parseDouble(query.get("latitude"))).isCloseTo(40.75, offset(0.05));
        assertThat(Double.parseDouble(query.get("longitude"))).isCloseTo(-73.99, offset(0.05));
        assertThat(query.get("daily").split(",")).containsExactlyInAnyOrder(
                "temperature_2m_mean", "precipitation_sum", "wind_speed_10m_mean", "relative_humidity_2m_mean");
        assertThat(query).containsEntry("timezone", "auto")
                .containsEntry("temperature_unit", "fahrenheit")
                .containsEntry("wind_speed_unit", "mph")
                .containsEntry("precipitation_unit", "inch")
                .containsEntry("start_date", "2026-12-04")
                .containsEntry("end_date", "2026-12-13");
    }

    @Test
    void averagesOnlyTheDaysInThePeriod() throws Exception {
        Reading extreme = new Reading(999.0, 99.0, 999.0, 100.0);
        STUB.respondWith(DailyReadings.everyDay(STUB_FIRST_DATE, STUB_LAST_DATE)
                .put(NEW_YORK_TODAY, extreme)
                .put(NEW_YORK_TODAY.plusDays(1), extreme)
                .put(NEW_YORK_YESTERDAY.minusDays(7), extreme)
                .toJson(NEW_YORK));
        LocalDate start = NEW_YORK_YESTERDAY.minusDays(6);

        mockMvc.perform(get("/averages").param("zip", "10001").param("days", "7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.averages.temperature.value")
                        .value(closeTo(mean(start, Reading::temperature), PRECISION), Double.class))
                .andExpect(jsonPath("$.averages.rainfall.value").value(closeTo(mean(start, Reading::rainfall), PRECISION), Double.class))
                .andExpect(jsonPath("$.averages.wind.value").value(closeTo(mean(start, Reading::wind), PRECISION), Double.class))
                .andExpect(jsonPath("$.averages.humidity.value").value(closeTo(mean(start, Reading::humidity), PRECISION), Double.class));
    }

    @Test
    void endsThePeriodOnYesterdayInTheZipCodesTimeZoneNotUtc() throws Exception {
        // At the fixed instant it is already 2026-12-12 in UTC but still 2026-12-11 in New York.
        mockMvc.perform(get("/averages").param("zip", "10001").param("days", "7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.startDate").value("2026-12-04"))
                .andExpect(jsonPath("$.endDate").value("2026-12-10"))
                .andExpect(jsonPath("$.averages.temperature.value").value(
                        closeTo(DailyReadings.generatedMean(LocalDate.parse("2026-12-04"), LocalDate.parse("2026-12-10"),
                                Reading::temperature), PRECISION), Double.class));
    }

    @Test
    void returnsMetricAveragesForThirtyDaysEndingYesterday() throws Exception {
        LocalDate start = NEW_YORK_YESTERDAY.minusDays(29);

        mockMvc.perform(get("/averages").param("zip", "10001").param("days", "30").param("units", "metric"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.startDate").value(start.toString()))
                .andExpect(jsonPath("$.endDate").value(NEW_YORK_YESTERDAY.toString()))
                .andExpect(jsonPath("$.days").value(30))
                .andExpect(jsonPath("$.units").value("metric"))
                .andExpect(jsonPath("$.averages.temperature.value")
                        .value(closeTo(mean(start, Reading::temperature), PRECISION), Double.class))
                .andExpect(jsonPath("$.averages.temperature.unit").value("°C"))
                .andExpect(jsonPath("$.averages.temperature.days").value(30))
                .andExpect(jsonPath("$.averages.temperature.available").value(true))
                .andExpect(jsonPath("$.averages.rainfall.value").value(closeTo(mean(start, Reading::rainfall), PRECISION), Double.class))
                .andExpect(jsonPath("$.averages.rainfall.unit").value("mm"))
                .andExpect(jsonPath("$.averages.rainfall.days").value(30))
                .andExpect(jsonPath("$.averages.rainfall.available").value(true))
                .andExpect(jsonPath("$.averages.wind.value").value(closeTo(mean(start, Reading::wind), PRECISION), Double.class))
                .andExpect(jsonPath("$.averages.wind.unit").value("km/h"))
                .andExpect(jsonPath("$.averages.wind.days").value(30))
                .andExpect(jsonPath("$.averages.wind.available").value(true))
                .andExpect(jsonPath("$.averages.humidity.value").value(closeTo(mean(start, Reading::humidity), PRECISION), Double.class))
                .andExpect(jsonPath("$.averages.humidity.unit").value("%"))
                .andExpect(jsonPath("$.averages.humidity.days").value(30))
                .andExpect(jsonPath("$.averages.humidity.available").value(true))
                .andExpect(jsonPath("$.missingData").value(nullValue()))
                .andExpect(jsonPath("$.attribution.text").value(ATTRIBUTION_TEXT))
                .andExpect(jsonPath("$.attribution.url").value(ATTRIBUTION_URL));
    }

    @Test
    void asksOpenMeteoForMetricUnits() throws Exception {
        mockMvc.perform(get("/averages").param("zip", "10001").param("days", "30").param("units", "metric"))
                .andExpect(status().isOk());

        assertThat(onlyStubRequest()).containsEntry("timezone", "auto")
                .containsEntry("temperature_unit", "celsius")
                .containsEntry("wind_speed_unit", "kmh")
                .containsEntry("precipitation_unit", "mm")
                .containsEntry("start_date", "2026-11-11")
                .containsEntry("end_date", "2026-12-13");
    }

    @Test
    void acceptsUnitsInAnyCase() throws Exception {
        for (String units : List.of("METRIC", "Metric", "IMPERIAL", "Imperial")) {
            STUB.reset();
            STUB.respondWith(DailyReadings.everyDay(STUB_FIRST_DATE, STUB_LAST_DATE).toJson(NEW_YORK));
            String expected = units.toLowerCase(Locale.ROOT);

            mockMvc.perform(get("/averages").param("zip", "10001").param("days", "7").param("units", units))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.units").value(expected))
                    .andExpect(jsonPath("$.averages.temperature.unit").value(expected.equals("metric") ? "°C" : "°F"));

            assertThat(onlyStubRequest())
                    .containsEntry("temperature_unit", expected.equals("metric") ? "celsius" : "fahrenheit");
        }
    }

    @Test
    void reportsEveryInvalidFieldInOneError() throws Exception {
        expectInvalidInput(get("/averages").param("zip", "99999").param("days", "45").param("units", "kelvin"))
                .andExpect(jsonPath("$.errors", aMapWithSize(3)))
                .andExpect(jsonPath("$.errors.zip").value(ZIP_UNKNOWN_MESSAGE))
                .andExpect(jsonPath("$.errors.days").value(DAYS_MESSAGE))
                .andExpect(jsonPath("$.errors.units").value(UNITS_MESSAGE));

        assertThat(STUB.requests()).isEmpty();
    }

    @Test
    void rejectsAZipCodeThatIsNotFiveDigits() throws Exception {
        for (String zip : List.of("2134", "abcde", "12345 6789", "123456", "")) {
            expectOnlyFieldInvalid(get("/averages").param("zip", zip).param("days", "7"), "zip", ZIP_FORMAT_MESSAGE);
        }
        expectOnlyFieldInvalid(get("/averages").param("days", "7"), "zip", ZIP_FORMAT_MESSAGE);
        assertThat(STUB.requests()).isEmpty();
    }

    @Test
    void rejectsAZipCodeThatIsNotInTheTable() throws Exception {
        for (String zip : List.of("00000", "99999")) {
            expectOnlyFieldInvalid(get("/averages").param("zip", zip).param("days", "7"), "zip", ZIP_UNKNOWN_MESSAGE);
        }
        assertThat(STUB.requests()).isEmpty();
    }

    @Test
    void rejectsAMissingDaysValue() throws Exception {
        expectOnlyFieldInvalid(get("/averages").param("zip", "10001"), "days", DAYS_MESSAGE);
        assertThat(STUB.requests()).isEmpty();
    }

    @Test
    void rejectsDaysThatAreNotAWholeNumberFromOneToThirty() throws Exception {
        for (String days : List.of("0", "31", "7.5", "-1", "seven", "")) {
            expectOnlyFieldInvalid(get("/averages").param("zip", "10001").param("days", days), "days", DAYS_MESSAGE);
        }
        assertThat(STUB.requests()).isEmpty();
    }

    @Test
    void rejectsUnitsOtherThanImperialOrMetric() throws Exception {
        for (String units : List.of("kelvin", "")) {
            expectOnlyFieldInvalid(get("/averages").param("zip", "10001").param("days", "7").param("units", units),
                    "units", UNITS_MESSAGE);
        }
        assertThat(STUB.requests()).isEmpty();
    }

    @Test
    void acceptsAZipCodeWithSpacesAroundIt() throws Exception {
        mockMvc.perform(get("/averages").param("zip", " 10001 ").param("days", "7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.days").value(7));
    }

    @Test
    void acceptsAZipPlusFourCode() throws Exception {
        mockMvc.perform(get("/averages").param("zip", "10001-1234").param("days", "7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.days").value(7));
    }

    @Test
    void acceptsOneAndThirtyDays() throws Exception {
        mockMvc.perform(get("/averages").param("zip", "10001").param("days", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.startDate").value(NEW_YORK_YESTERDAY.toString()))
                .andExpect(jsonPath("$.endDate").value(NEW_YORK_YESTERDAY.toString()))
                .andExpect(jsonPath("$.days").value(1))
                .andExpect(jsonPath("$.averages.temperature.days").value(1));

        mockMvc.perform(get("/averages").param("zip", "10001").param("days", "30"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.days").value(30))
                .andExpect(jsonPath("$.averages.temperature.days").value(30));
    }

    @Test
    void reportsNoWeatherDataWhenNoMeasurementHasAnyReading() throws Exception {
        STUB.respondWith(DailyReadings.noReadings(STUB_FIRST_DATE, STUB_LAST_DATE).toJson(NEW_YORK));

        mockMvc.perform(get("/averages").param("zip", "10001").param("days", "7"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("No weather data"))
                .andExpect(jsonPath("$.detail").value(NO_DATA_MESSAGE))
                .andExpect(jsonPath("$.errors").doesNotExist())
                .andExpect(jsonPath("$.averages").doesNotExist())
                .andExpect(jsonPath("$.startDate").doesNotExist())
                .andExpect(jsonPath("$.endDate").doesNotExist())
                .andExpect(jsonPath("$.attribution").doesNotExist());
    }

    @Test
    void reportsMeasurementsWithoutReadingsAsUnavailableWhenAnotherHasReadings() throws Exception {
        STUB.respondWith(DailyReadings.temperatureOnly(STUB_FIRST_DATE, STUB_LAST_DATE).toJson(NEW_YORK));
        LocalDate start = NEW_YORK_YESTERDAY.minusDays(6);

        mockMvc.perform(get("/averages").param("zip", "10001").param("days", "7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.averages.temperature.available").value(true))
                .andExpect(jsonPath("$.averages.temperature.days").value(7))
                .andExpect(jsonPath("$.averages.temperature.value")
                        .value(closeTo(mean(start, Reading::temperature), PRECISION), Double.class))
                .andExpect(jsonPath("$.averages.rainfall.available").value(false))
                .andExpect(jsonPath("$.averages.rainfall.value").value(nullValue()))
                .andExpect(jsonPath("$.averages.rainfall.days").value(0))
                .andExpect(jsonPath("$.averages.rainfall.unit").value("in"))
                .andExpect(jsonPath("$.averages.wind.available").value(false))
                .andExpect(jsonPath("$.averages.wind.value").value(nullValue()))
                .andExpect(jsonPath("$.averages.wind.days").value(0))
                .andExpect(jsonPath("$.averages.wind.unit").value("mph"))
                .andExpect(jsonPath("$.averages.humidity.available").value(false))
                .andExpect(jsonPath("$.averages.humidity.value").value(nullValue()))
                .andExpect(jsonPath("$.averages.humidity.days").value(0))
                .andExpect(jsonPath("$.averages.humidity.unit").value("%"))
                .andExpect(jsonPath("$.missingData").value(not(blankOrNullString())))
                .andExpect(jsonPath("$.attribution.text").value(ATTRIBUTION_TEXT));
    }

    @Test
    void reportsTheWeatherSourceUnavailableWhenItDoesNotAnswerInTime() throws Exception {
        STUB.holdAnswers();
        long started = System.nanoTime();

        mockMvc.perform(get("/averages").param("zip", "10001").param("days", "7"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Weather source unavailable"))
                .andExpect(jsonPath("$.detail").value(SOURCE_UNAVAILABLE_MESSAGE))
                .andExpect(jsonPath("$.errors").doesNotExist())
                .andExpect(jsonPath("$.averages").doesNotExist())
                .andExpect(jsonPath("$.attribution").doesNotExist());

        Duration took = Duration.ofNanos(System.nanoTime() - started);
        assertThat(took).isLessThan(Duration.ofSeconds(8));
        assertThat(STUB.requests()).hasSize(1);
    }

    private ResultActions expectInvalidInput(RequestBuilder request) throws Exception {
        return mockMvc.perform(request)
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Invalid input"))
                .andExpect(jsonPath("$.detail").value("One or more fields are invalid."))
                .andExpect(jsonPath("$.averages").doesNotExist())
                .andExpect(jsonPath("$.startDate").doesNotExist())
                .andExpect(jsonPath("$.endDate").doesNotExist())
                .andExpect(jsonPath("$.attribution").doesNotExist());
    }

    private void expectOnlyFieldInvalid(RequestBuilder request, String field,
            String message) throws Exception {
        expectInvalidInput(request)
                .andExpect(jsonPath("$.errors", aMapWithSize(1)))
                .andExpect(jsonPath("$.errors." + field).value(message));
    }

    private static Map<String, String> onlyStubRequest() {
        List<Map<String, String>> requests = STUB.requests();
        assertThat(requests).hasSize(1);
        return requests.get(0);
    }

    private static double mean(LocalDate start, Function<Reading, Double> measurement) {
        return DailyReadings.generatedMean(start, NEW_YORK_YESTERDAY, measurement);
    }
}
