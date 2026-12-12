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
- The web page's unit labels follow the units the API returns; it doesn't convert or relabel values itself.
- The API returns averages at full precision; rounding for display is done by the web page, not the API.
- The web page gives up waiting for the API after about 20 seconds (longer than the API's own 10-second wait for Open-Meteo). If it gets no answer in that time, or can't reach the API at all, it shows a plain 'the averages service can't be reached right now' message.
- The web page only ever shows the answer to the latest request: earlier results and errors are cleared when a new request starts.
- The web page must work when opened in a browser, including when it and the API are served separately.

## Data source
- **Open-Meteo** is the public weather source. The API calls it each time a user asks for averages.
- It needs no sign-up or API key.
- It can return up to the last 92 days of readings, which covers the 30-day window.
- It provides temperature, rainfall, wind and humidity.
- It takes a location as latitude and longitude, not a zip code.
- Free use is non-commercial, at about 10,000 calls a day, and requires credit under CC BY 4.0.

## Averages API constraints
- **Zip code to location:** the API turns a US zip code into a latitude and longitude using a bundled public table of US zip code centre points (for example the Census ZCTA list), shipped with the API. This needs no extra network call or key. A zip code that isn't in the table is an invalid-input error on the zip field.
- **Local dates:** 'today' and 'yesterday' are decided in the local time zone of the zip code's location, not the server's time zone or UTC, and the period's dates are given as calendar dates in that local time. Working out the time zone must need no API key or paid service.
- **No caching:** fetched results are not kept, not even for a short time. Every request calls Open-Meteo fresh. Caching may be added later if Open-Meteo's usage limits become a problem.
- **Timeout:** the API waits about 10 seconds for Open-Meteo. If it can't be reached or hasn't answered in that time, the API returns the 'weather data can't be fetched right now' error.
- **Credit:** every successful response carries an attribution field with the Open-Meteo CC BY 4.0 credit text and a link to Open-Meteo.

## Local development
- One command, `./run-local.sh` at the top of the repo, starts the API and the web page together for local work. It needs the Averages API and the Weather averages web page to be in place. The README has a short section that names the script, says it starts the API and the web page, shows how to run it, and gives the Java and Node versions the project builds with.
- The script runs in a Unix shell: Git Bash on Windows first, and also macOS and Linux. There is no PowerShell version.
- The API runs locally with the data and settings it uses by default. No API keys or extra setup are needed.
- Before starting anything, the script checks only that Java and npm are on the PATH and that ports 8080 and 4200 are free. If one is missing or a port is taken, it says which one and stops without starting anything. It does not check for any API settings.
- The API runs on port 8080 and the web page (`ng serve`) on port 4200. The address to open is the page on port 4200. The ports are fixed, not configurable.
- On the first run, when `ui/node_modules` is missing, the script runs `npm install` in `ui/` before starting the page. When it is already there, this step is skipped.
- The API counts as up when a request to `/averages` on port 8080 gets an HTTP response (any status). The web page counts as up when http://localhost:4200/ gets an HTTP response.
- The script waits up to 3 minutes for both parts to come up, showing a "still starting" note, then prints the address to open. If they aren't both up in time, it stops both, says which part didn't come up, and exits with an error.
- If one part fails to start, the script stops the other, shows the failing part's output, and exits with an error.
- While the script runs, the output of the API and the web page goes straight to the terminal as each produces it, with no labels or filtering.
- Ctrl+C stops both parts. In every case where the script exits, nothing it started is left running in the background and ports 8080 and 4200 are free.
- In development the web page and the API run on separate ports. An Angular dev proxy config kept in `ui/`, used by `ng serve`, forwards `/averages` to the API on port 8080, so the page's calls reach the API with no setup by the developer, and opening `/averages` through port 4200 gives the API's answer.
- This is a tool for working on the repo, not part of what hobbyists use.

## Later list

- How the web page reaches the API when they are served separately outside local development (for example a reverse proxy or allowing cross-origin calls); in development this is the Angular dev proxy
- Tidying the local run script's output: labelling each line by part, filtering, or hiding the noise until something goes wrong
