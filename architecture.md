# Weather — Architecture

Live point: Not live yet

## Tech stack
- **API (`api/`):** Java with Spring Boot, built with Maven using the Maven wrapper.
- **Web page (`ui/`):** Angular with TypeScript, built with npm.

## Folder structure
- `api/`: the Spring Boot app that fetches public weather data when asked, works out the averages and serves them through the API. It doesn't store weather data.
- `ui/`: the Angular web page where a user types in a zip code and a number of days and sees the averages.

Both folders sit at the top of the repo.

## Web page and API
- The web page gets all its data from the Averages API. It stores no weather data and doesn't call Open-Meteo itself.
- The web page doesn't check input itself. It relies on the API's errors and shows them next to the matching fields.
- The web page shows the Open-Meteo CC BY 4.0 credit as the API returns it, always with the results.
- The web page must work when opened in a browser, including when it and the API are served separately.

## Data source
- **Open-Meteo** is the public weather source. The API calls it each time a user asks for averages.
- It needs no sign-up or API key.
- It can return up to the last 92 days of readings, which covers the 30-day window.
- It provides temperature, rainfall, wind and humidity.
- It takes a location as latitude and longitude, not a zip code.
- Free use is non-commercial, at about 10,000 calls a day, and requires credit under CC BY 4.0.

## Local development
- One command starts the API and the web page together for local work, waits until both are up, prints the address to open, and stops both on Ctrl+C.
- The command is a shell script for a Unix shell: Git Bash on Windows, and also macOS and Linux. There is no PowerShell version.
- In development the web page and the API run on separate ports, so the page's calls to `/averages` must be forwarded to the API, for example through an Angular dev proxy.
- This is a tool for working on the repo, not part of what hobbyists use.

## Later list

- Whether to keep fetched results for a short time, to stay within Open-Meteo's usage limits and keep responses fast
- How a US zip code is turned into a latitude and longitude for Open-Meteo
- Where and how the CC BY 4.0 credit to Open-Meteo is shown in the API responses
- How the web page reaches the API when they are served separately (for example a dev proxy or allowing cross-origin calls)
