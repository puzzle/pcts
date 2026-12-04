package ch.puzzle.pctsmigration.ods;

import static org.assertj.core.api.Assertions.assertThat;

import ch.puzzle.pctsmigration.ods.model.Cell;
import ch.puzzle.pctsmigration.ods.model.Partition;
import ch.puzzle.pctsmigration.ods.model.Row;
import ch.puzzle.pctsmigration.ods.model.Sheet;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MarkdownSheetFormatterTest {

    private MarkdownSheetFormatter formatter;

    @BeforeEach
    void setUp() {
        formatter = new MarkdownSheetFormatter();
    }

    @Test
    @DisplayName("formats sheet with header, separator, data rows, and escaped pipes")
    void format_validSheet_producesMarkdownTable() {
        Row header = new Row(List.of(Cell.of("Header1", ""), Cell.of("Header2|", "")));
        Row data = new Row(List.of(Cell.of("Value1", ""), Cell.of("Value2", "")));
        Sheet sheet = new Sheet("Zertifikat", List.of(new Partition(List.of(header, data))));

        List<String> result = formatter.format(List.of(sheet));

        assertThat(result).containsExactly("""
                ## Sheet: Zertifikat

                | Header1 | Header2\\| |
                | --- | --- |
                | Value1 | Value2 |

                """);
    }

    @Test
    @DisplayName("appends non-blank formulas in parentheses and escapes pipes in formulas")
    void format_withFormulas_appendsFormulas() {
        Row header = new Row(List.of(Cell.of("Col", null), Cell.of("BlankFormula", "   ")));
        Row data = new Row(List.of(Cell.of("1.5", "=1/12*18"), Cell.of("A", "=A|B")));
        Sheet sheet = new Sheet("Berufserfahrung", List.of(new Partition(List.of(header, data))));

        List<String> result = formatter.format(List.of(sheet));

        assertThat(result).hasSize(1);
        assertThat(result.getFirst()).contains("| Col | BlankFormula |");
        assertThat(result.getFirst()).contains("| 1.5 (=1/12*18) | A (=A\\|B) |");
    }

    @Test
    @DisplayName("formats empty sheet with empty placeholder")
    void format_emptySheet_writesEmptyPlaceholder() {
        Sheet empty = new Sheet("Leer", List.of());

        List<String> result = formatter.format(List.of(empty));

        assertThat(result).containsExactly("""
                ## Sheet: Leer

                _(empty sheet)_

                """);
    }

    @Test
    @DisplayName("splits multiple partitions of a sheet into separate prompt segments")
    void format_multiplePartitions_producesSeparateSegments() {
        Partition part1 = new Partition(List.of(new Row(List.of(Cell.of("Job 1", "")))));
        Partition part2 = new Partition(List.of(new Row(List.of(Cell.of("Praktika", "")))));
        Sheet sheet = new Sheet("Berufserfahrung", List.of(part1, part2));

        List<String> result = formatter.format(List.of(sheet));

        assertThat(result).hasSize(2);
        assertThat(result.get(0)).contains("## Sheet: Berufserfahrung").contains("| Job 1 |");
        assertThat(result.get(1)).contains("## Sheet: Berufserfahrung").contains("| Praktika |");
    }
}