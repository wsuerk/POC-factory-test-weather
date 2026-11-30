package com.example.weather.web;

// The JSON body of an error answer.
public record ApiError(String error, String message) {
}
