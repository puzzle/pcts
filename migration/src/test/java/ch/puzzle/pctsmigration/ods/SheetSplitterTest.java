package ch.puzzle.pctsmigration.ods;

import static org.assertj.core.api.Assertions.assertThat;

import ch.puzzle.pctsmigration.ods.model.Cell;
import ch.puzzle.pctsmigration.ods.model.Row;
import ch.puzzle.pctsmigration.ods.model.Sheet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SheetSplitterTest {

    private SheetSplitter splitter;

    @BeforeEach
    void setUp() {
        splitter = new SheetSplitter();
    }

    private Row row(String text) {
        return new Row(List.of(Cell.of(text, "")));
    }

    @Test
    @DisplayName("returns empty list for null or empty input")
    void split_nullOrEmptyMap_returnsEmptyList() {
        assertThat(splitter.split(null)).isEmpty();
        assertThat(splitter.split(Map.of())).isEmpty();
    }

    @Test
    @DisplayName("returns single part when no split markers match")
    void split_withoutMatchingMarkers_returnsSinglePart() {
        Sheet sheet = new Sheet("Berufserfahrung", List.of(row("Job 1"), row("Job 2")));

        List<List<Sheet>> parts = splitter.split(Map.of(sheet, List.of("Praktika")));

        assertThat(parts).hasSize(1);
        assertThat(parts.getFirst()).containsExactly(sheet);
    }

    @Test
    @DisplayName("splits sheet into multiple parts when marker appears mid-sheet")
    void split_markerInMiddleOfSheet_splitsIntoParts() {
        Row r1 = row("Job 1");
        Row r2 = row("Praktika");
        Row r3 = row("Intern 1");
        Sheet sheet = new Sheet("Berufserfahrung", List.of(r1, r2, r3));

        List<List<Sheet>> parts = splitter.split(Map.of(sheet, List.of("Praktika")));

        assertThat(parts).hasSize(2);
        assertThat(parts.get(0)).containsExactly(new Sheet("Berufserfahrung", List.of(r1)));
        assertThat(parts.get(1)).containsExactly(new Sheet("Berufserfahrung", List.of(r2, r3)));
    }

    @Test
    @DisplayName("does not create empty leading part when first row matches split marker")
    void split_markerOnFirstRow_doesNotCreateEmptyPart() {
        Row r1 = row("Praktika");
        Row r2 = row("Intern 1");
        Sheet sheet = new Sheet("Berufserfahrung", List.of(r1, r2));

        List<List<Sheet>> parts = splitter.split(Map.of(sheet, List.of("Praktika")));

        assertThat(parts).hasSize(1);
        assertThat(parts.getFirst()).containsExactly(new Sheet("Berufserfahrung", List.of(r1, r2)));
    }

    @Test
    @DisplayName("splits across multiple sheets when second sheet starts with a split marker")
    void split_acrossMultipleSheets_flushesPreviousSheetBeforeSplitting() {
        Sheet sheet1 = new Sheet("Sheet1", List.of(row("Data 1")));
        Row r2 = row("SPLIT");
        Row r3 = row("Data 2");
        Sheet sheet2 = new Sheet("Sheet2", List.of(r2, r3));

        Map<Sheet, List<String>> input = new LinkedHashMap<>();
        input.put(sheet1, List.of());
        input.put(sheet2, List.of("SPLIT"));

        List<List<Sheet>> parts = splitter.split(input);

        assertThat(parts).hasSize(2);
        assertThat(parts.get(0)).containsExactly(sheet1);
        assertThat(parts.get(1)).containsExactly(new Sheet("Sheet2", List.of(r2, r3)));
    }

    @Test
    @DisplayName("keeps empty sheets in the current part")
    void split_withEmptySheet_keepsEmptySheet() {
        Sheet emptySheet = new Sheet("Empty", List.of());

        List<List<Sheet>> parts = splitter.split(Map.of(emptySheet, List.of("Marker")));

        assertThat(parts).hasSize(1);
        assertThat(parts.getFirst()).containsExactly(emptySheet);
    }
}