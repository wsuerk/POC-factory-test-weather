package dev.weather.averages.adapters.out;

import dev.weather.averages.application.ZipLocationPort;
import dev.weather.averages.domain.Location;
import dev.weather.averages.domain.ZipCode;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

/**
 * Outbound adapter: the bundled U.S. Census ZCTA centre points ({@code zip,latitude,longitude}), read once at start-up.
 */
@Component
public class CensusZipTable implements ZipLocationPort {

    static final String TABLE = "averages/zcta-centroids.csv";

    private final Map<String, Location> locations;

    public CensusZipTable() {
        this(new ClassPathResource(TABLE));
    }

    CensusZipTable(Resource table) {
        this.locations = read(table);
    }

    @Override
    public Optional<Location> locate(ZipCode zip) {
        return Optional.ofNullable(locations.get(zip.value()));
    }

    private static Map<String, Location> read(Resource table) {
        Map<String, Location> locations = new HashMap<>();
        try (InputStream in = table.getInputStream();
                BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            reader.readLine();
            String line;
            while ((line = reader.readLine()) != null) {
                String[] columns = line.split(",");
                if (columns.length == 3) {
                    locations.put(columns[0].strip(),
                            new Location(Double.parseDouble(columns[1].strip()), Double.parseDouble(columns[2].strip())));
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Can't read the zip code table " + table, e);
        }
        return Map.copyOf(locations);
    }
}
