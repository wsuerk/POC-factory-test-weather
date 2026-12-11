---
title: Weather averages web page
scenarios: [SC0006, SC0007, SC0008, SC0009, SC0010]
depends_on: []
allowed_paths: ['ui/src/**', 'ui/public/**']
---

# 0002. Weather averages web page

This is a simple Angular page in `ui/` (ADR 0001, ADR 0002). Weather hobbyists type in a US zip code, a number of
days and a units choice, and the page shows the running averages that the Averages API returns. The page stores no
weather data. It gets everything from the Averages API with `GET /averages`, at the relative path ADR 0002 sets.

This is the only spec for the item. The Averages API (`api/`) already returns everything these scenarios need, so the
item has no API part to build. Every scenario is delivered and tested here, through the page.

## How this spec supports each scenario

- **SC0006:** with imperial units (the starting choice) and 7 days, the page sends the request and shows the period's
  start and end dates. It shows the four averages with the units the API gives (°F, in, mph, %), and the Open-Meteo
  CC BY 4.0 credit exactly as the API gives it (criteria I1–I4, R1–R6).
- **SC0007:** with metric units, the page shows the averages with the API's metric units (°C, mm, km/h) and the
  credit. Humidity, which the API marks unavailable, is shown as unavailable rather than as a number. The API's
  plain-words notes about missing data appear next to the results (I1–I3, R1–R7, M1–M2).
- **SC0008:** with a zip that isn't valid and 45 days, the page sends both values to the API exactly as typed, with no
  checking of its own. It shows each problem the API reports next to the matching field, and no averages (I3–I4,
  E1–E3).
- **SC0009:** when the API answers that it has no data for the location, the page shows the API's message and no
  averages (E4).
- **SC0010:** when the API answers that weather data can't be fetched right now, the page shows the API's message and
  no averages (E5).

The item also describes behaviour that no scenario covers: the fields keep their values, the waiting note shows and
the button is turned off while a request is out, old answers are cleared, and the averages service can't be reached.
That behaviour is part of this item, so it is specified here as well (criteria I5, W1–W4, E6). Tests for it carry
no scenario code.

## Decisions made in this spec

No ADR covers these. They are fixed here so that the holdout tests and the build agree.

1. **Where the page lives.** The whole page is rendered by the root component `App` (`ui/src/app/app.ts`, selector
   `app-root`). It may use child components, services and other files under `ui/src/app/`, but creating `App` in a
   test must render the whole working page. The page keeps the existing `<h1>` with the text `Weather`.
2. **HTTP.** The page calls the API through Angular's `HttpClient` (`@angular/common/http`).
   - `ui/src/app/app.config.ts` adds `provideHttpClient()` to the application providers.
   - `App` and its children must not provide `HttpClient` themselves, so that tests can supply `provideHttpClient()`
     and `provideHttpClientTesting()` in `TestBed` and answer requests with `HttpTestingController`. Tests never
     touch the network.
   - No new npm dependencies are needed: `@angular/common` and `@angular/forms` are already in `ui/package.json`.
3. **The test seam.** Tests find the page's elements by these `data-testid` attributes. The visible texts given here
   are fixed too.

   | `data-testid`         | Element                                                                                           |
   | --------------------- | ------------------------------------------------------------------------------------------------- |
   | `zip-input`           | `<input type="text">` for the zip code, with a `<label>` reading `Zip code`                        |
   | `days-input`          | `<input type="text" inputmode="numeric">` for the day count, with a `<label>` reading `Days`       |
   | `units-imperial`      | `<input type="radio" name="units" value="imperial">`, labelled `Imperial`, checked at first        |
   | `units-metric`        | `<input type="radio" name="units" value="metric">`, labelled `Metric`                              |
   | `submit`              | the form's `<button type="submit">`, reading `Get averages`                                        |
   | `zip-error`           | the zip field's error message, placed right after the zip input                                    |
   | `days-error`          | the days field's error message, placed right after the days input                                  |
   | `units-error`         | the units field's error message, placed right after the units radios                               |
   | `fetching`            | the waiting note, whose text is exactly `Fetching averages…` (with the single character `…`)      |
   | `results`             | the block holding a successful answer                                                              |
   | `start-date`          | inside `results`: the period's start date                                                          |
   | `end-date`            | inside `results`: the period's end date                                                            |
   | `temperature`         | inside `results`: the temperature average, as in Decision 5                                        |
   | `rainfall`            | inside `results`: the rainfall average                                                             |
   | `wind`                | inside `results`: the wind average                                                                 |
   | `humidity`            | inside `results`: the humidity average                                                             |
   | `missing-data`        | inside `results`: a list with one `<li>` per entry of `missingData`, shown only when it has entries |
   | `attribution`         | inside `results`: the credit, as in Decision 6                                                     |
   | `page-error`          | the message for an error that is not about one field (no data, service down, can't be reached)    |

   An element that has nothing to show is left out of the DOM (`@if`), not hidden with CSS. This applies to an empty
   error, the waiting note when nothing is pending, and `results` when there is no successful answer.

   Tests drive the form by setting an input's `value` and dispatching an `input` event, by clicking a radio, and by
   clicking `submit` (or submitting the form). They read the text with `textContent`, trimmed.
4. **Input goes to the API untouched.** The form has `novalidate`. The inputs carry no `required`, `min`, `max`,
   `pattern` or `maxlength`, and the page does no checking, trimming or converting. The request is
   `GET /averages?zip=<zip as typed>&days=<days as typed>&units=<imperial|metric>`, built with `HttpClient`'s
   `params`, so that it is URL-encoded. The URL path is exactly `/averages` (relative, ADR 0002).
5. **How an average is shown.** Each average element holds the value and its unit, separated by one space:
   - temperature, wind and humidity have one decimal place, and rainfall has two (`value.toFixed(1)` or
     `value.toFixed(2)`). JSON `70` shows as `70.0` and `0.1` shows as `0.10`.
   - the unit is the average's `unit` from the response, as returned, and is never chosen by the page.
   - Examples: `42.3 °F`, `0.12 in`, `8.4 mph`, `71.5 %`, `5.7 °C`, `3.05 mm`, `13.5 km/h`.

   An average whose `available` is `false` shows exactly `Unavailable`, with no number and no unit. The measurement's
   name (`Temperature`, `Rainfall`, `Wind`, `Humidity`) is shown as a label beside each element, outside the
   `data-testid` element.

   The start and end dates show the API's `startDate` and `endDate` strings as returned (for example `2026-12-03`).
6. **How the credit is shown.** The `attribution` element contains the API's `attribution.text`, which is a link
   (`<a>`) whose `href` is `attribution.url`, followed by the API's `attribution.licence`. All three are used exactly
   as returned, with nothing hardcoded. With the current API that reads `Weather data by Open-Meteo.com CC BY 4.0`,
   and the link goes to `https://open-meteo.com/`.
7. **The 20-second limit.** The request uses rxjs `timeout(20000)`. When no answer arrives within 20 seconds, the
   page treats the request as unreachable (E6). Tests check this with Jest fake timers (`jest.useFakeTimers()`); the
   test setup is zoneless, so `fakeAsync` is not available.
8. **Unexpected answers.** Any failure that doesn't match E1, E4 or E5 shows the unreachable message (E6), so the
   page never ends up blank. That includes a network error (status 0), the time limit, and any other status or body.

## The Averages API contract the page reads

This contract is already served by `api/` (`AveragesController`, `AveragesResponse`, `ErrorResponse`). Tests stub
these bodies with `HttpTestingController`.

**200, success:**

```json
{
  "zip": "10001",
  "units": "metric",
  "days": 7,
  "startDate": "2026-12-03",
  "endDate": "2026-12-09",
  "averages": {
    "temperature": { "value": 5.7, "unit": "°C", "days": 6, "available": true },
    "rainfall": { "value": 3.05, "unit": "mm", "days": 6, "available": true },
    "wind": { "value": 13.5, "unit": "km/h", "days": 6, "available": true },
    "humidity": { "value": null, "unit": "%", "days": 0, "available": false }
  },
  "missingData": [
    "Temperature readings are missing for 2026-12-05.",
    "No humidity readings are available for this period."
  ],
  "attribution": { "text": "Weather data by Open-Meteo.com", "url": "https://open-meteo.com/", "licence": "CC BY 4.0" }
}
```

With imperial units, the units are `°F`, `in`, `mph` and `%`. When nothing is missing, `missingData` is `[]`.

**400, rejected input:**

```json
{
  "error": "invalid-input",
  "message": "Some of the request's values are not valid.",
  "fieldErrors": [
    { "field": "zip", "message": "Enter a known 5-digit US zip code." },
    { "field": "days", "message": "Enter a whole number of days from 1 to 30." }
  ]
}
```

`field` is `zip`, `days` or `units`.

**404, no data:** `{ "error": "no-data", "message": "No weather data is available for this location." }`

**503, service down:** `{ "error": "source-unavailable", "message": "Weather data can't be fetched right now. Please try again later." }`

## Criteria

### Input

- **I1** (SC0006, SC0007): The page shows a zip field, a days field, imperial and metric radios with imperial checked
  at first, and a submit button, as in Decision 3.
- **I2** (SC0006, SC0007): Submitting sends one `GET /averages` request with `zip`, `days` and `units`, as in
  Decision 4. `units` is `imperial` by default, and `metric` once Metric is chosen.
- **I3** (SC0006, SC0007, SC0008): Values reach the API exactly as typed. For example, zip `1234X` and days `45` are
  sent as `zip=1234X&days=45`, with no check on the page that stops or changes them (Decision 4).
- **I4** (SC0006, SC0008): After a successful answer, and after a rejected one, the zip and days fields still hold
  what the user typed, and the chosen units radio is still checked.
- **I5** (item): The same holds after every other kind of answer: no data, service down, or can't be reached.

### Waiting

- **W1** (item): From the moment of submitting until the answer or failure arrives, `fetching` shows
  `Fetching averages…` and the submit button is `disabled`.
- **W2** (item): When the answer arrives, or the request fails or times out, `fetching` is gone and the submit button
  is enabled again.
- **W3** (item): When the user submits again, the earlier `results`, `page-error` and field errors leave the DOM as
  soon as the new request starts, before its answer arrives.
- **W4** (item): The page only shows the answer to the latest request. While a request is pending, submitting the
  form (for example with Enter in a field) sends no second request.

### Results

- **R1** (SC0006, SC0007): A 200 answer shows `results` with `start-date` and `end-date` set to the API's `startDate`
  and `endDate`.
- **R2** (SC0006, SC0007): `temperature`, `wind` and `humidity` show their value to one decimal place, and `rainfall`
  to two, each followed by the unit the API returns (Decision 5).
- **R3** (SC0006): With an imperial answer, the elements show `°F`, `in`, `mph` and `%`. For example, temperature
  `42.3` shows `42.3 °F`, rainfall `0.1` shows `0.10 in`, wind `8.4` shows `8.4 mph`, and humidity `71` shows
  `71.0 %`.
- **R4** (SC0007): With a metric answer, the elements show `°C`, `mm` and `km/h`. For example: `5.7 °C`, `3.05 mm`,
  `13.5 km/h`.
- **R5** (SC0006, SC0007): The unit labels are taken from the response and are not chosen from the radio. A response
  whose units differ from the radio choice still shows the response's units.
- **R6** (SC0006, SC0007): `attribution` shows the API's credit exactly as returned, as in Decision 6. It shows with
  every successful answer.
- **R7** (SC0007): An average with `available: false` shows `Unavailable` and no number, whatever its `value`.

### Incomplete data

- **M1** (SC0007): When `missingData` has entries, `missing-data` sits inside `results` and lists each entry's text
  exactly as returned, in order, one per `<li>`.
- **M2** (SC0006): When `missingData` is empty, there is no `missing-data` element.

### Errors

- **E1** (SC0008): A 400 answer with `error: "invalid-input"` shows each `fieldErrors[].message` in the matching
  `zip-error`, `days-error` or `units-error` element. A field with no entry shows no error element.
- **E2** (SC0008): After a 400 answer there is no `results` element and no averages.
- **E3** (SC0008): After a 400 answer there is no `page-error` element: the problems show only next to their fields.
- **E4** (SC0009): A 404 answer with `error: "no-data"` shows the API's `message` in `page-error`, and there is no
  `results` element.
- **E5** (SC0010): A 503 answer with `error: "source-unavailable"` shows the API's `message` in `page-error`, and there
  is no `results` element.
- **E6** (item): When the API can't be reached (a network error, status 0), when no answer arrives within 20 seconds
  (Decision 7), or for any other unexpected answer (Decision 8), `page-error` shows exactly
  `The averages service can't be reached right now. Please try again in a few minutes.` There is no `results`
  element.

## Paths the build may change

- `ui/src/**` (source in zone `ui-source`; Jest `*.spec.ts` tests beside the code, in zone `ui-tests`)
- `ui/public/**`

The existing test `ui/src/app/app.spec.ts` creates `App` with only `imports: [App]` and expects the `<h1>` text
`Weather`. Once `App` injects `HttpClient`, that setup has no HTTP provider. The test-writer adds
`provideHttpClient()` and `provideHttpClientTesting()` to its `TestBed` providers and keeps both of its assertions.
Every test that creates `App` supplies those two providers itself (Decision 2).

## Out of scope

- **Any change to the Averages API** (`api/`). The contract above is used as it is.
- **Serving the page and the API from different origins.** The page calls the relative path `/averages`, as ADR 0002
  decides. So it works when the page and the API are served separately behind one origin, for example through a
  reverse proxy. Calling the API on another origin would need a dev-server proxy (`ui/angular.json` or a proxy file in
  `ui/`) or CORS plus a configurable API address. That would change ADR 0002 and files outside this build's zones, and
  it needs its own decision and item.
- **Checking input on the page.** The API decides what is valid (item; Decision 4).
- **Storing or caching** any weather data or past requests.
- **Styling beyond a plain, readable layout.** No design system, charts or extra pages.
- **Converting units or rounding on the page,** beyond showing the API's value to the fixed number of decimals.
