package com.example.weather.source;

// Open-Meteo could not be reached, answered with an error or has hit its request limit.
public class SourceUnavailableException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public SourceUnavailableException(Throwable cause) {
		super("The weather source is unavailable", cause);
	}
}
