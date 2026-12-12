package dev.weather.averages.domain;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** The averages of every measurement over a period, and a note on what is missing. */
public record AveragesReport(ReportingPeriod period, Units units, List<MeasurementAverage> averages, String missingData) {

    public AveragesReport {
        averages = List.copyOf(averages);
    }

    /**
     * Averages each measurement over the period's dates. Readings outside the period are ignored.
     *
     * @throws NoWeatherDataException when no measurement has a reading on any date of the period
     */
    public static AveragesReport compute(ReportingPeriod period, Units units, List<DailyReading> readings) {
        Map<LocalDate, DailyReading> byDate = readings.stream()
                .collect(Collectors.toMap(DailyReading::date, Function.identity(), (first, second) -> first));
        List<LocalDate> dates = period.dates();
        List<MeasurementAverage> averages = Arrays.stream(Measurement.values())
                .map(measurement -> MeasurementAverage.over(measurement, units.unitOf(measurement), dates, byDate))
                .toList();
        if (averages.stream().noneMatch(MeasurementAverage::available)) {
            throw new NoWeatherDataException();
        }
        return new AveragesReport(period, units, averages, MissingDataNote.describe(averages));
    }

    /** The average of one measurement. */
    public MeasurementAverage averageOf(Measurement measurement) {
        return averages.stream()
                .filter(average -> average.measurement() == measurement)
                .findFirst()
                .orElseThrow();
    }

    /** How many days the period spans. */
    public int days() {
        return period.length();
    }
}
