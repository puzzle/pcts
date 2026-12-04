package ch.puzzle.pctsmigration.ods.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CellTest {

    @Test
    void constructor_withNullTextAndFormula_normalizesToEmptyStrings() {
        Cell cell = new Cell(null, null);

        assertThat(cell.text()).isEmpty();
        assertThat(cell.formula()).isEmpty();
        assertThat(cell.isEmpty()).isTrue();
    }

    @Test
    void of_withNullOrBlankOrZero_returnsEmptyCell() {
        assertThat(Cell.of(null, "=A1")).isEqualTo(Cell.EMPTY);
        assertThat(Cell.of("   ", "=A1")).isEqualTo(Cell.EMPTY);
        assertThat(Cell.of("0", "=A1")).isEqualTo(Cell.EMPTY);
        assertThat(Cell.of("\u00A0\u200B\r\n", "")).isEqualTo(Cell.EMPTY);
    }

    @Test
    void of_cleansPhantomCharactersAndNewlinesAndPreservesFormula() {
        Cell cell = Cell.of("\u00A0Hello\u200B\r\nWorld\uFEFF", "=SUM(A1:A2)");

        assertThat(cell.text()).isEqualTo("Hello World");
        assertThat(cell.formula()).isEqualTo("=SUM(A1:A2)");
        assertThat(cell.isEmpty()).isFalse();
    }

    @Test
    void contains_handlesNullEmptyAndSubstrings() {
        Cell cell = Cell.of("Berufserfahrung", "");

        assertThat(cell.contains("erfahrung")).isTrue();
        assertThat(cell.contains("Praktika")).isFalse();
        assertThat(cell.contains("")).isFalse();
        assertThat(cell.contains(null)).isFalse();
    }
}
