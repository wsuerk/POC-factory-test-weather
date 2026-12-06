---
title: Simple web page for weather averages
item: Simple web page for weather averages
scenarios: [SC0014, SC0015, SC0016, SC0017, SC0018]
depends_on: []
allowed_paths:
  - ui/src/app/**
---

# Simple web page for weather averages

The page is for weather hobbyists. They type in a US zip code and a number of days back from today, choose imperial or
metric units, and submit. The page then shows the period's dates, the four averages with their units and the Open-Meteo
credit, all from the Averages API (#257). The page checks nothing itself: it sends what was typed to the API and shows
what the API answers. It stores no weather data.

This is one spec, for `ui/` only. The Averages API already gives everything the scenarios need (dates, labelled averages,
`null` for a missing reading, `messages`, `attribution`, and the 400, 404 and 503 answers), so the API is unchanged. The
page's half of every scenario is here:

- SC0014: the page sends the form to the API and renders the dates, the four labelled averages and the credit.
- SC0015: the page renders a `null` average as unavailable and shows the API's `messages` beside the results.
- SC0016 and SC0017: the page maps each problem in the API's 400 answer to its field and shows no averages.
- SC0018: the page turns the API's 503 answer into a clear can't-fetch message and shows no averages.

## The API this page calls

The API contract is set by spec 0001 and its code in `api/src/main/java/com/weather/api/averages/`. In short:

- `GET /averages?zip=<zip>&days=<days>&units=<imperial|metric>`
- **200:** `{ zipCode, units, startDate, endDate, averages: { temperature, rainfall, wind, humidity }, messages, attribution }`.
  - Each average is `{ "value": <number or null>, "unit": "<label>" }`.
  - `messages` is an array of strings, empty when nothing is missing.
  - `attribution` is the Open-Meteo CC BY 4.0 credit.
- **400:** `{ "message": "...", "problems": ["...", ...] }`, with one problem per invalid parameter, in the order zip,
  days, units. The problem texts are:
  - `Zip code is invalid: it must be a five-digit US zip code.`
  - `Days is required and must be a whole number from 1 to 30.`
  - `Units must be 'imperial' or 'metric'.`
- **404:** `{ "message": "No data found for this location." }`
- **503:** `{ "message": "Service unavailable." }`

## Seams for tests

The tests can't see the page's source, so the build keeps to these names and texts exactly.

### Mount point and wiring

- The page is the root component: the exported class `App` in `ui/src/app/app.ts`, selector `app-root`. Tests create it
  with `TestBed.createComponent(App)`. The form and results may live in child components under `ui/src/app/`, as long
  as rendering `App` renders them.
- `App` and any child components are standalone and import what they need, for example `ReactiveFormsModule` or
  `FormsModule`. Tests import only `App`.
- The page calls the API through Angular's `HttpClient`. `ui/src/app/app.config.ts` adds `provideHttpClient()`. Tests
  provide `provideHttpClient()` and `provideHttpClientTesting()` themselves and answer requests with
  `HttpTestingController`.
- The old "Hello, ui" heading and its test in `ui/src/app/app.spec.ts` are replaced. The page's `h1` reads
  `Weather averages`.

### The request

- One submit sends exactly one request: `HttpClient.get('/averages', { params })`. The URL is the relative path
  `/averages`, and `zip`, `days` and `units` are passed as `HttpParams`, not built into the URL string. So in tests
  `req.request.method` is `GET`, `req.request.url` is `/averages`, and `req.request.params.get('zip')` and so on give
  the values.
- `zip` and `days` are sent exactly as typed, untrimmed and unconverted. An empty field is sent as the empty string.
- `units` is always sent, as `imperial` or `metric`. Imperial is selected when the page loads.
- No request is sent until the user submits.

### No checks on the page

The page must not stop a submit or change what was typed. There are no `required`, `min`, `max`, `minlength`,
`maxlength` or `pattern` attributes or validators. The submit button is never disabled because of the inputs. The days
field is a text input (`type="text"`, `inputmode="numeric"` is fine) so that `45`, `0` or `abc` reach the API as typed.

### Element hooks

Each element below carries the `data-testid` shown. Inputs have visible `<label>`s with the texts shown.

| `data-testid` | Element |
|---|---|
| `zip-input` | Text input labelled `Zip code`. |
| `days-input` | Text input labelled `Days back`. |
| `units-imperial`, `units-metric` | Two radio inputs in one group labelled `Units`, with visible labels `Imperial` and `Metric`. `units-imperial` is checked when the page loads. |
| `submit` | The submit button, text `Get averages`. Submitting is by this button inside a `<form>`, so a click on it or a form submit both work. |
| `zip-error` | Next to the zip input. Present only when there is a zip problem; its text is that problem. |
| `days-error` | Next to the days input. Present only when there is a days problem; its text is that problem. |
| `units-error` | Next to the units group. Present only when there is a units problem; its text is that problem. |
| `form-error` | Above the submit button. Present only for a 400 problem that matches no field (see below). |
| `page-message` | Present only after a 404, a 503 or another failure (see below); holds the page's message. |
| `results` | The results region. Present only after a 200 answer. Everything below sits inside it. |
| `start-date` | The response's `startDate`, as given (for example `2026-11-27`), with the visible label `From`. |
| `end-date` | The response's `endDate`, as given, with the visible label `To`. |
| `average-temperature`, `average-rainfall`, `average-wind`, `average-humidity` | One per average, each with a visible label: `Temperature`, `Rainfall`, `Wind`, `Humidity`. The `data-testid` element's text is the average's value (see the rules below). |
| `messages` | A list of the response's `messages`, one `<li>` per message, in the order given. Present only when `messages` is not empty. |
| `attribution` | The response's `attribution`, verbatim. |

"Present only" means the element is not in the DOM otherwise; hiding it with CSS is not enough.

## Rendering rules

- **A reading.** An average with a number `value` shows as the number as the API gave it, a space and its `unit`
  label, for example `46.6 °F` or `67.1 %`. The unit always comes from the response, never from the page's own choice of
  units.
- **An unavailable reading.** An average whose `value` is `null` shows exactly `Unavailable`, with no number and no
  `0`.
- **Messages.** Every entry of `messages` is shown verbatim in the `messages` list, inside `results`.
- **Credit.** `attribution` is always shown with results.
- **A 400 answer.** Each entry of `problems` is shown verbatim next to its field. A problem's field is found from how it
  starts:
  - `Zip code` goes to `zip-error`.
  - `Days` goes to `days-error`.
  - `Units` goes to `units-error`.
  - Anything else goes to `form-error`. When there are several, they are joined with a space.
  - If the body has no `problems` array, its `message` goes to `form-error`.

  No `results` and no `page-message` are shown.
- **A 404 answer.** `page-message` reads `No weather data was found for this location.` No `results` are shown.
- **A 503 answer, any other non-200 status, or no answer at all** (a network error, status 0): `page-message` reads
  `Weather data can't be fetched right now. Please try again later.` No `results` are shown.
- **A new submit** first clears everything the last answer showed: results, field errors, `form-error` and
  `page-message`. So results from an earlier success are gone after a failed submit, and old field errors are gone after
  a later success.
- The typed zip code, days and chosen units stay in the form after any answer.

## Criteria

Each criterion names the scenario it tests. Tests send stubbed answers through `HttpTestingController`.

1. **SC0014.** The page loads with `units-imperial` checked. The user types `10001` and `7` and submits.
   - Exactly one `GET /averages` request is sent with `zip` `10001`, `days` `7` and `units` `imperial`.
   - It is answered with a 200 body with `startDate` `2026-11-27`, `endDate` `2026-12-03`, the averages
     `46.6 °F`, `0.1 in`, `9.2 mph` and `67.1 %`, empty `messages` and the attribution.
   - Then `results` shows `2026-11-27` in `start-date` and `2026-12-03` in `end-date`.
   - Each `average-*` element shows its value and its unit as given.
   - `attribution` shows the credit verbatim.
   - No `messages` list, field errors or `page-message` are present.
   - Supporting tests, for the same scenario:
     - Choose `units-metric` and submit: the request has `units` `metric`. A 200 answer with the labels `°C`, `mm`,
       `km/h` and `%` shows those labels, which proves the labels come from the response.
     - Before any submit, no request has been sent and no `results` are present.
2. **SC0015.** A valid zip and day count are submitted. The 200 answer has humidity `{ "value": null, "unit": "%" }` and
   `messages` `["No humidity readings were found for the period."]`.
   - Temperature, rainfall and wind show their values and units.
   - `average-humidity` reads exactly `Unavailable`, with no digits in it.
   - The `messages` list inside `results` holds that message.
   - The attribution is shown.
   - Supporting test, for the same scenario: an answer with two messages (for example
     `No readings for 2026-11-29.` and `Humidity is missing for 2026-11-30.`) shows both, in order.
3. **SC0016.** The user types `ABCDE` as the zip and `7` as the days and submits.
   - The request is sent with `zip` `ABCDE`, proving the page doesn't block the submit.
   - It is answered with a 400 whose `problems` is the zip problem only.
   - Then `zip-error` shows `Zip code is invalid: it must be a five-digit US zip code.`
   - There is no `days-error` or `units-error`, and no `results`.
   - Supporting test, for the same scenario: an empty zip is sent as `zip` equal to the empty string, and the same 400
     shows the same error.
4. **SC0017.** The user types an invalid zip (`1234`) and `45` and submits.
   - The request carries `zip` `1234` and `days` `45`.
   - It is answered with a 400 whose `problems` are the zip and days problems.
   - Then `zip-error` shows the zip problem and `days-error` shows the days problem, each verbatim.
   - There are no `results`.
   - Supporting tests, for the same scenario:
     - A 400 that also holds the units problem fills `units-error`.
     - A 400 with an unknown problem text puts it in `form-error`.
     - A 400 following an earlier 200 removes the earlier `results`.
     - A 200 following a 400 removes the field errors.
5. **SC0018.** A valid zip and day count are submitted and answered with 503 `{ "message": "Service unavailable." }`.
   - `page-message` reads `Weather data can't be fetched right now. Please try again later.`
   - There are no `results` and no field errors.
   - Supporting tests, for the same scenario:
     - A network error (`req.error(new ProgressEvent('error'))`) shows the same message.
     - A 500 shows the same message.
     - A 503 following an earlier 200 removes the earlier `results`.

### From the item, with no approved scenario

The item asks for a clear message when the API finds no weather data for the location, but no approved scenario covers
it. The page still has to do something with a 404, so the build shows it as in the rendering rules above:
`page-message` reads `No weather data was found for this location.` and no `results` are shown. A test of it is
welcome but is not tied to a scenario code.

## Paths the build may change

These match the `allowed_paths` in the front matter.

- `ui/src/app/**`: the `App` component, any child components or services, `app.config.ts` (to add
  `provideHttpClient()`), styles, and the `*.spec.ts` tests beside them, including replacing the old `app.spec.ts`
  tests.

## Out of scope

- Any change to the API (`api/`).
- How the page reaches the API when served in a browser: a dev-server proxy, CORS on the API, or a configurable API
  base URL. The page calls the relative path `/averages`, and that wiring is left for a later item.
- Checking the input on the page, such as zip format or day range. The API decides.
- Storing or caching any weather data, including in local storage.
- Changes to `ui/package.json`, `ui/package-lock.json`, `angular.json` or other build files. `@angular/common/http` and
  `@angular/forms` are already dependencies.
- Routing, more pages, charts, maps, daily breakdowns, or any metric beyond the four averages.
