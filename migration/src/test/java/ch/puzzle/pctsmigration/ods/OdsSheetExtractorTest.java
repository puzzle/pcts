package ch.puzzle.pctsmigration.ods;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ch.puzzle.pctsmigration.exception.MigrationException;
import ch.puzzle.pctsmigration.ods.model.Cell;
import ch.puzzle.pctsmigration.ods.model.Sheet;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.odftoolkit.odfdom.doc.OdfSpreadsheetDocument;
import org.odftoolkit.odfdom.doc.table.OdfTable;
import org.odftoolkit.odfdom.doc.table.OdfTableCell;
import org.odftoolkit.odfdom.doc.table.OdfTableRow;
import org.springframework.http.HttpStatus;

class OdsSheetExtractorTest {

    private OdsSheetExtractor extractor;

    @BeforeEach
    void setUp() {
        extractor = new OdsSheetExtractor();
    }

    @Test
    @DisplayName("throws MigrationException when no sheet matches tableNameConvention")
    void extractSheets_noMatchingSheets_throwsMigrationException() {
        OdfSpreadsheetDocument doc = mock(OdfSpreadsheetDocument.class);
        OdfTable table = mock(OdfTable.class);
        when(table.getTableName()).thenReturn("Other");
        when(doc.getSpreadsheetTables()).thenReturn(List.of(table));

        OdsParseConfig config = new OdsParseConfig(name -> name.equals("Zertifikat"), null, false);

        MigrationException ex = assertThrows(MigrationException.class, () -> extractor.extractSheets(doc, config));

        assertThat(ex.getError().status()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(ex.getError().message()).contains("No valid sheets found");
    }

    @Test
    @DisplayName("extracts matching sheets and enforces MAX_SHEETS limit of 10")
    void extractSheets_moreThanTenMatchingSheets_limitsToTen() {
        OdfSpreadsheetDocument doc = mock(OdfSpreadsheetDocument.class);
        List<OdfTable> tables = IntStream.range(0, 12).mapToObj(i -> {
            OdfTable table = mock(OdfTable.class);
            when(table.getTableName()).thenReturn("Sheet" + i);
            if (i < 10) {
                when(table.getRowCount()).thenReturn(0);
                when(table.getColumnCount()).thenReturn(0);
            }
            return table;
        }).toList();
        when(doc.getSpreadsheetTables()).thenReturn(tables);

        OdsParseConfig config = new OdsParseConfig(name -> true, null, false);

        List<Sheet> sheets = extractor.extractSheets(doc, config);

        assertThat(sheets).hasSize(10);
    }

    @Test
    @DisplayName("clears calculation column at index 5 when shouldCutOffCalcColumn is true")
    void extractSheets_cutOffCalcColumn_clearsColumnFive() {
        OdfSpreadsheetDocument doc = mock(OdfSpreadsheetDocument.class);
        OdfTable table = mockTable("Zertifikat", 1, 7);
        mockRow(table, 0, false, "C0", "C1", "C2", "C3", "C4", "CALC", "C6");
        when(doc.getSpreadsheetTables()).thenReturn(List.of(table));

        OdsParseConfig config = new OdsParseConfig(name -> true, null, true);

        List<Sheet> sheets = extractor.extractSheets(doc, config);

        List<String> rowTexts = sheets.getFirst().rows().getFirst().cells().stream().map(Cell::text).toList();
        assertThat(rowTexts).containsExactly("C0", "C1", "C2", "C3", "C4", "", "C6");
    }

    @Test
    @DisplayName("reads cell formulas when withFormula is enabled")
    void extractSheets_withFormulaEnabled_extractsFormulas() {
        OdfSpreadsheetDocument doc = mock(OdfSpreadsheetDocument.class);
        OdfTable table = mockTable("Berufserfahrung", 1, 1);

        OdfTableRow row = mock(OdfTableRow.class);
        OdfTableCell cell = mock(OdfTableCell.class);
        when(table.getRowByIndex(0)).thenReturn(row);
        when(row.getCellByIndex(0)).thenReturn(cell);
        when(cell.getDisplayText()).thenReturn("1.0");
        when(cell.getFormula()).thenReturn("=1/12*12");
        when(doc.getSpreadsheetTables()).thenReturn(List.of(table));

        OdsParseConfig config = new OdsParseConfig(name -> true, null, null, false, true);

        List<Sheet> sheets = extractor.extractSheets(doc, config);

        Cell extracted = sheets.getFirst().rows().getFirst().cells().getFirst();
        assertThat(extracted.text()).isEqualTo("1.0");
        assertThat(extracted.formula()).isEqualTo("=1/12*12");
    }

    @Test
    @DisplayName("does not read formulas when withFormula is disabled and skips null rows/cells")
    void extractSheets_withFormulaDisabled_handlesNullRowsAndCells() {
        OdfSpreadsheetDocument doc = mock(OdfSpreadsheetDocument.class);
        OdfTable table = mockTable("Zertifikat", 2, 2);

        when(table.getRowByIndex(0)).thenReturn(null);

        OdfTableRow row1 = mock(OdfTableRow.class);
        OdfTableCell cell0 = mock(OdfTableCell.class);
        when(table.getRowByIndex(1)).thenReturn(row1);
        when(row1.getCellByIndex(0)).thenReturn(cell0);
        when(cell0.getDisplayText()).thenReturn("Value");
        when(row1.getCellByIndex(1)).thenReturn(null);
        when(doc.getSpreadsheetTables()).thenReturn(List.of(table));

        OdsParseConfig config = new OdsParseConfig(name -> true, null, false);

        List<Sheet> sheets = extractor.extractSheets(doc, config);

        assertThat(sheets.getFirst().rows()).hasSize(1);
        assertThat(sheets.getFirst().rows().getFirst().cells()).containsExactly(Cell.of("Value", ""), Cell.EMPTY);
        verify(cell0, never()).getFormula();
    }

    private OdfTable mockTable(String name, int rows, int cols) {
        OdfTable table = mock(OdfTable.class);
        when(table.getTableName()).thenReturn(name);
        when(table.getRowCount()).thenReturn(rows);
        when(table.getColumnCount()).thenReturn(cols);
        return table;
    }

    private void mockRow(OdfTable table, int rowIndex, boolean stubCalcCol, String... values) {
        OdfTableRow row = mock(OdfTableRow.class);
        when(table.getRowByIndex(rowIndex)).thenReturn(row);
        for (int c = 0; c < values.length; c++) {
            if (!stubCalcCol && c == 5) {
                continue;
            }
            OdfTableCell cell = mock(OdfTableCell.class);
            when(row.getCellByIndex(c)).thenReturn(cell);
            when(cell.getDisplayText()).thenReturn(values[c]);
        }
    }
}