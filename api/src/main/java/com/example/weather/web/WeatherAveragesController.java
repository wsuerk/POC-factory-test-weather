package com.example.weather.web;

import com.example.weather.averages.WeatherAverages;
import com.example.weather.averages.WeatherAveragesService;
import com.example.weather.source.UnitSystem;
import java.util.regex.Pattern;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// Weather averages for a US zip code over the last N full days.
@RestController
public class WeatherAveragesController {

	private static final Pattern ZIP = Pattern.compile("[0-9]{5}");
	private static final Pattern DAYS = Pattern.compile("[1-9]|[12][0-9]|30");

	private final WeatherAveragesService service;

	public WeatherAveragesController(WeatherAveragesService service) {
		this.service = service;
	}

	@GetMapping("/api/weather/averages")
	public WeatherAverages averages(@RequestParam(required = false) String zip,
		@RequestParam(required = false) String days,
		@RequestParam(required = false) String units) {
		if (zip == null || !ZIP.matcher(zip).matches()) {
			throw new BadRequestException("invalid_zip",
				"The zip code is invalid: enter a US zip code of exactly five digits.");
		}
		UnitSystem unitSystem = units == null ? UnitSystem.IMPERIAL : UnitSystem.fromCode(units)
			.orElseThrow(() -> new BadRequestException("invalid_units",
				"The units value is not recognised: choose imperial or metric."));
		if (days == null || !DAYS.matcher(days).matches()) {
			throw new BadRequestException("invalid_days", "The number of days must be a whole number from 1 to 30.");
		}
		return service.averages(zip, Integer.parseInt(days), unitSystem);
	}
}
