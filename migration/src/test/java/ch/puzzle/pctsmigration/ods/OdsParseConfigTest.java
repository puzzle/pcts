package ch.puzzle.pctsmigration.ods;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class OdsParseConfigTest {

    @Test
    @DisplayName("constructor throws NullPointerException when tableNameConvention is null")
    void constructor_nullPredicate_throwsNpe() {
        assertThatThrownBy(() -> new OdsParseConfig(null, null, false))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("tableNameConvention must not be null");
    }

    @Test
    @DisplayName("3-arg constructor disables splitting and formulas")
    void threeArgConstructor_defaultsToNoSplittingAndNoFormulas() {
        OdsParseConfig config = new OdsParseConfig(name -> true, "START", true);

        assertThat(config.isSplittingEnabled()).isFalse();
        assertThat(config.withFormula()).isFalse();
        assertThat(config.shouldCutOffCalcColumn()).isTrue();
        assertThat(config.splitMarkersFor("Sheet1")).isEmpty();
    }

    @Test
    @DisplayName("constructor sanitizes null/blank sheet names and markers")
    void constructor_sanitizesSplitMarkers() {
        Map<String, List<String>> raw = new HashMap<>();
        raw.put("Berufserfahrung", Arrays.asList("Praktika", null, "  ", "Nebenjobs"));
        raw.put("EmptyMarkers", Arrays.asList(null, " "));
        raw.put("NullValue", null);
        raw.put("  ", List.of("Ignored"));
        raw.put(null, List.of("Ignored"));

        OdsParseConfig config = new OdsParseConfig(name -> true, null, raw, false, true);

        assertThat(config.isSplittingEnabled()).isTrue();
        assertThat(config.splitMarkersFor("Berufserfahrung")).containsExactly("Praktika", "Nebenjobs");
        assertThat(config.splitMarkersFor("EmptyMarkers")).isEmpty();
        assertThat(config.splitMarkersFor("NullValue")).isEmpty();
        assertThat(config.splitMarkersFor("Unknown")).isEmpty();
        assertThat(config.splitMarkersFor(null)).isEmpty();
    }

    @Test
    @DisplayName("isSplittingEnabled is false when all markers are sanitized away")
    void isSplittingEnabled_allBlankMarkers_returnsFalse() {
        OdsParseConfig config = new OdsParseConfig(name -> true,
                                                   null,
                                                   Map.of("Sheet1", List.of(" ", "")),
                                                   false,
                                                   false);

        assertThat(config.isSplittingEnabled()).isFalse();
    }
}