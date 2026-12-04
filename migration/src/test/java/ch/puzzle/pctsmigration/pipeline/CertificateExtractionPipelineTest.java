package ch.puzzle.pctsmigration.pipeline;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ch.puzzle.pctsmigration.api.CertificateService;
import ch.puzzle.pctsmigration.api.CertificateTypeService;
import ch.puzzle.pctsmigration.api.MemberService;
import ch.puzzle.pctsmigration.certificate.CertificateAiResultDto;
import ch.puzzle.pctsmigration.certificate.CertificateContextModel;
import ch.puzzle.pctsmigration.certificate.CertificateExtractionPipeline;
import ch.puzzle.pctsmigration.certificate.CertificateWrapper;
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
import org.openapitools.client.model.CertificateInputDto;
import org.openapitools.client.model.CertificateTypeDto;

@ExtendWith(MockitoExtension.class)
class CertificateExtractionPipelineTest {

    @Mock
    private CertificateTypeService certificateTypeService;

    @Mock
    private MemberService memberService;

    @Mock
    private CertificateService certificateService;

    @Mock
    private MatchingService matchingService;

    @InjectMocks
    private CertificateExtractionPipeline pipeline;

    @Test
    @DisplayName("fetchContext should return the current date")
    void fetchContext_returnsCurrentDate() {
        CertificateContextModel context = pipeline.fetchContext();

        assertThat(context.currentDate()).isEqualTo(LocalDate.now());
    }

    @Test
    @DisplayName("systemPrompt should include the date from the context")
    void systemPrompt_includesDateFromContext() {
        LocalDate date = LocalDate.of(2026, 5, 10);
        CertificateContextModel context = new CertificateContextModel(date);

        String prompt = pipeline.systemPrompt(context);

        assertThat(prompt).contains("Current date: 2026-05-10");
    }

    @Test
    @DisplayName("odsSheetParseConfig should match correct sheet names and configurations")
    void odsSheetParseConfig_configuresSheetNamesCorrectly() {
        OdsParseConfig config = pipeline.odsSheetParseConfig();

        assertThat(config.tableNameConvention().test("Zertifikat")).isTrue();
        assertThat(config.tableNameConvention().test("Zertifikate")).isTrue();
        assertThat(config.tableNameConvention().test("InvalidSheet")).isFalse();

        assertThat(config.startMarker()).isNull();
        assertThat(config.shouldCutOffCalcColumn()).isFalse();
        assertThat(config.isSplittingEnabled()).isFalse();
        assertThat(config.withFormula()).isFalse();
    }

    @Test
    @DisplayName("entityClass should return CertificateWrapper.class")
    void entityClass_returnsCertificateWrapperClass() {
        assertThat(pipeline.entityClass()).isEqualTo(CertificateWrapper.class);
    }

    @Test
    @DisplayName("merge should combine items from multiple CertificateWrappers into one")
    void merge_combinesItemsFromMultipleWrappers() {
        CertificateAiResultDto item1 = mock(CertificateAiResultDto.class);
        CertificateAiResultDto item2 = mock(CertificateAiResultDto.class);

        CertificateWrapper merged = pipeline
                .merge(List.of(new CertificateWrapper(List.of(item1)), new CertificateWrapper(List.of(item2))));

        assertThat(merged.items()).containsExactly(item1, item2);
    }

    @Test
    @DisplayName("mapToDto should extract abbreviation and match closest certificate type")
    void mapToDto_withValidData_mapsToDtoAndFindsClosestCertificateType() {
        String filename = "aw_zertifikate.ods";
        Long expectedMemberId = 42L;

        CertificateAiResultDto aiResult = mock(CertificateAiResultDto.class);
        when(aiResult.name()).thenReturn("Scrum Mstr");
        when(aiResult.comment()).thenReturn("Sehr gut");
        when(aiResult.completedAt()).thenReturn(LocalDate.of(2025, 1, 15));

        CertificateWrapper wrapper = new CertificateWrapper(List.of(aiResult));

        CertificateTypeDto wrongType = mock(CertificateTypeDto.class);
        CertificateTypeDto correctClosestType = mock(CertificateTypeDto.class);
        when(correctClosestType.getId()).thenReturn(12L);

        when(memberService.getMemberIdBy("AW")).thenReturn(expectedMemberId);
        when(certificateTypeService.getCertificateTypes()).thenReturn(List.of(wrongType, correctClosestType));
        when(matchingService.match(anyList(), eq("Scrum Mstr"), any())).thenReturn(correctClosestType);

        List<CertificateInputDto> result = pipeline.mapToDto(filename, wrapper);

        assertThat(result).hasSize(1);
        CertificateInputDto dto = result.getFirst();

        assertThat(dto.getMemberId()).isEqualTo(expectedMemberId);
        assertThat(dto.getValidUntil()).isNull();
        assertThat(dto.getComment()).isEqualTo("Sehr gut");
        assertThat(dto.getCompletedAt()).isEqualTo(LocalDate.of(2025, 1, 15));
        assertThat(dto.getCertificateTypeId()).isEqualTo(12L);

        verify(memberService).getMemberIdBy("AW");
        verify(certificateTypeService, times(1)).getCertificateTypes();
    }

    @Test
    @DisplayName("create should delegate creation to the CertificateService")
    void create_delegatesToCertificateService() {
        List<CertificateInputDto> dtos = List.of(new CertificateInputDto());

        pipeline.create(dtos);

        verify(certificateService, times(1)).create(eq(dtos));
    }

    @Test
    @DisplayName("deduplicate should filter out entries with the same certificateTypeId")
    void deduplicate_filterOutAnyEntryThatHaveTheSameTypeId() {
        CertificateInputDto dto1 = createDto(1L);
        CertificateInputDto dto2 = createDto(1L);
        CertificateInputDto dto3 = createDto(2L);

        List<CertificateInputDto> result = pipeline.deduplicate(List.of(dto1, dto2, dto3));

        assertThat(result).containsExactly(dto1, dto3);
    }

    private CertificateInputDto createDto(Long certificateId) {
        CertificateInputDto dto = new CertificateInputDto();
        dto.setCertificateTypeId(certificateId);
        return dto;
    }
}