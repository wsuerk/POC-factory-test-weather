package dev.weather.averages.adapters.out;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import dev.weather.averages.domain.DailyReading;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** The fields of Open-Meteo's {@code /v1/forecast} answer that the API reads. */
@JsonIgnoreProperties(ignoreUnknown = true)
record OpenMeteoForecast(String timezone, Daily daily) {

    /** Daily arrays, lined up with {@code time} by index. A missing array or entry is no reading. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record Daily(
            List<LocalDate> time,
            @JsonProperty("temperature_2m_mean") List<Double> temperature,
            @JsonProperty("precipitation_sum") List<Double> rainfall,
            @JsonProperty("wind_speed_10m_mean") List<Double> wind,
            @JsonProperty("relative_humidity_2m_mean") List<Double> humidity) {
    }

    /** One reading per date in {@code time}; none when there is no daily section. */
    List<DailyReading> readings() {
        List<DailyReading> readings = new ArrayList<>();
        if (daily == null || daily.time() == null) {
            return readings;
        }
        for (int i = 0; i < daily.time().size(); i++) {
            readings.add(new DailyReading(daily.time().get(i),
                    at(daily.temperature(), i), at(daily.rainfall(), i), at(daily.wind(), i), at(daily.humidity(), i)));
        }
        return readings;
    }

    private static Double at(List<Double> values, int index) {
        return values == null || index >= values.size() ? null : values.get(index);
    }
}
