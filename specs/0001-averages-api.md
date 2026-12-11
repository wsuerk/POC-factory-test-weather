---
title: Averages API
scenarios: [SC0001, SC0002, SC0003, SC0004, SC0005]
depends_on: []
allowed_paths: ['api/src/main/**', 'api/src/test/**']
---

# 0001. Averages API

`GET /averages` returns running averages of temperature, rainfall, wind and humidity for a US zip code. They cover
the last 1 to 30 full days, ending yesterday. The API fetches daily readings from Open-Meteo on every request and
stores no weather data (ADR 0001). It lives in `api/` under the package root `dev.weather.api` (ADR 0002).

This is the only spec for the item. The item is the API. The Weather web page is a separate part, and it reads this
contract at the relative path `/averages`.

## How this spec supports each scenario

- **SC0001:** with no units given, the API answers for the 7 full days ending yesterday. It gives the period, the four
  imperial averages with their units, and the Open-Meteo credit (criteria A1–A6, D1).
- **SC0002:** with `units=metric` and `days=30`, it gives the same response shape with metric units, and asks
  Open-Meteo for metric values (A1–A6, D1).
- **SC0003:** checks all three inputs before it fetches anything. Every invalid field goes into one 400 response,
  with a plain-words message per field and no averages (V1–V5).
- **SC0004:** averages each measurement over the days that have a reading. A measurement with no readings is marked
  unavailable, and every gap is listed in plain words (M1–M5).
- **SC0005:** when Open-Meteo can't be reached, doesn't answer within the timeout, or answers badly, the API returns
  one 503 response saying weather data can't be fetched right now, with no averages (U1–U4).

The item's "no data for the location" case has no scenario code of its own. It is the boundary of SC0004: when all
four measurements have no readings, the answer is an error, not a 200 with four unavailable measurements (M6). Its
tests are mapped under SC0004.

## Decisions made in this spec

No ADR covers these. They are fixed here so the holdout tests and the build agree.

1. **Zip code to centre point, and what "known zip" means.** The API reads a table of zip codes bundled in the jar,
   so it can check a zip together with the other inputs, without any network call. The table comes from the US
   Census Bureau 2020 Gazetteer ZCTA file (`2020_Gaz_zcta_national.txt`, public domain), from
   `https://www2.census.gov/geo/docs/maps-data/data/gazetteer/2020_Gazetteer/2020_Gaz_zcta_national.zip`. The build
   converts it to:
   - path `api/src/main/resources/zip/zcta-centroids.csv`, UTF-8
   - header row `zip,latitude,longitude`, then one row per ZCTA, taken from `GEOID`, `INTPTLAT` and `INTPTLONG`
   - zips stored as 5-character strings, keeping leading zeros (for example `00601`)
   - at least 30,000 data rows (the source has 33,144)

   When converting, note that the source is tab-separated and its lines end in trailing spaces. Some longitudes start
   with `+`, for example in Guam.

   A zip is "known" when it appears in this table, and its centre point is the table's latitude and longitude.
   Checked against the source on 2026-12-11:
   - `10001` (New York, NY) is at 40.750636, −73.997177, and `90210` (Beverly Hills, CA) is at 34.100517, −118.41463.
   - `00601` (Puerto Rico) and `96799` (American Samoa) are present.
   - `00000` and `99999` are absent.
2. **"Today".** Today is the calendar date in the `Pacific/Pago_Pago` time zone (UTC−11, no daylight saving), read
   from a single `java.time.Clock` bean. That is the furthest-behind zone of any place in the table, so the period
   never includes any covered location's current local day.
   - The cost: when a caller's local date is ahead of Pago Pago's date, the period ends two days back, not yesterday.
     On the US mainland that happens only for a few hours after local midnight; in Guam and the Northern Mariana
     Islands it is most of the day.
   - The application defines one `Clock` bean (the system clock), and tests replace it with a `@Primary` fixed clock in
     a `@TestConfiguration`. Nothing else in the API reads the system time.
3. **Rainfall** is Open-Meteo's daily `precipitation_sum`, the total precipitation for the day as liquid water.
4. **Units conversion is done by Open-Meteo.** The API asks Open-Meteo for values in the caller's units and averages
   them as received. It does no conversion of its own.
5. **Rounding.** The item doesn't ask for any rounding, but the contract needs a fixed precision. Averages are
   rounded half-up: rainfall to 2 decimals, and temperature, wind and humidity to 1 decimal.

## Contract

### Request

`GET /averages?zip=<zip>&days=<days>[&units=<units>]`

| Parameter | Required | Valid values                                                            |
| --------- | -------- | ----------------------------------------------------------------------- |
| `zip`     | yes      | a 5-digit string that is a known zip (Decision 1)                       |
| `days`    | yes      | a whole number from 1 to 30, written in decimal digits (e.g. `7`, `30`) |
| `units`   | no       | `imperial` (default when absent) or `metric`, lowercase                 |

### Success: `200 OK`, `application/json`

Example for `zip=10001&days=7`, with today being 2026-12-11:

```json
{
  "zip": "10001",
  "units": "imperial",
  "days": 7,
  "startDate": "2026-12-04",
  "endDate": "2026-12-10",
  "averages": {
    "temperature": { "value": 47.3, "unit": "°F",  "days": 7, "available": true },
    "rainfall":    { "value": 0.11, "unit": "in",  "days": 7, "available": true },
    "wind":        { "value": 7.8,  "unit": "mph", "days": 7, "available": true },
    "humidity":    { "value": 67.1, "unit": "%",   "days": 7, "available": true }
  },
  "missingData": [],
  "attribution": {
    "text": "Weather data by Open-Meteo.com",
    "url": "https://open-meteo.com/",
    "licence": "CC BY 4.0"
  }
}
```

Units per system:

| Measurement   | `imperial` | `metric` |
| ------------- | ---------- | -------- |
| `temperature` | `°F`       | `°C`     |
| `rainfall`    | `in`       | `mm`     |
| `wind`        | `mph`      | `km/h`   |
| `humidity`    | `%`        | `%`      |

An unavailable measurement has the form `{ "value": null, "unit": "%", "days": 0, "available": false }`, keeping its
unit.

### Errors

Every error body has `error` (a fixed code), `message` (plain words) and no `averages` key.

| Case                                | Status | `error`              | Body                                                                                           |
| ----------------------------------- | ------ | -------------------- | ---------------------------------------------------------------------------------------------- |
| Invalid input                       | 400    | `invalid-input`      | `message`, plus `fieldErrors`: an array of `{ "field": "zip" \| "days" \| "units", "message" }` |
| No data for the location            | 404    | `no-data`            | `message` is exactly `No weather data is available for this location.`                         |
| Weather source unavailable          | 503    | `source-unavailable` | `message` says weather data can't be fetched right now                                         |

### Upstream request (Open-Meteo)

`GET {base-url}/v1/forecast` with these query parameters (their order is not fixed):

- `latitude`, `longitude`: the zip's centre point from the table
- `daily=temperature_2m_mean,precipitation_sum,wind_speed_10m_mean,relative_humidity_2m_mean`
- `start_date`, `end_date`: the period, as `yyyy-MM-dd`
- `timezone=auto`
- imperial: `temperature_unit=fahrenheit`, `wind_speed_unit=mph`, `precipitation_unit=inch`
- metric: `temperature_unit=celsius`, `wind_speed_unit=kmh`, `precipitation_unit=mm`

The response to read (checked against the live service on 2026-12-11). Gaps show up as `null` values or as dates
missing from `time`:

```json
{
  "daily": {
    "time": ["2026-12-04", "2026-12-05"],
    "temperature_2m_mean": [52.2, null],
    "precipitation_sum": [0.016, 0.185],
    "wind_speed_10m_mean": [5.7, 7.6],
    "relative_humidity_2m_mean": [73, 78]
  }
}
```

Configuration in `api/src/main/resources/application.properties`, which tests can override (for example with
`@DynamicPropertySource` or `@SpringBootTest(properties = ...)`):

- `weather.open-meteo.base-url`, default `https://api.open-meteo.com`
- `weather.open-meteo.timeout`, a `java.time.Duration`, default `10s`, used for both connecting and reading

## Criteria

### Averages (SC0001, SC0002)

- **A1** (SC0001, SC0002): `GET /averages` with a known `zip` and valid `days` returns 200 with the JSON shape above.
  `zip`, `units` and `days` echo the request, and `units` is `imperial` when the caller gave none.
- **A2** (SC0001, SC0002): `endDate` is yesterday and `startDate` is `endDate − (days − 1)` (Decision 2), so the period
  is exactly `days` full days and never includes today. For example, if today is 2026-12-11, `days=7` gives
  2026-12-04 to 2026-12-10, and `days=30` gives 2026-11-11 to 2026-12-10.
- **A3** (SC0001, SC0002): the API sends exactly one upstream request, as described above. It uses the zip's centre
  point, the period dates, and the unit parameters for the requested system.
- **A4** (SC0001, SC0002): each average is the arithmetic mean of that measurement's non-null daily values inside the
  period, rounded as set in Decision 5. `unit` follows the units
  table, and `days` is the number of values averaged. With nothing missing, `days` equals the requested `days` for all
  four.
- **A5** (SC0001, SC0002): `attribution.text` credits Open-Meteo (it contains `Open-Meteo`), `attribution.url` is
  `https://open-meteo.com/`, and `attribution.licence` is `CC BY 4.0`. Every 200 response has it.
- **A6** (item text "no weather data is stored", no scenario code of its own): nothing from the upstream response or the averages is cached or stored between requests.
  Two identical requests make two upstream calls.

### Input validation (SC0003)

- **V1** (SC0003): `zip` is invalid when it is missing, not exactly 5 digits, or not in the table. For example,
  `ABCDE`, `1234`, `00000` and `99999` are all invalid.
- **V2** (SC0003): `days` is invalid when it is missing, not a whole number (for example `abc` or `7.5`), or outside
  1–30 (for example `0`, `31` or `45`).
- **V3** (SC0003): `units` is invalid when it is present but not `imperial` or `metric` (for example `kelvin`).
- **V4** (SC0003): all three fields are checked together. The 400 response has one `fieldErrors` entry for each
  invalid field and none for valid fields. Each entry's `field` is the parameter name. Each `message` is a non-blank
  plain-words sentence saying what is wrong and what is allowed, with no exception or class names. The `message` for
  `days` mentions `1` and `30`. The `message` for `units` mentions `imperial` and `metric`.
- **V5** (SC0003): when any input is invalid, the API makes no upstream call and the body has no `averages`.

### Missing data (SC0004; M6 is the item's no-data case)

- **M1** (SC0004): a day counts for a measurement only when its date is inside the period, appears in `daily.time`, and
  has a non-null value for that measurement. Dates outside the period are ignored. Period dates missing from `time`
  count as missing for all four measurements.
- **M2** (SC0004): each measurement's average and `days` use only the days that count (A4). A measurement can have a
  `days` value lower than the requested `days`.
- **M3** (SC0004): a measurement with no counting days is `available: false` with `value: null` and `days: 0`, never
  a number.
- **M4** (SC0004): `missingData` holds one plain-words note for each measurement with fewer days than requested, and is
  `[]` when nothing is missing.
  - A partly missing measurement's note names it (`Temperature`, `Rainfall`, `Wind` or `Humidity`) and lists every
    missing date as `yyyy-MM-dd`. For example: `Temperature readings are missing for 2026-12-05, 2026-12-06.`
  - A wholly missing measurement's note names it and says it has no readings. For example:
    `No humidity readings are available for this period.`
- **M5** (SC0004): a partial-data response is still 200 and has the attribution.
- **M6** (item text, boundary of SC0004): when all four measurements have no counting days, the API returns the 404
  `no-data` error with the exact message above and no `averages`. This includes a 2xx upstream body with no `daily`
  object or an empty `time`.

### Weather source unavailable (SC0005)

- **U1** (SC0005): if the upstream connection fails (for example, the base URL points to a closed port), the API
  returns the 503 `source-unavailable` error.
- **U2** (SC0005): if the upstream server doesn't answer within `weather.open-meteo.timeout`, the API returns the same
  503 error. The request does not hang past the timeout.
- **U3** (SC0005): an upstream non-2xx status, or a body that isn't valid JSON, also gives the 503 error.
- **U4** (SC0005): the 503 `message` is plain words, for example `Weather data can't be fetched right now. Please try
  again later.` It includes no stack trace, exception text or upstream URL, and the body has no `averages`.

## Testing notes

The tests must not touch the network (see the test-writer brief).

- Run the app with `@SpringBootTest(webEnvironment = RANDOM_PORT)` and call it with the JDK's `java.net.http.HttpClient`
  or Spring's `RestClient`. Stub Open-Meteo with a JDK `com.sun.net.httpserver.HttpServer` on port 0, and point
  `weather.open-meteo.base-url` at it. This is expected to need no new dependency.
- Fix today with a `@Primary` `Clock` bean (see the last note for an example).
- For U2, set `weather.open-meteo.timeout` to about `1s` and have the stub wait longer.
- Tests may assert on `error` codes, `field` names, statuses, units, dates and day counts. For messages, they may
  assert only the parts fixed here: the exact no-data message, the dates and measurement names in notes, and the
  `1`/`30` and `imperial`/`metric` mentions. Measurement names are matched case-insensitively.
- Assert the exact rounded averages (Decision 5). Choose stub values whose mean doesn't fall on a rounding tie.
- Fix today with a clock like `Clock.fixed(Instant.parse("2026-12-11T22:00:00Z"), ZoneOffset.UTC)`, which is
  11:00 on 2026-12-11 in Pago Pago. Then `days=7` gives 2026-12-04 to 2026-12-10.

## Paths the build may change

- `api/src/main/**`: source, the bundled zip table and `application.properties`
- `api/src/test/**`: tests

Suggested layout, which keeps the ArchUnit rules: controller `dev.weather.api.averages.AveragesController`; the zip
table in `dev.weather.api.location`; the Open-Meteo client in `dev.weather.api.openmeteo`; feature packages with no
cycles. No change to `api/pom.xml` is expected, since `spring-boot-starter-web` should bring the HTTP client and JSON
support. If a change turns out to be needed, raise a maintenance request rather than working around it.

## Out of scope

- The Weather web page (`ui/`), including showing field errors, notes and the credit, and any dev proxy for `/averages`.
- CORS, authentication, rate limiting, and caching of any kind.
- Any average other than the four whole-period means: no per-day series, minimums, maximums or trends.
- Zip codes that are not ZCTAs (for example, PO-box-only zips) and places outside the Census ZCTA file.
- Retries against Open-Meteo, and any weather source other than Open-Meteo.
- Removing or changing the existing `/hello` endpoint.
