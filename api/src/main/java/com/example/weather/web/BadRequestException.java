package com.example.weather.web;

// A request with a value that is not allowed.
class BadRequestException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	private final String code;

	BadRequestException(String code, String message) {
		super(message);
		this.code = code;
	}

	String code() {
		return code;
	}
}
