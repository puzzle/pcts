package ch.puzzle.pctsmigration.pipeline;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ch.puzzle.pctsmigration.api.ExperienceService;
import ch.puzzle.pctsmigration.api.ExperienceTypeService;
import ch.puzzle.pctsmigration.api.MemberService;
import ch.puzzle.pctsmigration.exception.MigrationException;
import ch.puzzle.pctsmigration.experience.ExperienceAiResultDto;
import ch.puzzle.pctsmigration.experience.ExperienceContextModel;
import ch.puzzle.pctsmigration.experience.ExperienceExtractionPipeline;
import ch.puzzle.pctsmigration.experience.ExperienceType;
import ch.puzzle.pctsmigration.experience.ExperienceWrapper;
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
import org.openapitools.client.model.ExperienceInputDto;
import org.openapitools.client.model.ExperienceTypeDto;
import org.springframework.http.HttpStatusCode;

@ExtendWith(MockitoExtension.class)
class ExperienceExtractionPipelineTest {

    @Mock
    private ExperienceService experienceService;

    @Mock
    private ExperienceTypeService experienceTypeService;

    @Mock
    private MemberService memberService;

    @Mock
    private MatchingService matchingService;

    @InjectMocks
    private ExperienceExtractionPipeline pipeline;

    @Test
    @DisplayName("fetchContext should return the current date")
    void fetchContext_returnsCurrentDate() {
        ExperienceContextModel context = pipeline.fetchContext();

        assertThat(context.currentDate()).isEqualTo(LocalDate.now());
    }

    @Test
    @DisplayName("systemPrompt should include the date from the context")
    void systemPrompt_includesDateFromContext() {
        ExperienceContextModel context = new ExperienceContextModel(LocalDate.of(2026, 5, 10));

        String prompt = pipeline.systemPrompt(context);

        assertThat(prompt).contains("Current date: 2026-05-10");
    }

    @Test
    @DisplayName("odsSheetParseConfig should match Berufserfahrung with Praktika split marker and formulas enabled")
    void odsSheetParseConfig_configuresSheetNamesAndSplittingCorrectly() {
        OdsParseConfig config = pipeline.odsSheetParseConfig();

        assertThat(config.tableNameConvention().test("Berufserfahrung")).isTrue();
        assertThat(config.tableNameConvention().test("Berufserfahrungen")).isFalse();
        assertThat(config.tableNameConvention().test("Zertifikate")).isFalse();

        assertThat(config.startMarker()).isNull();
        assertThat(config.shouldCutOffCalcColumn()).isFalse();
        assertThat(config.withFormula()).isTrue();
        assertThat(config.isSplittingEnabled()).isTrue();
        assertThat(config.splitMarkersFor("Berufserfahrung")).containsExactly("Praktika");
    }

    @Test
    @DisplayName("entityClass should return ExperienceWrapper.class")
    void entityClass_returnsExperienceWrapperClass() {
        assertThat(pipeline.entityClass()).isEqualTo(ExperienceWrapper.class);
    }

    @Test
    @DisplayName("merge should combine items from multiple ExperienceWrappers into one")
    void merge_combinesItemsFromMultipleWrappers() {
        ExperienceAiResultDto item1 = experience("Dev",
                                                 ExperienceType.WORK_EXPERIENCE,
                                                 "ACME",
                                                 100,
                                                 "",
                                                 LocalDate.of(2020, 1, 1),
                                                 LocalDate.of(2020, 12, 31));
        ExperienceAiResultDto item2 = experience("Intern",
                                                 ExperienceType.INTERNSHIP,
                                                 "Beta",
                                                 80,
                                                 "",
                                                 LocalDate.of(2019, 1, 1),
                                                 LocalDate.of(2019, 6, 30));

        ExperienceWrapper merged = pipeline
                .merge(List.of(new ExperienceWrapper(List.of(item1)), new ExperienceWrapper(List.of(item2))));

        assertThat(merged.items()).containsExactly(item1, item2);
    }

    @Test
    @DisplayName("mapToDto should map all fields and sort entries by startDate")
    void mapToDto_mapsAllFieldsAndSortsByStartDate() {
        mockMemberAndType("AW", 42L, 7L);

        ExperienceAiResultDto later = experience("Senior Dev",
                                                 ExperienceType.WORK_EXPERIENCE,
                                                 "Other Corp",
                                                 80,
                                                 "Team Lead",
                                                 LocalDate.of(2022, 1, 1),
                                                 LocalDate.of(2023, 12, 31));
        ExperienceAiResultDto earlier = experience("Junior Dev",
                                                   ExperienceType.WORK_EXPERIENCE,
                                                   "ACME",
                                                   100,
                                                   "Start",
                                                   LocalDate.of(2020, 1, 1),
                                                   LocalDate.of(2021, 12, 31));

        List<ExperienceInputDto> result = pipeline
                .mapToDto("aw_berufserfahrung.ods", new ExperienceWrapper(List.of(later, earlier)));

        assertThat(result).hasSize(2);

        ExperienceInputDto first = result.get(0);
        assertThat(first.getMemberId()).isEqualTo(42L);
        assertThat(first.getName()).isEqualTo("Junior Dev");
        assertThat(first.getEmployer()).isEqualTo("ACME");
        assertThat(first.getPercent()).isEqualTo(100);
        assertThat(first.getExperienceTypeId()).isEqualTo(7L);
        assertThat(first.getComment()).isEqualTo("Start");
        assertThat(first.getStartDate()).isEqualTo(LocalDate.of(2020, 1, 1));
        assertThat(first.getEndDate()).isEqualTo(LocalDate.of(2021, 12, 31));

        ExperienceInputDto second = result.get(1);
        assertThat(second.getName()).isEqualTo("Senior Dev");
        assertThat(second.getEndDate()).isEqualTo(LocalDate.of(2023, 12, 31));

        verify(memberService, times(1)).getMemberIdBy("AW");
    }

    @Test
    @DisplayName("mapToDto should merge consecutive experiences with identical attributes")
    void mapToDto_mergesConsecutiveIdenticalExperiences() {
        mockMemberAndType("AW", 42L, 7L);

        ExperienceAiResultDto part1 = experience("Dev",
                                                 ExperienceType.WORK_EXPERIENCE,
                                                 "ACME",
                                                 100,
                                                 "Java",
                                                 LocalDate.of(2023, 1, 1),
                                                 LocalDate.of(2023, 12, 31));
        ExperienceAiResultDto part2 = experience("Dev",
                                                 ExperienceType.WORK_EXPERIENCE,
                                                 "ACME",
                                                 100,
                                                 "Java",
                                                 LocalDate.of(2024, 1, 1),
                                                 LocalDate.of(2024, 2, 29));
        ExperienceAiResultDto part3 = experience("Dev",
                                                 ExperienceType.WORK_EXPERIENCE,
                                                 "ACME",
                                                 100,
                                                 "Java",
                                                 LocalDate.of(2024, 3, 1),
                                                 LocalDate.of(2024, 6, 30));

        // Unsorted input to verify sorting happens before merging
        List<ExperienceInputDto> result = pipeline
                .mapToDto("aw_exp.ods", new ExperienceWrapper(List.of(part3, part1, part2)));

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().getStartDate()).isEqualTo(LocalDate.of(2023, 1, 1));
        assertThat(result.getFirst().getEndDate()).isEqualTo(LocalDate.of(2024, 6, 30));
    }

    @Test
    @DisplayName("mapToDto should not merge when there is a date gap or any attribute differs")
    void mapToDto_doesNotMergeOnGapOrDifferentAttributes() {
        mockMemberAndType("AW", 42L, 7L);

        ExperienceAiResultDto base = experience("Dev",
                                                ExperienceType.WORK_EXPERIENCE,
                                                "ACME",
                                                100,
                                                "",
                                                LocalDate.of(2022, 1, 1),
                                                LocalDate.of(2022, 6, 30));
        ExperienceAiResultDto differentPercent = experience("Dev",
                                                            ExperienceType.WORK_EXPERIENCE,
                                                            "ACME",
                                                            80,
                                                            "",
                                                            LocalDate.of(2022, 7, 1),
                                                            LocalDate.of(2022, 12, 31));
        ExperienceAiResultDto withGap = experience("Dev",
                                                   ExperienceType.WORK_EXPERIENCE,
                                                   "ACME",
                                                   80,
                                                   "",
                                                   LocalDate.of(2023, 2, 1),
                                                   LocalDate.of(2023, 6, 30));

        List<ExperienceInputDto> result = pipeline
                .mapToDto("aw_exp.ods", new ExperienceWrapper(List.of(base, differentPercent, withGap)));

        assertThat(result).hasSize(3);
    }

    @Test
    @DisplayName("mapToDto should set endDate to null only for the latest experience when employer contains puzzle")
    void mapToDto_setsEndDateToNullForLatestPuzzleExperience() {
        mockMemberAndType("AW", 42L, 7L);

        ExperienceAiResultDto earlierPuzzle = experience("Intern",
                                                         ExperienceType.INTERNSHIP,
                                                         "Puzzle ITC",
                                                         100,
                                                         "",
                                                         LocalDate.of(2020, 1, 1),
                                                         LocalDate.of(2020, 6, 30));
        ExperienceAiResultDto latestPuzzle = experience("Software Engineer",
                                                        ExperienceType.WORK_EXPERIENCE,
                                                        "Puzzle ITC GmbH",
                                                        80,
                                                        "",
                                                        LocalDate.of(2023, 1, 1),
                                                        LocalDate.of(2025, 12, 31));

        List<ExperienceInputDto> result = pipeline
                .mapToDto("aw_exp.ods", new ExperienceWrapper(List.of(earlierPuzzle, latestPuzzle)));

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getEndDate()).isEqualTo(LocalDate.of(2020, 6, 30));
        assertThat(result.get(1).getEndDate()).isNull();
    }

    @Test
    @DisplayName("mapToDto should set endDate to null when latest Puzzle experience was merged from consecutive entries")
    void mapToDto_mergedLatestPuzzleExperience_setsEndDateToNull() {
        mockMemberAndType("AW", 42L, 7L);

        ExperienceAiResultDto part1 = experience("Engineer",
                                                 ExperienceType.WORK_EXPERIENCE,
                                                 "Puzzle ITC",
                                                 100,
                                                 "",
                                                 LocalDate.of(2023, 1, 1),
                                                 LocalDate.of(2023, 12, 31));
        ExperienceAiResultDto part2 = experience("Engineer",
                                                 ExperienceType.WORK_EXPERIENCE,
                                                 "Puzzle ITC",
                                                 100,
                                                 "",
                                                 LocalDate.of(2024, 1, 1),
                                                 LocalDate.of(2024, 12, 31));

        List<ExperienceInputDto> result = pipeline.mapToDto("aw_exp.ods", new ExperienceWrapper(List.of(part1, part2)));

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().getStartDate()).isEqualTo(LocalDate.of(2023, 1, 1));
        assertThat(result.getFirst().getEndDate()).isNull();
    }

    @Test
    @DisplayName("create should delegate creation to the ExperienceService")
    void create_delegatesToExperienceService() {
        List<ExperienceInputDto> dtos = List.of(new ExperienceInputDto());

        pipeline.create(dtos);

        verify(experienceService, times(1)).create(eq(dtos));
    }

    @Test
    @DisplayName("additionalValidations should pass for valid first-of-month startDate and last-of-month or null endDate")
    void additionalValidations_withValidDates_doesNotThrow() {
        ExperienceAiResultDto leapYear = experience("Dev",
                                                    ExperienceType.WORK_EXPERIENCE,
                                                    "ACME",
                                                    100,
                                                    "",
                                                    LocalDate.of(2024, 2, 1),
                                                    LocalDate.of(2024, 2, 29));
        ExperienceAiResultDto nullEnd = experience("Dev",
                                                   ExperienceType.WORK_EXPERIENCE,
                                                   "Puzzle ITC",
                                                   100,
                                                   "",
                                                   LocalDate.of(2025, 1, 1),
                                                   null);

        assertThatCode(() -> pipeline.additionalValidations(new ExperienceWrapper(List.of(leapYear, nullEnd))))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("additionalValidations should throw MigrationException when startDate is not the first day of the month")
    void additionalValidations_withInvalidStartDate_throwsMigrationException() {
        ExperienceAiResultDto invalid = experience("Dev",
                                                   ExperienceType.WORK_EXPERIENCE,
                                                   "ACME",
                                                   100,
                                                   "",
                                                   LocalDate.of(2024, 3, 15),
                                                   LocalDate.of(2024, 3, 31));

        MigrationException exception = assertThrows(MigrationException.class,
                                                    () -> pipeline
                                                            .additionalValidations(new ExperienceWrapper(List
                                                                    .of(invalid))));

        assertThat(exception.getError().status()).isEqualTo(HttpStatusCode.valueOf(400));
        assertThat(exception.getError().message())
                .contains("Start date must be the first day of the month: 2024-03-15");
    }

    @Test
    @DisplayName("additionalValidations should throw MigrationException when endDate is not the last day of the month")
    void additionalValidations_withInvalidEndDate_throwsMigrationException() {
        ExperienceAiResultDto invalid = experience("Dev",
                                                   ExperienceType.WORK_EXPERIENCE,
                                                   "ACME",
                                                   100,
                                                   "",
                                                   LocalDate.of(2024, 2, 1),
                                                   LocalDate.of(2024, 2, 28));

        MigrationException exception = assertThrows(MigrationException.class,
                                                    () -> pipeline
                                                            .additionalValidations(new ExperienceWrapper(List
                                                                    .of(invalid))));

        assertThat(exception.getError().status()).isEqualTo(HttpStatusCode.valueOf(400));
        assertThat(exception.getError().message()).contains("End date must be the last day of the month: 2024-02-28");
    }

    private void mockMemberAndType(String abbreviation, Long memberId, Long typeId) {
        ExperienceTypeDto matchedType = mock(ExperienceTypeDto.class);
        when(matchedType.getId()).thenReturn(typeId);
        when(memberService.getMemberIdBy(abbreviation)).thenReturn(memberId);
        when(experienceTypeService.getExperienceTypes()).thenReturn(List.of(matchedType));
        when(matchingService.match(anyList(), any(), any())).thenReturn(matchedType);
    }

    private ExperienceAiResultDto experience(String name, ExperienceType type, String employer, Integer percent,
                                             String comment, LocalDate startDate, LocalDate endDate) {
        return new ExperienceAiResultDto(name, type, employer, percent, comment, startDate, endDate);
    }
}