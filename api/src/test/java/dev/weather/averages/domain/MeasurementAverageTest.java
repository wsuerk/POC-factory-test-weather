package dev.weather.averages.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class MeasurementAverageTest {

    private static final LocalDate DAY_1 = LocalDate.parse("2026-12-01");
    private static final LocalDate DAY_2 = LocalDate.parse("2026-12-02");
    private static final LocalDate DAY_3 = LocalDate.parse("2026-12-03");
    private static final List<LocalDate> DATES = List.of(DAY_1, DAY_2, DAY_3);

    @Test
    void isTheMeanOfEveryDayAtFullPrecision() {
        Map<LocalDate, DailyReading> readings = Map.of(
                DAY_1, rainfall(DAY_1, 0.1),
                DAY_2, rainfall(DAY_2, 0.2),
                DAY_3, rainfall(DAY_3, 0.4));

        MeasurementAverage average = MeasurementAverage.over(Measurement.RAINFALL, "in", DATES, readings);

        assertThat(average.value()).isEqualTo((0.1 + 0.2 + 0.4) / 3);
        assertThat(average.value()).isEqualTo(0.23333333333333336);
        assertThat(average.measurement()).isEqualTo(Measurement.RAINFALL);
        assertThat(average.unit()).isEqualTo("in");
        assertThat(average.days()).isEqualTo(3);
        assertThat(average.available()).isTrue();
        assertThat(average.missingDates()).isEmpty();
    }

    @Test
    void usesOnlyTheDaysThatHaveAReading() {
        Map<LocalDate, DailyReading> readings = Map.of(
                DAY_1, rainfall(DAY_1, 1.0),
                DAY_2, rainfall(DAY_2, null));

        MeasurementAverage average = MeasurementAverage.over(Measurement.RAINFALL, "mm", DATES, readings);

        assertThat(average.value()).isEqualTo(1.0);
        assertThat(average.days()).isEqualTo(1);
        assertThat(average.available()).isTrue();
        assertThat(average.missingDates()).containsExactly(DAY_2, DAY_3);
    }

    @Test
    void ignoresReadingsOutsideTheDates() {
        LocalDate outside = LocalDate.parse("2026-12-04");
        Map<LocalDate, DailyReading> readings = Map.of(
                DAY_1, rainfall(DAY_1, 2.0),
                DAY_2, rainfall(DAY_2, 4.0),
                DAY_3, rainfall(DAY_3, 6.0),
                outside, rainfall(outside, 1000.0));

        assertThat(MeasurementAverage.over(Measurement.RAINFALL, "in", DATES, readings).value()).isEqualTo(4.0);
    }

    @Test
    void isUnavailableWithNoReadings() {
        Map<LocalDate, DailyReading> readings = Map.of(DAY_1, rainfall(DAY_1, null));

        MeasurementAverage average = MeasurementAverage.over(Measurement.RAINFALL, "in", DATES, readings);

        assertThat(average.value()).isNull();
        assertThat(average.days()).isZero();
        assertThat(average.available()).isFalse();
        assertThat(average.missingDates()).containsExactly(DAY_1, DAY_2, DAY_3);
    }

    @Test
    void countsAZeroReadingAsAReading() {
        Map<LocalDate, DailyReading> readings = Map.of(DAY_1, rainfall(DAY_1, 0.0));

        MeasurementAverage average = MeasurementAverage.over(Measurement.RAINFALL, "in", List.of(DAY_1), readings);

        assertThat(average.value()).isEqualTo(0.0);
        assertThat(average.days()).isEqualTo(1);
        assertThat(average.available()).isTrue();
    }

    private static DailyReading rainfall(LocalDate date, Double value) {
        return new DailyReading(date, 99.0, value, 99.0, 99.0);
    }
}
