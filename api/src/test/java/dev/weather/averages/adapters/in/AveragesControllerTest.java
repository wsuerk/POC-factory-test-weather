package dev.weather.averages.adapters.in;

import static org.assertj.core.api.Assertions.assertThat;

import dev.weather.averages.application.GetAveragesUseCase;
import dev.weather.averages.application.WeatherReadingsPort;
import dev.weather.averages.application.ZipLocationPort;
import dev.weather.averages.domain.DailyReading;
import dev.weather.averages.domain.Location;
import dev.weather.averages.domain.WeatherReadings;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class AveragesControllerTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-12T12:00:00Z"), ZoneOffset.UTC);
    private static final LocalDate DAY_1 = LocalDate.parse("2026-12-10");
    private static final LocalDate DAY_2 = LocalDate.parse("2026-12-11");

    private final ZipLocationPort zipTable = zip -> Optional.of(new Location(40.75, -73.99));
    private final WeatherReadingsPort weather = (location, from, to, units) -> new WeatherReadings(ZoneId.of("UTC"),
            List.of(new DailyReading(DAY_1, 40.0, 0.1, 5.0, null), new DailyReading(DAY_2, 45.0, null, 6.0, null)));
    private final AveragesController controller =
            new AveragesController(new GetAveragesUseCase(zipTable, weather, CLOCK));

    @Test
    void mapsTheReportToTheResponse() {
        AveragesResponse response = controller.averages("10001", "2", "Metric");

        assertThat(response.startDate()).isEqualTo("2026-12-10");
        assertThat(response.endDate()).isEqualTo("2026-12-11");
        assertThat(response.days()).isEqualTo(2);
        assertThat(response.units()).isEqualTo("metric");
        assertThat(response.averages().temperature())
                .isEqualTo(new AveragesResponse.Average(42.5, "°C", 2, true));
        assertThat(response.averages().rainfall())
                .isEqualTo(new AveragesResponse.Average(0.1, "mm", 1, true));
        assertThat(response.averages().wind())
                .isEqualTo(new AveragesResponse.Average(5.5, "km/h", 2, true));
        assertThat(response.averages().humidity())
                .isEqualTo(new AveragesResponse.Average(null, "%", 0, false));
        assertThat(response.missingData())
                .isEqualTo("Rainfall is missing for 2026-12-11. Humidity is unavailable for this period.");
        assertThat(response.attribution()).isEqualTo(new AveragesResponse.Attribution(
                "Weather data by Open-Meteo.com, licensed under CC BY 4.0.", "https://open-meteo.com/"));
    }
}
