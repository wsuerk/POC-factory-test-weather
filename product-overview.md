# Weather — Product overview

## What it is
Weather is an API, with a simple web page, that fetches data from public weather sources when asked and gives its users running averages of weather measurements for a place they choose in the United States.

## Who it's for
Weather is for its creator and for weather hobbyists: people who enjoy looking at weather data and trends for places they care about.

## The problem it solves
Public weather data is available, but it is spread across several sources and comes as raw readings. Getting useful trends from it, such as running averages over time, means fetching and processing the data yourself. Weather does that work and gives users the averages directly.

## What it does
- Fetches readings from public weather sources each time a user asks for averages. It doesn't keep its own copy of the data.
- Works out running averages for temperature, rainfall, wind and humidity, to start with.
- Lets a user give a US zip code and a number of days back from today, for example "the last 30 days for 98101", and returns the averages for that place and period.
- Offers the averages through an API, and through a simple web page where a user types in a zip code and a number of days and sees the averages.

## Scope for now
- US only: places are given as zip codes.
- Time windows always run back from today. Picking any past dates may come later.
- The longest window is 30 days. Longer windows may come later.
- No stored weather data: Weather fetches readings from public sources each time it is asked.
