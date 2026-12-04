package ch.puzzle.pctsmigration.ods.model;

import java.util.regex.Pattern;

public record Cell(String text, String formula) {

    public static final Cell EMPTY = new Cell("", "");

    private static final Pattern PHANTOM_AND_NEWLINE_PATTERN = Pattern
            .compile("[\\u00A0\\u200B\\u200C\\u200D\\uFEFF\\r\\n]+");

    public Cell {
        text = text == null ? "" : text;
        formula = formula == null ? "" : formula;
    }

    public static Cell of(String rawText, String formula) {
        if (rawText == null) {
            return EMPTY;
        }

        String cleaned = PHANTOM_AND_NEWLINE_PATTERN.matcher(rawText).replaceAll(" ").trim();
        if (cleaned.isEmpty() || cleaned.equals("0")) {
            return EMPTY;
        }

        return new Cell(cleaned, formula);
    }

    public boolean isEmpty() {
        return text.isEmpty();
    }

    public boolean contains(String marker) {
        return marker != null && !marker.isEmpty() && text.contains(marker);
    }
}