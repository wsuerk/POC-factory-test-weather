package com.weather.api.averages;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Serves the averages of a US zip code's daily readings over the full days ending yesterday. */
@RestController
public class AveragesController {

  static final String NO_DATA = "No data found for this location.";
  static final String UNAVAILABLE = "Service unavailable.";

  private final OpenMeteoClient openMeteo;
  private final Clock clock;

  AveragesController(OpenMeteoClient openMeteo, Clock clock) {
    this.openMeteo = openMeteo;
    this.clock = clock;
  }

  @GetMapping(path = "/averages", produces = MediaType.APPLICATION_JSON_VALUE)
  ResponseEntity<AveragesResponse> averages(
      @RequestParam(name = "zip", required = false) String zip,
      @RequestParam(name = "days", required = false) String days,
      @RequestParam(name = "units", required = false) String units) {
    AveragesRequest request = AveragesRequest.parse(zip, days, units);
    OpenMeteoClient.Location location = openMeteo.locate(request.zipCode())
        .orElseThrow(Averager.NoDataException::new);
    LocalDate today = LocalDate.ofInstant(clock.instant(), zone(location.timezone()));
    LocalDate end = today.minusDays(1);
    LocalDate start = end.minusDays(request.days() - 1L);
    OpenMeteoClient.Daily daily = openMeteo.daily(location, start, end, request.units());
    Averager.Result result = Averager.average(daily, start, end, request.units());
    return ResponseEntity.ok(new AveragesResponse(request.zipCode(), request.units().code(), start.toString(),
        end.toString(), result.averages(), result.messages(), AveragesResponse.ATTRIBUTION));
  }

  @ExceptionHandler(AveragesRequest.InvalidException.class)
  ResponseEntity<AveragesResponse.BadRequest> invalid(AveragesRequest.InvalidException e) {
    return ResponseEntity.badRequest().contentType(MediaType.APPLICATION_JSON)
        .body(new AveragesResponse.BadRequest(String.join(" ", e.problems()), e.problems()));
  }

  @ExceptionHandler(Averager.NoDataException.class)
  ResponseEntity<AveragesResponse.Error> noData() {
    return error(HttpStatus.NOT_FOUND, NO_DATA);
  }

  @ExceptionHandler(OpenMeteoClient.UnavailableException.class)
  ResponseEntity<AveragesResponse.Error> unavailable() {
    return error(HttpStatus.SERVICE_UNAVAILABLE, UNAVAILABLE);
  }

  private static ZoneId zone(String timezone) {
    try {
      return ZoneId.of(timezone);
    } catch (java.time.DateTimeException e) {
      throw new OpenMeteoClient.UnavailableException("Geocoding gave an unknown timezone", e);
    }
  }

  private static ResponseEntity<AveragesResponse.Error> error(HttpStatus status, String message) {
    return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON)
        .body(new AveragesResponse.Error(message));
  }
}
