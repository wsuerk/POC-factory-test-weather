package dev.weather.averages.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class DailyReadingTest {

    @Test
    void givesEachMeasurementsValue() {
        DailyReading reading = new DailyReading(LocalDate.parse("2026-12-01"), 1.5, 2.5, 3.5, 4.5);

        assertThat(reading.valueOf(Measurement.TEMPERATURE)).isEqualTo(1.5);
        assertThat(reading.valueOf(Measurement.RAINFALL)).isEqualTo(2.5);
        assertThat(reading.valueOf(Measurement.WIND)).isEqualTo(3.5);
        assertThat(reading.valueOf(Measurement.HUMIDITY)).isEqualTo(4.5);
    }

    @Test
    void aMissingReadingIsNull() {
        DailyReading reading = new DailyReading(LocalDate.parse("2026-12-01"), null, 2.5, null, null);

        assertThat(reading.valueOf(Measurement.TEMPERATURE)).isNull();
        assertThat(reading.valueOf(Measurement.HUMIDITY)).isNull();
    }
}
