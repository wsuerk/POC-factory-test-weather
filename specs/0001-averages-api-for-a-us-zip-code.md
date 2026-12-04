---
title: Averages API for a US zip code
item: Averages API for a US zip code
scenarios: [SC0001, SC0002, SC0003, SC0004, SC0005, SC0006, SC0007, SC0008, SC0009, SC0010, SC0011, SC0012, SC0013]
depends_on: []
allowed_paths:
  - api/src/main/java/com/weather/api/averages/**
  - api/src/main/resources/application.properties
  - api/src/test/java/com/weather/api/averages/**
---

# Averages API for a US zip code

An API endpoint that takes a US zip code, a number of days (1 to 30) and an optional units choice. For each request it
looks up the zip code's location, fetches the daily readings from Open-Meteo for the full days ending yesterday, and
returns one average each for temperature, rainfall, wind and humidity over the period. It stores no weather data.

This item asks only for the API, so this is one spec for `api/`. The web page (`ui/`) is out of scope: no scenario asks
for it.

## Decisions this spec takes

These settle the item's open questions for this spec. On 2026-12-04 the zip lookup and the daily fields were checked
against the live Open-Meteo services. How Open-Meteo reports a missing reading was not seen live, so the rules below
treat a `null` value and an absent date the same way.

- **Zip code to location.** Use the Open-Meteo Geocoding API:
  `GET {geocoding-base-url}/v1/search?name=<5-digit zip>&countryCode=US&count=10`.
  - The location is the first entry in `results` whose `country_code` is `US` and whose `postcodes` array contains the
    zip code. It gives `latitude`, `longitude` and `timezone`, which is an IANA zone such as `America/New_York`.
  - If `results` is missing or empty, or no entry matches, the zip code doesn't exist. For example, `00000` returns
    `{"generationtime_ms":0.05}` with no `results`.
- **Weather readings.** Use the Open-Meteo Forecast API, which covers recent past days up to and including yesterday:
  `GET {forecast-base-url}/v1/forecast?latitude=..&longitude=..&timezone=<location timezone>&start_date=YYYY-MM-DD&end_date=YYYY-MM-DD&daily=temperature_2m_mean,rain_sum,wind_speed_10m_mean,relative_humidity_2m_mean`.
  - Imperial requests also send `temperature_unit=fahrenheit&wind_speed_unit=mph&precipitation_unit=inch`.
  - Metric requests send no unit parameters, so Open-Meteo answers in °C, mm and km/h.
  - The response carries `daily.time`, an array of dates, plus one array per field. Each array holds a number or
    `null` for each date.
  - "Rainfall" means `rain_sum`, the rain only, not total precipitation.
- **Credit.** Every 200 response ends with an `attribution` field crediting Open-Meteo under CC BY 4.0 (text below).
- **No caching.** Every request fetches fresh data. Keeping fetched results is out of scope.

## The endpoint

`GET /averages?zip=<zip>&days=<days>&units=<units>`, in feature package `com.weather.api.averages`. The controller is
named `AveragesController`.

| Parameter | Rule |
|---|---|
| `zip` | Required. Leading and trailing whitespace is removed first. It must then be five digits (`10001`) or ZIP+4 (`10001-1234`). ZIP+4 is cut to its first five digits. Anything else is invalid, for example missing, `1234`, `ABCDE`, `123456` or `10001-12`. |
| `days` | Required. A whole number from 1 to 30 in plain decimal digits. Anything else is invalid, for example missing, `0`, `31` or `abc`. |
| `units` | Optional. `imperial` or `metric`, in any letter case (`METRIC` is accepted). If it is absent, `imperial` is used. Anything else is invalid, for example `kelvin`. |

### Success: HTTP 200, `application/json`

```json
{
  "zipCode": "10001",
  "units": "imperial",
  "startDate": "2026-11-27",
  "endDate": "2026-12-03",
  "averages": {
    "temperature": { "value": 46.6, "unit": "°F" },
    "rainfall":    { "value": 0.1,  "unit": "in" },
    "wind":        { "value": 9.2,  "unit": "mph" },
    "humidity":    { "value": 67.1, "unit": "%" }
  },
  "messages": [],
  "attribution": "Weather data by Open-Meteo.com (https://open-meteo.com/), licensed under CC BY 4.0 (https://creativecommons.org/licenses/by/4.0/)."
}
```

- `zipCode` is the normalized five-digit zip code.
- `units` is `imperial` or `metric`, in lower case.
- Unit labels:
  - Imperial: temperature `°F`, rainfall `in`, wind `mph`, humidity `%`.
  - Metric: temperature `°C`, rainfall `mm`, wind `km/h`, humidity `%`.
- `value` is a JSON number rounded to the nearest one decimal place. When a metric has no readings in the period,
  `value` is JSON `null`.
  - Test fixtures should avoid means that fall exactly halfway, so tests don't depend on how ties round.
- `messages` is always present. It is an empty array when every reading is there.
- The members appear in the order shown, so `attribution` is the last member of the serialized body.

### Errors

Every error is a JSON object with a `message` string. A 400 also has a `problems` array.

| Case | Status | Body |
|---|---|---|
| One or more invalid parameters | 400 | `problems` lists one entry per invalid parameter, in the order zip, days, units. `message` is the problems joined with a space. |
| Zip code not found, or Open-Meteo returns no readings at all for the period | 404 | `{"message": "No data found for this location."}` |
| Geocoding or forecast call fails | 503 | `{"message": "Service unavailable."}` |

A failed call is a connection error, a non-2xx status, or a body that can't be read. A 503 body has no averages.

The problem texts, exactly:

- zip: `Zip code is invalid: it must be a five-digit US zip code.`
- days: `Days is required and must be a whole number from 1 to 30.`
- units: `Units must be 'imperial' or 'metric'.`

## Seams for tests

Tests must not touch the network, and they can't see the source, so the build provides these seams.

- **Base URLs.** The two Open-Meteo base URLs come from Spring properties:
  - `open-meteo.geocoding-base-url`, defaulting to `https://geocoding-api.open-meteo.com`
  - `open-meteo.forecast-base-url`, defaulting to `https://api.open-meteo.com`

  Both defaults are set in `api/src/main/resources/application.properties`. Tests run a loopback stub server with the
  JDK's `com.sun.net.httpserver.HttpServer`, point both properties at it through `@DynamicPropertySource`, and count
  the requests it receives. "Neither looks up the location nor fetches weather data" means the stub receives zero
  requests. The paths and query parameters are the ones in the decisions above.
- **Clock.** The app defines exactly one bean of type `java.time.Clock` (`Clock.systemUTC()`), and it is the only
  source of "now". Tests replace it with `@TestBean`, returning `Clock.fixed(...)`.
  - Today is the clock's instant converted to the location's `timezone` from geocoding:
    `LocalDate.ofInstant(clock.instant(), ZoneId.of(timezone))`.
  - `endDate` is today minus 1 day, and `startDate` is `endDate` minus (days − 1).
- Tests boot the app with `@SpringBootTest` and `@AutoConfigureMockMvc`.
- No new dependencies. `api/pom.xml` is unchanged; Spring's `RestClient` and the JDK HTTP server are enough.

## Averaging rules

- A **missing day** is a date in the period that is absent from `daily.time`, or present with all four values `null`.
- Each metric is averaged on its own, over the dates that have a non-null value for it.
- **Missing days.** If any day is missing, `messages` holds `No readings for <dates>.`
  - `<dates>` are ISO dates in ascending order, joined with `, `.
- **A metric missing on some days.** If a metric is `null` on some dates that are not missing days, `messages` holds
  `<Metric> is missing for <dates>.`
  - `<Metric>` is one of `Temperature`, `Rainfall`, `Wind` or `Humidity`.
  - Missing days aren't repeated in this message.
- **A metric with no readings at all.** If a metric has no value on any date while other metrics have values, its
  `value` is `null` and `messages` holds `No <metric> readings were found for the period.`, with the metric name in
  lower case.
  - That message replaces the "is missing for" message for that metric.
- If every date in the period is a missing day, the answer is 404 `No data found for this location.`
- Message order: missing days first, then metrics in the order temperature, rainfall, wind, humidity.

## Criteria

Each criterion is tested by the scenario it names.

1. **SC0001.** With "now" `2026-12-04T17:00:00Z`, zip `10001` (timezone `America/New_York`), `days=7` and no units:
   - The response is 200 with `startDate` `2026-11-27`, `endDate` `2026-12-03` and `units` `imperial`.
   - Each of the four averages is the mean of the stubbed values, rounded to one decimal place, with labels `°F`, `in`,
     `mph` and `%`.
   - The forecast request asks for those dates in that timezone, with `temperature_unit=fahrenheit`,
     `wind_speed_unit=mph` and `precipitation_unit=inch`.
   - `attribution` is the last member of the body.
2. **SC0002.** With "now" `2026-12-05T03:00:00Z` (already 5 December in UTC, still 4 December in Seattle), `98101`
   (`America/Los_Angeles`), `days=30` and `units=METRIC`:
   - The response is 200 with `startDate` `2026-11-04`, `endDate` `2026-12-03` and `units` `metric`.
   - The labels are `°C`, `mm`, `km/h` and `%`.
   - The forecast request has no unit parameters.
   - The attribution is last.
3. **SC0003.** A missing zip, and each of `1234`, `ABCDE`, `123456` and `10001-12`, with `days=7`:
   - The response is 400 with `problems` equal to the zip problem only.
   - The stub receives zero requests.
4. **SC0004.** For `00000`, the geocoding stub returns no `results`:
   - The response is 404, and the test asserts the JSON `message` `No data found for this location.` A bare 404 status
     isn't enough, because a missing route also returns 404.
   - No forecast request is made.
5. **SC0005.** Each of these returns 503 `Service unavailable.` with no `averages` member:
   - Geocoding returns a 5xx or can't be reached.
   - Geocoding succeeds and the forecast returns a 5xx or can't be reached.
6. **SC0006.** A valid zip with a missing `days`, and with each of `0`, `31` and `abc`:
   - The response is 400 with `problems` equal to the days problem only.
   - The stub receives zero requests.
7. **SC0007.** `units=kelvin`:
   - The response is 400 with `problems` equal to the units problem only.
   - The stub receives zero requests.
8. **SC0008.** `zip=ABCDE`, `days=0` and `units=kelvin`:
   - The response is one 400 body whose `problems` lists the zip, days and units problems, in that order.
   - The stub receives zero requests.
9. **SC0009.** As SC0001, but `2026-11-29` and `2026-12-01` are missing days. Test both forms: absent from
   `daily.time`, and present with all values `null`.
   - The response is 200 with averages over the other 5 days, rounded and labelled.
   - `messages` contains `No readings for 2026-11-29, 2026-12-01.`
   - The attribution is last.
10. **SC0010.** As SC0001, but humidity is `null` on `2026-11-30` only:
    - Temperature, rainfall and wind are averaged over all 7 days, and humidity over the other 6.
    - `messages` contains `Humidity is missing for 2026-11-30.`
11. **SC0011.** Geocoding finds the zip, but the forecast has every value `null`, or an empty `daily.time`:
    - The response is 404, and the test asserts the JSON `message` `No data found for this location.`
    - The body has no `averages` member.
12. **SC0012.** `zip=" 10001-1234 "` (URL-encoded spaces) with `days=7`:
    - The geocoding request uses `name=10001`.
    - The response matches the `zip=10001` response, including `zipCode` `10001`, the dates and the averages.
13. **SC0013.** As SC0001, but humidity is `null` on every day:
    - The response is 200 with the temperature, rainfall and wind averages.
    - Humidity `value` is `null` with `unit` `%`.
    - `messages` contains `No humidity readings were found for the period.`
    - The attribution is last.

## Paths the build may change

These match the `allowed_paths` in the front matter.

- `api/src/main/java/com/weather/api/averages/**`: controller, validation, Open-Meteo clients, averaging, response
  types and the `Clock` bean, which sits in a `@Configuration` class in this package.
- `api/src/main/resources/application.properties`: the two base-URL properties.
- `api/src/test/java/com/weather/api/averages/**`: tests, including the loopback stub.

## Out of scope

- The web page (`ui/`), and any CORS set-up for it.
- Caching or storing any fetched data, and rate limiting.
- Changes to `api/pom.xml`, the build files or `docs/`.
- Retries, and timeouts tuned beyond the client defaults.
- Locations outside the US, or looking up places by name.
- Any metric besides the four averages, such as minimums, maximums or daily breakdowns.
