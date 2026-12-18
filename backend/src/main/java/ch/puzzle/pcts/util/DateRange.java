package ch.puzzle.pcts.util;

import static org.apache.commons.lang3.ObjectUtils.max;
import static org.apache.commons.lang3.ObjectUtils.min;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.Optional;

public record DateRange(LocalDate start, LocalDate end) {
    public DateRange {
        Objects.requireNonNull(start, "start");
        Objects.requireNonNull(end, "end");

        if (start.isAfter(end)) {
            throw new IllegalArgumentException("Start date must not be after end date");
        }
    }
    public long days() {
        return ChronoUnit.DAYS.between(start, end);
    }

    // Based on the date range overlap approach explained here:
    // https://www.baeldung.com/java-check-two-date-ranges-overlap
    public Optional<DateRange> intersection(DateRange other) {
        LocalDate intersectionStart = max(this.start, other.start());
        LocalDate intersectionEnd = min(this.end, other.end());

        boolean hasIntersection = intersectionStart.isBefore(intersectionEnd);

        return hasIntersection ? Optional.of(new DateRange(intersectionStart, intersectionEnd)) : Optional.empty();
    }
}
