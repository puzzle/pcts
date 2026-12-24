package ch.puzzle.pcts.service.business;

import ch.puzzle.pcts.dto.calculation.experiencecalculation.WorkPeriod;
import ch.puzzle.pcts.model.calculation.Calculation;
import ch.puzzle.pcts.model.calculation.degreecalculation.DegreeCalculation;
import ch.puzzle.pcts.model.calculation.experiencecalculation.ExperienceCalculation;
import ch.puzzle.pcts.model.experience.Experience;
import ch.puzzle.pcts.service.persistence.ExperienceCalculationPersistenceService;
import ch.puzzle.pcts.service.validation.ExperienceCalculationValidationService;
import ch.puzzle.pcts.util.DateRange;
import java.math.BigDecimal;
import java.math.MathContext;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;

@Service
public class ExperienceCalculationBusinessService extends BusinessBase<ExperienceCalculation> {
    private static final BigDecimal DAYS_PER_YEAR = BigDecimal.valueOf(365);

    // Relevancy of life experience is always poorly
    private static final BigDecimal LIFE_EXPERIENCE_POINTS_PER_YEAR = BigDecimal.ONE;
    private static final int FULL_WORKLOAD_PERCENT = 100;

    private final ExperienceCalculationPersistenceService experienceCalculationPersistenceService;
    private final ExperienceCalculationValidationService experienceCalculationValidationService;

    protected ExperienceCalculationBusinessService(ExperienceCalculationValidationService validationService,
                                                   ExperienceCalculationPersistenceService persistenceService) {
        super(validationService, persistenceService);
        this.experienceCalculationPersistenceService = persistenceService;
        this.experienceCalculationValidationService = validationService;
    }

    public BigDecimal getExperiencePoints(Calculation calculation) {
        List<ExperienceCalculation> experienceCalculations = Optional
                .ofNullable(calculation.getExperienceCalculations())
                .orElse(List.of());

        BigDecimal workExperiencePoints = calculateWorkExperiencePoints(experienceCalculations, calculation);
        BigDecimal lifeExperiencePoints = calculateLifeExperiencePoints(experienceCalculations, calculation);

        return workExperiencePoints.add(lifeExperiencePoints);
    }

    private static BigDecimal calculateWorkExperiencePoints(List<ExperienceCalculation> experienceCalculations,
                                                            Calculation calculation) {
        return experienceCalculations
                .stream()
                .map(experienceCalculation -> calculateWorkExperiencePointsFor(experienceCalculation, calculation))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static BigDecimal calculateWorkExperiencePointsFor(ExperienceCalculation experienceCalculation,
                                                               Calculation calculation) {
        Experience experience = experienceCalculation.getExperience();
        Optional<DateRange> effectiveDateRange = resolveEffectiveDateRange(experience.getStartDate(),
                                                                           experience.getEndDate(),
                                                                           calculation);
        if (effectiveDateRange.isEmpty()) {
            return BigDecimal.ZERO;
        }

        BigDecimal workloadFactor = percentToFactor(experience.getPercent());
        BigDecimal annualPoints = experience.getType().getPointsByRelevancy(experienceCalculation.getRelevancy());

        return calculatePointsForDays(annualPoints, workloadFactor, effectiveDateRange.get().days());
    }

    private static BigDecimal calculateLifeExperiencePoints(List<ExperienceCalculation> experienceCalculations,
                                                            Calculation calculation) {
        DateRange calculationWindow = resolveCalculationWindow(calculation);
        List<WorkPeriod> workPeriods = extractWorkPeriods(experienceCalculations, calculation, calculationWindow);
        List<DateRange> degreePeriods = extractDegreePeriods(calculation, calculationWindow);
        List<DateRange> timelineSegments = splitIntoTimelineSegments(calculationWindow, workPeriods, degreePeriods);

        return timelineSegments
                .stream()
                .map(segment -> calculateLifeExperiencePointsFor(segment, workPeriods, degreePeriods))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Maps each experience to a {@link WorkPeriod} clamped to the calculation
     * window, excluding any experiences that fall completely outside the window or
     * start after the calculation end date.
     */
    private static List<WorkPeriod> extractWorkPeriods(List<ExperienceCalculation> experienceCalculations,
                                                       Calculation calculation, DateRange calculationWindow) {
        return experienceCalculations
                .stream()
                .map(ExperienceCalculation::getExperience)
                .map(experience -> toWorkPeriod(experience, calculation, calculationWindow))
                .flatMap(Optional::stream)
                .toList();
    }

    /**
     * Maps each degree in the calculation to a {@link DateRange} clamped to the
     * calculation window, excluding any degrees that fall completely outside the
     * window or start after the calculation end date.
     */
    private static List<DateRange> extractDegreePeriods(Calculation calculation, DateRange calculationWindow) {
        return Optional
                .ofNullable(calculation.getDegreeCalculations())
                .orElse(List.of())
                .stream()
                .map(DegreeCalculation::getDegree)
                .map(degree -> clampToCalculationWindow(degree.getStartDate(),
                                                        degree.getEndDate(),
                                                        calculation,
                                                        calculationWindow))
                .flatMap(Optional::stream)
                .toList();
    }

    private static Optional<WorkPeriod> toWorkPeriod(Experience experience, Calculation calculation,
                                                     DateRange calculationWindow) {
        return clampToCalculationWindow(experience.getStartDate(),
                                        experience.getEndDate(),
                                        calculation,
                                        calculationWindow)
                .map(clampedRange -> new WorkPeriod(clampedRange, experience.getPercent()));
    }

    private static Optional<DateRange> clampToCalculationWindow(LocalDate startDate, LocalDate endDate,
                                                                Calculation calculation, DateRange calculationWindow) {
        return resolveEffectiveDateRange(startDate, endDate, calculation).flatMap(calculationWindow::intersection);
    }

    /**
     * Splits the calculation window into consecutive, non-overlapping
     * {@link DateRange} segments at every unique start and end date of the window,
     * work periods, and degree periods. Within each resulting segment, the active
     * workload and degree coverage remain constant.
     */
    private static List<DateRange> splitIntoTimelineSegments(DateRange calculationWindow, List<WorkPeriod> workPeriods,
                                                             List<DateRange> degreePeriods) {
        List<DateRange> allRanges = new ArrayList<>();

        allRanges.add(calculationWindow);
        allRanges.addAll(degreePeriods);
        workPeriods.forEach(workPeriod -> allRanges.add(workPeriod.dateRange()));

        List<LocalDate> sortedUniqueDates = allRanges
                .stream()
                .flatMap(range -> Stream.of(range.start(), range.end()))
                .distinct()
                .sorted()
                .toList();

        List<DateRange> segments = new ArrayList<>();
        for (int i = 0; i < sortedUniqueDates.size() - 1; i++) {
            segments.add(new DateRange(sortedUniqueDates.get(i), sortedUniqueDates.get(i + 1)));
        }
        return segments;
    }

    private static BigDecimal calculateLifeExperiencePointsFor(DateRange segment, List<WorkPeriod> workPeriods,
                                                               List<DateRange> degreePeriods) {
        // Partial overlaps are impossible here: splitIntoTimelineSegments cuts at every
        // degree's start
        // and end date, so each segment is either completely covered by a degree or
        // completely uncovered.
        if (isCoveredByDegree(segment, degreePeriods)) {
            return BigDecimal.ZERO;
        }

        int activeWorkPercent = getActiveWorkloadPercent(segment, workPeriods);
        int lifeExperiencePercent = FULL_WORKLOAD_PERCENT - activeWorkPercent;

        if (lifeExperiencePercent <= 0) {
            return BigDecimal.ZERO;
        }

        return calculatePointsForDays(LIFE_EXPERIENCE_POINTS_PER_YEAR,
                                      percentToFactor(lifeExperiencePercent),
                                      segment.days());
    }

    private static boolean isCoveredByDegree(DateRange segment, List<DateRange> degreePeriods) {
        return degreePeriods.stream().anyMatch(degree -> overlaps(segment, degree));
    }

    private static int getActiveWorkloadPercent(DateRange segment, List<WorkPeriod> workPeriods) {
        return workPeriods
                .stream()
                .filter(work -> overlaps(segment, work.dateRange()))
                .mapToInt(WorkPeriod::percent)
                .sum();
    }

    private static DateRange resolveCalculationWindow(Calculation calculation) {
        return new DateRange(calculation.getMember().getFifteenthBirthday(), calculation.getEndDate());
    }

    private static Optional<DateRange> resolveEffectiveDateRange(LocalDate startDate, LocalDate endDate,
                                                                 Calculation calculation) {
        LocalDate effectiveEndDate = resolveEffectiveEndDate(endDate, calculation.getEndDate());
        if (!startDate.isBefore(effectiveEndDate)) {
            return Optional.empty();
        }
        return Optional.of(new DateRange(startDate, effectiveEndDate));
    }

    private static LocalDate resolveEffectiveEndDate(LocalDate endDate, LocalDate maxEndDate) {
        if (endDate == null || endDate.isAfter(maxEndDate)) {
            return maxEndDate;
        }
        return endDate;
    }

    private static boolean overlaps(DateRange first, DateRange second) {
        return first.intersection(second).isPresent();
    }

    private static BigDecimal calculatePointsForDays(BigDecimal annualPoints, BigDecimal factor, long days) {
        BigDecimal years = BigDecimal.valueOf(days).divide(DAYS_PER_YEAR, MathContext.DECIMAL128);
        return annualPoints.multiply(factor).multiply(years);
    }

    private static BigDecimal percentToFactor(int percent) {
        return BigDecimal.valueOf(percent, 2);
    }

    public List<ExperienceCalculation> getByCalculationId(Long calculationId) {
        return experienceCalculationPersistenceService.getByCalculationId(calculationId);
    }

    public List<ExperienceCalculation> getByExperienceId(Long experienceId) {
        return experienceCalculationPersistenceService.getByExperienceId(experienceId);
    }

    @Override
    public ExperienceCalculation create(ExperienceCalculation experienceCalculation) {
        experienceCalculationValidationService.validateOnCreate(experienceCalculation);
        validateNoDuplicateExperience(experienceCalculation);
        return experienceCalculationPersistenceService.save(experienceCalculation);
    }

    @Override
    public ExperienceCalculation update(Long id, ExperienceCalculation experienceCalculation) {
        experienceCalculationValidationService.validateOnUpdate(id, experienceCalculation);
        validateNoDuplicateExperience(experienceCalculation);
        return experienceCalculationPersistenceService.save(experienceCalculation);
    }

    public List<ExperienceCalculation> createExperienceCalculations(Calculation calculation) {
        return calculation.getExperienceCalculations().stream().map(experienceCalculation -> {
            experienceCalculation.setCalculation(calculation);
            return create(experienceCalculation);
        }).toList();
    }

    public List<ExperienceCalculation> updateExperienceCalculations(Calculation calculation) {
        List<ExperienceCalculation> existingCalculations = this.getByCalculationId(calculation.getId());

        List<ExperienceCalculation> savedCalculations = calculation
                .getExperienceCalculations()
                .stream()
                .map(experienceCalculation -> {
                    experienceCalculation.setCalculation(calculation);
                    return experienceCalculation.getId() == null ? this.create(experienceCalculation)
                            : this.update(experienceCalculation.getId(), experienceCalculation);
                })
                .toList();
        deleteRemovedExperienceCalculations(existingCalculations, savedCalculations);

        return savedCalculations;
    }

    private void validateNoDuplicateExperience(ExperienceCalculation experienceCalculation) {
        List<ExperienceCalculation> existingForExperience = getByExperienceId(experienceCalculation
                .getExperience()
                .getId());
        experienceCalculationValidationService
                .validateDuplicateExperienceId(experienceCalculation, existingForExperience);
    }

    private void deleteRemovedExperienceCalculations(List<ExperienceCalculation> existingCalculations,
                                                     List<ExperienceCalculation> savedCalculations) {
        List<Long> removedIds = existingCalculations
                .stream()
                .filter(existing -> !savedCalculations.contains(existing))
                .map(ExperienceCalculation::getId)
                .toList();

        experienceCalculationPersistenceService.deleteAllById(removedIds);
    }
}