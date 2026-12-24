package ch.puzzle.pcts.service.business;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import ch.puzzle.pcts.model.calculation.Calculation;
import ch.puzzle.pcts.model.calculation.CalculationState;
import ch.puzzle.pcts.model.calculation.Relevancy;
import ch.puzzle.pcts.model.calculation.degreecalculation.DegreeCalculation;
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

    @Mock
    private ExperienceCalculationValidationService validationService;

    @Mock
    private ExperienceCalculationPersistenceService persistenceService;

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
        return LocalDate.now();
    }

    static Stream<Arguments> experiencePointsScenarios() {
        return Stream
                .of(singleExperienceScenarios(),
                    gapAndOngoingScenarios(),
                    parallelAndComplexScenarios(),
                    archivedCalculationScenarios())
                .flatMap(stream -> stream);
    }

    private static Stream<Arguments> singleExperienceScenarios() {
        return Stream
                .of(argumentSet("50% strongly relevant experience without degrees (4.5 years)",
                                LocalDate.of(2020, 1, 1),
                                LocalDate.of(2024, 7, 1),
                                List
                                        .of(experienceCalculation(LocalDate.of(2020, 1, 1),
                                                                  LocalDate.of(2024, 7, 1),
                                                                  50,
                                                                  Relevancy.STRONGLY,
                                                                  BigDecimal.TEN)),
                                List.of(),
                                BigDecimal.valueOf(24.76)),
                    argumentSet("100% normal experience without life experience (1 year)",
                                LocalDate.of(2021, 1, 1),
                                LocalDate.of(2022, 1, 1),
                                List
                                        .of(experienceCalculation(LocalDate.of(2021, 1, 1),
                                                                  LocalDate.of(2022, 1, 1),
                                                                  100,
                                                                  Relevancy.NORMAL,
                                                                  BigDecimal.valueOf(5))),
                                List.of(),
                                BigDecimal.valueOf(5.00)),
                    argumentSet("25% poorly relevant experience without degrees (0.5 years)",
                                LocalDate.of(2020, 1, 1),
                                LocalDate.of(2020, 7, 1),
                                List
                                        .of(experienceCalculation(LocalDate.of(2020, 1, 1),
                                                                  LocalDate.of(2020, 7, 1),
                                                                  25,
                                                                  Relevancy.POORLY,
                                                                  BigDecimal.valueOf(2))),
                                List.of(),
                                BigDecimal.valueOf(0.62)),
                    argumentSet("0% experience counts fully as life experience (4 years)",
                                LocalDate.of(2020, 1, 1),
                                LocalDate.of(2024, 1, 1),
                                List
                                        .of(experienceCalculation(LocalDate.of(2020, 1, 1),
                                                                  LocalDate.of(2024, 1, 1),
                                                                  0,
                                                                  Relevancy.STRONGLY,
                                                                  BigDecimal.TEN)),
                                List.of(),
                                BigDecimal.valueOf(4.00)),
                    argumentSet("110% experience does not produce negative life experience",
                                LocalDate.of(2021, 1, 1),
                                LocalDate.of(2022, 1, 1),
                                List
                                        .of(experienceCalculation(LocalDate.of(2021, 1, 1),
                                                                  LocalDate.of(2022, 1, 1),
                                                                  110,
                                                                  Relevancy.NORMAL,
                                                                  BigDecimal.valueOf(5))),
                                List.of(),
                                BigDecimal.valueOf(5.50)),
                    argumentSet("50% experience partially covered by a degree (1 of 2 years)",
                                LocalDate.of(2021, 1, 1),
                                LocalDate.of(2023, 1, 1),
                                List
                                        .of(experienceCalculation(LocalDate.of(2021, 1, 1),
                                                                  LocalDate.of(2023, 1, 1),
                                                                  50,
                                                                  Relevancy.STRONGLY,
                                                                  BigDecimal.TEN)),
                                List.of(createDegree(LocalDate.of(2021, 1, 1), LocalDate.of(2022, 1, 1))),
                                BigDecimal.valueOf(10.50)),
                    argumentSet("50% experience completely covered by a degree (no life experience)",
                                LocalDate.of(2020, 1, 1),
                                LocalDate.of(2024, 7, 1),
                                List
                                        .of(experienceCalculation(LocalDate.of(2020, 1, 1),
                                                                  LocalDate.of(2024, 7, 1),
                                                                  50,
                                                                  Relevancy.STRONGLY,
                                                                  BigDecimal.TEN)),
                                List.of(createDegree(LocalDate.of(2019, 1, 1), LocalDate.of(2025, 1, 1))),
                                BigDecimal.valueOf(22.51)),
                    argumentSet("50% experience with non-overlapping degree before window",
                                LocalDate.of(2022, 1, 1),
                                LocalDate.of(2023, 1, 1),
                                List
                                        .of(experienceCalculation(LocalDate.of(2022, 1, 1),
                                                                  LocalDate.of(2023, 1, 1),
                                                                  50,
                                                                  Relevancy.STRONGLY,
                                                                  BigDecimal.TEN)),
                                List.of(createDegree(LocalDate.of(2018, 1, 1), LocalDate.of(2020, 1, 1))),
                                BigDecimal.valueOf(5.50)),
                    argumentSet("50% experience with two overlapping degrees",
                                LocalDate.of(2021, 1, 1),
                                LocalDate.of(2023, 1, 1),
                                List
                                        .of(experienceCalculation(LocalDate.of(2021, 1, 1),
                                                                  LocalDate.of(2023, 1, 1),
                                                                  50,
                                                                  Relevancy.STRONGLY,
                                                                  BigDecimal.TEN)),
                                List
                                        .of(createDegree(LocalDate.of(2021, 1, 1), LocalDate.of(2022, 1, 1)),
                                            createDegree(LocalDate.of(2021, 7, 2), LocalDate.of(2022, 7, 2))),
                                BigDecimal.valueOf(10.25)),
                    argumentSet("50% experience with nested degrees",
                                LocalDate.of(2021, 1, 1),
                                LocalDate.of(2023, 1, 1),
                                List
                                        .of(experienceCalculation(LocalDate.of(2021, 1, 1),
                                                                  LocalDate.of(2023, 1, 1),
                                                                  50,
                                                                  Relevancy.STRONGLY,
                                                                  BigDecimal.TEN)),
                                List
                                        .of(createDegree(LocalDate.of(2021, 1, 1), LocalDate.of(2022, 7, 2)),
                                            createDegree(LocalDate.of(2021, 3, 1), LocalDate.of(2021, 9, 1))),
                                BigDecimal.valueOf(10.25)));
    }

    private static Stream<Arguments> gapAndOngoingScenarios() {
        LocalDate today = today();

        return Stream
                .of(argumentSet("No experiences: full life experience minus degree",
                                today.minusDays(730),
                                null,
                                List.of(),
                                List.of(createDegree(today.minusDays(365), today)),
                                BigDecimal.valueOf(1.00)),
                    argumentSet("No experiences and 15th birthday is today",
                                today,
                                null,
                                List.of(),
                                List.of(),
                                BigDecimal.ZERO),
                    argumentSet("1 year gap before experience (combined with 1 year work experience)",
                                today.minusDays(730),
                                null,
                                List.of(experienceCalculation(today.minusDays(365), today, 100, BigDecimal.TEN)),
                                List.of(),
                                BigDecimal.valueOf(11.00)),
                    argumentSet("1 year gap after experience",
                                today.minusDays(730),
                                null,
                                List
                                        .of(experienceCalculation(today.minusDays(730),
                                                                  today.minusDays(365),
                                                                  100,
                                                                  BigDecimal.ZERO)),
                                List.of(),
                                BigDecimal.valueOf(1.00)),
                    argumentSet("1 year gap between two experiences",
                                today.minusDays(1095),
                                null,
                                List
                                        .of(experienceCalculation(today.minusDays(1095),
                                                                  today.minusDays(730),
                                                                  100,
                                                                  BigDecimal.ZERO),
                                            experienceCalculation(today.minusDays(365), today, 100, BigDecimal.ZERO)),
                                List.of(),
                                BigDecimal.valueOf(1.00)),
                    argumentSet("1 year gap between experience and degree",
                                today.minusDays(1095),
                                null,
                                List
                                        .of(experienceCalculation(today.minusDays(1095),
                                                                  today.minusDays(730),
                                                                  100,
                                                                  BigDecimal.ZERO)),
                                List.of(createDegree(today.minusDays(365), today)),
                                BigDecimal.valueOf(1.00)),
                    argumentSet("No gap when degree directly follows experience",
                                today.minusDays(730),
                                null,
                                List
                                        .of(experienceCalculation(today.minusDays(730),
                                                                  today.minusDays(365),
                                                                  100,
                                                                  BigDecimal.ZERO)),
                                List.of(createDegree(today.minusDays(365), today)),
                                BigDecimal.ZERO),
                    argumentSet("1 year gap after experience with overlapping degree",
                                today.minusDays(1095),
                                null,
                                List
                                        .of(experienceCalculation(today.minusDays(1095),
                                                                  today.minusDays(365),
                                                                  100,
                                                                  BigDecimal.ZERO)),
                                List.of(createDegree(today.minusDays(730), today.minusDays(365))),
                                BigDecimal.valueOf(1.00)),
                    argumentSet("1 year gap before ongoing experience (null end date)",
                                today.minusDays(730),
                                null,
                                List.of(experienceCalculation(today.minusDays(365), null, 100, BigDecimal.ZERO)),
                                List.of(),
                                BigDecimal.valueOf(1.00)),
                    argumentSet("No gap when ongoing degree (null end date) covers remaining time",
                                today.minusDays(730),
                                null,
                                List
                                        .of(experienceCalculation(today.minusDays(730),
                                                                  today.minusDays(365),
                                                                  100,
                                                                  BigDecimal.ZERO)),
                                List.of(createDegree(today.minusDays(365), null)),
                                BigDecimal.ZERO),
                    argumentSet("Experience starting before 15th birthday is clamped to calculation window",
                                today.minusDays(730),
                                null,
                                List
                                        .of(experienceCalculation(today.minusDays(1095),
                                                                  today.minusDays(365),
                                                                  100,
                                                                  BigDecimal.ZERO)),
                                List.of(),
                                BigDecimal.valueOf(1.00)));
    }

    private static Stream<Arguments> parallelAndComplexScenarios() {
        LocalDate t0 = LocalDate.of(2026, 1, 1);
        LocalDate t1 = t0.plusDays(365);
        LocalDate t2 = t0.plusDays(2 * 365L);
        LocalDate t3 = t0.plusDays(3 * 365L);
        LocalDate t11 = t0.plusDays(11 * 365L);

        return Stream
                .of(argumentSet("Degree in the middle of an 80% experience splits life experience",
                                t0,
                                t3,
                                List.of(experienceCalculation(t0, t3, 80, BigDecimal.ZERO)),
                                List.of(createDegree(t1, t2)),
                                BigDecimal.valueOf(0.40)),
                    argumentSet("Parallel experiences (50% + 20%) recalculate LE when one ends earlier",
                                t0,
                                t2,
                                List
                                        .of(experienceCalculation(t0, t2, 50, BigDecimal.TEN),
                                            experienceCalculation(t0, t1, 20, BigDecimal.TEN)),
                                List.of(),
                                BigDecimal.valueOf(12.80)),
                    argumentSet("Parallel experiences summing over 100% (60% + 60%) add zero life experience",
                                t0,
                                t1,
                                List
                                        .of(experienceCalculation(t0, t1, 60, BigDecimal.TEN),
                                            experienceCalculation(t0, t1, 60, BigDecimal.TEN)),
                                List.of(),
                                BigDecimal.valueOf(12.00)),
                    argumentSet("Complete sketch timeline (life experience only)",
                                t0,
                                t11,
                                buildSketchExperiences(t0, BigDecimal.ZERO),
                                buildSketchDegrees(t0),
                                BigDecimal.valueOf(2.20)),
                    argumentSet("Complete sketch timeline (work + life experience)",
                                t0,
                                t11,
                                buildSketchExperiences(t0, BigDecimal.TEN),
                                buildSketchDegrees(t0),
                                BigDecimal.valueOf(70.20)));
    }

    private static Stream<Arguments> archivedCalculationScenarios() {
        return Stream
                .of(argumentSet("Archived calculation caps ongoing experience and window at archival date",
                                LocalDate.of(2022, 1, 1),
                                LocalDate.of(2024, 1, 1),
                                List.of(experienceCalculation(LocalDate.of(2023, 1, 1), null, 100, BigDecimal.TEN)),
                                List.of(),
                                BigDecimal.valueOf(11.00)),
                    argumentSet("Archived calculation ignores later experiences and caps overlapping degree",
                                LocalDate.of(2021, 1, 1),
                                LocalDate.of(2023, 1, 1),
                                List
                                        .of(experienceCalculation(LocalDate.of(2021, 1, 1),
                                                                  LocalDate.of(2022, 1, 1),
                                                                  50,
                                                                  BigDecimal.TEN),
                                            experienceCalculation(LocalDate.of(2023, 6, 1),
                                                                  LocalDate.of(2024, 6, 1),
                                                                  100,
                                                                  BigDecimal.TEN)),
                                List.of(createDegree(LocalDate.of(2022, 1, 1), LocalDate.of(2024, 1, 1))),
                                BigDecimal.valueOf(5.50)));
    }

    @ParameterizedTest(name = "{argumentSetName} -> expected {4} PCTS")
    @MethodSource("experiencePointsScenarios")
    @DisplayName("Should calculate experience points correctly")
    void shouldCalculateExperiencePoints(LocalDate fifteenthBirthday, LocalDate archivalDate,
                                         List<ExperienceCalculation> experiences, List<Degree> degrees,
                                         BigDecimal expected) {
        Member member = mock(Member.class);
        when(member.getFifteenthBirthday()).thenReturn(fifteenthBirthday);

        List<DegreeCalculation> degreeCalculations = degrees
                .stream()
                .map(ExperienceCalculationBusinessServiceTest::toDegreeCalculation)
                .toList();

        Calculation.Builder calculationBuilder = Calculation.Builder
                .builder()
                .withMember(member)
                .withExperienceCalculations(experiences)
                .withDegreeCalculations(degreeCalculations);

        if (archivalDate != null) {
            calculationBuilder.withState(CalculationState.ARCHIVED).withDateOfArchival(archivalDate);
        }

        BigDecimal result = businessService.getExperiencePoints(calculationBuilder.build());

        assertEquals(0, expected.compareTo(result.setScale(2, RoundingMode.HALF_UP)));
    }

    @Test
    @DisplayName("Should throw IllegalArgumentException when fifteenth birthday is in the future")
    void shouldThrowExceptionWhenFifteenthBirthdayIsInFuture() {
        Member member = mock(Member.class);
        when(member.getFifteenthBirthday()).thenReturn(today().plusDays(100));

        Calculation calculation = Calculation.Builder
                .builder()
                .withMember(member)
                .withExperienceCalculations(List.of())
                .build();

        assertThrows(IllegalArgumentException.class, () -> businessService.getExperiencePoints(calculation));
    }

    @Test
    @DisplayName("Should throw NullPointerException when fifteenth birthday is null")
    void shouldThrowExceptionWhenFifteenthBirthdayIsNull() {
        Member member = mock(Member.class);
        when(member.getFifteenthBirthday()).thenReturn(null);

        Calculation calculation = Calculation.Builder
                .builder()
                .withMember(member)
                .withExperienceCalculations(List.of())
                .build();

        assertThrows(NullPointerException.class, () -> businessService.getExperiencePoints(calculation));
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

    /**
     * Builds an 11-year sample timeline of full-time, part-time, gapped, and
     * parallel experiences in 365-day increments starting from {@code t0}.
     */
    private static List<ExperienceCalculation> buildSketchExperiences(LocalDate t0, BigDecimal annualPoints) {
        LocalDate t1 = t0.plusDays(365);
        LocalDate t3 = t0.plusDays(3 * 365L);
        LocalDate t4 = t0.plusDays(4 * 365L);
        LocalDate t7 = t0.plusDays(7 * 365L);
        LocalDate t8 = t0.plusDays(8 * 365L);
        LocalDate t9 = t0.plusDays(9 * 365L);
        LocalDate t10 = t0.plusDays(10 * 365L);
        LocalDate t11 = t0.plusDays(11 * 365L);

        return List
                .of(experienceCalculation(t0, t1, 100, annualPoints),
                    experienceCalculation(t1, t3, 80, annualPoints),
                    experienceCalculation(t4, t7, 80, annualPoints),
                    experienceCalculation(t7, t8, 70, annualPoints),
                    experienceCalculation(t9, t11, 20, annualPoints),
                    experienceCalculation(t9, t10, 50, annualPoints),
                    experienceCalculation(t10, t11, 20, annualPoints));
    }

    /**
     * Builds four 1-year degrees along the same 11-year timeline (years 2–3, 5–6,
     * 8–9, and 10–11) that suppress life experience across part-time work, gaps,
     * and parallel experiences.
     */
    private static List<Degree> buildSketchDegrees(LocalDate t0) {
        LocalDate t2 = t0.plusDays(2 * 365L);
        LocalDate t3 = t0.plusDays(3 * 365L);
        LocalDate t5 = t0.plusDays(5 * 365L);
        LocalDate t6 = t0.plusDays(6 * 365L);
        LocalDate t8 = t0.plusDays(8 * 365L);
        LocalDate t9 = t0.plusDays(9 * 365L);
        LocalDate t10 = t0.plusDays(10 * 365L);
        LocalDate t11 = t0.plusDays(11 * 365L);

        return List.of(createDegree(t2, t3), createDegree(t5, t6), createDegree(t8, t9), createDegree(t10, t11));
    }

    private static ExperienceCalculation experienceCalculation(LocalDate startDate, LocalDate endDate, int percent,
                                                               BigDecimal annualPoints) {
        return experienceCalculation(startDate, endDate, percent, Relevancy.NORMAL, annualPoints);
    }

    private static ExperienceCalculation experienceCalculation(LocalDate startDate, LocalDate endDate, int percent,
                                                               Relevancy relevancy, BigDecimal annualPoints) {
        ExperienceType type = ExperienceType.Builder
                .builder()
                .withHighlyRelevantPoints(relevancy == Relevancy.STRONGLY ? annualPoints : BigDecimal.ZERO)
                .withLimitedRelevantPoints(relevancy == Relevancy.NORMAL ? annualPoints : BigDecimal.ZERO)
                .withLittleRelevantPoints(relevancy == Relevancy.POORLY ? annualPoints : BigDecimal.ZERO)
                .build();

        Experience experience = new Experience.Builder()
                .withStartDate(startDate)
                .withEndDate(endDate)
                .withPercent(percent)
                .withType(type)
                .build();

        return ExperienceCalculation.Builder.builder().withExperience(experience).withRelevancy(relevancy).build();
    }

    private static Degree createDegree(LocalDate startDate, LocalDate endDate) {
        return Degree.Builder.builder().withStartDate(startDate).withEndDate(endDate).build();
    }

    private static DegreeCalculation toDegreeCalculation(Degree degree) {
        DegreeCalculation degreeCalculation = mock(DegreeCalculation.class);
        when(degreeCalculation.getDegree()).thenReturn(degree);
        return degreeCalculation;
    }
}