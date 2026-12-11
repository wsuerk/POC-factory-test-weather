# Weather — Design

## Features
- [Built] Averages API: an API for weather hobbyists (and the Weather web page) that returns running averages of weather measurements for a US zip code. No weather data is stored: readings are fetched fresh from Open-Meteo each time someone asks.
  - **Asking for averages:** a caller asks at the path `/averages`, giving a US zip code, a number of days back from today (a whole number from 1 to 30) and optionally a units choice: imperial (the default) or metric.
  - **Period and location:** the API uses the requested number of full days ending yesterday; today is never included. The location used is the centre point of the zip code, looked up in a bundled public table of US zip code centre points (for example the Census ZCTA list). A zip code that isn't in the table is rejected as invalid.
  - **Results:** a successful response shows the period's start and end dates and the number of days asked for, and one average each for temperature, rainfall, wind and humidity over the whole period. Each average has its unit and the number of days it is based on.
    - Temperature: the average of the daily mean temperatures (°F in imperial, °C in metric).
    - Rainfall: the average daily rainfall total (inches in imperial, millimetres in metric).
    - Wind: the average of the daily mean wind speeds (mph in imperial, km/h in metric).
    - Humidity: the average of the daily mean relative humidity (a percentage in both systems).
  - **Credit:** every successful response has an attribution field with the credit to Open-Meteo and a link to it, as its CC BY 4.0 licence requires. The web page shows this credit as it is.
  - **Missing data:** when some days or readings are missing from the source, the averages are worked out from the days that have data. Each measurement's day count shows how many days its average is based on; with no data missing, that is the number of days asked for. The response says in plain words which days or measurements are missing. A measurement with no readings at all is reported as unavailable, not as a number.
  - **Invalid input:** an invalid zip code (one that isn't a known US zip code), day count or units value is rejected in one error response. It names each invalid field (zip, days, units) with a plain-words message, so the web page can show each one next to the matching field. No averages are returned.
  - **No data for the location:** when a known zip code has no weather readings at all for the whole period, the API says so with a separate plain message: 'No weather data is available for this location.' This is not an input error, and no averages are returned.
  - **Weather source unavailable:** when the weather source can't be reached, or doesn't answer within about 10 seconds, the API returns a clear error saying weather data can't be fetched right now. No averages are returned.
  - **No caching:** in the first version fetched results are not kept. Caching can be added later if Open-Meteo's usage limits become a problem.
- [Idea] Simple web page: a page for weather hobbyists who want running averages without calling the API themselves. It stores no weather data and gets everything from the Averages API.
  - **Input:** a US zip code, a number of days back from today (any whole number from 1 to 30, typed in), and a choice of imperial or metric units (imperial is selected at first), then submit.
  - **Results:** the period's start and end dates, and the averages for temperature, rainfall, wind and humidity, each labelled with its unit in the chosen system. The Open-Meteo CC BY 4.0 credit returned by the API is always shown with the results.
  - **Incomplete data:** when the API reports missing days or missing readings, the page shows that message next to the results. A reading that isn't available is shown as unavailable, not as a number.
  - **Rejected input:** the page doesn't check the input itself. When the API rejects the zip code, day count or units (one or several at once), the page shows each problem in plain words next to the matching field, and no averages.
  - **No data:** when the API says there is no weather data for the location, the page says so clearly and shows no averages.
  - **Service down:** when the weather service is unavailable, the page shows a clear message that weather data can't be fetched right now, and no averages.
- [Idea] Pick any past dates: let a user ask for averages over a chosen past period (for example March 2024) instead of only days back from today.
