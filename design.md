# Weather — Design

## Features
- [Planned #193] Averages API: given a US zip code, a number of days back from today (1 to 30) and optionally a units choice (imperial by default, or metric), fetch daily readings from Open-Meteo for the full days ending yesterday and return one average each over the whole period for temperature, rainfall, wind and humidity. No weather data is stored. Invalid zip codes, day counts or units values are rejected with a clear error, and clear errors are returned when there is no data for the location or the weather source is unavailable.
- [Idea] Simple web page: a hobbyist types in a zip code and a number of days and sees the averages.
- [Idea] Pick any past dates: let a user ask for averages over a chosen past period (for example March 2024) instead of only days back from today.
