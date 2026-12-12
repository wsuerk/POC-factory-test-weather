package dev.weather.averages.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class ReportingPeriodTest {

    private static final LocalDate TODAY = LocalDate.parse("2026-12-11");

    @Test
    void endsYesterdayAndSpansTheDaysAskedFor() {
        ReportingPeriod period = ReportingPeriod.endingYesterday(TODAY, new DayCount(7));

        assertThat(period.start()).isEqualTo("2026-12-04");
        assertThat(period.end()).isEqualTo("2026-12-10");
        assertThat(period.length()).isEqualTo(7);
    }

    @Test
    void aOneDayPeriodIsJustYesterday() {
        ReportingPeriod period = ReportingPeriod.endingYesterday(TODAY, new DayCount(1));

        assertThat(period.dates()).containsExactly(LocalDate.parse("2026-12-10"));
        assertThat(period.length()).isEqualTo(1);
    }

    @Test
    void listsEveryDateOldestFirstAcrossAMonthEnd() {
        ReportingPeriod period = ReportingPeriod.endingYesterday(LocalDate.parse("2026-12-02"), new DayCount(3));

        assertThat(period.dates()).containsExactly(
                LocalDate.parse("2026-11-29"), LocalDate.parse("2026-11-30"), LocalDate.parse("2026-12-01"));
    }

    @Test
    void neverIncludesToday() {
        assertThat(ReportingPeriod.endingYesterday(TODAY, new DayCount(30)).dates())
                .hasSize(30)
                .doesNotContain(TODAY)
                .startsWith(LocalDate.parse("2026-11-11"));
    }
}
