package ch.puzzle.pctsmigration.extractor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.junit.jupiter.api.Assertions.assertThrows;

import ch.puzzle.pctsmigration.ai.AiResultWrapper;
import ch.puzzle.pctsmigration.exception.MigrationException;
import ch.puzzle.pctsmigration.ods.OdsParseConfig;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatusCode;

class ExtractionPipelineTest {

    private DummyPipeline pipeline;

    @BeforeEach
    void setUp() {
        pipeline = new DummyPipeline();
    }

    @Test
    @DisplayName("extractAbbreviation should extract and uppercase the prefix before the underscore")
    void extractAbbreviation_withValidFilenameUnderscore_returnsUppercasePrefix() {
        String result = pipeline.extractAbbreviation("aw_zertifikate.ods");
        assertThat(result).isEqualTo("AW");

        String resultMultipleUnderscores = pipeline.extractAbbreviation("xy_some_other_file.ods");
        assertThat(resultMultipleUnderscores).isEqualTo("XY");
    }

    @Test
    @DisplayName("extractAbbreviation should extract and uppercase the prefix before the dot")
    void extractAbbreviation_withValidFilenameDot_returnsUppercasePrefix() {
        String result = pipeline.extractAbbreviation("aw.ods");
        assertThat(result).isEqualTo("AW");
    }

    @Test
    @DisplayName("extractAbbreviation should throw MigrationException if no underscore or dot is present")
    void extractAbbreviation_withInvalidFilename_throwsException() {
        String filename = "invalidfilename";

        MigrationException exception = assertThrows(MigrationException.class,
                                                    () -> pipeline.extractAbbreviation(filename));

        assertThat(exception.getError().status()).isEqualTo(HttpStatusCode.valueOf(400));
        assertThat(exception.getError().message())
                .isEqualTo("Invalid filename: can not extract abbreviation " + filename);
    }

    @Test
    @DisplayName("additionalValidations should not throw any exceptions by default")
    void additionalValidations_doesNotThrowException() {
        DummyWrapper wrapper = new DummyWrapper(List.of("item1"));

        assertThatCode(() -> pipeline.additionalValidations(wrapper)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("merge should combine items from all wrappers in order")
    void merge_withMultipleWrappers_combinesAllItemsInOrder() {
        DummyWrapper first = new DummyWrapper(List.of("a", "b"));
        DummyWrapper second = new DummyWrapper(List.of("c"));

        DummyWrapper merged = pipeline.merge(List.of(first, second));

        assertThat(merged.items()).containsExactly("a", "b", "c");
    }

    @Test
    @DisplayName("merge should return an empty wrapper when given an empty list")
    void merge_withEmptyList_returnsEmptyWrapper() {
        DummyWrapper merged = pipeline.merge(List.of());

        assertThat(merged.items()).isEmpty();
    }

    @Test
    @DisplayName("deduplicate should remove duplicate items while preserving order")
    void deduplicate_withDuplicates_removesDuplicatesPreservingOrder() {
        List<Object> input = List.of("a", "b", "a", "c", "b");

        List<Object> result = pipeline.deduplicate(input);

        assertThat(result).containsExactly("a", "b", "c");
    }

    private record DummyWrapper(List<Object> items) implements AiResultWrapper<Object> {
    }

    private static class DummyPipeline extends ExtractionPipeline<Object, Object, DummyWrapper, Object> {

        @Override
        protected DummyWrapper createWrapper(List<Object> items) {
            return new DummyWrapper(items);
        }

        @Override
        public Object fetchContext() {
            return null;
        }

        @Override
        public String systemPrompt(Object context) {
            return "";
        }

        @Override
        public OdsParseConfig odsSheetParseConfig() {
            return null;
        }

        @Override
        public Class<DummyWrapper> entityClass() {
            return DummyWrapper.class;
        }

        @Override
        public List<Object> mapToDto(String filename, DummyWrapper wrapper) {
            return List.of();
        }

        @Override
        public void create(List<Object> dtos) {
        }
    }
}