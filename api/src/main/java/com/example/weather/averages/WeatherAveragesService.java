package com.example.weather.averages;

import com.example.weather.source.Location;
import com.example.weather.source.OpenMeteoClient;
import com.example.weather.source.Readings;
import com.example.weather.source.UnitSystem;
import java.time.LocalDate;
import org.springframework.stereotype.Service;

// Fetches fresh readings for a zip code and works out one average per measure over the whole period.
@Service
public class WeatherAveragesService {

	private static final int DECIMALS = 1;

	private final OpenMeteoClient openMeteo;

	public WeatherAveragesService(OpenMeteoClient openMeteo) {
		this.openMeteo = openMeteo;
	}

	// The averages over the given number of full days ending yesterday, in the local date of the location.
	public WeatherAverages averages(String zip, int days, UnitSystem units) {
		Location location = openMeteo.locate(zip).orElseThrow(NoDataException::new);
		LocalDate today = LocalDate.now(location.zone());
		LocalDate firstDay = today.minusDays(days);
		LocalDate lastDay = today.minusDays(1);
		Readings readings = openMeteo.readings(location, firstDay, lastDay, units);
		Double temperature = Averages.mean(readings.temperature(), DECIMALS);
		Double rainfall = Averages.mean(readings.dailyRainfall(), units.rainfallDecimals());
		Double wind = Averages.mean(readings.wind(), DECIMALS);
		Double humidity = Averages.mean(readings.humidity(), DECIMALS);
		if (temperature == null && rainfall == null && wind == null && humidity == null) {
			throw new NoDataException();
		}
		return new WeatherAverages(zip, days, firstDay.toString(), lastDay.toString(), units.code(),
			new Measure(temperature, units.temperatureLabel()),
			new Measure(rainfall, units.rainfallLabel()),
			new Measure(wind, units.windLabel()),
			new Measure(humidity, "%"));
	}
}
