package dev.weather.averages.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class UnitsTest {

    @Test
    void defaultsToImperialWhenLeftOut() {
        assertThat(Units.parse(null)).contains(Units.IMPERIAL);
    }

    @ParameterizedTest
    @CsvSource({"imperial,IMPERIAL", "IMPERIAL,IMPERIAL", "Imperial,IMPERIAL", "metric,METRIC", "METRIC,METRIC",
        "Metric,METRIC", "mEtRiC,METRIC"})
    void acceptsImperialOrMetricInAnyCase(String raw, Units expected) {
        assertThat(Units.parse(raw)).contains(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "kelvin", "si", "metrics", " metric"})
    void rejectsAnyOtherValue(String raw) {
        assertThat(Units.parse(raw)).isEmpty();
    }

    @Test
    void hasALowerCaseValue() {
        assertThat(Units.IMPERIAL.value()).isEqualTo("imperial");
        assertThat(Units.METRIC.value()).isEqualTo("metric");
    }

    @ParameterizedTest
    @CsvSource({
        "IMPERIAL,TEMPERATURE,°F", "IMPERIAL,RAINFALL,in", "IMPERIAL,WIND,mph", "IMPERIAL,HUMIDITY,%",
        "METRIC,TEMPERATURE,°C", "METRIC,RAINFALL,mm", "METRIC,WIND,km/h", "METRIC,HUMIDITY,%",
    })
    void givesEachMeasurementsUnit(Units units, Measurement measurement, String unit) {
        assertThat(units.unitOf(measurement)).isEqualTo(unit);
    }
}
