package dev.weather.averages.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class MissingDataNoteTest {

    private static final LocalDate DAY_7 = LocalDate.parse("2026-12-07");
    private static final LocalDate DAY_8 = LocalDate.parse("2026-12-08");
    private static final LocalDate DAY_9 = LocalDate.parse("2026-12-09");

    @Test
    void isNullWhenNothingIsMissing() {
        assertThat(MissingDataNote.describe(List.of(complete(Measurement.TEMPERATURE), complete(Measurement.WIND))))
                .isNull();
    }

    @Test
    void namesASingleMissingDate() {
        assertThat(MissingDataNote.describe(List.of(missing(Measurement.RAINFALL, DAY_7))))
                .isEqualTo("Rainfall is missing for 2026-12-07.");
    }

    @Test
    void namesTwoMissingDates() {
        assertThat(MissingDataNote.describe(List.of(missing(Measurement.RAINFALL, DAY_7, DAY_8))))
                .isEqualTo("Rainfall is missing for 2026-12-07 and 2026-12-08.");
    }

    @Test
    void namesManyMissingDates() {
        assertThat(MissingDataNote.describe(List.of(missing(Measurement.WIND, DAY_7, DAY_8, DAY_9))))
                .isEqualTo("Wind is missing for 2026-12-07, 2026-12-08 and 2026-12-09.");
    }

    @Test
    void saysAMeasurementWithNoReadingsIsUnavailable() {
        MeasurementAverage none = new MeasurementAverage(Measurement.HUMIDITY, "%", null, 0, List.of(DAY_7, DAY_8));

        assertThat(MissingDataNote.describe(List.of(none))).isEqualTo("Humidity is unavailable for this period.");
    }

    @Test
    void joinsASentencePerMeasurementInOrder() {
        MeasurementAverage none = new MeasurementAverage(Measurement.HUMIDITY, "%", null, 0, List.of(DAY_7));

        assertThat(MissingDataNote.describe(List.of(
                complete(Measurement.TEMPERATURE), missing(Measurement.RAINFALL, DAY_8), none)))
                .isEqualTo("Rainfall is missing for 2026-12-08. Humidity is unavailable for this period.");
    }

    private static MeasurementAverage complete(Measurement measurement) {
        return new MeasurementAverage(measurement, "x", 1.0, 3, List.of());
    }

    private static MeasurementAverage missing(Measurement measurement, LocalDate... dates) {
        return new MeasurementAverage(measurement, "x", 1.0, 1, List.of(dates));
    }
}
