package ch.puzzle.pcts.service.business;

import ch.puzzle.pcts.model.calculation.Calculation;
import ch.puzzle.pcts.model.calculation.CalculationState;
import ch.puzzle.pcts.model.calculation.experiencecalculation.ExperienceCalculation;
import ch.puzzle.pcts.model.experience.Experience;
import ch.puzzle.pcts.service.persistence.ExperienceCalculationPersistenceService;
import ch.puzzle.pcts.service.validation.ExperienceCalculationValidationService;
import ch.puzzle.pcts.util.DateRange;
import java.math.BigDecimal;
import java.math.MathContext;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;

@Service
public class ExperienceCalculationBusinessService extends BusinessBase<ExperienceCalculation> {
    private static final BigDecimal DAYS_PER_YEAR = BigDecimal.valueOf(365);
    private static final BigDecimal LIFE_EXPERIENCE_POINTS_PER_YEAR = BigDecimal.ONE; // Relevancy of life experience is
                                                                                      // always poorly
    private static final int FULL_WORKLOAD_PERCENT = 100;
    private static final ZoneId ZURICH_ZONE = ZoneId.of("Europe/Zurich");

    private final ExperienceCalculationPersistenceService experienceCalculationPersistenceService;
    private final ExperienceCalculationValidationService experienceCalculationValidationService;
    private final DegreeBusinessService degreeBusinessService;

    private record WorkPeriod(DateRange dateRange, int percent) {
    }

    protected ExperienceCalculationBusinessService(ExperienceCalculationValidationService validationService,
                                                   ExperienceCalculationPersistenceService persistenceService,
                                                   DegreeBusinessService degreeBusinessService) {
        super(validationService, persistenceService);
        this.experienceCalculationPersistenceService = persistenceService;
        this.experienceCalculationValidationService = validationService;
        this.degreeBusinessService = degreeBusinessService;
    }

    public BigDecimal getExperiencePoints(Calculation calculation) {
        List<ExperienceCalculation> experienceCalculations = calculation.getExperienceCalculations();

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

    private BigDecimal calculateLifeExperiencePoints(List<ExperienceCalculation> experienceCalculations,
                                                     Calculation calculation) {
        DateRange calculationWindow = resolveCalculationWindow(calculation);
        List<WorkPeriod> workPeriods = extractWorkPeriods(experienceCalculations, calculation, calculationWindow);
        List<DateRange> degreePeriods = loadDegreePeriods(calculation, calculationWindow);
        List<DateRange> timelineSegments = splitIntoTimelineSegments(calculationWindow, workPeriods, degreePeriods);

        return timelineSegments
                .stream()
                .map(segment -> calculateLifeExperiencePointsFor(segment, workPeriods, degreePeriods))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static List<WorkPeriod> extractWorkPeriods(List<ExperienceCalculation> experienceCalculations,
                                                       Calculation calculation, DateRange calculationWindow) {
        return experienceCalculations
                .stream()
                .map(ExperienceCalculation::getExperience)
                .map(experience -> resolveEffectiveDateRange(experience.getStartDate(),
                                                             experience.getEndDate(),
                                                             calculation)
                        .flatMap(calculationWindow::intersection)
                        .map(clampedRange -> new WorkPeriod(clampedRange, experience.getPercent())))
                .flatMap(Optional::stream)
                .toList();
    }

    private List<DateRange> loadDegreePeriods(Calculation calculation, DateRange calculationWindow) {
        return degreeBusinessService
                .findAllByMember(calculation.getMember())
                .stream()
                .map(degree -> resolveEffectiveDateRange(degree.getStartDate(), degree.getEndDate(), calculation)
                        .flatMap(calculationWindow::intersection))
                .flatMap(Optional::stream)
                .toList();
    }

    private static List<DateRange> splitIntoTimelineSegments(DateRange calculationWindow, List<WorkPeriod> workPeriods,
                                                             List<DateRange> degreePeriods) {
        List<DateRange> allRanges = new ArrayList<>();

        allRanges.add(calculationWindow);
        allRanges.addAll(degreePeriods);
        workPeriods.forEach(workPeriod -> allRanges.add(workPeriod.dateRange()));

        List<LocalDate> sortedDates = allRanges
                .stream()
                .flatMap(range -> Stream.of(range.start(), range.end()))
                .distinct()
                .sorted()
                .toList();

        List<DateRange> segments = new ArrayList<>();
        for (int i = 0; i < sortedDates.size() - 1; i++) {
            segments.add(new DateRange(sortedDates.get(i), sortedDates.get(i + 1)));
        }
        return segments;
    }

    private static BigDecimal calculateLifeExperiencePointsFor(DateRange segment, List<WorkPeriod> workPeriods,
                                                               List<DateRange> degreePeriods) {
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
        LocalDate startDate = calculation.getMember().getFifteenthBirthday();
        LocalDate endDate = isArchived(calculation) ? defaultToToday(calculation.getDateOfArchival()) : today();
        return new DateRange(startDate, endDate);
    }

    private static Optional<DateRange> resolveEffectiveDateRange(LocalDate startDate, LocalDate endDate,
                                                                 Calculation calculation) {
        LocalDate effectiveEndDate = resolveEffectiveEndDate(endDate, calculation);
        if (!startDate.isBefore(effectiveEndDate)) {
            return Optional.empty();
        }
        return Optional.of(new DateRange(startDate, effectiveEndDate));
    }

    private static LocalDate resolveEffectiveEndDate(LocalDate endDate, Calculation calculation) {
        if (!isArchived(calculation)) {
            return defaultToToday(endDate);
        }

        LocalDate archivalDate = defaultToToday(calculation.getDateOfArchival());
        if (endDate == null || endDate.isAfter(archivalDate)) {
            return archivalDate;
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

    private static boolean isArchived(Calculation calculation) {
        return calculation.getState() == CalculationState.ARCHIVED;
    }

    private static LocalDate defaultToToday(LocalDate date) {
        return date != null ? date : today();
    }

    private static LocalDate today() {
        return LocalDate.now(ZURICH_ZONE);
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