package ch.puzzle.pctsmigration.ods;

import static org.assertj.core.api.Assertions.assertThat;

import ch.puzzle.pctsmigration.ods.model.Cell;
import ch.puzzle.pctsmigration.ods.model.Partition;
import ch.puzzle.pctsmigration.ods.model.Row;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PartitionCollectorTest {

    private Row row(String text) {
        return new Row(List.of(Cell.of(text, "")));
    }

    @Test
    @DisplayName("returns empty list when no rows were added")
    void build_noRowsAdded_returnsEmptyList() {
        PartitionCollector collector = new PartitionCollector(List.of("Praktika"));

        assertThat(collector.build()).isEmpty();
    }

    @Test
    @DisplayName("returns single partition when no split markers match")
    void build_withoutMatchingMarkers_returnsSinglePartition() {
        PartitionCollector collector = new PartitionCollector(List.of("Praktika"));
        Row r1 = row("Job 1");
        Row r2 = row("Job 2");

        collector.add(r1);
        collector.add(r2);

        assertThat(collector.build()).containsExactly(new Partition(List.of(r1, r2)));
    }

    @Test
    @DisplayName("splits into multiple partitions when marker appears after existing rows")
    void build_markerInMiddle_splitsIntoPartitions() {
        PartitionCollector collector = new PartitionCollector(List.of("Praktika", "Nebenjobs"));
        Row r1 = row("Job 1");
        Row r2 = row("Praktika");
        Row r3 = row("Intern 1");
        Row r4 = row("Nebenjobs");

        collector.add(r1);
        collector.add(r2);
        collector.add(r3);
        collector.add(r4);

        assertThat(collector.build())
                .containsExactly(new Partition(List.of(r1)),
                                 new Partition(List.of(r2, r3)),
                                 new Partition(List.of(r4)));
    }

    @Test
    @DisplayName("does not create empty leading partition when first row matches split marker")
    void build_markerOnFirstRow_doesNotCreateEmptyPartition() {
        PartitionCollector collector = new PartitionCollector(List.of("Praktika"));
        Row r1 = row("Praktika");
        Row r2 = row("Intern 1");

        collector.add(r1);
        collector.add(r2);

        assertThat(collector.build()).containsExactly(new Partition(List.of(r1, r2)));
    }

    @Test
    @DisplayName("with empty split markers, keeps all rows in a single partition")
    void build_emptySplitMarkers_returnsSinglePartition() {
        PartitionCollector collector = new PartitionCollector(List.of());
        Row r1 = row("Row 1");
        Row r2 = row("Row 2");

        collector.add(r1);
        collector.add(r2);

        assertThat(collector.build()).containsExactly(new Partition(List.of(r1, r2)));
    }
}