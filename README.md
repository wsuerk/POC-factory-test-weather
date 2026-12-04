# Weather

Weather is an API, with a simple web page, that fetches readings from public weather sources (Open-Meteo) when
asked and returns running averages of temperature, rainfall, wind and humidity for a US zip code over the last
N days (up to 30). It keeps no copy of the weather data.

## Parts

- `api/`: the Spring Boot (Java) API, built with the Maven wrapper: `cd api && ./mvnw verify`.
- `ui/`: the Angular (TypeScript) web page, built with npm: `cd ui && npm ci && npx ng build && npx ng test --watch=false`.

Decisions are recorded in `docs/adr/`.
