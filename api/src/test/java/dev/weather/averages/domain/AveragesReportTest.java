package dev.weather.averages.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class AveragesReportTest {

    private static final LocalDate DAY_1 = LocalDate.parse("2026-12-08");
    private static final LocalDate DAY_2 = LocalDate.parse("2026-12-09");
    private static final LocalDate DAY_3 = LocalDate.parse("2026-12-10");
    private static final ReportingPeriod PERIOD = new ReportingPeriod(DAY_1, DAY_3);

    @Test
    void averagesEveryMeasurementOverThePeriodWithItsUnit() {
        AveragesReport report = AveragesReport.compute(PERIOD, Units.METRIC, List.of(
                new DailyReading(DAY_1, 10.0, 1.0, 5.0, 60.0),
                new DailyReading(DAY_2, 11.0, 2.0, 6.0, 70.0),
                new DailyReading(DAY_3, 13.0, 4.0, 8.0, 71.0),
                new DailyReading(DAY_3.plusDays(1), 900.0, 900.0, 900.0, 900.0)));

        assertThat(report.period()).isEqualTo(PERIOD);
        assertThat(report.units()).isEqualTo(Units.METRIC);
        assertThat(report.days()).isEqualTo(3);
        assertThat(report.averageOf(Measurement.TEMPERATURE).value()).isEqualTo(34.0 / 3);
        assertThat(report.averageOf(Measurement.TEMPERATURE).unit()).isEqualTo("°C");
        assertThat(report.averageOf(Measurement.RAINFALL).value()).isEqualTo(7.0 / 3);
        assertThat(report.averageOf(Measurement.RAINFALL).unit()).isEqualTo("mm");
        assertThat(report.averageOf(Measurement.WIND).value()).isEqualTo(19.0 / 3);
        assertThat(report.averageOf(Measurement.WIND).unit()).isEqualTo("km/h");
        assertThat(report.averageOf(Measurement.HUMIDITY).value()).isEqualTo(67.0);
        assertThat(report.averageOf(Measurement.HUMIDITY).unit()).isEqualTo("%");
        assertThat(report.averages()).extracting(MeasurementAverage::days).containsOnly(3);
        assertThat(report.missingData()).isNull();
    }

    @Test
    void reportsPartlyMissingDataInPlainWords() {
        AveragesReport report = AveragesReport.compute(PERIOD, Units.IMPERIAL, List.of(
                new DailyReading(DAY_1, 40.0, null, 5.0, null),
                new DailyReading(DAY_3, 50.0, 0.5, 7.0, null)));

        assertThat(report.averageOf(Measurement.TEMPERATURE).value()).isEqualTo(45.0);
        assertThat(report.averageOf(Measurement.TEMPERATURE).days()).isEqualTo(2);
        assertThat(report.averageOf(Measurement.RAINFALL).days()).isEqualTo(1);
        assertThat(report.averageOf(Measurement.HUMIDITY).available()).isFalse();
        assertThat(report.averageOf(Measurement.HUMIDITY).value()).isNull();
        assertThat(report.missingData()).isEqualTo("Temperature is missing for 2026-12-09."
                + " Rainfall is missing for 2026-12-08 and 2026-12-09."
                + " Wind is missing for 2026-12-09."
                + " Humidity is unavailable for this period.");
    }

    @Test
    void isAvailableWhenOnlyOneMeasurementHasReadings() {
        AveragesReport report = AveragesReport.compute(PERIOD, Units.IMPERIAL, List.of(
                new DailyReading(DAY_2, null, null, null, 55.0)));

        assertThat(report.averageOf(Measurement.HUMIDITY).value()).isEqualTo(55.0);
        assertThat(report.averages()).filteredOn(MeasurementAverage::available).hasSize(1);
    }

    @Test
    void failsWithNoWeatherDataWhenNoMeasurementHasAnyReading() {
        List<DailyReading> readings = List.of(
                new DailyReading(DAY_1, null, null, null, null),
                new DailyReading(DAY_3.plusDays(1), 1.0, 1.0, 1.0, 1.0));

        assertThatThrownBy(() -> AveragesReport.compute(PERIOD, Units.IMPERIAL, readings))
                .isInstanceOf(NoWeatherDataException.class)
                .hasMessage("No weather data is available for this location.");
    }

    @Test
    void failsWithNoWeatherDataWhenThereAreNoReadingsAtAll() {
        assertThatThrownBy(() -> AveragesReport.compute(PERIOD, Units.IMPERIAL, List.of()))
                .isInstanceOf(NoWeatherDataException.class);
    }

    @Test
    void keepsTheFirstReadingWhenADateRepeats() {
        AveragesReport report = AveragesReport.compute(new ReportingPeriod(DAY_1, DAY_1), Units.IMPERIAL, List.of(
                new DailyReading(DAY_1, 1.0, 1.0, 1.0, 1.0),
                new DailyReading(DAY_1, 9.0, 9.0, 9.0, 9.0)));

        assertThat(report.averageOf(Measurement.WIND).value()).isEqualTo(1.0);
    }
}
