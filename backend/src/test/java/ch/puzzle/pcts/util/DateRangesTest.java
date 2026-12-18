package ch.puzzle.pcts.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class DateRangesTest {

    @Test
    void shouldCalculateUnionDaysWithoutOverlappingRanges() {
        DateRanges ranges = new DateRanges(List
                .of(new DateRange(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 5)),
                    new DateRange(LocalDate.of(2026, 1, 10), LocalDate.of(2026, 1, 15))));

        assertEquals(9, ranges.unionDays());
    }

    @Test
    void shouldCalculateUnionDaysWithOverlappingRanges() {
        DateRanges ranges = new DateRanges(List
                .of(new DateRange(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 10)),
                    new DateRange(LocalDate.of(2026, 1, 5), LocalDate.of(2026, 1, 15))));

        assertEquals(14, ranges.unionDays());
    }

    @Test
    void shouldCalculateUnionDaysWithFullyContainedRange() {
        DateRanges ranges = new DateRanges(List
                .of(new DateRange(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 15)),
                    new DateRange(LocalDate.of(2026, 1, 5), LocalDate.of(2026, 1, 10))));

        assertEquals(14, ranges.unionDays());
    }

    @Test
    void shouldReturnZeroForEmptyRanges() {
        DateRanges ranges = new DateRanges(List.of());

        assertEquals(0, ranges.unionDays());
    }

    @Test
    void shouldReturnZeroForRangeWithSameStartAndEnd() {
        DateRanges ranges = new DateRanges(List.of(new DateRange(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 1))));

        assertEquals(0, ranges.unionDays());
    }

    @Test
    void shouldCalculateUnionDaysWithUnsortedRanges() {
        DateRanges ranges = new DateRanges(List
                .of(new DateRange(LocalDate.of(2026, 1, 10), LocalDate.of(2026, 1, 15)),
                    new DateRange(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 5)),
                    new DateRange(LocalDate.of(2026, 1, 3), LocalDate.of(2026, 1, 12))));

        assertEquals(14, ranges.unionDays());
    }
}
