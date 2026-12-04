package ch.puzzle.pctsmigration.extractor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ch.puzzle.pctsmigration.ai.AiResultWrapper;
import ch.puzzle.pctsmigration.ai.AiService;
import ch.puzzle.pctsmigration.exception.MigrationException;
import ch.puzzle.pctsmigration.ods.OdsParseConfig;
import ch.puzzle.pctsmigration.ods.OdsParserService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatusCode;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

@ExtendWith(MockitoExtension.class)
class ExtractorServiceTest {

    private static final String MARKDOWN_1 = "## Sheet: Test 1\n| Data |";
    private static final String MARKDOWN_2 = "## Sheet: Test 2\n| Data |";
    private static final DummyWrapper AI_RESULT_1 = new DummyWrapper(List.of("Valid Data 1"));
    private static final DummyWrapper AI_RESULT_2 = new DummyWrapper(List.of("Valid Data 2"));
    private static final DummyWrapper MERGED_RESULT = new DummyWrapper(List.of("Valid Data 1", "Valid Data 2"));
    private static final DummyDto EXPECTED_DTO = new DummyDto("Mapped DTO");

    @Mock
    private OdsParserService odsParserService;

    @Mock
    private AiService aiService;

    @Mock
    private Validator validator;

    @Mock
    private ExtractionPipeline<String, String, DummyWrapper, DummyDto> pipeline;

    @InjectMocks
    private ExtractorService extractorService;

    private MockMultipartFile sampleFile;

    @BeforeEach
    void setUp() {
        sampleFile = new MockMultipartFile("file",
                                           "test.ods",
                                           "application/vnd.oasis.opendocument.spreadsheet",
                                           "dummy content".getBytes());
    }

    @Test
    @DisplayName("extract should run the full pipeline and return deduplicated DTOs")
    void extract_whenValid_returnsMappedAndDeduplicatedDtos() {
        mockPipelineExtraction(sampleFile);
        when(validator.validate(AI_RESULT_1)).thenReturn(Collections.emptySet());
        when(pipeline.mapToDto("test.ods", AI_RESULT_1)).thenReturn(List.of(EXPECTED_DTO));
        when(pipeline.deduplicate(List.of(EXPECTED_DTO))).thenReturn(List.of(EXPECTED_DTO));

        List<DummyDto> result = extractorService.extract(sampleFile, pipeline);

        assertThat(result).containsExactly(EXPECTED_DTO);
        verify(pipeline).additionalValidations(AI_RESULT_1);
    }

    @Test
    @DisplayName("extract should extract each markdown chunk and merge all partial results")
    void extract_withMultipleMarkdownChunks_mergesPartialResults() {
        OdsParseConfig config = mock(OdsParseConfig.class);
        when(pipeline.odsSheetParseConfig()).thenReturn(config);
        when(odsParserService.parseToPromptText(sampleFile, config)).thenReturn(List.of(MARKDOWN_1, MARKDOWN_2));
        when(pipeline.fetchContext()).thenReturn("Context");
        when(pipeline.systemPrompt("Context")).thenReturn("System Prompt");
        when(pipeline.entityClass()).thenReturn(DummyWrapper.class);
        when(aiService.extract(MARKDOWN_1, "System Prompt", DummyWrapper.class)).thenReturn(AI_RESULT_1);
        when(aiService.extract(MARKDOWN_2, "System Prompt", DummyWrapper.class)).thenReturn(AI_RESULT_2);
        when(pipeline.merge(List.of(AI_RESULT_1, AI_RESULT_2))).thenReturn(MERGED_RESULT);
        when(validator.validate(MERGED_RESULT)).thenReturn(Collections.emptySet());
        when(pipeline.mapToDto("test.ods", MERGED_RESULT)).thenReturn(List.of(EXPECTED_DTO));
        when(pipeline.deduplicate(List.of(EXPECTED_DTO))).thenReturn(List.of(EXPECTED_DTO));

        List<DummyDto> result = extractorService.extract(sampleFile, pipeline);

        assertThat(result).containsExactly(EXPECTED_DTO);
        verify(pipeline).merge(List.of(AI_RESULT_1, AI_RESULT_2));
        verify(pipeline).additionalValidations(MERGED_RESULT);
    }

    @Test
    @DisplayName("extract should throw MigrationException when Jakarta validation fails")
    void extract_whenJakartaValidationFails_throwsMigrationException() {
        mockPipelineExtraction(sampleFile);

        @SuppressWarnings("unchecked")
        ConstraintViolation<DummyWrapper> violation = mock(ConstraintViolation.class);
        when(validator.validate(AI_RESULT_1)).thenReturn(Set.of(violation));

        MigrationException exception = assertThrows(MigrationException.class,
                                                    () -> extractorService.extract(sampleFile, pipeline));

        assertThat(exception.getError().status()).isEqualTo(HttpStatusCode.valueOf(400));
        verify(pipeline, never()).additionalValidations(any());
        verify(pipeline, never()).mapToDto(any(), any());
    }

    @Test
    @DisplayName("extract should throw MigrationException when filename is blank")
    void extract_whenFilenameIsBlank_throwsMigrationException() {
        MultipartFile invalidFile = new MockMultipartFile("file",
                                                          " ",
                                                          "application/vnd.oasis.opendocument.spreadsheet",
                                                          "dummy content".getBytes());

        mockPipelineExtraction(invalidFile);
        when(validator.validate(AI_RESULT_1)).thenReturn(Collections.emptySet());

        MigrationException exception = assertThrows(MigrationException.class,
                                                    () -> extractorService.extract(invalidFile, pipeline));

        assertThat(exception.getError().status()).isEqualTo(HttpStatusCode.valueOf(400));
        assertThat(exception.getError().message()).isEqualTo("File name is empty");
    }

    private void mockPipelineExtraction(MultipartFile file) {
        OdsParseConfig config = mock(OdsParseConfig.class);
        when(pipeline.odsSheetParseConfig()).thenReturn(config);
        when(odsParserService.parseToPromptText(eq(file), eq(config))).thenReturn(List.of(MARKDOWN_1));
        when(pipeline.fetchContext()).thenReturn("Context");
        when(pipeline.systemPrompt("Context")).thenReturn("System Prompt");
        when(pipeline.entityClass()).thenReturn(DummyWrapper.class);
        when(aiService.extract(MARKDOWN_1, "System Prompt", DummyWrapper.class)).thenReturn(AI_RESULT_1);
        when(pipeline.merge(List.of(AI_RESULT_1))).thenReturn(AI_RESULT_1);
    }

    record DummyWrapper(List<String> items) implements AiResultWrapper<String> {
    }

    record DummyDto(String value) {
    }
}