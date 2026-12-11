# Weather — Product overview

Weather is an API, with a simple web page, that fetches data from public weather sources when asked and gives its users running averages of weather measurements for a place they choose in the United States.

## Layout

- `api/`: the Spring Boot API (Java 21, Maven wrapper). Build and test with `cd api && ./mvnw test`.
- `ui/`: the Angular web page (npm). Install with `cd ui && npm ci`, then `npm run build` and `npm test`.
- `docs/adr/`: architecture decision records.
