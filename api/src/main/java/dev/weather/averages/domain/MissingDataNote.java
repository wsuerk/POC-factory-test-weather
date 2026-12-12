package dev.weather.averages.domain;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Says in plain words which measurements or days are missing. */
public final class MissingDataNote {

    private MissingDataNote() {
    }

    /** One sentence per measurement with missing data, or {@code null} when nothing is missing. */
    public static String describe(List<MeasurementAverage> averages) {
        List<String> sentences = new ArrayList<>();
        for (MeasurementAverage average : averages) {
            String name = average.measurement().displayName();
            if (!average.available()) {
                sentences.add(name + " is unavailable for this period.");
            } else if (!average.missingDates().isEmpty()) {
                sentences.add(name + " is missing for " + listOf(average.missingDates()) + ".");
            }
        }
        return sentences.isEmpty() ? null : String.join(" ", sentences);
    }

    private static String listOf(List<LocalDate> dates) {
        List<String> names = dates.stream().map(LocalDate::toString).toList();
        int last = names.size() - 1;
        if (last == 0) {
            return names.get(0);
        }
        return String.join(", ", names.subList(0, last)) + " and " + names.get(last);
    }
}
