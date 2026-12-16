package ch.puzzle.pcts.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class DateRangeUtilTest {

    @Test
    void shouldCreateDateRangeWithValidDates() {
        LocalDate start = LocalDate.of(2026, 1, 1);
        LocalDate end = LocalDate.of(2026, 2, 1);

        DateRange dateRange = new DateRange(start, end);

        assertEquals(start, dateRange.start());
        assertEquals(end, dateRange.end());
    }

    @Test
    void shouldAllowSameStartAndEndDate() {
        LocalDate date = LocalDate.of(2026, 1, 1);

        DateRange dateRange = new DateRange(date, date);

        assertEquals(date, dateRange.start());
        assertEquals(date, dateRange.end());
        assertEquals(0, dateRange.days());
    }

    @Test
    void shouldThrowExceptionWhenStartIsNull() {
        LocalDate end = LocalDate.of(2026, 2, 1);

        assertThrows(NullPointerException.class, () -> new DateRange(null, end));
    }

    @Test
    void shouldThrowExceptionWhenEndIsNull() {
        LocalDate start = LocalDate.of(2026, 1, 1);

        assertThrows(NullPointerException.class, () -> new DateRange(start, null));
    }

    @Test
    void shouldThrowExceptionWhenStartIsAfterEnd() {
        LocalDate start = LocalDate.of(2026, 2, 1);
        LocalDate end = LocalDate.of(2026, 1, 1);

        assertThrows(IllegalArgumentException.class, () -> new DateRange(start, end));
    }

    @Test
    void shouldCalculateDaysBetweenDates() {
        DateRange dateRange = new DateRange(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 11));

        assertEquals(10, dateRange.days());
    }

    @Test
    void shouldReturnIntersectionWhenRangesOverlap() {
        DateRange first = new DateRange(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 10));
        DateRange second = new DateRange(LocalDate.of(2026, 1, 5), LocalDate.of(2026, 1, 15));

        DateRange expected = new DateRange(LocalDate.of(2026, 1, 5), LocalDate.of(2026, 1, 10));

        assertEquals(Optional.of(expected), first.intersection(second));
    }

    @Test
    void shouldReturnEmptyWhenRangesDoNotOverlap() {
        DateRange first = new DateRange(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 5));
        DateRange second = new DateRange(LocalDate.of(2026, 1, 6), LocalDate.of(2026, 1, 10));

        assertEquals(Optional.empty(), first.intersection(second));
    }

    @Test
    void shouldReturnEmptyWhenRangesOnlyTouchAtBoundary() {
        DateRange first = new DateRange(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 5));
        DateRange second = new DateRange(LocalDate.of(2026, 1, 5), LocalDate.of(2026, 1, 10));

        assertEquals(Optional.empty(), first.intersection(second));
    }
}
