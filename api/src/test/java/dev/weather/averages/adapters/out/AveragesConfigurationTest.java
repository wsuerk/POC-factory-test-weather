package dev.weather.averages.adapters.out;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class AveragesConfigurationTest {

    @Test
    void theClockIsTheSystemClockInUtc() {
        Clock clock = new AveragesConfiguration().averagesClock();

        assertThat(clock.getZone()).isEqualTo(ZoneOffset.UTC);
        assertThat(clock.instant()).isBetween(Instant.now().minusSeconds(5), Instant.now().plusSeconds(5));
    }
}
