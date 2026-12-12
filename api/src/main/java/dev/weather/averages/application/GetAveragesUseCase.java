package dev.weather.averages.application;

import dev.weather.averages.domain.AveragesReport;
import dev.weather.averages.domain.DayCount;
import dev.weather.averages.domain.InvalidInputException;
import dev.weather.averages.domain.Location;
import dev.weather.averages.domain.ReportingPeriod;
import dev.weather.averages.domain.Units;
import dev.weather.averages.domain.WeatherReadings;
import dev.weather.averages.domain.ZipCode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;

/** Use case: the running averages for a zip code over the last full days, fetched fresh on every call. */
@Service
public class GetAveragesUseCase {

    private final ZipLocationPort zipLocations;
    private final WeatherReadingsPort weatherReadings;
    private final Clock clock;

    public GetAveragesUseCase(ZipLocationPort zipLocations, WeatherReadingsPort weatherReadings, Clock clock) {
        this.zipLocations = zipLocations;
        this.weatherReadings = weatherReadings;
        this.clock = clock;
    }

    /**
     * Validates all three inputs together, then fetches the readings and averages them over the days ending local
     * yesterday.
     *
     * @throws InvalidInputException naming every invalid field, before the weather source is asked
     */
    public AveragesReport averages(String zip, String days, String units) {
        Map<String, String> errors = new LinkedHashMap<>();
        Optional<Location> location = locate(zip, errors);
        Optional<DayCount> dayCount = DayCount.parse(days);
        if (dayCount.isEmpty()) {
            errors.put("days", DayCount.INVALID_MESSAGE);
        }
        Optional<Units> unitSystem = Units.parse(units);
        if (unitSystem.isEmpty()) {
            errors.put("units", Units.INVALID_MESSAGE);
        }
        if (!errors.isEmpty()) {
            throw new InvalidInputException(errors);
        }
        return averages(location.orElseThrow(), dayCount.orElseThrow(), unitSystem.orElseThrow());
    }

    private Optional<Location> locate(String zip, Map<String, String> errors) {
        Optional<ZipCode> zipCode = ZipCode.parse(zip);
        if (zipCode.isEmpty()) {
            errors.put("zip", ZipCode.FORMAT_MESSAGE);
            return Optional.empty();
        }
        Optional<Location> location = zipLocations.locate(zipCode.get());
        if (location.isEmpty()) {
            errors.put("zip", ZipCode.UNKNOWN_MESSAGE);
        }
        return location;
    }

    private AveragesReport averages(Location location, DayCount days, Units units) {
        LocalDate utcToday = LocalDate.now(clock.withZone(ZoneOffset.UTC));
        WeatherReadings readings = weatherReadings.fetch(
                location, utcToday.minusDays(days.value() + 1L), utcToday.plusDays(1), units);
        LocalDate localToday = LocalDate.now(clock.withZone(readings.zone()));
        return AveragesReport.compute(ReportingPeriod.endingYesterday(localToday, days), units, readings.days());
    }
}
