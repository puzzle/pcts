package ch.puzzle.pctsmigration.ods.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class PartitionTest {

    @Test
    void constructor_withNullRows_normalizesToEmpty() {
        Partition partition = new Partition(null);

        assertThat(partition.rows()).isEmpty();
        assertThat(partition.isEmpty()).isTrue();
    }

    @Test
    void trimTrailingEmptyColumns_whenEmpty_returnsSameInstance() {
        Partition empty = new Partition(List.of());

        assertThat(empty.trimTrailingEmptyColumns()).isSameAs(empty);
    }

    @Test
    void trimTrailingEmptyColumns_whenAllRowsEmpty_returnsEmptyPartition() {
        Partition partition = new Partition(List.of(new Row(List.of(Cell.EMPTY, Cell.EMPTY))));

        Partition trimmed = partition.trimTrailingEmptyColumns();

        assertThat(trimmed).isEqualTo(Partition.EMPTY);
        assertThat(trimmed.isEmpty()).isTrue();
    }

    @Test
    void trimTrailingEmptyColumns_trimsToWidestNonEmptyRow() {
        Row row1 = new Row(List.of(Cell.of("H1", ""), Cell.of("H2", ""), Cell.EMPTY, Cell.EMPTY));
        Row row2 = new Row(List.of(Cell.of("V1", ""), Cell.EMPTY, Cell.EMPTY, Cell.EMPTY));
        Partition partition = new Partition(List.of(row1, row2));

        Partition trimmed = partition.trimTrailingEmptyColumns();

        assertThat(trimmed.rows()).hasSize(2);
        assertThat(trimmed.rows().get(0).columnCount()).isEqualTo(2);
        assertThat(trimmed.rows().get(1).columnCount()).isEqualTo(2);
    }
}