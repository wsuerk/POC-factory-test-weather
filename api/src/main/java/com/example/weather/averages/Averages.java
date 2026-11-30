package com.example.weather.averages;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;

// Works out the mean of a list of readings, leaving out null readings.
final class Averages {

	private Averages() {
	}

	// The mean of the non-null values rounded to the given decimals, or null when there are none.
	static Double mean(List<Double> values, int decimals) {
		List<Double> present = values.stream().filter(Objects::nonNull).toList();
		if (present.isEmpty()) {
			return null;
		}
		double sum = present.stream().mapToDouble(Double::doubleValue).sum();
		return BigDecimal.valueOf(sum / present.size()).setScale(decimals, RoundingMode.HALF_UP).doubleValue();
	}
}
