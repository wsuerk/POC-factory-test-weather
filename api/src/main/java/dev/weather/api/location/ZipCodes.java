package dev.weather.api.location;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/** The bundled table of US zip codes (Census 2020 ZCTAs) and their centre points. */
@Component
public class ZipCodes {

  static final String TABLE = "zip/zcta-centroids.csv";

  private final Map<String, Location> centres;

  /** Loads the bundled table. */
  public ZipCodes() {
    Map<String, Location> table = new HashMap<>();
    try (BufferedReader reader = new BufferedReader(
        new InputStreamReader(new ClassPathResource(TABLE).getInputStream(), UTF_8))) {
      reader.readLine();
      String line;
      while ((line = reader.readLine()) != null) {
        String[] cells = line.strip().split(",");
        if (cells.length == 3) {
          table.put(cells[0], new Location(Double.parseDouble(cells[1]),
              Double.parseDouble(cells[2])));
        }
      }
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    this.centres = Map.copyOf(table);
  }

  /**
   * Finds the centre point of a zip code.
   *
   * @param zip a 5-digit zip code
   * @return its centre point, or empty when the zip is not in the table
   */
  public Optional<Location> centreOf(String zip) {
    return Optional.ofNullable(zip == null ? null : centres.get(zip));
  }
}
