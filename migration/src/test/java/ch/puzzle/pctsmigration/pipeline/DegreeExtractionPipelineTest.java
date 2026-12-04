package ch.puzzle.pctsmigration.pipeline;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ch.puzzle.pctsmigration.api.DegreeService;
import ch.puzzle.pctsmigration.api.DegreeTypeService;
import ch.puzzle.pctsmigration.api.MemberService;
import ch.puzzle.pctsmigration.degree.DegreeAiResultDto;
import ch.puzzle.pctsmigration.degree.DegreeContextModel;
import ch.puzzle.pctsmigration.degree.DegreeExtractionPipeline;
import ch.puzzle.pctsmigration.degree.DegreeWrapper;
import ch.puzzle.pctsmigration.ods.OdsParseConfig;
import ch.puzzle.pctsmigration.service.MatchingService;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.openapitools.client.model.DegreeInputDto;
import org.openapitools.client.model.DegreeTypeDto;

@ExtendWith(MockitoExtension.class)
class DegreeExtractionPipelineTest {

    @Mock
    private DegreeService degreeService;

    @Mock
    private DegreeTypeService degreeTypeService;

    @Mock
    private MemberService memberService;

    @Mock
    private MatchingService matchingService;

    @InjectMocks
    private DegreeExtractionPipeline degreeExtractionPipeline;

    @Test
    @DisplayName("fetchContext should return the current date")
    void fetchContext_returnsCurrentDate() {
        DegreeContextModel context = degreeExtractionPipeline.fetchContext();

        assertThat(context.currentDate()).isEqualTo(LocalDate.now());
    }

    @Test
    @DisplayName("systemPrompt should include the date from the context")
    void systemPrompt_includesDateFromContext() {
        LocalDate date = LocalDate.of(2026, 8, 15);
        DegreeContextModel context = new DegreeContextModel(date);

        String prompt = degreeExtractionPipeline.systemPrompt(context);

        assertThat(prompt).contains("Current date: 2026-08-15");
    }

    @Test
    @DisplayName("odsSheetParseConfig should match correct sheet names and configurations")
    void odsSheetParseConfig_configuresSheetNamesCorrectly() {
        OdsParseConfig config = degreeExtractionPipeline.odsSheetParseConfig();

        assertThat(config.tableNameConvention().test("T3 Architect")).isTrue();
        assertThat(config.tableNameConvention().test("M2 Scrum Master")).isTrue();
        assertThat(config.tableNameConvention().test("Master")).isFalse();
        assertThat(config.tableNameConvention().test("Zertifikate")).isFalse();
        assertThat(config.tableNameConvention().test("Berufserfahrungen")).isFalse();
        assertThat(config.tableNameConvention().test("T3 smth (alt)")).isFalse();
        assertThat(config.tableNameConvention().test("M2 alter Project Manager")).isTrue();

        assertThat(config.startMarker()).isEqualTo("Ausbildung");
        assertThat(config.shouldCutOffCalcColumn()).isTrue();
        assertThat(config.isSplittingEnabled()).isFalse();
        assertThat(config.withFormula()).isFalse();
    }

    @Test
    @DisplayName("entityClass should return DegreeWrapper.class")
    void entityClass_returnsDegreeWrapperClass() {
        assertThat(degreeExtractionPipeline.entityClass()).isEqualTo(DegreeWrapper.class);
    }

    @Test
    @DisplayName("merge should combine items from multiple DegreeWrappers into one")
    void merge_combinesItemsFromMultipleWrappers() {
        DegreeAiResultDto item1 = mock(DegreeAiResultDto.class);
        DegreeAiResultDto item2 = mock(DegreeAiResultDto.class);

        DegreeWrapper merged = degreeExtractionPipeline
                .merge(List.of(new DegreeWrapper(List.of(item1)), new DegreeWrapper(List.of(item2))));

        assertThat(merged.items()).containsExactly(item1, item2);
    }

    @Test
    @DisplayName("mapToDto should extract abbreviation and map all fields with matched degree type")
    void mapToDto_withValidData_mapsToDtoAndFindsClosestType() {
        String filename = "aw_degree.ods";
        Long expectedMemberId = 42L;

        DegreeAiResultDto aiResult = mock(DegreeAiResultDto.class);
        when(aiResult.name()).thenReturn("Lehr");
        when(aiResult.comment()).thenReturn("Guter Schnitt");

        DegreeWrapper wrapper = new DegreeWrapper(List.of(aiResult));

        DegreeTypeDto wrongType = mock(DegreeTypeDto.class);
        DegreeTypeDto correctClosestType = mock(DegreeTypeDto.class);
        when(correctClosestType.getId()).thenReturn(15L);
        when(correctClosestType.getName()).thenReturn("Lehre");

        when(memberService.getMemberIdBy("AW")).thenReturn(expectedMemberId);
        when(degreeTypeService.getDegreeTypes()).thenReturn(List.of(wrongType, correctClosestType));
        when(matchingService.match(anyList(), eq("Lehr"), any())).thenReturn(correctClosestType);

        List<DegreeInputDto> result = degreeExtractionPipeline.mapToDto(filename, wrapper);

        assertThat(result).hasSize(1);
        DegreeInputDto dto = result.getFirst();

        assertThat(dto.getMemberId()).isEqualTo(expectedMemberId);
        assertThat(dto.getTypeId()).isEqualTo(15L);
        assertThat(dto.getName()).isEqualTo("Lehre");
        assertThat(dto.getComment()).isEqualTo("Guter Schnitt");
        assertThat(dto.getCompleted()).isTrue();
        assertThat(dto.getStartDate()).isEqualTo(LocalDate.of(1970, 1, 1));

        verify(memberService).getMemberIdBy("AW");
        verify(degreeTypeService).getDegreeTypes();
    }

    @Test
    @DisplayName("create should delegate creation to the DegreeService")
    void create_delegatesToDegreeService() {
        List<DegreeInputDto> dtos = List.of(new DegreeInputDto());

        degreeExtractionPipeline.create(dtos);

        verify(degreeService, times(1)).create(eq(dtos));
    }

    @Test
    @DisplayName("deduplicate should filter out entries that are exactly the same")
    void deduplicate_filterOutEntriesThatAreExactlyTheSame() {
        DegreeInputDto dto1 = createDto(1L,
                                        "Duplicate",
                                        "Institution",
                                        true,
                                        1L,
                                        LocalDate.of(2025, 1, 1),
                                        LocalDate.of(2025, 1, 1),
                                        "Comment");
        DegreeInputDto dto2 = createDto(1L,
                                        "Duplicate",
                                        "Institution",
                                        true,
                                        1L,
                                        LocalDate.of(2025, 1, 1),
                                        LocalDate.of(2025, 1, 1),
                                        "Comment");
        DegreeInputDto dto3 = createDto(1L,
                                        "Name",
                                        "Institution",
                                        true,
                                        1L,
                                        LocalDate.of(2025, 1, 1),
                                        LocalDate.of(2025, 1, 1),
                                        "Comment");

        List<DegreeInputDto> result = degreeExtractionPipeline.deduplicate(List.of(dto1, dto2, dto3));

        assertThat(result).containsExactly(dto1, dto3);
    }

    private DegreeInputDto createDto(Long memberId, String name, String institution, Boolean completed, Long typeId,
                                     LocalDate startDate, LocalDate endDate, String comment) {
        var dto = new DegreeInputDto();
        dto.setMemberId(memberId);
        dto.setName(name);
        dto.setInstitution(institution);
        dto.setCompleted(completed);
        dto.setTypeId(typeId);
        dto.setStartDate(startDate);
        dto.setEndDate(endDate);
        dto.setComment(comment);
        return dto;
    }
}