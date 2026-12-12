package dev.weather.averages.it;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;

/**
 * Daily readings for the Open-Meteo stub, one per date, and the JSON body Open-Meteo would answer with. A {@code null}
 * value is a missing reading.
 */
public final class DailyReadings {

    /** One day's readings. Any of them may be {@code null}. */
    public record Reading(Double temperature, Double rainfall, Double wind, Double humidity) {
    }

    private final Map<LocalDate, Reading> byDate = new TreeMap<>();

    /**
     * A reading on every date from {@code from} to {@code to}, each different enough from its neighbours that moving the
     * period by a day changes every mean, and with means that don't come out as short decimals.
     */
    public static DailyReadings everyDay(LocalDate from, LocalDate to) {
        DailyReadings readings = new DailyReadings();
        for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {
            readings.put(date, generated(date));
        }
        return readings;
    }

    /** Dates from {@code from} to {@code to} where every measurement is missing. */
    public static DailyReadings noReadings(LocalDate from, LocalDate to) {
        DailyReadings readings = new DailyReadings();
        for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {
            readings.put(date, new Reading(null, null, null, null));
        }
        return readings;
    }

    /** Dates from {@code from} to {@code to} where only temperature has a reading. */
    public static DailyReadings temperatureOnly(LocalDate from, LocalDate to) {
        DailyReadings readings = new DailyReadings();
        for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {
            readings.put(date, new Reading(generated(date).temperature(), null, null, null));
        }
        return readings;
    }

    /** The reading {@link #everyDay} gives for a date. */
    public static Reading generated(LocalDate date) {
        long day = date.toEpochDay();
        return new Reading(
                20.0 + (day % 11) * 3.17,
                (day % 4) * 0.043 + 0.011,
                2.5 + (day % 6) * 1.11,
                (double) (40 + (day % 9) * 3));
    }

    /** The mean of the generated readings from {@code from} to {@code to}. */
    public static double generatedMean(LocalDate from, LocalDate to, Function<Reading, Double> measurement) {
        double sum = 0;
        int count = 0;
        for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {
            sum += measurement.apply(generated(date));
            count++;
        }
        return sum / count;
    }

    public DailyReadings put(LocalDate date, Reading reading) {
        byDate.put(date, reading);
        return this;
    }

    /** The Open-Meteo {@code /v1/forecast} answer for these readings. */
    public String toJson(String timezone) {
        List<String> time = new ArrayList<>();
        List<String> temperature = new ArrayList<>();
        List<String> rainfall = new ArrayList<>();
        List<String> wind = new ArrayList<>();
        List<String> humidity = new ArrayList<>();
        byDate.forEach((date, reading) -> {
            time.add("\"" + date + "\"");
            temperature.add(number(reading.temperature()));
            rainfall.add(number(reading.rainfall()));
            wind.add(number(reading.wind()));
            humidity.add(number(reading.humidity()));
        });
        return "{"
                + "\"latitude\":40.75,\"longitude\":-73.99,"
                + "\"timezone\":\"" + timezone + "\","
                + "\"daily_units\":{\"time\":\"iso8601\"},"
                + "\"daily\":{"
                + "\"time\":" + time + ","
                + "\"temperature_2m_mean\":" + temperature + ","
                + "\"precipitation_sum\":" + rainfall + ","
                + "\"wind_speed_10m_mean\":" + wind + ","
                + "\"relative_humidity_2m_mean\":" + humidity
                + "}}";
    }

    private static String number(Double value) {
        if (value == null) {
            return "null";
        }
        if (value == Math.rint(value)) {
            return Long.toString(value.longValue());
        }
        return Double.toString(value);
    }
}
