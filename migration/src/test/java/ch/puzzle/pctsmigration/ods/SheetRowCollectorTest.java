package ch.puzzle.pctsmigration.ods;

import static org.assertj.core.api.Assertions.assertThat;

import ch.puzzle.pctsmigration.ods.model.Cell;
import ch.puzzle.pctsmigration.ods.model.Row;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SheetRowCollectorTest {

    private Row createRow(String... cellTexts) {
        List<Cell> cells = Arrays.stream(cellTexts).map(text -> Cell.of(text, "")).toList();
        return new Row(cells);
    }

    private List<List<String>> collectedTexts(SheetRowCollector collector) {
        return collector.collectedRows().stream().map(row -> row.cells().stream().map(Cell::text).toList()).toList();
    }

    @Test
    @DisplayName("without start marker, records immediately, skips empty rows, and never stops")
    void withoutMarker_startsImmediatelyAndNeverStops() {
        SheetRowCollector collector = new SheetRowCollector(null);

        collector.accept(createRow("Row 1"));
        collector.accept(createRow(""));
        collector.accept(createRow("", ""));
        collector.accept(createRow(""));
        collector.accept(createRow("Row 2"));

        assertThat(collector.isDone()).isFalse();
        assertThat(collectedTexts(collector)).containsExactly(List.of("Row 1"), List.of("Row 2"));
    }

    @Test
    @DisplayName("blank start marker behaves like null marker")
    void withBlankMarker_startsImmediately() {
        SheetRowCollector collector = new SheetRowCollector("   ");

        collector.accept(createRow("Data"));

        assertThat(collector.isDone()).isFalse();
        assertThat(collectedTexts(collector)).containsExactly(List.of("Data"));
    }

    @Test
    @DisplayName("with start marker, ignores rows and empty rows until marker is found")
    void withMarker_ignoresRowsUntilFound() {
        SheetRowCollector collector = new SheetRowCollector("START");

        collector.accept(createRow("Ignore me"));
        collector.accept(createRow(""));
        collector.accept(createRow(""));
        collector.accept(createRow(""));
        collector.accept(createRow("Still ignore"));

        assertThat(collector.isDone()).isFalse();
        assertThat(collector.collectedRows()).isEmpty();

        collector.accept(createRow("Col1", "START HERE", "Col3"));
        collector.accept(createRow("Data 1"));

        assertThat(collectedTexts(collector)).containsExactly(List.of("Col1", "START HERE", "Col3"), List.of("Data 1"));
    }

    @Test
    @DisplayName("stops after 3 consecutive empty rows once recording has started")
    void withMarker_stopsAfterThreeConsecutiveEmptyRows() {
        SheetRowCollector collector = new SheetRowCollector("START");

        collector.accept(createRow("START"));
        assertThat(collector.isDone()).isFalse();

        collector.accept(createRow(""));
        assertThat(collector.isDone()).isFalse();

        collector.accept(createRow("", ""));
        assertThat(collector.isDone()).isFalse();

        collector.accept(createRow(""));
        assertThat(collector.isDone()).isTrue();

        assertThat(collectedTexts(collector)).containsExactly(List.of("START"));
    }

    @Test
    @DisplayName("resets empty row counter when a non-empty row arrives")
    void withMarker_resetsEmptyRowCountOnValidRow() {
        SheetRowCollector collector = new SheetRowCollector("START");

        collector.accept(createRow("START"));
        collector.accept(createRow(""));
        collector.accept(createRow(""));
        collector.accept(createRow("Valid Data"));
        collector.accept(createRow(""));
        collector.accept(createRow(""));

        assertThat(collector.isDone()).isFalse();
        assertThat(collectedTexts(collector)).containsExactly(List.of("START"), List.of("Valid Data"));
    }
}