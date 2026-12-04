package ch.puzzle.pctsmigration.ods;

import static org.assertj.core.api.Assertions.assertThat;

import ch.puzzle.pctsmigration.ods.model.Cell;
import ch.puzzle.pctsmigration.ods.model.Row;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SheetBoundaryTrackerTest {

    private Row createRow(String... cellTexts) {
        List<Cell> cells = Arrays.stream(cellTexts).map(text -> Cell.of(text, "")).toList();
        return new Row(cells);
    }

    @Test
    @DisplayName("without start marker, records immediately, skips empty rows, and never stops")
    void withoutMarker_startsImmediatelyAndNeverStops() {
        SheetBoundaryTracker tracker = new SheetBoundaryTracker(null);

        assertThat(tracker.shouldRecord(createRow("Row 1"))).isTrue();
        assertThat(tracker.shouldRecord(createRow(""))).isFalse();
        assertThat(tracker.shouldRecord(createRow("", ""))).isFalse();
        assertThat(tracker.shouldRecord(createRow(""))).isFalse();
        assertThat(tracker.isDone()).isFalse();
        assertThat(tracker.shouldRecord(createRow("Row 2"))).isTrue();
    }

    @Test
    @DisplayName("blank start marker behaves like null marker")
    void withBlankMarker_startsImmediately() {
        SheetBoundaryTracker tracker = new SheetBoundaryTracker("   ");

        assertThat(tracker.shouldRecord(createRow("Data"))).isTrue();
        assertThat(tracker.isDone()).isFalse();
    }

    @Test
    @DisplayName("with start marker, ignores rows and empty rows until marker is found")
    void withMarker_ignoresRowsUntilFound() {
        SheetBoundaryTracker tracker = new SheetBoundaryTracker("START");

        assertThat(tracker.shouldRecord(createRow("Ignore me"))).isFalse();
        assertThat(tracker.shouldRecord(createRow(""))).isFalse();
        assertThat(tracker.shouldRecord(createRow(""))).isFalse();
        assertThat(tracker.shouldRecord(createRow(""))).isFalse();
        assertThat(tracker.shouldRecord(createRow("Still ignore"))).isFalse();
        assertThat(tracker.isDone()).isFalse();

        assertThat(tracker.shouldRecord(createRow("Col1", "START HERE", "Col3"))).isTrue();
        assertThat(tracker.shouldRecord(createRow("Data 1"))).isTrue();
    }

    @Test
    @DisplayName("stops after 3 consecutive empty rows once recording has started")
    void withMarker_stopsAfterThreeConsecutiveEmptyRows() {
        SheetBoundaryTracker tracker = new SheetBoundaryTracker("START");

        assertThat(tracker.shouldRecord(createRow("START"))).isTrue();
        assertThat(tracker.isDone()).isFalse();

        assertThat(tracker.shouldRecord(createRow(""))).isFalse();
        assertThat(tracker.isDone()).isFalse();

        assertThat(tracker.shouldRecord(createRow("", ""))).isFalse();
        assertThat(tracker.isDone()).isFalse();

        assertThat(tracker.shouldRecord(createRow(""))).isFalse();
        assertThat(tracker.isDone()).isTrue();

        assertThat(tracker.shouldRecord(createRow("After Done"))).isFalse();
    }

    @Test
    @DisplayName("resets empty row counter when a non-empty row arrives")
    void withMarker_resetsEmptyRowCountOnValidRow() {
        SheetBoundaryTracker tracker = new SheetBoundaryTracker("START");

        assertThat(tracker.shouldRecord(createRow("START"))).isTrue();
        assertThat(tracker.shouldRecord(createRow(""))).isFalse();
        assertThat(tracker.shouldRecord(createRow(""))).isFalse();
        assertThat(tracker.shouldRecord(createRow("Valid Data"))).isTrue();
        assertThat(tracker.shouldRecord(createRow(""))).isFalse();
        assertThat(tracker.shouldRecord(createRow(""))).isFalse();

        assertThat(tracker.isDone()).isFalse();
    }
}