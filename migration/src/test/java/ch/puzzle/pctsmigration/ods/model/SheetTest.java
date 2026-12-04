package ch.puzzle.pctsmigration.ods.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class SheetTest {

    @Test
    void constructor_withNullNameAndPartitions_normalizesToEmpty() {
        Sheet sheet = new Sheet(null, null);

        assertThat(sheet.name()).isEmpty();
        assertThat(sheet.partitions()).isEmpty();
        assertThat(sheet.isEmpty()).isTrue();
    }

    @Test
    void isEmpty_whenAllPartitionsAreEmpty_returnsTrue() {
        Sheet sheet = new Sheet("EmptyPartitions", List.of(Partition.EMPTY, new Partition(List.of())));

        assertThat(sheet.isEmpty()).isTrue();
    }

    @Test
    void trimTrailingEmptyColumns_trimsEachPartitionIndependently() {
        Partition p1 = new Partition(List.of(
                new Row(List.of(Cell.of("A1", ""), Cell.of("B1", ""), Cell.EMPTY, Cell.EMPTY))));
        Partition p2 = new Partition(List.of(
                new Row(List.of(Cell.of("A2", ""), Cell.EMPTY, Cell.EMPTY, Cell.EMPTY))));
        Sheet sheet = new Sheet("Data", List.of(p1, p2));

        Sheet trimmed = sheet.trimTrailingEmptyColumns();

        assertThat(trimmed.name()).isEqualTo("Data");
        assertThat(trimmed.partitions()).hasSize(2);
        assertThat(trimmed.partitions().get(0).rows().getFirst().columnCount()).isEqualTo(2);
        assertThat(trimmed.partitions().get(1).rows().getFirst().columnCount()).isEqualTo(1);
    }
}