package com.example.weather.source;

import java.time.DateTimeException;
import java.time.ZoneId;
import java.time.ZoneOffset;

// A place found by geocoding, with the time zone Open-Meteo reports for it (may be null).
public record Location(double latitude, double longitude, String timezone) {

	// The time zone of the location, or UTC when Open-Meteo reported none that can be used.
	public ZoneId zone() {
		if (timezone == null) {
			return ZoneOffset.UTC;
		}
		try {
			return ZoneId.of(timezone);
		} catch (DateTimeException e) {
			return ZoneOffset.UTC;
		}
	}
}
