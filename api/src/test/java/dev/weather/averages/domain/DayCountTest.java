package dev.weather.averages.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class DayCountTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {"1|1", "7|7", "30|30", "' 15 '|15", "09|9"})
    void acceptsWholeNumbersFromOneToThirty(String raw, int expected) {
        assertThat(DayCount.parse(raw)).contains(new DayCount(expected));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", " ", "0", "00", "31", "45", "99", "100", "-1", "7.5", "7.0", "seven", "+7", "1e1",
        "99999999999"})
    void rejectsAnythingElse(String raw) {
        assertThat(DayCount.parse(raw)).isEmpty();
    }
}
