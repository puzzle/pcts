package ch.puzzle.pctsmigration.ods;

import ch.puzzle.pctsmigration.ods.model.Cell;
import ch.puzzle.pctsmigration.ods.model.Partition;
import ch.puzzle.pctsmigration.ods.model.Row;
import ch.puzzle.pctsmigration.ods.model.Sheet;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class MarkdownSheetFormatter {

    List<String> format(List<Sheet> sheets) {
        List<String> segments = new ArrayList<>();
        StringBuilder currentSegment = new StringBuilder();

        for (Sheet sheet : sheets) {
            if (sheet.partitions().isEmpty()) {
                appendEmptySheet(currentSegment, sheet.name());
                continue;
            }

            List<Partition> partitions = sheet.partitions();
            for (int i = 0; i < partitions.size(); i++) {
                if (i > 0 && !currentSegment.isEmpty()) {
                    segments.add(currentSegment.toString());
                    currentSegment = new StringBuilder();
                }
                appendPartition(currentSegment, sheet.name(), partitions.get(i));
            }
        }

        if (!currentSegment.isEmpty()) {
            segments.add(currentSegment.toString());
        }

        return List.copyOf(segments);
    }

    private void appendEmptySheet(StringBuilder sb, String sheetName) {
        sb.append("## Sheet: ").append(sheetName).append("\n\n");
        sb.append("_(empty sheet)_\n\n");
    }

    private void appendPartition(StringBuilder sb, String sheetName, Partition partition) {
        if (partition.isEmpty()) {
            appendEmptySheet(sb, sheetName);
            return;
        }

        sb.append("## Sheet: ").append(sheetName).append("\n\n");

        List<Row> rows = partition.rows();
        appendRow(sb, rows.getFirst());
        appendSeparator(sb, rows.getFirst().columnCount());

        for (int i = 1; i < rows.size(); i++) {
            appendRow(sb, rows.get(i));
        }
        sb.append("\n");
    }

    private void appendRow(StringBuilder sb, Row row) {
        String formattedCells = row
                .cells()
                .stream()
                .map(this::formatCell)
                .collect(Collectors.joining(" | ", "| ", " |\n"));
        sb.append(formattedCells);
    }

    private void appendSeparator(StringBuilder sb, int colCount) {
        sb.append("|");
        sb.repeat(" --- |", Math.max(0, colCount));
        sb.append("\n");
    }

    private String formatCell(Cell cell) {
        String text = cell.text().replace("|", "\\|");
        if (cell.formula().isBlank()) {
            return text;
        }
        return text + " (" + cell.formula().replace("|", "\\|") + ")";
    }
}