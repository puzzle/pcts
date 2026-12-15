package ch.puzzle.pcts.util;

import static org.apache.commons.lang3.ObjectUtils.max;
import static org.apache.commons.lang3.ObjectUtils.min;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

public record DateRange(LocalDate start, LocalDate end) {

    public long days() {
        return ChronoUnit.DAYS.between(start, end);
    }

    public Optional<DateRange> intersection(DateRange other) {
        LocalDate intersectionStart = max(this.start, other.start());
        LocalDate intersectionEnd = min(this.end, other.end());

        boolean hasIntersection = intersectionStart.isBefore(intersectionEnd);

        return hasIntersection ? Optional.of(new DateRange(intersectionStart, intersectionEnd)) : Optional.empty();
    }
}
