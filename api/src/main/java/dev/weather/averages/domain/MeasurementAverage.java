package dev.weather.averages.domain;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * One measurement's mean over the days in a period that have a reading, at full precision. With no readings at all it
 * is unavailable: its value is {@code null} and its day count 0.
 */
public record MeasurementAverage(Measurement measurement, String unit, Double value, int days, List<LocalDate> missingDates) {

    public MeasurementAverage {
        missingDates = List.copyOf(missingDates);
    }

    /** Averages a measurement over the given dates, using only the dates that have a reading. */
    public static MeasurementAverage over(Measurement measurement, String unit, List<LocalDate> dates,
            Map<LocalDate, DailyReading> readingsByDate) {
        double sum = 0;
        int count = 0;
        List<LocalDate> missing = new ArrayList<>();
        for (LocalDate date : dates) {
            DailyReading reading = readingsByDate.get(date);
            Double value = reading == null ? null : reading.valueOf(measurement);
            if (value == null) {
                missing.add(date);
            } else {
                sum += value;
                count++;
            }
        }
        Double mean = count == 0 ? null : sum / count;
        return new MeasurementAverage(measurement, unit, mean, count, missing);
    }

    /** Whether the measurement has at least one reading in the period. */
    public boolean available() {
        return days > 0;
    }
}
