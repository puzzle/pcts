package ch.puzzle.pctsmigration.ods.model;

import java.util.List;

public record Partition(List<Row> rows) {

    public static final Partition EMPTY = new Partition(List.of());

    public Partition {
        rows = rows == null ? List.of() : List.copyOf(rows);
    }

    public boolean isEmpty() {
        return rows.isEmpty();
    }

    public Partition trimTrailingEmptyColumns() {
        if (rows.isEmpty()) {
            return this;
        }

        int maxCol = rows.stream().mapToInt(Row::lastNonEmptyColumnIndex).max().orElse(-1) + 1;

        if (maxCol == 0) {
            return EMPTY;
        }

        List<Row> trimmedRows = rows.stream().map(row -> row.truncateTo(maxCol)).toList();

        return new Partition(trimmedRows);
    }
}