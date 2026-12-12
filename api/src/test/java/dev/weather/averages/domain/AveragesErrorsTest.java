package dev.weather.averages.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AveragesErrorsTest {

    @Test
    void invalidInputKeepsEachFieldsMessageInOrder() {
        Map<String, String> errors = new LinkedHashMap<>();
        errors.put("zip", ZipCode.FORMAT_MESSAGE);
        errors.put("units", Units.INVALID_MESSAGE);

        InvalidInputException exception = new InvalidInputException(errors);
        errors.put("days", DayCount.INVALID_MESSAGE);

        assertThat(exception.errors()).containsExactly(
                Map.entry("zip", "Zip code must be a 5-digit US zip code."),
                Map.entry("units", "Units must be imperial or metric."));
        assertThat(exception).hasMessageContaining("zip").hasMessageContaining("units");
        assertThatThrownBy(() -> exception.errors().put("days", "x")).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void noWeatherDataSaysSoInPlainWords() {
        assertThat(new NoWeatherDataException()).hasMessage("No weather data is available for this location.");
    }

    @Test
    void weatherSourceUnavailableSaysSoAndKeepsTheCause() {
        IOException cause = new IOException("timed out");

        assertThat(new WeatherSourceUnavailableException(cause))
                .hasMessage("Weather data can't be fetched right now. Please try again later.")
                .hasCause(cause);
    }

    @Test
    void theOtherMessagesArePlainWords() {
        assertThat(ZipCode.UNKNOWN_MESSAGE).isEqualTo("Zip code is not a known US zip code.");
        assertThat(DayCount.INVALID_MESSAGE).isEqualTo("Days must be a whole number from 1 to 30.");
    }

    @Test
    void measurementsHavePlainNames() {
        assertThat(Measurement.TEMPERATURE.displayName()).isEqualTo("Temperature");
        assertThat(Measurement.RAINFALL.displayName()).isEqualTo("Rainfall");
        assertThat(Measurement.WIND.displayName()).isEqualTo("Wind");
        assertThat(Measurement.HUMIDITY.displayName()).isEqualTo("Humidity");
    }
}
