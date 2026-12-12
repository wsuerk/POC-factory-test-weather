package dev.weather.averages.adapters.out;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.weather.averages.domain.Location;
import dev.weather.averages.domain.ZipCode;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;

class CensusZipTableTest {

    @Test
    void theBundledTableHoldsNewYorkButNotTheMadeUpCodes() {
        CensusZipTable table = new CensusZipTable();

        assertThat(table.locate(new ZipCode("10001"))).hasValueSatisfying(location -> {
            assertThat(location.latitude()).isBetween(40.70, 40.80);
            assertThat(location.longitude()).isBetween(-74.05, -73.95);
        });
        assertThat(table.locate(new ZipCode("02134"))).isPresent();
        assertThat(table.locate(new ZipCode("00000"))).isEmpty();
        assertThat(table.locate(new ZipCode("99999"))).isEmpty();
    }

    @Test
    void readsEveryRowAfterTheHeaderAndSkipsMalformedOnes() {
        CensusZipTable table = new CensusZipTable(csv("""
                zip,latitude,longitude
                02134,42.358016,-71.128608
                10001, 40.750636 , -73.997177
                12345,oops
                """));

        assertThat(table.locate(new ZipCode("02134"))).contains(new Location(42.358016, -71.128608));
        assertThat(table.locate(new ZipCode("10001"))).contains(new Location(40.750636, -73.997177));
        assertThat(table.locate(new ZipCode("12345"))).isEmpty();
        assertThat(table.locate(new ZipCode("zip,l"))).isEmpty();
    }

    @Test
    void doesNotTreatTheHeaderAsAZipCode() {
        CensusZipTable table = new CensusZipTable(csv("""
                00001,1.0,2.0
                00002,3.0,4.0
                """));

        assertThat(table.locate(new ZipCode("00001"))).isEmpty();
        assertThat(table.locate(new ZipCode("00002"))).contains(new Location(3.0, 4.0));
    }

    @Test
    void failsAtStartUpWhenTheTableIsMissing() {
        assertThatThrownBy(() -> new CensusZipTable(new ClassPathResource("averages/no-such-table.csv")))
                .isInstanceOf(UncheckedIOException.class)
                .hasMessageContaining("no-such-table.csv");
    }

    private static ByteArrayResource csv(String content) {
        return new ByteArrayResource(content.getBytes(StandardCharsets.UTF_8));
    }
}
