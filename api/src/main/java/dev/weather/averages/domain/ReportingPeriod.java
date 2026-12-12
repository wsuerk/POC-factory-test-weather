package dev.weather.averages.domain;

import java.time.LocalDate;
import java.util.List;

/** The full local days averaged: {@code days} dates ending the day before {@code today}. */
public record ReportingPeriod(LocalDate start, LocalDate end) {

    public static ReportingPeriod endingYesterday(LocalDate today, DayCount days) {
        return new ReportingPeriod(today.minusDays(days.value()), today.minusDays(1));
    }

    /** Every date in the period, oldest first. */
    public List<LocalDate> dates() {
        return start.datesUntil(end.plusDays(1)).toList();
    }

    /** How many dates the period spans. */
    public int length() {
        return dates().size();
    }
}
