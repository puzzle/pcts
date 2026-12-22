package ch.puzzle.pcts.service.business;

import static org.junit.jupiter.api.Assertions.*;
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
                .of(Arguments
                        .of(Relevancy.STRONGLY,
                            BigDecimal.TEN,
                            50,
                            LocalDate.of(2020, 1, 1),
                            LocalDate.of(2024, 7, 1),
                            BigDecimal.valueOf(24.76),
                            List.of()),
                    Arguments
                            .of(Relevancy.NORMAL,
                                BigDecimal.valueOf(5),
                                100,
                                LocalDate.of(2021, 1, 1),
                                LocalDate.of(2022, 1, 1),
                                BigDecimal.valueOf(5.00),
                                List.of()),
                    Arguments
                            .of(Relevancy.POORLY,
                                BigDecimal.valueOf(2),
                                25,
                                LocalDate.of(2020, 1, 1),
                                LocalDate.of(2020, 7, 1),
                                BigDecimal.valueOf(0.62),
                                List.of()),
                    Arguments
                            .of(Relevancy.STRONGLY,
                                BigDecimal.TEN,
                                0,
                                LocalDate.of(2020, 1, 1),
                                LocalDate.of(2024, 1, 1),
                                BigDecimal.valueOf(4.00),
                                List.of()),
                    Arguments
                            .of(Relevancy.STRONGLY,
                                BigDecimal.TEN,
                                50,
                                LocalDate.of(2021, 1, 1),
                                LocalDate.of(2023, 1, 1),
                                BigDecimal.valueOf(10.50),
                                List
                                        .of(Degree.Builder
                                                .builder()
                                                .withStartDate(LocalDate.of(2021, 1, 1))
                                                .withEndDate(LocalDate.of(2022, 1, 1))
                                                .build())),
                    Arguments
                            .of(Relevancy.STRONGLY,
                                BigDecimal.TEN,
                                50,
                                LocalDate.of(2020, 1, 1),
                                LocalDate.of(2024, 7, 1),
                                BigDecimal.valueOf(22.51),
                                List
                                        .of(Degree.Builder
                                                .builder()
                                                .withStartDate(LocalDate.of(2019, 1, 1))
                                                .withEndDate(LocalDate.of(2025, 1, 1))
                                                .build())),
                    Arguments
                            .of(Relevancy.STRONGLY,
                                BigDecimal.TEN,
                                50,
                                LocalDate.of(2022, 1, 1),
                                LocalDate.of(2023, 1, 1),
                                BigDecimal.valueOf(5.50),
                                List
                                        .of(Degree.Builder
                                                .builder()
                                                .withStartDate(LocalDate.of(2018, 1, 1))
                                                .withEndDate(LocalDate.of(2020, 1, 1))
                                                .build())),
                    // Overlapping degrees
                    Arguments
                            .of(Relevancy.STRONGLY,
                                BigDecimal.TEN,
                                50,
                                LocalDate.of(2021, 1, 1),
                                LocalDate.of(2023, 1, 1),
                                BigDecimal.valueOf(10.25),
                                List
                                        .of(Degree.Builder
                                                .builder()
                                                .withStartDate(LocalDate.of(2021, 1, 1))
                                                .withEndDate(LocalDate.of(2022, 1, 1))
                                                .build(),
                                            Degree.Builder
                                                    .builder()
                                                    .withStartDate(LocalDate.of(2021, 7, 2))
                                                    .withEndDate(LocalDate.of(2022, 7, 2))
                                                    .build())),
                    Arguments
                            .of(Relevancy.NORMAL,
                                BigDecimal.valueOf(5),
                                110,
                                LocalDate.of(2021, 1, 1),
                                LocalDate.of(2022, 1, 1),
                                BigDecimal.valueOf(5.50),
                                List.of()),
                    Arguments
                            .of(Relevancy.POORLY,
                                BigDecimal.ZERO,
                                110,
                                LocalDate.of(2021, 1, 1),
                                LocalDate.of(2022, 1, 1),
                                BigDecimal.ZERO,
                                List.of()),
                    Arguments
                            .of(Relevancy.NORMAL,
                                BigDecimal.valueOf(5),
                                110,
                                LocalDate.of(2021, 1, 1),
                                LocalDate.of(2023, 1, 1),
                                BigDecimal.valueOf(11.00),
                                List
                                        .of(Degree.Builder
                                                .builder()
                                                .withStartDate(LocalDate.of(2021, 1, 1))
                                                .withEndDate(LocalDate.of(2022, 1, 1))
                                                .build())),
                    // Nested degrees
                    Arguments
                            .of(Relevancy.STRONGLY,
                                BigDecimal.TEN,
                                50,
                                LocalDate.of(2021, 1, 1),
                                LocalDate.of(2023, 1, 1),
                                BigDecimal.valueOf(10.25),
                                List
                                        .of(Degree.Builder
                                                .builder()
                                                .withStartDate(LocalDate.of(2021, 1, 1))
                                                .withEndDate(LocalDate.of(2022, 7, 2))
                                                .build(),
                                            Degree.Builder
                                                    .builder()
                                                    .withStartDate(LocalDate.of(2021, 3, 1))
                                                    .withEndDate(LocalDate.of(2021, 9, 1))
                                                    .build())));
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

    @ParameterizedTest
    @MethodSource("experiencePointsProvider")
    @DisplayName("Should calculate experience points correctly")
    void shouldCalculateExperiencePoints(Relevancy relevancy, BigDecimal basePoints, int percent, LocalDate startDate,
                                         LocalDate endDate, BigDecimal expected, List<Degree> degrees) {
        Member member = mock(Member.class);
        when(member.getFifteenthBirthday()).thenReturn(today());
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
        when(calculation.getExperienceCalculations()).thenReturn(List.of(experienceCalculation));

        BigDecimal result = businessService.getExperiencePoints(calculation);

        assertEquals(0, expected.compareTo(result.setScale(2, RoundingMode.HALF_UP)));
    }

    @Test
    @DisplayName("Should return zero points if calculation has no experiences")
    void shouldReturnZeroPoints() {
        Calculation calculation = mock(Calculation.class);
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

    static Stream<Arguments> lifeExperienceInGapProvider() {
        LocalDate today = today();

        return Stream
                .of(Arguments
                        .of(today.minusDays(730),
                            BigDecimal.ZERO,
                            today.minusDays(365),
                            today,
                            List.of(),
                            BigDecimal.valueOf(1.00)),
                    Arguments
                            .of(today.minusDays(730),
                                BigDecimal.ZERO,
                                today.minusDays(730),
                                today.minusDays(365),
                                List.of(),
                                BigDecimal.valueOf(1.00)),
                    Arguments
                            .of(today.minusDays(1095),
                                BigDecimal.ZERO,
                                today.minusDays(1095),
                                today.minusDays(730),
                                List
                                        .of(Degree.Builder
                                                .builder()
                                                .withStartDate(today.minusDays(365))
                                                .withEndDate(today)
                                                .build()),
                                BigDecimal.valueOf(1.00)),
                    Arguments
                            .of(today.minusDays(730),
                                BigDecimal.ZERO,
                                today.minusDays(730),
                                today.minusDays(365),
                                List
                                        .of(Degree.Builder
                                                .builder()
                                                .withStartDate(today.minusDays(365))
                                                .withEndDate(today)
                                                .build()),
                                BigDecimal.ZERO),
                    Arguments
                            .of(today.minusDays(1095),
                                BigDecimal.ZERO,
                                today.minusDays(1095),
                                today.minusDays(365),
                                List
                                        .of(Degree.Builder
                                                .builder()
                                                .withStartDate(today.minusDays(730))
                                                .withEndDate(today.minusDays(365))
                                                .build()),
                                BigDecimal.valueOf(1.00)),
                    Arguments
                            .of(today.minusDays(730),
                                BigDecimal.ZERO,
                                today.minusDays(1095),
                                today.minusDays(365),
                                List.of(),
                                BigDecimal.valueOf(1.00)),
                    Arguments
                            .of(today.minusDays(730),
                                BigDecimal.ZERO,
                                today.minusDays(365),
                                null,
                                List.of(),
                                BigDecimal.valueOf(1.00)),
                    Arguments
                            .of(today.minusDays(730),
                                BigDecimal.ZERO,
                                today.minusDays(730),
                                today.minusDays(365),
                                List
                                        .of(Degree.Builder
                                                .builder()
                                                .withStartDate(today.minusDays(365))
                                                .withEndDate(null)
                                                .build()),
                                BigDecimal.ZERO),
                    Arguments.of(today, BigDecimal.ZERO, today.minusDays(365), today, List.of(), BigDecimal.ZERO),
                    Arguments
                            .of(today.minusDays(730),
                                BigDecimal.TEN,
                                today.minusDays(365),
                                today,
                                List.of(),
                                BigDecimal.valueOf(11.00)));
    }

    @ParameterizedTest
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
        LocalDate today = today();
        Calculation calculation = setupSingleExperienceCalculation(today
                .plusDays(100), BigDecimal.ZERO, today.minusDays(365), today, List.of());

        assertThrows(IllegalArgumentException.class, () -> businessService.getExperiencePoints(calculation));
    }

    @Test
    @DisplayName("Should throw NullPointerException when fifteenth birthday is null")
    void shouldThrowExceptionWhenFifteenthBirthdayIsNull() {
        LocalDate today = today();
        Calculation calculation = setupSingleExperienceCalculation(null,
                                                                   BigDecimal.ZERO,
                                                                   today.minusDays(365),
                                                                   today,
                                                                   List.of());

        assertThrows(NullPointerException.class, () -> businessService.getExperiencePoints(calculation));
    }

    @Test
    @DisplayName("Should calculate life experience in gap between multiple experiences")
    void shouldCalculateLifeExperienceInGapBetweenMultipleExperiences() {
        LocalDate today = today();

        Member member = mock(Member.class);
        when(member.getFifteenthBirthday()).thenReturn(today.minusDays(1095));
        when(degreeBusinessService.findAllByMember(member)).thenReturn(List.of());

        ExperienceType type = mock(ExperienceType.class);
        when(type.getPointsByRelevancy(Relevancy.NORMAL)).thenReturn(BigDecimal.ZERO);

        Experience firstExp = mock(Experience.class);
        when(firstExp.getType()).thenReturn(type);
        when(firstExp.getPercent()).thenReturn(100);
        when(firstExp.getStartDate()).thenReturn(today.minusDays(1095));
        when(firstExp.getEndDate()).thenReturn(today.minusDays(730));

        Experience secondExp = mock(Experience.class);
        when(secondExp.getType()).thenReturn(type);
        when(secondExp.getPercent()).thenReturn(100);
        when(secondExp.getStartDate()).thenReturn(today.minusDays(365));
        when(secondExp.getEndDate()).thenReturn(today);

        ExperienceCalculation firstCalc = mock(ExperienceCalculation.class);
        when(firstCalc.getExperience()).thenReturn(firstExp);
        when(firstCalc.getRelevancy()).thenReturn(Relevancy.NORMAL);

        ExperienceCalculation secondCalc = mock(ExperienceCalculation.class);
        when(secondCalc.getExperience()).thenReturn(secondExp);
        when(secondCalc.getRelevancy()).thenReturn(Relevancy.NORMAL);

        Calculation calculation = mock(Calculation.class);
        when(calculation.getMember()).thenReturn(member);
        when(calculation.getExperienceCalculations()).thenReturn(List.of(firstCalc, secondCalc));

        BigDecimal result = businessService.getExperiencePoints(calculation);

        assertEquals(0, BigDecimal.valueOf(1.00).compareTo(result.setScale(2, RoundingMode.HALF_UP)));
    }

    @Test
    @DisplayName("Should use date of archival as end date when calculation is archived")
    void shouldUseDateOfArchivalWhenCalculationIsArchived() {
        LocalDate fifteenthBirthday = LocalDate.of(2022, 1, 1);
        LocalDate archivalDate = LocalDate.of(2024, 1, 1);

        Member member = mock(Member.class);
        when(member.getFifteenthBirthday()).thenReturn(fifteenthBirthday);
        when(degreeBusinessService.findAllByMember(member)).thenReturn(List.of());

        ExperienceType type = mock(ExperienceType.class);
        when(type.getPointsByRelevancy(Relevancy.NORMAL)).thenReturn(BigDecimal.TEN);

        Experience exp = mock(Experience.class);
        when(exp.getType()).thenReturn(type);
        when(exp.getPercent()).thenReturn(100);
        when(exp.getStartDate()).thenReturn(LocalDate.of(2023, 1, 1));

        ExperienceCalculation experienceCalculation = mock(ExperienceCalculation.class);
        when(experienceCalculation.getExperience()).thenReturn(exp);
        when(experienceCalculation.getRelevancy()).thenReturn(Relevancy.NORMAL);

        Calculation calculation = mock(Calculation.class);
        when(calculation.getState()).thenReturn(CalculationState.ARCHIVED);
        when(calculation.getDateOfArchival()).thenReturn(archivalDate);
        when(calculation.getMember()).thenReturn(member);
        when(calculation.getExperienceCalculations()).thenReturn(List.of(experienceCalculation));

        BigDecimal result = businessService.getExperiencePoints(calculation);

        // 1 Jahr Work Experience (10.00) + 1 Jahr Gap bis dateOfArchival (1.00)
        assertEquals(0, BigDecimal.valueOf(11.00).compareTo(result.setScale(2, RoundingMode.HALF_UP)));
    }

    private Calculation setupSingleExperienceCalculation(LocalDate fifteenthBirthday, BigDecimal basePoints,
                                                         LocalDate expStartDate, LocalDate expEndDate,
                                                         List<Degree> degrees) {
        Member member = mock(Member.class);
        when(member.getFifteenthBirthday()).thenReturn(fifteenthBirthday);
        when(degreeBusinessService.findAllByMember(member)).thenReturn(degrees);

        ExperienceType type = mock(ExperienceType.class);
        when(type.getPointsByRelevancy(Relevancy.NORMAL)).thenReturn(basePoints);

        Experience exp = mock(Experience.class);
        when(exp.getType()).thenReturn(type);
        when(exp.getPercent()).thenReturn(100);
        when(exp.getStartDate()).thenReturn(expStartDate);
        when(exp.getEndDate()).thenReturn(expEndDate);

        ExperienceCalculation experienceCalculation = mock(ExperienceCalculation.class);
        when(experienceCalculation.getExperience()).thenReturn(exp);
        when(experienceCalculation.getRelevancy()).thenReturn(Relevancy.NORMAL);

        Calculation calculation = mock(Calculation.class);
        when(calculation.getMember()).thenReturn(member);
        when(calculation.getExperienceCalculations()).thenReturn(List.of(experienceCalculation));

        return calculation;
    }
}