package com.example.weather.web;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Builds Open-Meteo-shaped JSON for the stubs.
 *
 * <p>The readings answer contains whichever {@code hourly} and {@code daily} variables the API asks for. Within a day
 * every hourly reading of a measure has the same value, so the mean of the hourly readings, the mean of the daily
 * means and the mean of the daily max/min all agree. Rainfall is spread evenly over the 24 hours, so the daily totals
 * ({@code precipitation_sum}, {@code rain_sum}) match the hours, while a plain mean of the hourly rainfall gives a
 * different (wrong) answer. A {@code null} day has {@code null} for that measure in every hour and in the daily value.
 */
final class OpenMeteoFixtures {

	static final double LATITUDE = 40.7484;
	static final double LONGITUDE = -73.9967;

	private OpenMeteoFixtures() {
	}

	/** A geocoding answer with one US location in the UTC time zone. */
	static String geocodingResult() {
		return "{\"results\":[{\"id\":5128581,\"name\":\"10001\",\"latitude\":" + LATITUDE + ",\"longitude\":" + LONGITUDE
			+ ",\"elevation\":10.0,\"feature_code\":\"PPL\",\"country_code\":\"US\",\"admin1\":\"New York\","
			+ "\"timezone\":\"UTC\",\"country\":\"United States\",\"postcodes\":[\"10001\"]}],\"generationtime_ms\":0.5}";
	}

	/** A geocoding answer with no {@code results} key, as Open-Meteo sends when nothing matches. */
	static String geocodingNoResults() {
		return "{\"generationtime_ms\":0.4}";
	}

	/** A geocoding answer with an empty {@code results} list. */
	static String geocodingEmptyResults() {
		return "{\"results\":[],\"generationtime_ms\":0.4}";
	}

	static String rateLimited() {
		return "{\"error\":true,\"reason\":\"Daily API request limit exceeded. Please try again tomorrow.\"}";
	}

	static String serverError() {
		return "{\"error\":true,\"reason\":\"Internal server error\"}";
	}

	/** Readings for consecutive days; each array holds one value per day ({@code null} = no reading that day). */
	record Readings(LocalDate firstDay, Double[] temperature, Double[] humidity, Double[] wind, Double[] rainfallTotal) {

		int dayCount() {
			return temperature.length;
		}

		static Readings empty(LocalDate firstDay) {
			return new Readings(firstDay, new Double[0], new Double[0], new Double[0], new Double[0]);
		}

		static Readings allNull(LocalDate firstDay, int days) {
			return new Readings(firstDay, new Double[days], new Double[days], new Double[days], new Double[days]);
		}

		/** Builds the forecast answer for the variables the request asks for. */
		String toJson(OpenMeteoStub.RecordedRequest request) {
			boolean fahrenheit = "fahrenheit".equals(request.param("temperature_unit"));
			boolean inch = "inch".equals(request.param("precipitation_unit"));
			String windParam = request.param("wind_speed_unit");
			String windUnit = "mph".equals(windParam) ? "mp/h" : "km/h";
			StringBuilder json = new StringBuilder();
			json.append("{\"latitude\":").append(LATITUDE).append(",\"longitude\":").append(LONGITUDE)
				.append(",\"generationtime_ms\":0.2,\"utc_offset_seconds\":0")
				.append(",\"timezone\":\"GMT\",\"timezone_abbreviation\":\"GMT\",\"elevation\":10.0");
			List<String> hourly = request.listParam("hourly");
			if (!hourly.isEmpty()) {
				json.append(",\"hourly_units\":{\"time\":\"iso8601\"");
				for (String variable : hourly) {
					String unit = unitOf(variable, fahrenheit, inch, windUnit);
					json.append(",\"").append(variable).append("\":\"").append(unit).append('"');
				}
				json.append("},\"hourly\":{\"time\":[");
				List<String> times = new ArrayList<>();
				for (int day = 0; day < dayCount(); day++) {
					String date = firstDay.plusDays(day).toString();
					for (int hour = 0; hour < 24; hour++) {
						times.add(String.format("\"%sT%02d:00\"", date, hour));
					}
				}
				json.append(String.join(",", times)).append(']');
				for (String variable : hourly) {
					Function<Integer, Double> perDay = hourlyValue(variable);
					List<String> values = new ArrayList<>();
					for (int day = 0; day < dayCount(); day++) {
						for (int hour = 0; hour < 24; hour++) {
							values.add(number(perDay.apply(day)));
						}
					}
					json.append(",\"").append(variable).append("\":[").append(String.join(",", values)).append(']');
				}
				json.append('}');
			}
			List<String> daily = request.listParam("daily");
			if (!daily.isEmpty()) {
				json.append(",\"daily_units\":{\"time\":\"iso8601\"");
				for (String variable : daily) {
					String unit = unitOf(variable, fahrenheit, inch, windUnit);
					json.append(",\"").append(variable).append("\":\"").append(unit).append('"');
				}
				json.append("},\"daily\":{\"time\":[");
				List<String> times = new ArrayList<>();
				for (int day = 0; day < dayCount(); day++) {
					times.add('"' + firstDay.plusDays(day).toString() + '"');
				}
				json.append(String.join(",", times)).append(']');
				for (String variable : daily) {
					Function<Integer, Double> perDay = dailyValue(variable);
					List<String> values = new ArrayList<>();
					for (int day = 0; day < dayCount(); day++) {
						values.add(number(perDay.apply(day)));
					}
					json.append(",\"").append(variable).append("\":[").append(String.join(",", values)).append(']');
				}
				json.append('}');
			}
			json.append('}');
			return json.toString();
		}

		private Function<Integer, Double> hourlyValue(String variable) {
			if (variable.startsWith("temperature_2m") || variable.startsWith("apparent_temperature")) {
				return day -> temperature[day];
			}
			if (variable.startsWith("relative_humidity")) {
				return day -> humidity[day];
			}
			if (variable.startsWith("wind_speed")) {
				return day -> wind[day];
			}
			if (variable.equals("precipitation") || variable.equals("rain")) {
				return day -> rainfallTotal[day] == null ? null : rainfallTotal[day] / 24.0;
			}
			return day -> null;
		}

		private Function<Integer, Double> dailyValue(String variable) {
			if (variable.startsWith("temperature_2m") || variable.startsWith("apparent_temperature")) {
				return day -> temperature[day];
			}
			if (variable.startsWith("relative_humidity")) {
				return day -> humidity[day];
			}
			if (variable.startsWith("wind_speed")) {
				return day -> wind[day];
			}
			if (variable.equals("precipitation_sum") || variable.equals("rain_sum")) {
				return day -> rainfallTotal[day];
			}
			return day -> null;
		}

		private static String unitOf(String variable, boolean fahrenheit, boolean inch, String windUnit) {
			if (variable.startsWith("temperature") || variable.startsWith("apparent_temperature")) {
				return fahrenheit ? "°F" : "°C";
			}
			if (variable.startsWith("relative_humidity")) {
				return "%";
			}
			if (variable.startsWith("wind_speed")) {
				return windUnit;
			}
			if (variable.startsWith("precipitation") || variable.startsWith("rain")) {
				return inch ? "inch" : "mm";
			}
			return "";
		}

		private static String number(Double value) {
			return value == null ? "null" : Double.toString(value);
		}
	}
}
