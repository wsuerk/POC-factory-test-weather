package com.example.weather.source;

import java.util.List;

// Readings for a period: hourly temperature, humidity and wind, and daily rainfall totals.
// Missing readings are null entries.
public record Readings(List<Double> temperature, List<Double> humidity, List<Double> wind, List<Double> dailyRainfall) {
}
