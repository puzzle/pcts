package ch.puzzle.pctsmigration.ods.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
class RowTest {

    @Test
    void constructor_withNullCells_createsEmptyRow() {
        Row row = new Row(null);

        assertThat(row.cells()).isEmpty();
        assertThat(row.isEmpty()).isTrue();
        assertThat(row.columnCount()).isZero();
        assertThat(row.lastNonEmptyColumnIndex()).isEqualTo(-1);
    }

    @Test
    void containsTextAndContainsAnyText_matchAcrossCells() {
        Row row = new Row(List.of(Cell.of("Col1", ""), Cell.of("Praktika 2024", "")));

        assertThat(row.containsText("Praktika")).isTrue();
        assertThat(row.containsText("Ausbildung")).isFalse();
        assertThat(row.containsText("")).isFalse();
        assertThat(row.containsText(null)).isFalse();

        assertThat(row.containsAnyText(List.of("Ausbildung", "Praktika"))).isTrue();
        assertThat(row.containsAnyText(List.of("Ausbildung"))).isFalse();
        assertThat(row.containsAnyText(List.of())).isFalse();
        assertThat(row.containsAnyText(null)).isFalse();
    }

    @Test
    void lastNonEmptyColumnIndex_returnsIndexOfRightmostNonEmptyCell() {
        Row row = new Row(List.of(Cell.EMPTY, Cell.of("Data", ""), Cell.EMPTY, Cell.EMPTY));

        assertThat(row.lastNonEmptyColumnIndex()).isEqualTo(1);
    }

    @Test
    void truncateTo_cutsTrailingColumnsAndHandlesBounds() {
        Row row = new Row(List.of(Cell.of("A", ""), Cell.of("B", ""), Cell.EMPTY));

        assertThat(row.truncateTo(2).columnCount()).isEqualTo(2);
        assertThat(row.truncateTo(5)).isSameAs(row);
        assertThat(row.truncateTo(0).cells()).isEmpty();
        assertThat(row.truncateTo(-3).cells()).isEmpty();
    }
}