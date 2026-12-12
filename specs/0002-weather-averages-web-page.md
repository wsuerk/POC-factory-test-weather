---
spec: 0002
item: 483
title: Weather averages web page
part: ui
scenarios: [SC0006, SC0007, SC0008, SC0009, SC0010]
allowed_paths:
  - 'ui/src/app/features/averages/**'
  - 'ui/src/app/app.routes.ts'
  - 'ui/src/app/app.routes.spec.ts'
  - 'ui/e2e/averages.spec.ts'
  - 'ui/e2e/greeting.spec.ts'
---

# Weather averages web page

A page where a weather hobbyist enters a US zip code, a number of days and imperial or metric units, submits, and
sees the running averages the Averages API returns. The page stores no weather data. Every call goes to the relative
path `/averages`, and the page never calls Open-Meteo.

This spec is the web page (`ui/`) part only. The Averages API is a separate backlog item (#482) that this item depends
on. Its code may not be on this branch yet, so the contract the page relies on is written out below. The scenario
tests mock it with `page.route`, so this spec has no `depends_on`. All five approved scenarios are delivered entirely
by this page and proven by Playwright scenario tests in `ui/e2e/averages.spec.ts`.

## Feature slice and layers

This adds a new feature slice, `ui/src/app/features/averages/`, shaped like the `greeting` slice (ADR 0003):

| File | Responsibility |
|---|---|
| `averages-page.ts` / `.html` | The page component. It holds the form, the waiting state and what is shown. It talks only to the service and the error mapping, never to `HttpClient`. |
| `averages.service.ts` | Data access. It makes the feature's only HTTP call, `GET /averages`, with `HttpClient` and RxJS `timeout`. |
| `averages.model.ts` | Types for the success body, the problem body and the page's view of an error. |
| An error-mapping function or class, for example `averages-error.ts` | Turns an `HttpErrorResponse` or timeout into field messages, a form-level message or the "can't be reached" message (see the table below). Keeping this apart from the page keeps the page to one job. |
| Small child components, if the implementer wants them | For example a results component. |
| Unit specs | One next to each file. |

Shell changes:

- `app.routes.ts`: the averages page is lazy-loaded at the root path `''`, because that is the page a hobbyist opens.
  The greeting example moves to the path `'greeting'` and keeps working.
- `app.routes.spec.ts`: updated to match.
- `app.ts`, `app.html` and `app.config.ts` don't change. `provideHttpClient(withFetch())` is already registered.

Use what Angular and RxJS provide:

- `ReactiveFormsModule` (or template-driven forms) for the fields;
- signals for state;
- `HttpClient` with `HttpParams`;
- the `timeout` operator;
- `DecimalPipe` or `Number.prototype.toFixed` for rounding.

Add no new dependencies: `ui/package.json` doesn't change. The dependency-cruiser rules must still pass:

- the feature imports nothing from `features/greeting`;
- the routes load only `features/averages/averages-page.ts`.

## Interface contract the page relies on (Averages API, item #482)

### Request

`GET /averages?zip=<zip>&days=<days>&units=<units>`. The path is relative, with no host, port or base URL, so it works
however the page and the API are served.

- `zip` and `days` are sent exactly as the user typed them, unchecked and untrimmed. That includes empty strings.
- `units` is `imperial` or `metric`.

### Success: `200 OK`

```json
{
  "startDate": "2026-12-05",
  "endDate": "2026-12-11",
  "days": 7,
  "units": "imperial",
  "averages": {
    "temperature": { "value": 48.02857142857143, "unit": "°F", "days": 7, "available": true },
    "rainfall":    { "value": 0.099,             "unit": "in", "days": 7, "available": true },
    "wind":        { "value": 7.7,               "unit": "mph", "days": 7, "available": true },
    "humidity":    { "value": 64.85714285714286, "unit": "%",  "days": 7, "available": true }
  },
  "missingData": null,
  "attribution": {
    "text": "Weather data by Open-Meteo.com, licensed under CC BY 4.0.",
    "url": "https://open-meteo.com/"
  }
}
```

- An unavailable measurement is `{ "value": null, "unit": "<unit>", "days": 0, "available": false }`.
- `missingData` is `null` when nothing is missing. Otherwise it is a plain-words sentence, for example
  `Rainfall is missing for 2026-12-07 and 2026-12-08.`
- The page takes units only from each average's `unit`. It never derives them from the selected units and never
  converts values.

### Errors: `ProblemDetail` (`application/problem+json`)

| Status | Body |
|---|---|
| `400` | `{ "title": "Invalid input", "detail": "One or more fields are invalid.", "errors": { "zip": "…", "days": "…", "units": "…" } }`. Only the invalid fields appear in `errors`. |
| `404` | `{ "title": "No weather data", "detail": "No weather data is available for this location." }` |
| `503` | `{ "title": "Weather source unavailable", "detail": "Weather data can't be fetched right now. Please try again later." }` |

## Page contract (the selectors the scenario tests and the implementation share)

### Form

| Element | Contract |
|---|---|
| Zip code | A text input labelled `Zip code`. |
| Days | A **text** input labelled `Days`. It may use `inputmode="numeric"`, but not `type="number"`, so whatever is typed (for example `45` or `abc`) is kept and sent exactly as typed. |
| Units | Two radio buttons labelled `Imperial` and `Metric`, with `Imperial` checked when the page loads. |
| Submit | A button with the accessible name `Get averages`. The form submits through it, by click or by Enter. |

The page does no input checking of its own. That means:

- no `required`, `min`, `max`, `pattern` or `maxlength` attributes;
- no Angular validators that block submitting;
- no trimming or coercing of values.

The browser's own validation must never stop a submit. Use `novalidate` on the form if needed.

### Messages

| Element | `data-testid` | Contract |
|---|---|---|
| Field error, zip | `zip-error` | Plain-words message next to the zip field. |
| Field error, days | `days-error` | Plain-words message next to the days field. |
| Field error, units | `units-error` | Plain-words message next to the units field. |
| Form message | `form-error` | Plain-words message just above the form. |
| Waiting note | `fetching` | The text `Fetching averages…`, with a real ellipsis character (U+2026). Use `role="status"`. |

### Results

The results area is a container with `data-testid="results"`. It holds:

- **Dates:** `period-start` and `period-end`, holding the API's `startDate` and `endDate` exactly as returned (ISO
  `yyyy-MM-dd`).
- **One row per measurement, in this order:** `average-temperature`, `average-rainfall`, `average-wind` and
  `average-humidity`.
  - Each row shows its label: `Temperature`, `Rainfall`, `Wind` or `Humidity`.
  - Each row has a value element: `temperature-value`, `rainfall-value`, `wind-value` or `humidity-value`.
- **Missing data:** `missing-data`, holding the API's `missingData` text. It is present only when `missingData` isn't
  null.
- **Credit:** `attribution`, holding the API's `attribution.text` exactly, as a link (`<a>`) whose `href` is
  `attribution.url`. It is always present in the results.

Each value element's text, after trimming, is one of:

- the value rounded to a fixed number of decimals, then one space, then the API's `unit`. That is one decimal for
  temperature, wind and humidity, and two for rainfall. Examples: `48.0 °F`, `0.10 in`, `7.7 mph`, `64.9 %`,
  `-3.4 °C`, `2.35 mm`, `12.0 km/h`;
- exactly `Not available`, with no unit, when the average's `available` is `false`.

## How each answer is shown

On every submit:

1. Clear any earlier results and messages at once, before the request goes out.
2. Show `fetching` and disable the submit button.
3. Send the request.

When the answer arrives, or the wait fails, hide `fetching`, enable the submit button and show the outcome:

| Outcome | What the page shows |
|---|---|
| `200` | `results` as above. No messages. |
| `400` with `errors` | Each of `errors.zip`, `errors.days` and `errors.units` that is present goes in its own field error. Any other key in `errors`, or a `400` with no recognised field key, shows the problem's `detail` (or that key's message) in `form-error`. No `results`. |
| Any other error status whose body has a `detail` (`404`, `503` or another) | `form-error` holds the `detail` text exactly. No `results`. |
| No answer within 20 seconds, a network failure (status `0`, connection refused, aborted), or an error response with no problem `detail` (for example a proxy's HTML `502`) | `form-error` holds exactly `The averages service can't be reached right now. Please try again in a few minutes.` No `results`. |

More rules:

- After every submit, whether it succeeds or fails, the three fields keep what the user entered. The page never resets
  or rewrites them.
- Only the latest request's answer is ever shown. If a new request starts while one is still pending, the earlier one
  is cancelled or ignored, for example with `switchMap` or by unsubscribing.
- The 20-second limit is RxJS `timeout(20_000)` (or another `setTimeout`-based timer) on the request. Being
  timer-based lets a scenario test fast-forward it with Playwright's `page.clock`.

## Criteria

Each criterion is proven by a Playwright test in `ui/e2e/averages.spec.ts` that:

- opens `/`;
- mocks `**/averages?**` with `page.route`;
- never touches the network.

Each test also checks the request the page sent: path `/averages`, and `zip`, `days` and `units` as entered.

1. **Full imperial results (SC0006).**
   - **Given:** a valid zip, `7` days, and `Imperial` left selected.
   - **When:** the mock answers `200` with full data (four available averages, `missingData: null`).
   - **Then:**
     - the request carries `units=imperial` and `days=7`;
     - `period-start` and `period-end` show the API dates;
     - the values show one decimal for temperature, wind and humidity and two for rainfall, labelled `°F`, `mph`,
       `%` and `in` (for example `48.0 °F`, `0.10 in`, `7.7 mph`, `64.9 %` for the example body above);
     - `attribution` shows the credit text exactly and links to its URL;
     - no `missing-data` element is shown;
     - all three fields still show what was entered: zip, `7` and `Imperial` checked.
2. **Metric with missing data (SC0007).**
   - **Given:** a valid zip, `30` days and `Metric` chosen.
   - **When:** the mock answers `200` with `units: "metric"`, a non-null `missingData`, three available averages
     with units `°C`, `km/h` and `%`, and one measurement with `available: false` and `value: null` (for example
     rainfall, unit `mm`).
   - **Then:**
     - the request carries `units=metric` and `days=30`;
     - the available values carry the units `°C`, `km/h` and `%`;
     - `missing-data` shows the API's sentence exactly, inside `results`;
     - the unavailable measurement's row still shows its label, and its value element reads exactly `Not available`,
       with no unit;
     - `attribution` is shown;
     - the fields keep the zip, `30` and `Metric` checked.
3. **Rejected fields (SC0008).**
   - **Given:** a zip that isn't a real US zip (for example `00000`) and `45` days.
   - **When:** the mock answers `400` with `errors.zip` and `errors.days`.
   - **Then:**
     - the request was sent with `zip=00000` and `days=45`, so the page did no checking of its own;
     - `zip-error` and `days-error` show the API's two messages exactly;
     - no `results` is shown;
     - the fields keep the zip, `45` and `Imperial` checked.
4. **No data for the location (SC0009).**
   - **Given:** a valid zip and days.
   - **When:** the mock answers `404` with `detail` `No weather data is available for this location.`
   - **Then:**
     - that message is shown in `form-error`;
     - no `results` is shown;
     - the fields keep what was entered.
5. **Service can't be reached (SC0010).** Prove this in two tests, both with a valid zip and days.
   - **Waiting, then the request fails:**
     - **Setup:** the route is held open while the test checks the waiting state.
     - **While waiting:** `fetching` shows `Fetching averages…` and the `Get averages` button is disabled.
     - **Then:** the route is aborted (`route.abort()`).
     - **Afterwards:** `form-error` shows exactly
       `The averages service can't be reached right now. Please try again in a few minutes.`, `fetching` is gone, no
       `results` is shown, the button is enabled and the fields keep what was entered.
   - **No answer in time:**
     - **Setup:** the test installs `page.clock` before opening the page, and the route never answers.
     - **While waiting:** after submitting, the waiting state is shown.
     - **Then:** the clock is moved forward by more than 20 seconds (for example `page.clock.runFor(21_000)`).
     - **Afterwards:** the same message, enabled button and kept fields as in the first test, and no `results`.
     - The test must not really wait 20 seconds.

## Behaviour from the item that no scenario covers

The implementer builds these and proves them with unit tests only. They are not scenario criteria:

- a `503` `detail` shown in `form-error`;
- a `units` field error;
- non-field problems shown above the form;
- a resubmit clearing the earlier results and messages at once;
- error responses with no `detail` counting as "can't be reached".

## Existing tests to update

Moving the greeting example off the root path means:

- `ui/e2e/greeting.spec.ts` (test-writer) opens `/greeting` instead of `/`;
- `ui/src/app/app.routes.spec.ts` (implementer) expects the averages page at `''` and the greeting page at
  `'greeting'`.

## Paths the build may change

- `ui/src/app/features/averages/**`: the new slice and its unit specs.
- `ui/src/app/app.routes.ts` and `ui/src/app/app.routes.spec.ts`.
- `ui/e2e/averages.spec.ts`: new, test-writer.
- `ui/e2e/greeting.spec.ts`: only the route it opens, test-writer.

## Out of scope

- Any change to the Averages API (`api/**`). It is item #482.
- The Angular dev proxy, `ui/angular.json` and `run-local.sh`. Forwarding `/averages` to port 8080 in local
  development belongs to the local-run work.
- How the page reaches the API outside local development: CORS, a reverse proxy or a configurable base URL. The
  architecture's later list holds it. This spec meets "served separately" only by calling the relative path
  `/averages` with no hard-coded host.
- New dependencies or changes to `ui/package.json`, `ui/package-lock.json`, `playwright.config.ts`, the
  dependency-cruiser rules or the shell (`app.ts`, `app.html`, `app.config.ts`).
- Removing the greeting example.
- Client-side input checking of any kind, unit conversion, caching, and storing past results.
- Styling beyond a plain, readable layout.
