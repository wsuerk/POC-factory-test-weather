---
title: Weather averages API endpoint
item: Get weather averages for a zip code over the last N days
scenarios: [SC0050, SC0051, SC0052, SC0053, SC0054, SC0055]
depends_on: []
allowed_paths:
  - api/src/main/**
  - api/src/test/**
---

# Weather averages API endpoint

## Summary

Add an HTTP endpoint to the Spring Boot API (`api/`) that takes a US zip code, a number of days and an optional
units value, fetches fresh readings for that place from Open-Meteo, and returns one average each for temperature,
rainfall, wind and humidity over the whole period. Nothing is stored: every request fetches from Open-Meteo.

This spec delivers the server side of every approved scenario. The web page that lets a user choose units and shows
the result is spec 0002, which depends on this one.

## Contract

`GET /api/weather/averages?zip={zip}&days={days}&units={units}`

- `zip` (required): a US zip code.
- `days` (required): number of full days back, ending yesterday (the period is `today - days` to `today - 1`, in
  the location's local date as reported by Open-Meteo, or UTC if not available).
- `units` (optional): `imperial` or `metric`. Absent means `imperial`. Matching is exact, lower-case.

Success: `200 OK`, JSON:

```json
{
  "zip": "10001",
  "days": 7,
  "startDate": "2026-11-23",
  "endDate": "2026-11-29",
  "units": "imperial",
  "temperature": { "average": 41.3, "unit": "°F" },
  "rainfall":    { "average": 0.08, "unit": "in" },
  "wind":        { "average": 9.7,  "unit": "mph" },
  "humidity":    { "average": 64.2, "unit": "%" }
}
```

Error: a non-2xx status with JSON `{ "error": "<code>", "message": "<human-readable message>" }` and no averages.

## Criteria

1. **Imperial default (SC0050).** With a valid zip, `days=7` and no `units`, the API requests readings from
   Open-Meteo for the 7 full days ending yesterday, asking Open-Meteo for Fahrenheit, inches and mph, and returns
   `200` with `units: "imperial"` and one average each for temperature (`°F`), rainfall (`in`), wind (`mph`) and
   humidity (`%`) over that whole period. `startDate`/`endDate` are the first and last day of that period.
2. **Metric (SC0051).** With a valid zip, `days=30` and `units=metric`, the API requests the 30 full days ending
   yesterday in Celsius, millimetres and km/h, and returns `200` with `units: "metric"` and one average each for
   temperature (`°C`), rainfall (`mm`), wind (`km/h`) and humidity (`%`) over that whole period.
3. **How averages are worked out (SC0050, SC0051).** Each average is a single value for the whole period, not a
   day-by-day series: temperature, wind and humidity are the mean of all readings returned for the period; rainfall
   is the mean of the daily rainfall totals over the days in the period. Readings that Open-Meteo returns as `null`
   are left out of the mean. Values are rounded to one decimal place (two for inches of rainfall).
4. **Zip to location (SC0050, SC0051, SC0053).** A valid zip is resolved to a latitude/longitude through
   Open-Meteo's geocoding service restricted to the US (`countryCode=US`); the readings are then fetched for those
   coordinates. Open-Meteo's base URLs are configuration properties (in `application.properties`) so tests can point
   them at a stub.
5. **Invalid zip (SC0052).** A `zip` that isn't exactly five ASCII digits (for example `1234`, `ABCDE`, `123456`, or
   missing) is rejected with `400 Bad Request`, `error: "invalid_zip"` and a message saying the zip code is invalid.
   Open-Meteo is not called (no geocoding and no readings request).
6. **No data (SC0053).** If geocoding finds no US location for the zip, or Open-Meteo returns no readings for the
   period (empty arrays, or every value `null` for all four measures), the API returns `404 Not Found`,
   `error: "no_data"` and a message saying no data was found for that location and asking the caller to choose a
   different location. No averages are returned.
7. **Source unavailable (SC0054).** If Open-Meteo can't be reached (connection failure or timeout), answers with a
   `5xx`, or answers `429` / reports its request limit has been hit, the API returns `503 Service Unavailable`,
   `error: "source_unavailable"` and a message saying the weather source is currently unavailable. No averages are
   returned. This applies to both the geocoding and the readings call.
8. **Unrecognised units (SC0055).** A `units` value other than `imperial` or `metric` (for example `kelvin`) is
   rejected with `400 Bad Request`, `error: "invalid_units"` and a message saying the units value isn't recognised.
   The API doesn't fall back to imperial and doesn't call Open-Meteo.
9. **No storage.** The API keeps no weather readings or results between requests: two identical requests each call
   Open-Meteo.

## Testing

- A holdout test per scenario (SC0050–SC0055) drives the endpoint through MockMvc with Open-Meteo stubbed (for
  example `MockRestServiceServer` or a stub HTTP server on the configured base URL), and asserts the status, the
  JSON body, the query sent to Open-Meteo (dates, unit parameters), and — for SC0052 and SC0055 — that no request
  reached Open-Meteo.
- Unit tests cover the averaging (including `null` readings and rainfall daily totals) and the period calculation.
- No test may call the real Open-Meteo service.
- Existing architecture rules hold: only `com.example.weather.web` holds controllers and nothing outside it depends
  on it; no package cycles. Put the Open-Meteo client and averaging logic in their own packages under
  `com.example.weather` (for example `...weather.source` and `...weather.averages`).
- Checkstyle and the PIT mutation minimum must pass.

## Paths the build may change

- `api/src/main/**` (including `api/src/main/resources/application.properties`)
- `api/src/test/**`

No new dependencies are needed: Spring Web MVC's `RestClient` and Jackson are already on the classpath through
`spring-boot-starter-webmvc`. `api/pom.xml` is not to change.

## Out of scope

- The web page (spec 0002).
- A dedicated error for `days` outside 1 to 30. The item asks for it but no approved scenario covers it; it should
  be added through its own scenario. The build may still reject such values with `400`, but it is not tested here.
- Caching or keeping fetched results to stay within Open-Meteo's limits.
- Day-by-day or rolling averages; any unit system other than imperial and metric.
- Partial-data reporting (how many days had readings) beyond leaving out `null` readings.
- Non-US locations.
