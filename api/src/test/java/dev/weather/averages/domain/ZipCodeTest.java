package dev.weather.averages.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class ZipCodeTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "10001|10001",
        "02134|02134",
        "' 10001 '|10001",
        "10001-1234|10001",
        "'  02134-6789\t'|02134",
    })
    void acceptsFiveDigitsOrZipPlusFourUsingTheFirstFiveDigits(String raw, String expected) {
        assertThat(ZipCode.parse(raw)).contains(new ZipCode(expected));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   ", "2134", "123456", "abcde", "12345 6789", "12345-678", "12345-67890", "1234a",
        "12345-", "-1234", "1 2345"})
    void rejectsAnythingElse(String raw) {
        assertThat(ZipCode.parse(raw)).isEmpty();
    }
}
