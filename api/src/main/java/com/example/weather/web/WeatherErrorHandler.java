package com.example.weather.web;

import com.example.weather.averages.NoDataException;
import com.example.weather.source.SourceUnavailableException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

// Turns failures into JSON error answers with a code and a readable message.
@RestControllerAdvice
public class WeatherErrorHandler {

	@ExceptionHandler(BadRequestException.class)
	ResponseEntity<ApiError> badRequest(BadRequestException e) {
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ApiError(e.code(), e.getMessage()));
	}

	@ExceptionHandler(NoDataException.class)
	ResponseEntity<ApiError> noData(NoDataException e) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ApiError("no_data",
			"No data was found for that location. Please choose a different location."));
	}

	@ExceptionHandler(SourceUnavailableException.class)
	ResponseEntity<ApiError> sourceUnavailable(SourceUnavailableException e) {
		return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(new ApiError("source_unavailable",
			"The weather source is currently unavailable. Please try again later."));
	}
}
