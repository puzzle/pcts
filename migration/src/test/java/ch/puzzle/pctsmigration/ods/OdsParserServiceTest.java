package ch.puzzle.pctsmigration.ods;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ch.puzzle.pctsmigration.exception.MigrationException;
import ch.puzzle.pctsmigration.ods.model.Cell;
import ch.puzzle.pctsmigration.ods.model.Row;
import ch.puzzle.pctsmigration.ods.model.Sheet;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.odftoolkit.odfdom.doc.OdfSpreadsheetDocument;
import org.springframework.http.HttpStatus;
import org.springframework.web.multipart.MultipartFile;

@ExtendWith(MockitoExtension.class)
class OdsParserServiceTest {

    @Mock
    private OdsSheetExtractor sheetExtractor;

    @Mock
    private SheetSplitter sheetSplitter;

    @Mock
    private MarkdownSheetFormatter markdownFormatter;

    @InjectMocks
    private OdsParserService odsParserService;

    @Test
    @DisplayName("throws MigrationException when file is null or empty")
    void parseToPromptText_nullOrEmptyFile_throwsMigrationException() {
        OdsParseConfig config = new OdsParseConfig(name -> true, null, false);

        MigrationException nullEx = assertThrows(MigrationException.class,
                                                 () -> odsParserService.parseToPromptText(null, config));
        assertThat(nullEx.getError().status()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(nullEx.getError().message()).isEqualTo("Uploaded file is empty");

        MultipartFile emptyFile = mock(MultipartFile.class);
        when(emptyFile.isEmpty()).thenReturn(true);

        MigrationException emptyEx = assertThrows(MigrationException.class,
                                                  () -> odsParserService.parseToPromptText(emptyFile, config));
        assertThat(emptyEx.getError().status()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(emptyEx.getError().message()).isEqualTo("Uploaded file is empty");
    }

    @Test
    @DisplayName("wraps IOException into MigrationException")
    void parseToPromptText_ioException_throwsMigrationException() throws IOException {
        MultipartFile file = mock(MultipartFile.class);
        when(file.isEmpty()).thenReturn(false);
        when(file.getInputStream()).thenThrow(new IOException("Stream error"));
        OdsParseConfig config = new OdsParseConfig(name -> true, null, false);

        MigrationException ex = assertThrows(MigrationException.class,
                                             () -> odsParserService.parseToPromptText(file, config));

        assertThat(ex.getError().status()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(ex.getError().message()).contains("Failed to parse ODS file: Stream error");
    }

    @Test
    @DisplayName("without splitting, trims trailing empty columns and formats into single segment")
    void parseToPromptText_splittingDisabled_trimsAndFormatsWithoutSplitter() throws Exception {
        MultipartFile file = mockValidFile();
        OdfSpreadsheetDocument doc = mock(OdfSpreadsheetDocument.class);
        OdsParseConfig config = new OdsParseConfig(name -> true, null, false);

        Sheet rawSheet = new Sheet("Zertifikat", List.of(new Row(List.of(Cell.of("Data", ""), Cell.EMPTY))));
        Sheet trimmedSheet = rawSheet.trimTrailingEmptyColumns();

        when(sheetExtractor.extractSheets(doc, config)).thenReturn(List.of(rawSheet));
        when(markdownFormatter.format(List.of(trimmedSheet))).thenReturn("## Sheet: Zertifikat");

        try (MockedStatic<OdfSpreadsheetDocument> mockedStatic = mockStatic(OdfSpreadsheetDocument.class)) {
            mockedStatic.when(() -> OdfSpreadsheetDocument.loadDocument(any(InputStream.class))).thenReturn(doc);

            List<String> result = odsParserService.parseToPromptText(file, config);

            assertThat(result).containsExactly("## Sheet: Zertifikat");
            verify(sheetSplitter, never()).split(any());
        }
    }

    @Test
    @DisplayName("with splitting enabled, delegates to SheetSplitter and formats each part")
    void parseToPromptText_splittingEnabled_splitsTrimsAndFormatsEachPart() throws Exception {
        MultipartFile file = mockValidFile();
        OdfSpreadsheetDocument doc = mock(OdfSpreadsheetDocument.class);
        OdsParseConfig config = new OdsParseConfig(name -> true,
                                                   null,
                                                   Map.of("Berufserfahrung", List.of("Praktika")),
                                                   false,
                                                   true);

        Sheet extracted = new Sheet("Berufserfahrung", List.of(new Row(List.of(Cell.of("Job", ""), Cell.EMPTY))));
        Sheet part1 = new Sheet("Berufserfahrung", List.of(new Row(List.of(Cell.of("Job", ""), Cell.EMPTY))));
        Sheet part2 = new Sheet("Berufserfahrung", List.of(new Row(List.of(Cell.of("Praktika", ""), Cell.EMPTY))));

        when(sheetExtractor.extractSheets(doc, config)).thenReturn(List.of(extracted));
        when(sheetSplitter.split(Map.of(extracted, List.of("Praktika"))))
                .thenReturn(List.of(List.of(part1), List.of(part2)));
        when(markdownFormatter.format(List.of(part1.trimTrailingEmptyColumns()))).thenReturn("Part 1");
        when(markdownFormatter.format(List.of(part2.trimTrailingEmptyColumns()))).thenReturn("Part 2");

        try (MockedStatic<OdfSpreadsheetDocument> mockedStatic = mockStatic(OdfSpreadsheetDocument.class)) {
            mockedStatic.when(() -> OdfSpreadsheetDocument.loadDocument(any(InputStream.class))).thenReturn(doc);

            List<String> result = odsParserService.parseToPromptText(file, config);

            assertThat(result).containsExactly("Part 1", "Part 2");
        }
    }

    private MultipartFile mockValidFile() throws IOException {
        MultipartFile file = mock(MultipartFile.class);
        when(file.isEmpty()).thenReturn(false);
        when(file.getInputStream()).thenReturn(new ByteArrayInputStream(new byte[0]));
        return file;
    }
}