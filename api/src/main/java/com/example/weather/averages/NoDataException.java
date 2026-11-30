package com.example.weather.averages;

// Open-Meteo has no location or no readings for the zip code and period.
public class NoDataException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public NoDataException() {
		super("No data was found for that location");
	}
}
