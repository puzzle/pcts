package ch.puzzle.pcts.service.business;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import ch.puzzle.pcts.model.calculation.Calculation;
import ch.puzzle.pcts.model.calculation.CalculationState;
import ch.puzzle.pcts.model.calculation.Relevancy;
import ch.puzzle.pcts.model.calculation.experiencecalculation.ExperienceCalculation;
import ch.puzzle.pcts.model.degree.Degree;
import ch.puzzle.pcts.model.experience.Experience;
import ch.puzzle.pcts.model.experiencetype.ExperienceType;
import ch.puzzle.pcts.model.member.Member;
import ch.puzzle.pcts.service.persistence.ExperienceCalculationPersistenceService;
import ch.puzzle.pcts.service.validation.ExperienceCalculationValidationService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ExperienceCalculationBusinessServiceTest
        extends
            BaseBusinessTest<ExperienceCalculation, ExperienceCalculationPersistenceService, ExperienceCalculationValidationService, ExperienceCalculationBusinessService> {

    private static final Long EXPERIENCE_CALCULATION_ID_1 = 1L;
    private static final Long EXPERIENCE_CALCULATION_ID_2 = 2L;
    private static final Long EXPERIENCE_ID = 1L;
    private static final ZoneId ZURICH_ZONE = ZoneId.of("Europe/Zurich");

    @Mock
    private ExperienceCalculationValidationService validationService;

    @Mock
    private ExperienceCalculationPersistenceService persistenceService;

    @Mock
    private DegreeBusinessService degreeBusinessService;

    @InjectMocks
    private ExperienceCalculationBusinessService businessService;

    @Override
    ExperienceCalculation getModel() {
        return mock(ExperienceCalculation.class);
    }

    @Override
    ExperienceCalculationPersistenceService getPersistenceService() {
        return persistenceService;
    }

    @Override
    ExperienceCalculationValidationService getValidationService() {
        return validationService;
    }

    @Override
    ExperienceCalculationBusinessService getBusinessService() {
        return businessService;
    }

    private static LocalDate today() {
        return LocalDate.now(ZURICH_ZONE);
    }

    static Stream<Arguments> experiencePointsProvider() {
        return Stream
                .of(argumentSet("50% strongly relevant experience without degrees (4.5 years)",
                                Relevancy.STRONGLY,
                                BigDecimal.TEN,
                                50,
                                LocalDate.of(2020, 1, 1),
                                LocalDate.of(2024, 7, 1),
                                BigDecimal.valueOf(24.76),
                                List.of()),
                    argumentSet("100% normal experience without life experience (1 year)",
                                Relevancy.NORMAL,
                                BigDecimal.valueOf(5),
                                100,
                                LocalDate.of(2021, 1, 1),
                                LocalDate.of(2022, 1, 1),
                                BigDecimal.valueOf(5.00),
                                List.of()),
                    argumentSet("25% poorly relevant experience without degrees (0.5 years)",
                                Relevancy.POORLY,
                                BigDecimal.valueOf(2),
                                25,
                                LocalDate.of(2020, 1, 1),
                                LocalDate.of(2020, 7, 1),
                                BigDecimal.valueOf(0.62),
                                List.of()),
                    argumentSet("0% experience counts fully as life experience (4 years)",
                                Relevancy.STRONGLY,
                                BigDecimal.TEN,
                                0,
                                LocalDate.of(2020, 1, 1),
                                LocalDate.of(2024, 1, 1),
                                BigDecimal.valueOf(4.00),
                                List.of()),
                    argumentSet("50% experience partially covered by a degree (1 of 2 years)",
                                Relevancy.STRONGLY,
                                BigDecimal.TEN,
                                50,
                                LocalDate.of(2021, 1, 1),
                                LocalDate.of(2023, 1, 1),
                                BigDecimal.valueOf(10.50),
                                List.of(createDegree(LocalDate.of(2021, 1, 1), LocalDate.of(2022, 1, 1)))),
                    argumentSet("50% experience completely covered by a degree (no life experience)",
                                Relevancy.STRONGLY,
                                BigDecimal.TEN,
                                50,
                                LocalDate.of(2020, 1, 1),
                                LocalDate.of(2024, 7, 1),
                                BigDecimal.valueOf(22.51),
                                List.of(createDegree(LocalDate.of(2019, 1, 1), LocalDate.of(2025, 1, 1)))),
                    argumentSet("50% experience with non-overlapping degree before experience",
                                Relevancy.STRONGLY,
                                BigDecimal.TEN,
                                50,
                                LocalDate.of(2022, 1, 1),
                                LocalDate.of(2023, 1, 1),
                                BigDecimal.valueOf(5.50),
                                List.of(createDegree(LocalDate.of(2018, 1, 1), LocalDate.of(2020, 1, 1)))),
                    argumentSet("50% experience with two overlapping degrees",
                                Relevancy.STRONGLY,
                                BigDecimal.TEN,
                                50,
                                LocalDate.of(2021, 1, 1),
                                LocalDate.of(2023, 1, 1),
                                BigDecimal.valueOf(10.25),
                                List
                                        .of(createDegree(LocalDate.of(2021, 1, 1), LocalDate.of(2022, 1, 1)),
                                            createDegree(LocalDate.of(2021, 7, 2), LocalDate.of(2022, 7, 2)))),
                    argumentSet("110% experience without degrees (no negative life experience)",
                                Relevancy.NORMAL,
                                BigDecimal.valueOf(5),
                                110,
                                LocalDate.of(2021, 1, 1),
                                LocalDate.of(2022, 1, 1),
                                BigDecimal.valueOf(5.50),
                                List.of()),
                    argumentSet("110% experience with zero base points",
                                Relevancy.POORLY,
                                BigDecimal.ZERO,
                                110,
                                LocalDate.of(2021, 1, 1),
                                LocalDate.of(2022, 1, 1),
                                BigDecimal.ZERO,
                                List.of()),
                    argumentSet("110% experience partially covered by a degree",
                                Relevancy.NORMAL,
                                BigDecimal.valueOf(5),
                                110,
                                LocalDate.of(2021, 1, 1),
                                LocalDate.of(2023, 1, 1),
                                BigDecimal.valueOf(11.00),
                                List.of(createDegree(LocalDate.of(2021, 1, 1), LocalDate.of(2022, 1, 1)))),
                    argumentSet("50% experience with nested degrees",
                                Relevancy.STRONGLY,
                                BigDecimal.TEN,
                                50,
                                LocalDate.of(2021, 1, 1),
                                LocalDate.of(2023, 1, 1),
                                BigDecimal.valueOf(10.25),
                                List
                                        .of(createDegree(LocalDate.of(2021, 1, 1), LocalDate.of(2022, 7, 2)),
                                            createDegree(LocalDate.of(2021, 3, 1), LocalDate.of(2021, 9, 1)))));
    }

    @Test
    @DisplayName("Should get experience calculations by calculation id")
    void shouldGetByCalculationId() {
        ExperienceCalculation exp = mock(ExperienceCalculation.class);
        when(persistenceService.getByCalculationId(EXPERIENCE_CALCULATION_ID_1)).thenReturn(List.of(exp));

        List<ExperienceCalculation> result = businessService.getByCalculationId(EXPERIENCE_CALCULATION_ID_1);

        assertEquals(1, result.size());
        verify(persistenceService).getByCalculationId(EXPERIENCE_CALCULATION_ID_1);
    }

    @Test
    @DisplayName("Should get experience calculations by experience id")
    void shouldGetByExperienceId() {
        ExperienceCalculation exp = mock(ExperienceCalculation.class);
        when(persistenceService.getByExperienceId(EXPERIENCE_CALCULATION_ID_1)).thenReturn(List.of(exp));

        List<ExperienceCalculation> result = businessService.getByExperienceId(EXPERIENCE_CALCULATION_ID_1);

        assertEquals(1, result.size());
        verify(persistenceService).getByExperienceId(EXPERIENCE_CALCULATION_ID_1);
    }

    @ParameterizedTest(name = "{argumentSetName}: {2}% ''{0}'' ({1} points per year, {3} to {4}) -> expected {5} pts")
    @MethodSource("experiencePointsProvider")
    @DisplayName("Should calculate experience points correctly")
    void shouldCalculateExperiencePoints(Relevancy relevancy, BigDecimal basePoints, int percent, LocalDate startDate,
                                         LocalDate endDate, BigDecimal expected, List<Degree> degrees) {
        Member member = mock(Member.class);
        when(member.getFifteenthBirthday()).thenReturn(startDate);
        when(degreeBusinessService.findAllByMember(member)).thenReturn(degrees);

        ExperienceType type = mock(ExperienceType.class);
        when(type.getPointsByRelevancy(relevancy)).thenReturn(basePoints);

        Experience exp = mock(Experience.class);
        when(exp.getType()).thenReturn(type);
        when(exp.getPercent()).thenReturn(percent);
        when(exp.getStartDate()).thenReturn(startDate);
        when(exp.getEndDate()).thenReturn(endDate);

        ExperienceCalculation experienceCalculation = mock(ExperienceCalculation.class);
        when(experienceCalculation.getExperience()).thenReturn(exp);
        when(experienceCalculation.getRelevancy()).thenReturn(relevancy);

        Calculation calculation = mock(Calculation.class);
        when(calculation.getMember()).thenReturn(member);
        when(calculation.getState()).thenReturn(CalculationState.ARCHIVED);
        when(calculation.getDateOfArchival()).thenReturn(endDate);
        when(calculation.getExperienceCalculations()).thenReturn(List.of(experienceCalculation));

        BigDecimal result = businessService.getExperiencePoints(calculation);

        assertEquals(0, expected.compareTo(result.setScale(2, RoundingMode.HALF_UP)));
    }

    @Test
    @DisplayName("Should calculate full life experience (minus degrees) when calculation has no experiences")
    void shouldCalculateLifeExperienceWhenCalculationHasNoExperiences() {
        LocalDate today = today();
        Member member = mock(Member.class);
        when(member.getFifteenthBirthday()).thenReturn(today.minusDays(730));
        when(degreeBusinessService.findAllByMember(member))
                .thenReturn(List.of(createDegree(today.minusDays(365), today)));

        Calculation calculation = mock(Calculation.class);
        when(calculation.getMember()).thenReturn(member);
        when(calculation.getExperienceCalculations()).thenReturn(List.of());

        BigDecimal result = businessService.getExperiencePoints(calculation);

        assertEquals(0, BigDecimal.valueOf(1.00).compareTo(result.setScale(2, RoundingMode.HALF_UP)));
    }

    @Test
    @DisplayName("Should return zero points if calculation has no experiences and fifteenth birthday is today")
    void shouldReturnZeroPoints() {
        Member member = mock(Member.class);
        when(member.getFifteenthBirthday()).thenReturn(today());
        when(degreeBusinessService.findAllByMember(member)).thenReturn(List.of());

        Calculation calculation = mock(Calculation.class);
        when(calculation.getMember()).thenReturn(member);
        when(calculation.getExperienceCalculations()).thenReturn(List.of());

        BigDecimal result = businessService.getExperiencePoints(calculation);

        assertEquals(BigDecimal.ZERO, result);
    }

    @Test
    @Override
    @DisplayName("Should create experience calculations for calculation")
    void shouldCreate() {
        Calculation calculation = mock(Calculation.class);
        ExperienceCalculation ec = mock(ExperienceCalculation.class);
        Experience exp = mock(Experience.class);

        when(calculation.getExperienceCalculations()).thenReturn(List.of(ec));
        when(ec.getExperience()).thenReturn(exp);
        when(exp.getId()).thenReturn(EXPERIENCE_CALCULATION_ID_1);
        when(persistenceService.getByExperienceId(any())).thenReturn(List.of());
        when(persistenceService.save(ec)).thenReturn(ec);

        List<ExperienceCalculation> result = businessService.createExperienceCalculations(calculation);

        assertEquals(1, result.size());
        verify(ec).setCalculation(calculation);
        verify(validationService).validateOnCreate(ec);
    }

    @Test
    @Override
    @DisplayName("Should update experience calculations and delete removed ones")
    void shouldUpdate() {
        Calculation calculation = mock(Calculation.class);
        when(calculation.getId()).thenReturn(EXPERIENCE_CALCULATION_ID_1);

        Experience experience = mock(Experience.class);
        when(experience.getId()).thenReturn(EXPERIENCE_ID);

        ExperienceCalculation existing = new ExperienceCalculation();
        existing.setId(EXPERIENCE_CALCULATION_ID_2);

        ExperienceCalculation updated = new ExperienceCalculation();
        updated.setId(EXPERIENCE_CALCULATION_ID_2);
        updated.setExperience(experience);

        when(calculation.getExperienceCalculations()).thenReturn(List.of(updated));
        when(persistenceService.getByCalculationId(EXPERIENCE_CALCULATION_ID_1))
                .thenReturn(new ArrayList<>(List.of(existing)));
        when(persistenceService.save(any(ExperienceCalculation.class))).thenAnswer(inv -> inv.getArgument(0));

        List<ExperienceCalculation> result = businessService.updateExperienceCalculations(calculation);

        assertEquals(1, result.size());
        verify(validationService).validateOnUpdate(EXPERIENCE_CALCULATION_ID_2, updated);
        verify(persistenceService).deleteAllById(anyList());
    }

    @Test
    @DisplayName("Should return correct base points based on relevancy")
    void shouldReceiveCorrectAmountOfPoints() {
        ExperienceType experienceType = ExperienceType.Builder
                .builder()
                .withId(null)
                .withName(null)
                .withHighlyRelevantPoints(BigDecimal.TEN)
                .withLimitedRelevantPoints(BigDecimal.TWO)
                .withLittleRelevantPoints(BigDecimal.ONE)
                .build();

        assertEquals(BigDecimal.TEN, experienceType.getPointsByRelevancy(Relevancy.STRONGLY));
        assertEquals(BigDecimal.TWO, experienceType.getPointsByRelevancy(Relevancy.NORMAL));
        assertEquals(BigDecimal.ONE, experienceType.getPointsByRelevancy(Relevancy.POORLY));
    }

    @Test
    @DisplayName("Should match complete timeline from sketch (life experience only)")
    void shouldMatchCompleteTimelineFromSketchLifeExperienceOnly() {
        Calculation calculation = buildSketchTimelineCalculation(BigDecimal.ZERO);

        BigDecimal result = businessService.getExperiencePoints(calculation);

        assertEquals(0, BigDecimal.valueOf(2.20).compareTo(result.setScale(2, RoundingMode.HALF_UP)));
    }

    @Test
    @DisplayName("Should match complete timeline from sketch (work + life experience)")
    void shouldMatchCompleteTimelineFromSketchWithWorkAndLifeExperience() {
        Calculation calculation = buildSketchTimelineCalculation(BigDecimal.TEN);

        BigDecimal result = businessService.getExperiencePoints(calculation);

        assertEquals(0, BigDecimal.valueOf(70.20).compareTo(result.setScale(2, RoundingMode.HALF_UP)));
    }

    @Test
    @DisplayName("Should split life experience around a degree in the middle of a part-time experience")
    void shouldSplitLifeExperienceAroundDegreeInMiddleOfExperience() {
        LocalDate t0 = LocalDate.of(2026, 1, 1);
        LocalDate t1 = t0.plusDays(365);
        LocalDate t2 = t0.plusDays(730);
        LocalDate t3 = t0.plusDays(1095);

        Calculation calculation = setupArchivedCalculation(t0,
                                                           t3,
                                                           List
                                                                   .of(createExperienceCalculation(t0,
                                                                                                   t3,
                                                                                                   80,
                                                                                                   BigDecimal.ZERO)),
                                                           List.of(createDegree(t1, t2)));

        BigDecimal result = businessService.getExperiencePoints(calculation);

        assertEquals(0, BigDecimal.valueOf(0.40).compareTo(result.setScale(2, RoundingMode.HALF_UP)));
    }

    @Test
    @DisplayName("Should sum parallel experiences and recalculate LE when one ends earlier")
    void shouldSumParallelExperiencesAndRecalculateWhenOneEndsEarlier() {
        LocalDate t0 = LocalDate.of(2026, 1, 1);
        LocalDate t1 = t0.plusDays(365);
        LocalDate t2 = t0.plusDays(730);

        Calculation calculation = setupArchivedCalculation(t0,
                                                           t2,
                                                           List
                                                                   .of(createExperienceCalculation(t0,
                                                                                                   t2,
                                                                                                   50,
                                                                                                   BigDecimal.TEN),
                                                                       createExperienceCalculation(t0,
                                                                                                   t1,
                                                                                                   20,
                                                                                                   BigDecimal.TEN)),
                                                           List.of());

        BigDecimal result = businessService.getExperiencePoints(calculation);

        assertEquals(0, BigDecimal.valueOf(12.80).compareTo(result.setScale(2, RoundingMode.HALF_UP)));
    }

    @Test
    @DisplayName("Should not add life experience when parallel experiences sum to more than 100 percent")
    void shouldNotAddLifeExperienceWhenParallelExperiencesExceedHundredPercent() {
        LocalDate t0 = LocalDate.of(2026, 1, 1);
        LocalDate t1 = t0.plusDays(365);

        Calculation calculation = setupArchivedCalculation(t0,
                                                           t1,
                                                           List
                                                                   .of(createExperienceCalculation(t0,
                                                                                                   t1,
                                                                                                   60,
                                                                                                   BigDecimal.TEN),
                                                                       createExperienceCalculation(t0,
                                                                                                   t1,
                                                                                                   60,
                                                                                                   BigDecimal.TEN)),
                                                           List.of());

        BigDecimal result = businessService.getExperiencePoints(calculation);

        assertEquals(0, BigDecimal.valueOf(12.00).compareTo(result.setScale(2, RoundingMode.HALF_UP)));
    }

    static Stream<Arguments> lifeExperienceInGapProvider() {
        LocalDate today = today();

        return Stream
                .of(argumentSet("1 year gap before experience",
                                today.minusDays(730),
                                BigDecimal.ZERO,
                                today.minusDays(365),
                                today,
                                List.of(),
                                BigDecimal.valueOf(1.00)),
                    argumentSet("1 year gap after experience",
                                today.minusDays(730),
                                BigDecimal.ZERO,
                                today.minusDays(730),
                                today.minusDays(365),
                                List.of(),
                                BigDecimal.valueOf(1.00)),
                    argumentSet("1 year gap between experience and degree",
                                today.minusDays(1095),
                                BigDecimal.ZERO,
                                today.minusDays(1095),
                                today.minusDays(730),
                                List.of(createDegree(today.minusDays(365), today)),
                                BigDecimal.valueOf(1.00)),
                    argumentSet("No gap when degree directly follows experience",
                                today.minusDays(730),
                                BigDecimal.ZERO,
                                today.minusDays(730),
                                today.minusDays(365),
                                List.of(createDegree(today.minusDays(365), today)),
                                BigDecimal.ZERO),
                    argumentSet("1 year gap after experience with overlapping degree",
                                today.minusDays(1095),
                                BigDecimal.ZERO,
                                today.minusDays(1095),
                                today.minusDays(365),
                                List.of(createDegree(today.minusDays(730), today.minusDays(365))),
                                BigDecimal.valueOf(1.00)),
                    argumentSet("1 year gap after experience starting before 15th birthday",
                                today.minusDays(730),
                                BigDecimal.ZERO,
                                today.minusDays(1095),
                                today.minusDays(365),
                                List.of(),
                                BigDecimal.valueOf(1.00)),
                    argumentSet("1 year gap before ongoing experience (null end date)",
                                today.minusDays(730),
                                BigDecimal.ZERO,
                                today.minusDays(365),
                                null,
                                List.of(),
                                BigDecimal.valueOf(1.00)),
                    argumentSet("No gap when ongoing degree (null end date) covers remaining time",
                                today.minusDays(730),
                                BigDecimal.ZERO,
                                today.minusDays(730),
                                today.minusDays(365),
                                List.of(createDegree(today.minusDays(365), null)),
                                BigDecimal.ZERO),
                    argumentSet("No gap when 15th birthday is today",
                                today,
                                BigDecimal.ZERO,
                                today.minusDays(365),
                                today,
                                List.of(),
                                BigDecimal.ZERO),
                    argumentSet("1 year gap combined with 1 year of work experience",
                                today.minusDays(730),
                                BigDecimal.TEN,
                                today.minusDays(365),
                                today,
                                List.of(),
                                BigDecimal.valueOf(11.00)));
    }

    @ParameterizedTest(name = "{argumentSetName}: 15th bday {0}, exp {2} to {3} ({1} points per year) -> expected {5} pts")
    @MethodSource("lifeExperienceInGapProvider")
    @DisplayName("Should calculate life experience points in gaps correctly")
    void shouldCalculateLifeExperienceInGap(LocalDate fifteenthBirthday, BigDecimal basePoints, LocalDate expStartDate,
                                            LocalDate expEndDate, List<Degree> degrees, BigDecimal expected) {
        Calculation calculation = setupSingleExperienceCalculation(fifteenthBirthday,
                                                                   basePoints,
                                                                   expStartDate,
                                                                   expEndDate,
                                                                   degrees);

        BigDecimal result = businessService.getExperiencePoints(calculation);

        assertEquals(0, expected.compareTo(result.setScale(2, RoundingMode.HALF_UP)));
    }

    @Test
    @DisplayName("Should throw IllegalArgumentException when fifteenth birthday is in the future")
    void shouldThrowExceptionWhenFifteenthBirthdayIsInFuture() {
        Member member = mock(Member.class);
        when(member.getFifteenthBirthday()).thenReturn(today().plusDays(100));

        Calculation calculation = mock(Calculation.class);
        when(calculation.getMember()).thenReturn(member);
        when(calculation.getExperienceCalculations()).thenReturn(List.of());

        assertThrows(IllegalArgumentException.class, () -> businessService.getExperiencePoints(calculation));
    }

    @Test
    @DisplayName("Should throw NullPointerException when fifteenth birthday is null")
    void shouldThrowExceptionWhenFifteenthBirthdayIsNull() {
        Member member = mock(Member.class);
        when(member.getFifteenthBirthday()).thenReturn(null);

        Calculation calculation = mock(Calculation.class);
        when(calculation.getMember()).thenReturn(member);
        when(calculation.getExperienceCalculations()).thenReturn(List.of());

        assertThrows(NullPointerException.class, () -> businessService.getExperiencePoints(calculation));
    }

    @Test
    @DisplayName("Should calculate life experience in gap between multiple experiences")
    void shouldCalculateLifeExperienceInGapBetweenMultipleExperiences() {
        LocalDate today = today();

        Member member = mock(Member.class);
        when(member.getFifteenthBirthday()).thenReturn(today.minusDays(1095));
        when(degreeBusinessService.findAllByMember(member)).thenReturn(List.of());

        Calculation calculation = mock(Calculation.class);
        when(calculation.getMember()).thenReturn(member);
        when(calculation.getExperienceCalculations())
                .thenReturn(List
                        .of(createExperienceCalculation(today.minusDays(1095),
                                                        today.minusDays(730),
                                                        100,
                                                        BigDecimal.ZERO),
                            createExperienceCalculation(today.minusDays(365), today, 100, BigDecimal.ZERO)));

        BigDecimal result = businessService.getExperiencePoints(calculation);

        assertEquals(0, BigDecimal.valueOf(1.00).compareTo(result.setScale(2, RoundingMode.HALF_UP)));
    }

    @Test
    @DisplayName("Should use date of archival as end date when calculation is archived")
    void shouldUseDateOfArchivalWhenCalculationIsArchived() {
        LocalDate fifteenthBirthday = LocalDate.of(2022, 1, 1);
        LocalDate archivalDate = LocalDate.of(2024, 1, 1);

        Calculation calculation = setupArchivedCalculation(fifteenthBirthday,
                                                           archivalDate,
                                                           List
                                                                   .of(createExperienceCalculation(LocalDate
                                                                           .of(2023, 1, 1), null, 100, BigDecimal.TEN)),
                                                           List.of());

        BigDecimal result = businessService.getExperiencePoints(calculation);

        assertEquals(0, BigDecimal.valueOf(11.00).compareTo(result.setScale(2, RoundingMode.HALF_UP)));
    }

    @Test
    @DisplayName("Should ignore experiences after archival date and cap degrees extending past archival date")
    void shouldIgnoreExperiencesAfterArchivalDateAndCapDegreesAtArchivalDate() {
        LocalDate fifteenthBirthday = LocalDate.of(2021, 1, 1);
        LocalDate archivalDate = LocalDate.of(2023, 1, 1);

        Calculation calculation = setupArchivedCalculation(fifteenthBirthday,
                                                           archivalDate,
                                                           List
                                                                   .of(createExperienceCalculation(LocalDate
                                                                           .of(2021, 1, 1),
                                                                                                   LocalDate
                                                                                                           .of(2022,
                                                                                                               1,
                                                                                                               1),
                                                                                                   50,
                                                                                                   BigDecimal.TEN),
                                                                       createExperienceCalculation(LocalDate
                                                                               .of(2023, 6, 1),
                                                                                                   LocalDate
                                                                                                           .of(2024,
                                                                                                               6,
                                                                                                               1),
                                                                                                   100,
                                                                                                   BigDecimal.TEN)),
                                                           List
                                                                   .of(createDegree(LocalDate.of(2022, 1, 1),
                                                                                    LocalDate.of(2024, 1, 1))));

        BigDecimal result = businessService.getExperiencePoints(calculation);

        assertEquals(0, BigDecimal.valueOf(5.50).compareTo(result.setScale(2, RoundingMode.HALF_UP)));
    }

    private Calculation buildSketchTimelineCalculation(BigDecimal workBasePoints) {
        LocalDate t0 = LocalDate.of(2026, 1, 1);
        LocalDate t1 = t0.plusDays(365);
        LocalDate t2 = t0.plusDays(2 * 365L);
        LocalDate t3 = t0.plusDays(3 * 365L);
        LocalDate t4 = t0.plusDays(4 * 365L);
        LocalDate t5 = t0.plusDays(5 * 365L);
        LocalDate t6 = t0.plusDays(6 * 365L);
        LocalDate t7 = t0.plusDays(7 * 365L);
        LocalDate t8 = t0.plusDays(8 * 365L);
        LocalDate t9 = t0.plusDays(9 * 365L);
        LocalDate t10 = t0.plusDays(10 * 365L);
        LocalDate t11 = t0.plusDays(11 * 365L);

        List<ExperienceCalculation> experiences = List
                .of(createExperienceCalculation(t0, t1, 100, workBasePoints),
                    createExperienceCalculation(t1, t3, 80, workBasePoints),
                    createExperienceCalculation(t4, t7, 80, workBasePoints),
                    createExperienceCalculation(t7, t8, 70, workBasePoints),
                    createExperienceCalculation(t9, t11, 20, workBasePoints),
                    createExperienceCalculation(t9, t10, 50, workBasePoints),
                    createExperienceCalculation(t10, t11, 20, workBasePoints));

        List<Degree> degrees = List
                .of(createDegree(t2, t3), createDegree(t5, t6), createDegree(t8, t9), createDegree(t10, t11));

        return setupArchivedCalculation(t0, t11, experiences, degrees);
    }

    private Calculation setupArchivedCalculation(LocalDate fifteenthBirthday, LocalDate archivalDate,
                                                 List<ExperienceCalculation> experienceCalculations,
                                                 List<Degree> degrees) {
        Member member = mock(Member.class);
        when(member.getFifteenthBirthday()).thenReturn(fifteenthBirthday);
        when(degreeBusinessService.findAllByMember(member)).thenReturn(degrees);

        Calculation calculation = mock(Calculation.class);
        when(calculation.getMember()).thenReturn(member);
        when(calculation.getState()).thenReturn(CalculationState.ARCHIVED);
        when(calculation.getDateOfArchival()).thenReturn(archivalDate);
        when(calculation.getExperienceCalculations()).thenReturn(experienceCalculations);

        return calculation;
    }

    private Calculation setupSingleExperienceCalculation(LocalDate fifteenthBirthday, BigDecimal basePoints,
                                                         LocalDate expStartDate, LocalDate expEndDate,
                                                         List<Degree> degrees) {
        Member member = mock(Member.class);
        when(member.getFifteenthBirthday()).thenReturn(fifteenthBirthday);
        when(degreeBusinessService.findAllByMember(member)).thenReturn(degrees);

        Calculation calculation = mock(Calculation.class);
        when(calculation.getMember()).thenReturn(member);
        when(calculation.getExperienceCalculations())
                .thenReturn(List.of(createExperienceCalculation(expStartDate, expEndDate, 100, basePoints)));

        return calculation;
    }

    private static ExperienceCalculation createExperienceCalculation(LocalDate startDate, LocalDate endDate,
                                                                     int percent, BigDecimal basePoints) {
        ExperienceType type = ExperienceType.Builder
                .builder()
                .withHighlyRelevantPoints(basePoints)
                .withLimitedRelevantPoints(basePoints)
                .withLittleRelevantPoints(basePoints)
                .build();

        Experience experience = new Experience.Builder()
                .withStartDate(startDate)
                .withEndDate(endDate)
                .withPercent(percent)
                .withType(type)
                .build();

        return ExperienceCalculation.Builder
                .builder()
                .withExperience(experience)
                .withRelevancy(Relevancy.NORMAL)
                .build();
    }

    private static Degree createDegree(LocalDate startDate, LocalDate endDate) {
        return Degree.Builder.builder().withStartDate(startDate).withEndDate(endDate).build();
    }
}