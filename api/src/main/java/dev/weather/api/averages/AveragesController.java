package dev.weather.api.averages;

import dev.weather.api.averages.AveragesResponse.Attribution;
import dev.weather.api.averages.AveragesResponse.Averages;
import dev.weather.api.averages.ErrorResponse.FieldError;
import dev.weather.api.location.Location;
import dev.weather.api.location.ZipCodes;
import dev.weather.api.openmeteo.DailyReadings;
import dev.weather.api.openmeteo.OpenMeteoClient;
import dev.weather.api.openmeteo.SourceUnavailableException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Answers {@code GET /averages}: running averages of daily weather readings for a US zip code. */
@RestController
public class AveragesController {

  /** The furthest-behind time zone of any place in the zip table; "today" is its date. */
  static final ZoneId TODAY_ZONE = ZoneId.of("Pacific/Pago_Pago");
  static final int MIN_DAYS = 1;
  static final int MAX_DAYS = 30;

  private final ZipCodes zipCodes;
  private final OpenMeteoClient openMeteo;
  private final Clock clock;

  AveragesController(ZipCodes zipCodes, OpenMeteoClient openMeteo, Clock clock) {
    this.zipCodes = zipCodes;
    this.openMeteo = openMeteo;
    this.clock = clock;
  }

  /**
   * Returns the averages for a zip code over the given number of full days ending yesterday.
   *
   * @param zip a 5-digit US zip code
   * @param days a whole number of days from 1 to 30
   * @param units {@code imperial} (the default) or {@code metric}
   * @return the averages, or an error body
   */
  @GetMapping(path = "/averages", produces = MediaType.APPLICATION_JSON_VALUE)
  public ResponseEntity<Object> averages(@RequestParam(required = false) String zip,
      @RequestParam(required = false) String days,
      @RequestParam(required = false) String units) {
    List<FieldError> fieldErrors = new ArrayList<>();
    Optional<Location> centre = zip != null && zip.matches("\\d{5}")
        ? zipCodes.centreOf(zip) : Optional.empty();
    if (centre.isEmpty()) {
      fieldErrors.add(new FieldError("zip", "Enter a known 5-digit US zip code."));
    }
    int dayCount = parseDays(days);
    if (dayCount < MIN_DAYS) {
      fieldErrors.add(new FieldError("days",
          "Enter a whole number of days from " + MIN_DAYS + " to " + MAX_DAYS + "."));
    }
    Units unitChoice = units == null ? Units.IMPERIAL : Units.fromCode(units);
    if (unitChoice == null) {
      fieldErrors.add(new FieldError("units", "Choose imperial or metric units."));
    }
    if (!fieldErrors.isEmpty()) {
      return ResponseEntity.badRequest().body(new ErrorResponse.InvalidInput("invalid-input",
          "Some of the request's values are not valid.", fieldErrors));
    }

    LocalDate end = LocalDate.now(clock.withZone(TODAY_ZONE)).minusDays(1);
    LocalDate start = end.minusDays(dayCount - 1L);
    DailyReadings readings = openMeteo.fetch(centre.get(), start, end, unitChoice.system);
    AveragesCalculator.Result result = AveragesCalculator.calculate(readings, start, end,
        unitChoice);
    if (!result.hasAnyData()) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND)
          .body(new ErrorResponse.Plain("no-data", ErrorResponse.NO_DATA_MESSAGE));
    }
    Averages averages = new Averages(result.averages().get(Measurement.TEMPERATURE),
        result.averages().get(Measurement.RAINFALL), result.averages().get(Measurement.WIND),
        result.averages().get(Measurement.HUMIDITY));
    return ResponseEntity.ok(new AveragesResponse(zip, unitChoice.code, dayCount,
        start.toString(), end.toString(), averages, result.missingData(),
        Attribution.OPEN_METEO));
  }

  @ExceptionHandler(SourceUnavailableException.class)
  ResponseEntity<ErrorResponse.Plain> sourceUnavailable() {
    return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
        .contentType(MediaType.APPLICATION_JSON)
        .body(new ErrorResponse.Plain("source-unavailable",
            ErrorResponse.SOURCE_UNAVAILABLE_MESSAGE));
  }

  /** Reads the day count, or returns 0 when it is missing, not whole digits or out of range. */
  private static int parseDays(String days) {
    if (days == null || !days.matches("\\d{1,9}")) {
      return 0;
    }
    int value = Integer.parseInt(days);
    return value >= MIN_DAYS && value <= MAX_DAYS ? value : 0;
  }
}
