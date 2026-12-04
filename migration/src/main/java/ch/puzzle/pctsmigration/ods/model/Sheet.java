package ch.puzzle.pctsmigration.ods.model;

import java.util.List;

public record Sheet(String name, List<Partition> partitions) {

    public Sheet {
        name = name == null ? "" : name;
        partitions = partitions == null ? List.of() : List.copyOf(partitions);
    }

    public boolean isEmpty() {
        return partitions.isEmpty() || partitions.stream().allMatch(Partition::isEmpty);
    }

    public Sheet trimTrailingEmptyColumns() {
        List<Partition> trimmedPartitions = partitions.stream().map(Partition::trimTrailingEmptyColumns).toList();
        return new Sheet(name, trimmedPartitions);
    }
}