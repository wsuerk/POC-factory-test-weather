package com.example.weather.source;

import java.util.Arrays;
import java.util.Optional;

// The unit systems on offer, with the matching Open-Meteo parameters and the labels returned for them.
public enum UnitSystem {

	IMPERIAL("imperial", "fahrenheit", "inch", "mph", "°F", "in", "mph", 2),
	METRIC("metric", "celsius", "mm", "kmh", "°C", "mm", "km/h", 1);

	private final String code;
	private final String temperatureParam;
	private final String precipitationParam;
	private final String windParam;
	private final String temperatureLabel;
	private final String rainfallLabel;
	private final String windLabel;
	private final int rainfallDecimals;

	UnitSystem(String code, String temperatureParam, String precipitationParam, String windParam,
		String temperatureLabel, String rainfallLabel, String windLabel, int rainfallDecimals) {
		this.code = code;
		this.temperatureParam = temperatureParam;
		this.precipitationParam = precipitationParam;
		this.windParam = windParam;
		this.temperatureLabel = temperatureLabel;
		this.rainfallLabel = rainfallLabel;
		this.windLabel = windLabel;
		this.rainfallDecimals = rainfallDecimals;
	}

	// The unit system whose code is exactly the given one, if any.
	public static Optional<UnitSystem> fromCode(String code) {
		return Arrays.stream(values()).filter(units -> units.code.equals(code)).findFirst();
	}

	public String code() {
		return code;
	}

	public String temperatureParam() {
		return temperatureParam;
	}

	public String precipitationParam() {
		return precipitationParam;
	}

	public String windParam() {
		return windParam;
	}

	public String temperatureLabel() {
		return temperatureLabel;
	}

	public String rainfallLabel() {
		return rainfallLabel;
	}

	public String windLabel() {
		return windLabel;
	}

	public int rainfallDecimals() {
		return rainfallDecimals;
	}
}
