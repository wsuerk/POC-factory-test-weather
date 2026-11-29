# Weather — Architecture

Live point: Not live yet

## Tech stack
- **API (`api/`):** Java with Spring Boot, built with Maven using the Maven wrapper.
- **Web page (`ui/`):** Angular with TypeScript, built with npm.

## Folder structure
- `api/`: the Spring Boot app that takes in public weather data, works out the averages and serves them through the API.
- `ui/`: the Angular web page where a user types in a zip code and a number of days and sees the averages.

Both folders sit at the top of the repo.

## Later list

- How much past weather data to keep, given that the longest time window and future past-date queries depend on it
