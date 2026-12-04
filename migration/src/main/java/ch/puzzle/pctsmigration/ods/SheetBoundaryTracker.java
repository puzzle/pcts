package ch.puzzle.pctsmigration.ods;

import ch.puzzle.pctsmigration.ods.model.Row;

public class SheetBoundaryTracker {

    private static final int MAX_TOLERATED_EMPTY_ROWS = 3;

    private final String startMarker;

    private boolean recording;
    private int consecutiveEmptyRows;

    SheetBoundaryTracker(String startMarker) {
        this.startMarker = (startMarker != null && !startMarker.isBlank()) ? startMarker : null;
        this.recording = (this.startMarker == null);
    }

    public boolean shouldRecord(Row row) {
        if (isDone()) {
            return false;
        }

        if (row.isEmpty()) {
            if (recording) {
                consecutiveEmptyRows++;
            }
            return false;
        }

        if (!recording && !row.containsText(startMarker)) {
            return false;
        }

        recording = true;
        consecutiveEmptyRows = 0;
        return true;
    }

    public boolean isDone() {
        return startMarker != null && consecutiveEmptyRows >= MAX_TOLERATED_EMPTY_ROWS;
    }
}