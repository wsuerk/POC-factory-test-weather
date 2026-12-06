# Weather — Design

## Features
- [Planned #257] Averages API: given a US zip code, a number of days back from today (1 to 30) and optionally a units choice (imperial by default, or metric), fetch daily readings from Open-Meteo for the full days ending yesterday and return one average each over the whole period for temperature, rainfall, wind and humidity. No weather data is stored. Invalid zip codes, day counts or units values are rejected with a clear error, and clear errors are returned when there is no data for the location or the weather source is unavailable.
- [Planned #322] Simple web page: a page for weather hobbyists who want running averages without calling the API themselves. It stores no weather data and gets everything from the Averages API (#257).
  - **Input:** a US zip code, a number of days back from today (any whole number from 1 to 30, typed in), and a choice of imperial or metric units (imperial is selected at first), then submit.
  - **Results:** the period's start and end dates, and the averages for temperature, rainfall, wind and humidity, each labelled with its unit in the chosen system. The Open-Meteo CC BY 4.0 credit returned by the API is always shown with the results.
  - **Incomplete data:** when the API reports missing days or missing readings, the page shows that message next to the results. A reading that isn't available is shown as unavailable, not as a number.
  - **Rejected input:** the page doesn't check the input itself. When the API rejects the zip code, day count or units (one or several at once), the page shows each problem in plain words next to the matching field, and no averages.
  - **No data:** when the API says there is no weather data for the location, the page says so clearly and shows no averages.
  - **Service down:** when the weather service is unavailable, the page shows a clear message that weather data can't be fetched right now, and no averages.
- [Idea] Pick any past dates: let a user ask for averages over a chosen past period (for example March 2024) instead of only days back from today.
