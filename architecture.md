# Weather — Architecture

Live point: Not live yet

## Tech stack
- **API (`api/`):** Java with Spring Boot, built with Maven using the Maven wrapper.
- **Web page (`ui/`):** Angular with TypeScript, built with npm.

## Folder structure
- `api/`: the Spring Boot app that fetches public weather data when asked, works out the averages and serves them through the API. It doesn't store weather data.
- `ui/`: the Angular web page where a user types in a zip code and a number of days and sees the averages.

Both folders sit at the top of the repo.

## Data source
- **Open-Meteo** is the public weather source. The API calls it each time a user asks for averages.
- It needs no sign-up or API key.
- It can return up to the last 92 days of readings, which covers the 30-day window.
- It provides temperature, rainfall, wind and humidity.
- It takes a location as latitude and longitude, not a zip code.
- Free use is non-commercial, at about 10,000 calls a day, and requires credit under CC BY 4.0.

## Later list

- Whether to keep fetched results for a short time, to stay within Open-Meteo's usage limits and keep responses fast
- How a US zip code is turned into a latitude and longitude for Open-Meteo
- Where and how the CC BY 4.0 credit to Open-Meteo is shown, in the API responses and on the web page
