---
title: Weather averages web page
item: Get weather averages for a zip code over the last N days
scenarios: [SC0050, SC0051, SC0053, SC0054]
depends_on: [1]
allowed_paths:
  - ui/src/**
---

# Weather averages web page

## Summary

Turn the Angular placeholder page (`ui/`) into a form where a user enters a zip code, a number of days and chooses
units (imperial or metric), calls `GET /api/weather/averages` from spec 0001, and shows the four averages or the
API's error message. The averages themselves are worked out by the API; the page only collects input and shows the
result.

## How this spec supports each scenario

- **SC0050:** the units choice defaults to imperial and, left alone, the page sends no `units` parameter (or
  `units=imperial`); it shows the four averages with the `°F`, `in`, `mph`, `%` labels the API returns.
- **SC0051:** when the user chooses metric, the page sends `units=metric` and shows the averages with `°C`, `mm`,
  `km/h`, `%`.
- **SC0053:** when the API answers with the `no_data` error, the page shows the API's message (no data for that
  location, choose a different one) and no averages.
- **SC0054:** when the API answers with the `source_unavailable` error, the page shows the API's message that the
  weather source is unavailable and no averages.
- **SC0052 and SC0055 don't meaningfully apply to this part:** they are about the API rejecting bad input without
  calling Open-Meteo, which is tested in spec 0001. The page offers only imperial/metric, so it can't send another
  units value. If the API returns any `400` error, the page shows its message under criterion 5, with no extra tests
  for these codes here.

## Criteria

1. **Form.** The page has a zip code text input, a days number input (min 1, max 30, default 7), a units choice
   with exactly two options, Imperial (selected by default) and Metric, and a submit button.
2. **Request (SC0050, SC0051).** Submitting sends `GET /api/weather/averages` with `zip`, `days` and `units` (taken
   from the choice, `imperial` or `metric`) as query parameters, using Angular's `HttpClient` with a relative URL.
   `provideHttpClient()` is added to `app.config.ts`.
3. **Result (SC0050, SC0051).** On success the page shows the period (`startDate` to `endDate`) and one line each
   for temperature, rainfall, wind and humidity, each showing the `average` with the `unit` string from the response.
4. **No data / unavailable (SC0053, SC0054).** On a `404` or `503` error response, the page shows the `message`
   from the error body in an error area and shows no averages (any earlier result is cleared).
5. **Other errors.** Any other error response shows its `message` if present, or a generic "Something went wrong"
   otherwise, with no averages.

## Testing

- Component tests (Vitest, `*.spec.ts` beside the code) with `HttpTestingController` cover: default imperial request
  and rendering (SC0050), metric request and rendering (SC0051), the no-data message (SC0053), the
  source-unavailable message (SC0054), and the generic-error fallback.
- ESLint, dependency-cruiser and the Stryker mutation minimum must pass.

## Paths the build may change

- `ui/src/**` (components, service, templates, styles, `app.config.ts`, and their `*.spec.ts` files)

## Out of scope

- The API and its validation (spec 0001).
- A dev-server proxy to the API (`ui/angular.json` / proxy config); the page uses a relative URL.
- Client-side zip format validation beyond the HTML input; the API is the source of truth for zip errors.
- Remembering the user's units choice between visits.
