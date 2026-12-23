package ch.puzzle.pcts.service.business;

import ch.puzzle.pcts.model.calculation.Calculation;
import ch.puzzle.pcts.model.calculation.CalculationState;
import ch.puzzle.pcts.model.calculation.experiencecalculation.ExperienceCalculation;
import ch.puzzle.pcts.model.degree.Degree;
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
import java.util.TreeSet;
import org.springframework.stereotype.Service;

@Service
public class ExperienceCalculationBusinessService extends BusinessBase<ExperienceCalculation> {
    private static final BigDecimal DAYS_PER_YEAR = BigDecimal.valueOf(365);
    private static final BigDecimal LIFE_EXPERIENCE_POINTS = BigDecimal.ONE; // Relevancy of life experience is always
                                                                             // poorly
    private static final int FULL_PERCENT = 100;
    private static final ZoneId ZURICH_ZONE = ZoneId.of("Europe/Zurich");

    private final ExperienceCalculationPersistenceService experienceCalculationPersistenceService;
    private final ExperienceCalculationValidationService experienceCalculationValidationService;
    private final DegreeBusinessService degreeBusinessService;

    private record ExperiencePeriod(DateRange range, int percent) {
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

        BigDecimal workPoints = calculateWorkPoints(experienceCalculations, calculation);
        BigDecimal lifePoints = calculateLifeExperiencePoints(experienceCalculations, calculation);

        return workPoints.add(lifePoints);
    }

    private BigDecimal calculateWorkPoints(List<ExperienceCalculation> experienceCalculations,
                                           Calculation calculation) {
        return experienceCalculations
                .stream()
                .map(ec -> calculateSingleWorkPoints(ec, calculation))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal calculateSingleWorkPoints(ExperienceCalculation experienceCalculation, Calculation calculation) {
        Experience experience = experienceCalculation.getExperience();
        Optional<DateRange> experienceRange = toDateRange(experience, calculation);
        if (experienceRange.isEmpty()) {
            return BigDecimal.ZERO;
        }

        BigDecimal workPercentFactor = BigDecimal.valueOf(experience.getPercent(), 2);
        BigDecimal relevancyPoints = experience.getType().getPointsByRelevancy(experienceCalculation.getRelevancy());

        return pointsForDays(relevancyPoints, workPercentFactor, experienceRange.get().days());
    }

    private BigDecimal calculateLifeExperiencePoints(List<ExperienceCalculation> experienceCalculations,
                                                     Calculation calculation) {
        LocalDate startDate = calculation.getMember().getFifteenthBirthday();
        LocalDate endDate = getCalculationEndDate(calculation);
        DateRange calculationWindow = new DateRange(startDate, endDate);

        List<ExperiencePeriod> experiencePeriods = experienceCalculations
                .stream()
                .map(ExperienceCalculation::getExperience)
                .map(exp -> toDateRange(exp, calculation)
                        .flatMap(calculationWindow::intersection)
                        .map(clampedRange -> new ExperiencePeriod(clampedRange, exp.getPercent())))
                .flatMap(Optional::stream)
                .toList();

        List<DateRange> degreeRanges = degreeBusinessService
                .findAllByMember(calculation.getMember())
                .stream()
                .map(degree -> toDateRange(degree, calculation).flatMap(calculationWindow::intersection))
                .flatMap(Optional::stream)
                .toList();

        List<LocalDate> timelinePoints = collectTimelinePoints(calculationWindow, experiencePeriods, degreeRanges);

        BigDecimal totalLifePoints = BigDecimal.ZERO;
        for (int i = 0; i < timelinePoints.size() - 1; i++) {
            DateRange segment = new DateRange(timelinePoints.get(i), timelinePoints.get(i + 1));
            totalLifePoints = totalLifePoints
                    .add(calculateLifeExperienceForSegment(segment, experiencePeriods, degreeRanges));
        }

        return totalLifePoints;
    }

    private static List<LocalDate> collectTimelinePoints(DateRange calculationWindow,
                                                         List<ExperiencePeriod> experiencePeriods,
                                                         List<DateRange> degreeRanges) {
        TreeSet<LocalDate> points = new TreeSet<>();
        points.add(calculationWindow.start());
        points.add(calculationWindow.end());

        for (ExperiencePeriod period : experiencePeriods) {
            points.add(period.range().start());
            points.add(period.range().end());
        }
        for (DateRange degreeRange : degreeRanges) {
            points.add(degreeRange.start());
            points.add(degreeRange.end());
        }

        return new ArrayList<>(points);
    }

    private static BigDecimal calculateLifeExperienceForSegment(DateRange segment,
                                                                List<ExperiencePeriod> experiencePeriods,
                                                                List<DateRange> degreeRanges) {
        boolean isCoveredByDegree = degreeRanges
                .stream()
                .anyMatch(degreeRange -> segment.intersection(degreeRange).isPresent());

        if (isCoveredByDegree) {
            return BigDecimal.ZERO;
        }

        int totalWorkPercent = experiencePeriods
                .stream()
                .filter(period -> segment.intersection(period.range()).isPresent())
                .mapToInt(ExperiencePeriod::percent)
                .sum();

        int remainingLifePercent = Math.max(0, FULL_PERCENT - totalWorkPercent);
        if (remainingLifePercent == 0) {
            return BigDecimal.ZERO;
        }

        BigDecimal lifeExperienceFactor = BigDecimal.valueOf(remainingLifePercent, 2);
        return pointsForDays(LIFE_EXPERIENCE_POINTS, lifeExperienceFactor, segment.days());
    }

    private static BigDecimal pointsForDays(BigDecimal basePoints, BigDecimal factor, long days) {
        BigDecimal years = BigDecimal.valueOf(days).divide(DAYS_PER_YEAR, MathContext.DECIMAL128);
        return basePoints.multiply(factor).multiply(years);
    }

    private Optional<DateRange> toDateRange(Degree degree, Calculation calculation) {
        return toDateRange(degree.getStartDate(), degree.getEndDate(), calculation);
    }

    private Optional<DateRange> toDateRange(Experience experience, Calculation calculation) {
        return toDateRange(experience.getStartDate(), experience.getEndDate(), calculation);
    }

    private Optional<DateRange> toDateRange(LocalDate startDate, LocalDate endDate, Calculation calculation) {
        LocalDate effectiveEnd;
        if (calculation.getState() == CalculationState.ARCHIVED) {
            LocalDate archivalDate = getOrToday(calculation.getDateOfArchival());
            effectiveEnd = (endDate == null || endDate.isAfter(archivalDate)) ? archivalDate : endDate;
        } else {
            effectiveEnd = getOrToday(endDate);
        }

        if (!startDate.isBefore(effectiveEnd)) {
            return Optional.empty();
        }
        return Optional.of(new DateRange(startDate, effectiveEnd));
    }

    private LocalDate getCalculationEndDate(Calculation calculation) {
        LocalDate endDate = calculation.getState() == CalculationState.ARCHIVED ? calculation.getDateOfArchival()
                : null;
        return getOrToday(endDate);
    }

    private LocalDate getOrToday(LocalDate date) {
        return date == null ? LocalDate.now(ZURICH_ZONE) : date;
    }

    public List<ExperienceCalculation> getByCalculationId(Long calculationId) {
        return experienceCalculationPersistenceService.getByCalculationId(calculationId);
    }

    public List<ExperienceCalculation> getByExperienceId(Long experienceId) {
        return experienceCalculationPersistenceService.getByExperienceId(experienceId);
    }

    @Override
    public ExperienceCalculation update(Long id, ExperienceCalculation experienceCalculation) {
        experienceCalculationValidationService.validateOnUpdate(id, experienceCalculation);
        List<ExperienceCalculation> existing = getByExperienceId(experienceCalculation.getExperience().getId());
        experienceCalculationValidationService.validateDuplicateExperienceId(experienceCalculation, existing);
        return experienceCalculationPersistenceService.save(experienceCalculation);
    }

    @Override
    public ExperienceCalculation create(ExperienceCalculation experienceCalculation) {
        experienceCalculationValidationService.validateOnCreate(experienceCalculation);
        List<ExperienceCalculation> existing = getByExperienceId(experienceCalculation.getExperience().getId());
        experienceCalculationValidationService.validateDuplicateExperienceId(experienceCalculation, existing);
        return experienceCalculationPersistenceService.save(experienceCalculation);
    }

    public List<ExperienceCalculation> createExperienceCalculations(Calculation calculation) {
        return calculation.getExperienceCalculations().stream().map(exp -> {
            exp.setCalculation(calculation);
            return create(exp);
        }).toList();
    }

    public List<ExperienceCalculation> updateExperienceCalculations(Calculation calculation) {
        List<ExperienceCalculation> existing = this.getByCalculationId(calculation.getId());

        List<ExperienceCalculation> updated = calculation.getExperienceCalculations().stream().map(exp -> {
            exp.setCalculation(calculation);
            return exp.getId() == null ? this.create(exp) : this.update(exp.getId(), exp);
        }).toList();
        deleteUnusedExperienceCalculations(existing, updated);

        return updated;
    }

    private void deleteUnusedExperienceCalculations(List<ExperienceCalculation> existing,
                                                    List<ExperienceCalculation> updated) {
        List<Long> unusedIds = existing
                .stream()
                .filter(ec -> !updated.contains(ec))
                .map(ExperienceCalculation::getId)
                .toList();

        experienceCalculationPersistenceService.deleteAllById(unusedIds);
    }
}