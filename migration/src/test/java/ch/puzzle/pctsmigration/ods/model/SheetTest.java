package ch.puzzle.pctsmigration.ods.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class SheetTest {

    @Test
    void constructor_withNullNameAndRows_normalizesToEmpty() {
        Sheet sheet = new Sheet(null, null);

        assertThat(sheet.name()).isEmpty();
        assertThat(sheet.rows()).isEmpty();
        assertThat(sheet.isEmpty()).isTrue();
    }

    @Test
    void trimTrailingEmptyColumns_whenEmptySheet_returnsSameInstance() {
        Sheet empty = new Sheet("Empty", List.of());

        assertThat(empty.trimTrailingEmptyColumns()).isSameAs(empty);
    }

    @Test
    void trimTrailingEmptyColumns_whenAllRowsEmpty_returnsSheetWithNoRows() {
        Sheet sheet = new Sheet("Blank", List.of(new Row(List.of(Cell.EMPTY, Cell.EMPTY))));

        Sheet trimmed = sheet.trimTrailingEmptyColumns();

        assertThat(trimmed.name()).isEqualTo("Blank");
        assertThat(trimmed.isEmpty()).isTrue();
    }

    @Test
    void trimTrailingEmptyColumns_trimsToWidestNonEmptyRow() {
        Row row1 = new Row(List.of(Cell.of("H1", ""), Cell.of("H2", ""), Cell.EMPTY, Cell.EMPTY));
        Row row2 = new Row(List.of(Cell.of("V1", ""), Cell.EMPTY, Cell.EMPTY, Cell.EMPTY));
        Sheet sheet = new Sheet("Data", List.of(row1, row2));

        Sheet trimmed = sheet.trimTrailingEmptyColumns();

        assertThat(trimmed.rows()).hasSize(2);
        assertThat(trimmed.rows().get(0).columnCount()).isEqualTo(2);
        assertThat(trimmed.rows().get(1).columnCount()).isEqualTo(2);
    }
}