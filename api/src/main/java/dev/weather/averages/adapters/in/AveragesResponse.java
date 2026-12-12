package dev.weather.averages.adapters.in;

import dev.weather.averages.domain.AveragesReport;
import dev.weather.averages.domain.Measurement;
import dev.weather.averages.domain.MeasurementAverage;

/** The JSON body of a successful {@code GET /averages}. */
public record AveragesResponse(
        String startDate,
        String endDate,
        int days,
        String units,
        Averages averages,
        String missingData,
        Attribution attribution) {

    /** The averages of the four measurements. */
    public record Averages(Average temperature, Average rainfall, Average wind, Average humidity) {
    }

    /** One measurement's average; {@code value} is {@code null} when it is unavailable. */
    public record Average(Double value, String unit, int days, boolean available) {

        static Average from(MeasurementAverage average) {
            return new Average(average.value(), average.unit(), average.days(), average.available());
        }
    }

    /** The credit Open-Meteo's CC BY 4.0 licence asks for. */
    public record Attribution(String text, String url) {

        static final Attribution OPEN_METEO =
                new Attribution("Weather data by Open-Meteo.com, licensed under CC BY 4.0.", "https://open-meteo.com/");
    }

    static AveragesResponse from(AveragesReport report) {
        Averages averages = new Averages(
                Average.from(report.averageOf(Measurement.TEMPERATURE)),
                Average.from(report.averageOf(Measurement.RAINFALL)),
                Average.from(report.averageOf(Measurement.WIND)),
                Average.from(report.averageOf(Measurement.HUMIDITY)));
        return new AveragesResponse(
                report.period().start().toString(),
                report.period().end().toString(),
                report.days(),
                report.units().value(),
                averages,
                report.missingData(),
                Attribution.OPEN_METEO);
    }
}
