package ch.puzzle.pcts.util;

import static org.apache.commons.lang3.ObjectUtils.max;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;

public record DateRanges(List<DateRange> dateRanges) {

    public long unionDays() {
        List<DateRange> sorted = sortByStart(dateRanges());

        return getDays(sorted);
    }

    private static long getDays(List<DateRange> sorted) {
        long days = 0;
        LocalDate countedUpTo = LocalDate.MIN;

        for (DateRange dateRange : sorted) {
            LocalDate from = max(dateRange.start(), countedUpTo);

            if (dateRange.end().isAfter(from)) {
                days += ChronoUnit.DAYS.between(from, dateRange.end());
                countedUpTo = dateRange.end();
            }

        }
        return days;
    }

    private static List<DateRange> sortByStart(List<DateRange> dateRanges) {
        return dateRanges.stream().sorted(Comparator.comparing(DateRange::start)).toList();
    }
}