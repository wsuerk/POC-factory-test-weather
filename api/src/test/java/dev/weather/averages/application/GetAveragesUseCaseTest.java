package dev.weather.averages.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.weather.averages.domain.AveragesReport;
import dev.weather.averages.domain.DailyReading;
import dev.weather.averages.domain.InvalidInputException;
import dev.weather.averages.domain.Location;
import dev.weather.averages.domain.Measurement;
import dev.weather.averages.domain.NoWeatherDataException;
import dev.weather.averages.domain.ReportingPeriod;
import dev.weather.averages.domain.Units;
import dev.weather.averages.domain.WeatherReadings;
import dev.weather.averages.domain.WeatherSourceUnavailableException;
import dev.weather.averages.domain.ZipCode;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class GetAveragesUseCaseTest {

    /** 02:00 UTC on 2026-12-12: still 2026-12-11 in New York. */
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-12T02:00:00Z"), ZoneOffset.UTC);
    private static final ZoneId NEW_YORK = ZoneId.of("America/New_York");
    private static final Location NEW_YORK_CITY = new Location(40.75, -73.99);

    private final List<ZipCode> lookedUp = new ArrayList<>();
    private final ZipLocationPort zipTable = zip -> {
        lookedUp.add(zip);
        return zip.value().equals("10001") ? Optional.of(NEW_YORK_CITY) : Optional.empty();
    };
    private final FakeWeather weather = new FakeWeather();
    private final GetAveragesUseCase useCase = new GetAveragesUseCase(zipTable, weather, CLOCK);

    @Test
    void averagesTheDaysEndingLocalYesterday() {
        weather.answer(new WeatherReadings(NEW_YORK, everyDay(LocalDate.parse("2026-12-01"), LocalDate.parse("2026-12-13"))));

        AveragesReport report = useCase.averages("10001", "7", null);

        assertThat(report.period()).isEqualTo(
                new ReportingPeriod(LocalDate.parse("2026-12-04"), LocalDate.parse("2026-12-10")));
        assertThat(report.days()).isEqualTo(7);
        assertThat(report.units()).isEqualTo(Units.IMPERIAL);
        assertThat(report.averageOf(Measurement.TEMPERATURE).value()).isEqualTo(7.0);
        assertThat(report.missingData()).isNull();
    }

    @Test
    void asksTheWeatherSourceForAWindowAroundTheUtcDate() {
        weather.answer(new WeatherReadings(NEW_YORK, everyDay(LocalDate.parse("2026-11-01"), LocalDate.parse("2026-12-13"))));

        useCase.averages(" 10001-1234 ", "30", "METRIC");

        assertThat(lookedUp).containsExactly(new ZipCode("10001"));
        assertThat(weather.calls).containsExactly(new Call(
                NEW_YORK_CITY, LocalDate.parse("2026-11-11"), LocalDate.parse("2026-12-13"), Units.METRIC));
    }

    @Test
    void followsTheLocationsTimeZoneForToday() {
        weather.answer(new WeatherReadings(ZoneId.of("Asia/Tokyo"),
                everyDay(LocalDate.parse("2026-12-01"), LocalDate.parse("2026-12-13"))));

        AveragesReport report = useCase.averages("10001", "1", "imperial");

        assertThat(report.period()).isEqualTo(
                new ReportingPeriod(LocalDate.parse("2026-12-11"), LocalDate.parse("2026-12-11")));
    }

    @Test
    void callsTheWeatherSourceOnEveryRequest() {
        weather.answer(new WeatherReadings(NEW_YORK, everyDay(LocalDate.parse("2026-12-01"), LocalDate.parse("2026-12-13"))));

        useCase.averages("10001", "7", null);
        useCase.averages("10001", "7", null);

        assertThat(weather.calls).hasSize(2);
    }

    @Test
    void reportsEveryInvalidFieldTogetherWithoutAskingTheWeatherSource() {
        assertThatThrownBy(() -> useCase.averages("99999", "45", "kelvin"))
                .isInstanceOfSatisfying(InvalidInputException.class, e -> assertThat(e.errors()).containsExactly(
                        Map.entry("zip", ZipCode.UNKNOWN_MESSAGE),
                        Map.entry("days", "Days must be a whole number from 1 to 30."),
                        Map.entry("units", "Units must be imperial or metric.")));
        assertThat(weather.calls).isEmpty();
    }

    @Test
    void reportsAMalformedZipCodeWithoutLookingItUp() {
        assertThatThrownBy(() -> useCase.averages("2134", "7", null))
                .isInstanceOfSatisfying(InvalidInputException.class, e -> assertThat(e.errors())
                        .containsExactly(Map.entry("zip", "Zip code must be a 5-digit US zip code.")));
        assertThat(lookedUp).isEmpty();
        assertThat(weather.calls).isEmpty();
    }

    @Test
    void reportsAnUnknownZipCodeAlone() {
        assertThatThrownBy(() -> useCase.averages("00000", "7", null))
                .isInstanceOfSatisfying(InvalidInputException.class, e -> assertThat(e.errors())
                        .containsExactly(Map.entry("zip", "Zip code is not a known US zip code.")));
        assertThat(weather.calls).isEmpty();
    }

    @Test
    void reportsAMissingDaysValueAlone() {
        assertThatThrownBy(() -> useCase.averages("10001", null, null))
                .isInstanceOfSatisfying(InvalidInputException.class, e -> assertThat(e.errors())
                        .containsOnlyKeys("days"));
        assertThat(weather.calls).isEmpty();
    }

    @Test
    void reportsBlankUnitsAlone() {
        assertThatThrownBy(() -> useCase.averages("10001", "7", ""))
                .isInstanceOfSatisfying(InvalidInputException.class, e -> assertThat(e.errors())
                        .containsOnlyKeys("units"));
        assertThat(weather.calls).isEmpty();
    }

    @Test
    void passesOnNoWeatherData() {
        weather.answer(new WeatherReadings(NEW_YORK, List.of()));

        assertThatThrownBy(() -> useCase.averages("10001", "7", null)).isInstanceOf(NoWeatherDataException.class);
    }

    @Test
    void passesOnAnUnavailableWeatherSource() {
        weather.fail(new WeatherSourceUnavailableException(new RuntimeException("down")));

        assertThatThrownBy(() -> useCase.averages("10001", "7", null))
                .isInstanceOf(WeatherSourceUnavailableException.class);
    }

    /** Each reading's value is its day of the month, so a period's mean shows which days it covered. */
    private static List<DailyReading> everyDay(LocalDate from, LocalDate to) {
        return from.datesUntil(to.plusDays(1))
                .map(date -> {
                    double day = date.getDayOfMonth();
                    return new DailyReading(date, day, day, day, day);
                })
                .toList();
    }

    private record Call(Location location, LocalDate from, LocalDate to, Units units) {
    }

    private static final class FakeWeather implements WeatherReadingsPort {

        private final List<Call> calls = new ArrayList<>();
        private WeatherReadings readings;
        private RuntimeException failure;

        void answer(WeatherReadings answer) {
            this.readings = answer;
        }

        void fail(RuntimeException error) {
            this.failure = error;
        }

        @Override
        public WeatherReadings fetch(Location location, LocalDate from, LocalDate to, Units units) {
            calls.add(new Call(location, from, to, units));
            if (failure != null) {
                throw failure;
            }
            return readings;
        }
    }
}
