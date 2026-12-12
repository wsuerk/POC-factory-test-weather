---
spec: 0001
item: 482
title: Averages API
part: api
scenarios: [SC0001, SC0002, SC0003, SC0004, SC0005]
allowed_paths:
  - 'api/src/main/java/dev/weather/averages/**'
  - 'api/src/main/resources/application.properties'
  - 'api/src/main/resources/averages/**'
  - 'api/src/test/java/dev/weather/averages/**'
---

# Averages API

`GET /averages` returns running averages of temperature, rainfall, wind and humidity for a US zip code over the last
1 to 30 full days ending yesterday. It fetches readings fresh from Open-Meteo on every request, with no caching and no
stored weather data.

This spec is the API part only. The Weather web page is a separate backlog item and is not built here, so there is no
UI spec and no `depends_on`. Every approved scenario is delivered entirely by this spec and is proven by API scenario
tests (`*IT`).

## Feature slice and layers

A new feature slice, `dev.weather.averages`, shaped like the `greeting` slice (ADR 0003):

| Layer | What goes there |
|---|---|
| `domain` | The pure model and rules, JDK only. That covers parsing and normalising the zip code, the day count and the units; the period, which is the N local dates ending yesterday; the daily readings; and averaging each measurement over the days that have a reading, including the day count and the unavailable case. It also holds the feature's errors: invalid input carrying a field-to-message map, no data, and weather source unavailable. |
| `application` | The use case that validates all three inputs together, looks up the location, fetches the readings, works out the period from the `Clock` and the location's time zone, and builds the averages. It also holds the two ports it needs: a **zip-location port** (zip to latitude and longitude) and a **weather-readings port** (location, date window and units to the location's time zone plus daily readings). |
| `adapters/in` | `AveragesController`, a thin mapping of `GET /averages` to the use case, with the response DTOs. `AveragesErrorHandler` is a `@RestControllerAdvice(assignableTypes = AveragesController.class)` that maps the feature's errors to `ProblemDetail` responses. |
| `adapters/out` | The bundled zip table adapter, which reads the resource file once at start-up. The Open-Meteo adapter uses Spring's `RestClient` with the configured base URL and timeout, and maps connection failures, timeouts and error replies to the weather-source-unavailable error. The `@ConfigurationProperties` for Open-Meteo also go here. So does an `@Configuration` class that declares the `java.time.Clock` bean named `averagesClock` (`Clock.systemUTC()`). |

Wiring follows the greeting slice. The use case is an `@Service` in `application` that takes its ports and the `Clock`
through its constructor. The adapters are `@Component`s.

Build the HTTP client from spring-web types only, which `spring-boot-starter-webmvc` already brings:

- `RestClient.builder()`;
- a `JdkClientHttpRequestFactory` over a JDK `HttpClient` with an explicit connect timeout and read timeout.

Don't rely on Spring Boot's auto-configured `RestClient.Builder` or its HTTP-client settings. In Boot 4 those live in
separate modules that are not on the classpath. If a needed class turns out to be missing, raise a maintenance request.
Never edit `pom.xml`.

Each class does one thing. The controller only maps HTTP, and the use case talks to its ports, not to the adapters'
collaborators. Use what Spring and the JDK provide: `RestClient`, `ProblemDetail`, `@ConfigurationProperties`,
`java.time`, and Jackson for JSON. **No new dependencies: `api/pom.xml` does not change.**

## Interface contract

### Request

`GET /averages?zip=<zip>&days=<days>[&units=<units>]`

- **zip**
  - Leading and trailing spaces are ignored.
  - `12345` and `12345-6789` (ZIP+4, which uses its first 5 digits) are the only valid forms.
  - Anything else is invalid with the message `Zip code must be a 5-digit US zip code.` That includes a missing or
    blank value, 4 digits such as `2134`, letters, and `12345 6789`.
  - A well-formed zip code that isn't in the bundled table is invalid with the message
    `Zip code is not a known US zip code.`
- **days**
  - Required. Must be a whole number from 1 to 30.
  - Missing, blank, non-numeric, decimal and out-of-range values are all invalid with the message
    `Days must be a whole number from 1 to 30.`
- **units**
  - Optional. `imperial` (the default when the parameter is left out) or `metric`, in any upper or lower case.
  - Any other value, including a blank one, is invalid with the message `Units must be imperial or metric.`

All three fields are validated before anything else happens, and every invalid field is reported in the same response.
Spring's default 400 for a missing or unconvertible parameter must not appear: take `days` and `units` as optional
strings and validate them in the domain. Open-Meteo is not called when any input is invalid.

### Success: `200 OK`

```json
{
  "startDate": "2026-12-05",
  "endDate": "2026-12-11",
  "days": 7,
  "units": "imperial",
  "averages": {
    "temperature": { "value": 48.02857142857143,   "unit": "°F", "days": 7, "available": true },
    "rainfall":    { "value": 0.099,               "unit": "in", "days": 7, "available": true },
    "wind":        { "value": 7.7,                 "unit": "mph", "days": 7, "available": true },
    "humidity":    { "value": 64.85714285714286,   "unit": "%",  "days": 7, "available": true }
  },
  "missingData": null,
  "attribution": {
    "text": "Weather data by Open-Meteo.com, licensed under CC BY 4.0.",
    "url": "https://open-meteo.com/"
  }
}
```

The values shown are only an example.

- `startDate` and `endDate` are ISO calendar dates (`yyyy-MM-dd`) in the zip code's local time. Together they span
  exactly `days` dates, and `endDate` is local yesterday.
- `units` is the normalised lower-case units value.
- Each average's `value` is the arithmetic mean, at full `double` precision (never rounded), of the daily values that
  have a reading in the period.
  - temperature: `temperature_2m_mean`
  - rainfall: `precipitation_sum`
  - wind: `wind_speed_10m_mean`
  - humidity: `relative_humidity_2m_mean`
- Each average's `days` is the number of days that average is based on.
- Units by system:

  | Measurement | imperial | metric |
  |---|---|---|
  | temperature | `°F` | `°C` |
  | rainfall | `in` | `mm` |
  | wind | `mph` | `km/h` |
  | humidity | `%` | `%` |

  Open-Meteo returns values already in these units. The API never converts them.
- When a measurement has no reading on any day of the period, it is unavailable:
  `{ "value": null, "unit": "<unit>", "days": 0, "available": false }`.
- `missingData` is `null` when every measurement has a reading on every day. Otherwise it is a plain-words sentence
  saying which days or measurements are missing. For example: `Rainfall is missing for 2026-12-07 and 2026-12-08.` or
  `Humidity is unavailable for this period.`
- `attribution` always has exactly the text and URL shown above.

### Errors: `ProblemDetail` (`application/problem+json`) with no averages

| Case | Status | `title` | `detail` | Extra |
|---|---|---|---|---|
| Invalid input | `400` | `Invalid input` | `One or more fields are invalid.` | `errors`: an object holding one key per invalid field (`zip`, `days`, `units`), each with that field's message from the request section. Valid fields are left out. |
| No data for the location | `404` | `No weather data` | `No weather data is available for this location.` | No `errors` property. |
| Weather source unavailable | `503` | `Weather source unavailable` | `Weather data can't be fetched right now. Please try again later.` | No `errors` property. |

None of these bodies carries `averages`, `startDate`, `endDate` or `attribution`.

## Outbound contract: Open-Meteo

The scenario tests stub this, so the adapter and the stub must agree on it exactly. The shape was checked against the
live service.

- **Request:** `GET {open-meteo.base-url}/v1/forecast`, with these query parameters:
  - `latitude`, `longitude`: the zip code's centre point from the bundled table.
  - `daily=temperature_2m_mean,precipitation_sum,wind_speed_10m_mean,relative_humidity_2m_mean`
  - `timezone=auto`: Open-Meteo works out the location's time zone. No key, no paid service and no extra library.
  - `start_date`, `end_date` (`yyyy-MM-dd`): a window wide enough to hold the local period whatever the time zone.
    `start_date` is the UTC date of the `Clock` minus (`days` + 1), and `end_date` is the UTC date of the `Clock`
    plus 1.
  - Units:
    - imperial: `temperature_unit=fahrenheit&wind_speed_unit=mph&precipitation_unit=inch`
    - metric: `temperature_unit=celsius&wind_speed_unit=kmh&precipitation_unit=mm`
- **Response (read fields only):**

  ```json
  {
    "timezone": "America/New_York",
    "daily": {
      "time": ["2026-12-03", "2026-12-04"],
      "temperature_2m_mean": [46.7, 52.4],
      "precipitation_sum": [0.0, 0.016],
      "wind_speed_10m_mean": [5.1, 5.2],
      "relative_humidity_2m_mean": [70, 73]
    }
  }
  ```

  - Arrays line up with `time` by index.
  - A missing reading is `null`.
  - A missing array, or a date in the period that isn't in `time`, counts as no reading for that day.
  - Other fields are ignored.
- **Period:**
  - local today = `LocalDate.now(clock.withZone(ZoneId.of(timezone)))`.
  - The period is local today minus `days` through local today minus 1.
  - Only the entries whose `time` falls in the period are averaged.
- **Failure:** any of these become the weather-source-unavailable error (`503`):
  - connection refused or unreachable;
  - no full answer within `open-meteo.timeout`;
  - a non-2xx status;
  - a body that can't be read.
- **Configuration**, in `application.properties` with these defaults:
  - `open-meteo.base-url=https://api.open-meteo.com`
  - `open-meteo.timeout=10s`: used as both the connect and the read timeout.

## Test seams

The scenario tests run offline, with no reference to classes that don't exist yet:

- **Open-Meteo stub:** the tests point `open-meteo.base-url` at a local stub, for example a JDK
  `com.sun.net.httpserver.HttpServer` on a free port, kept in the `it` package and set with `@DynamicPropertySource`.
  The stub returns the response shape above.
- **Timeout:** the tests may lower `open-meteo.timeout` (for example to `1s`) so the timeout case doesn't wait
  10 seconds.
- **Clock:** the application reads the current time only from the `java.time.Clock` bean named `averagesClock`
  (production: `Clock.systemUTC()`). A scenario test may supply its own fixed `Clock` through a `@TestConfiguration`
  as a `@Primary` bean with a **different** name, for example `fixedClock`. Bean definition overriding is off, so
  reusing the name would fail. The fixed clock makes the expected dates deterministic.
- **Zip fixtures:**
  - `10001` (New York, NY, about 40.75, -73.99) is in the table.
  - `00000` and `99999` are well-formed but not in the table.

## Zip code table

- Bundle the U.S. Census Bureau ZCTA Gazetteer (public domain), trimmed to `zip,latitude,longitude` (taken from
  `GEOID`, `INTPTLAT` and `INTPTLONG`).
- Save it as `api/src/main/resources/averages/zcta-centroids.csv`, with a header line.
- Zip codes keep their leading zeros, for example `02134`.
- Load it once at start-up from the classpath. No network call is made for it.
- The 2020 national file is at
  `https://www2.census.gov/geo/docs/maps-data/data/gazetteer/2020_Gazetteer/2020_Gaz_zcta_national.zip`. It is
  tab-separated, and its header may carry trailing spaces. Check that `10001` is present and that `00000` and `99999`
  are absent.

## Criteria

Each criterion is proven by API scenario tests (`*IT` with `@SpringBootTest` and `MockMvc`, Open-Meteo stubbed as
above).

1. **SC0001 — Imperial averages for 7 days by default.** Set up a fixed `Clock` and a stub for 10001 with timezone
   `America/New_York` and readings on every day. Then `GET /averages?zip=10001&days=7` with no `units` returns `200`
   with:
   - `startDate` = local today − 7 and `endDate` = local today − 1, in New York time, and `days` = 7;
   - `units` = `imperial`;
   - temperature, rainfall, wind and humidity, each equal to the mean of the stub's 7 values for the period (full
     precision) and each with unit `°F`, `in`, `mph` and `%` in turn, `days` = 7 and `available` = true;
   - `missingData` = null;
   - the attribution text and URL exactly as given above.

   The stub receives `temperature_unit=fahrenheit`, `wind_speed_unit=mph`, `precipitation_unit=inch` and
   `timezone=auto`. Stub entries outside the period (local today, and days before the start) are not averaged.
2. **SC0001 — Local time decides "yesterday".** With a fixed `Clock` at an instant where the UTC date is already a
   day ahead of the New York date (for example 02:00 UTC), the dates follow New York's date, not UTC's.
3. **SC0002 — Metric averages for 30 days.** `GET /averages?zip=10001&days=30&units=metric` returns `200`. The period
   is the 30 local dates ending yesterday. The averages carry `°C`, `mm`, `km/h` and `%`, each with `days` = 30 and
   each the mean of the stub's values. The response carries the attribution. The stub receives
   `temperature_unit=celsius`, `wind_speed_unit=kmh` and `precipitation_unit=mm`. `units=METRIC` and `units=Metric`
   are accepted the same way.
4. **SC0003 — All invalid fields in one error.** `GET /averages?zip=99999&days=45&units=kelvin` returns `400` with an
   `errors` object holding exactly `zip`, `days` and `units`, each with its plain-words message. There is no
   `averages`, and the stub is not called.
5. **SC0003 — Input rules.** Each of these is a `400` with the matching message for the field named:
   - `zip`:
     - `2134` and `abcde` give `Zip code must be a 5-digit US zip code.`
     - `00000` gives `Zip code is not a known US zip code.`
   - `days`:
     - leaving `days` out gives `Days must be a whole number from 1 to 30.` (still `400` with `errors.days`, not
       Spring's default error)
     - `0`, `31` and `7.5` give the same message.
   - `units`:
     - `kelvin` gives `Units must be imperial or metric.`

   Each of these is accepted (`200`): `zip= 10001 ` (spaces around it), `zip=10001-1234` (ZIP+4), `days=1` and
   `days=30`.
6. **SC0004 — No data for the location.** When the stub returns `null` for every measurement on every date in the
   period, the response is `404` with `detail` `No weather data is available for this location.` It has no `errors`
   property and no averages.
   - **Boundary:** when the stub has readings for only one measurement (say temperature) and `null` for the other
     three on every date, the response is `200`, not `404`. Temperature is `available: true`. Rainfall, wind and
     humidity are each `available: false` with `value: null` and `days: 0`, and `missingData` is a non-blank
     sentence.
7. **SC0005 — Weather source unavailable.** Each of these returns `503` with `detail`
   `Weather data can't be fetched right now. Please try again later.` and no averages:
   - `open-meteo.base-url` points at a port where nothing listens;
   - the stub delays its answer past `open-meteo.timeout`.

   The request finishes soon after the timeout and does not hang.

## Also required by the item (no approved scenario of their own)

These come from the item and the design doc, so they are not new requirements. They have no approved scenario of
their own. Each is tied to the nearest scenario's contract, and the implementer proves it with unit tests. The
scenario tests above need not cover them.

- **Partial missing data** (contract of SC0001, SC0002 and SC0004):
  - Averages use only the days that have a reading, and each average's `days` is that count.
  - `missingData` is a plain-words sentence naming the measurements and dates that are missing.
  - A measurement with no readings in the period is `available: false` with `value: null` and `days: 0`, as long as
    at least one other measurement has a reading. When none do, it is the SC0004 error.
- **Full precision** (SC0001, SC0002): the API never rounds.
- **No caching** (SC0001, SC0002, SC0005): every request calls Open-Meteo. Nothing is stored between requests.

## Paths the build may change

- `api/src/main/java/dev/weather/averages/**`: the new slice (all four layers).
- `api/src/main/resources/application.properties`: the `open-meteo.*` defaults.
- `api/src/main/resources/averages/**`: the bundled zip table.
- `api/src/test/java/dev/weather/averages/**`:
  - scenario tests: `AveragesApiIT.java` and helpers or the stub in `dev.weather.averages.it`;
  - unit tests: `*Test.java`.

Nothing else changes. That rules out `api/pom.xml`, the architecture rules, the greeting slice, `WeatherApplication`
and anything under `ui/`.

## Out of scope

- The Weather web page, its dev proxy and any `ui/` change. That is a separate item.
- Cross-origin (CORS) access and how the page reaches the API outside local development (on the later list).
- Caching of Open-Meteo results.
- Picking arbitrary past dates, and windows longer than 30 days.
- Places outside the zip code table, and any geocoding beyond the bundled table.
- Rate limiting, authentication, and the local run script.
