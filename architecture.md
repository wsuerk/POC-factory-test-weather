# Weather — Architecture

Live point: Not live yet

## Tech stack
- **API (`api/`):** Java with Spring Boot, built with Maven using the Maven wrapper.
- **Web page (`ui/`):** Angular with TypeScript, built with npm.

## Folder structure
- `api/`: the Spring Boot app that fetches public weather data when asked, works out the averages and serves them through the API. It doesn't store weather data.
- `ui/`: the Angular web page where a user types in a zip code and a number of days and sees the averages.
- `run-local.sh`: the local run script, at the top of the repo.

Both folders sit at the top of the repo.

## Web page and API
- The web page gets all its data from the Averages API. It stores no weather data and doesn't call Open-Meteo itself.
- The web page calls the API at the relative path `/averages`.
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
- One command, `./run-local.sh` at the top of the repo, starts the API and the web page together for local work. The README has a line explaining what it does and how to run it.
- The script runs in a Unix shell: Git Bash on Windows first, and also macOS and Linux. There is no PowerShell version.
- Before starting anything, the script checks that Java and npm are on the PATH and that ports 8080 and 4200 are free. If a tool is missing or a port is taken, it says which one and stops without starting anything.
- The API runs on port 8080 and the web page (`ng serve`) on port 4200. The address to open is the page on port 4200. The ports are fixed, not configurable.
- On the first run, when `ui/node_modules` is missing, the script runs `npm install` in `ui/` before starting the page. When it is already there, this step is skipped.
- The script waits up to 3 minutes for both parts to come up, showing a "still starting" note, then prints the address to open. If they aren't both up in time, it stops both, says which part didn't come up, and exits with an error.
- If one part fails to start, the script stops the other, shows the failing part's output, and exits with an error.
- Ctrl+C stops both parts. In every case where the script exits, nothing it started is left running in the background.
- In development the web page and the API run on separate ports. An Angular dev proxy config kept in `ui/`, used by `ng serve`, forwards `/averages` to the API on port 8080, so the page's calls reach the API with no setup by the developer.
- This is a tool for working on the repo, not part of what hobbyists use.

## Later list

- Whether to keep fetched results for a short time, to stay within Open-Meteo's usage limits and keep responses fast
- How a US zip code is turned into a latitude and longitude for Open-Meteo
- Where and how the CC BY 4.0 credit to Open-Meteo is shown in the API responses
- How the web page reaches the API when they are served separately outside local development (for example a reverse proxy or allowing cross-origin calls); in development this is the Angular dev proxy
