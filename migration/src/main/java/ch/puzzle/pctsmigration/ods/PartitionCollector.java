package ch.puzzle.pctsmigration.ods;

import ch.puzzle.pctsmigration.ods.model.Partition;
import ch.puzzle.pctsmigration.ods.model.Row;
import java.util.ArrayList;
import java.util.List;

public class PartitionCollector {

    private final List<String> splitMarkers;
    private final List<Partition> completedPartitions = new ArrayList<>();
    private List<Row> currentRows = new ArrayList<>();

    PartitionCollector(List<String> splitMarkers) {
        this.splitMarkers = List.copyOf(splitMarkers);
    }

    public void add(Row row) {
        if (shouldStartNewPartition(row)) {
            completedPartitions.add(new Partition(currentRows));
            currentRows = new ArrayList<>();
        }

        currentRows.add(row);
    }

    public List<Partition> build() {
        if (currentRows.isEmpty()) {
            return List.copyOf(completedPartitions);
        }

        List<Partition> result = new ArrayList<>(completedPartitions);
        result.add(new Partition(currentRows));
        return List.copyOf(result);
    }

    private boolean shouldStartNewPartition(Row row) {
        return !splitMarkers.isEmpty() && !currentRows.isEmpty() && row.containsAnyText(splitMarkers);
    }
}