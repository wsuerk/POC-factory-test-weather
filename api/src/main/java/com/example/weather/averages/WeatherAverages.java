package com.example.weather.averages;

// The averages for a zip code over a period of full days.
public record WeatherAverages(String zip, int days, String startDate, String endDate, String units,
	Measure temperature, Measure rainfall, Measure wind, Measure humidity) {
}
