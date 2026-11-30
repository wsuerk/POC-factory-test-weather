# Weather — Architecture

Live point: Not live yet

## Tech stack
- **API (`api/`):** Java with Spring Boot, built with Maven using the Maven wrapper.
- **Web page (`ui/`):** Angular with TypeScript, built with npm.

## Folder structure
- `api/`: the Spring Boot app that fetches public weather data when asked, works out the averages and serves them through the API. It doesn't store weather data.
- `ui/`: the Angular web page where a user types in a zip code and a number of days and sees the averages.

Both folders sit at the top of the repo.

## Later list

- Which public weather data sources to use, and their licences and usage limits
- Which public sources can return past readings for a place over the last N days on request
- Whether to keep fetched results for a short time, to stay within the sources' usage limits and keep responses fast
- How a zip code is matched to the nearest weather station or readings
