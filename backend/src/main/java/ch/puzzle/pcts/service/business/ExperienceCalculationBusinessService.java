package ch.puzzle.pcts.service.business;

import ch.puzzle.pcts.model.calculation.Calculation;
import ch.puzzle.pcts.model.calculation.CalculationState;
import ch.puzzle.pcts.model.calculation.experiencecalculation.ExperienceCalculation;
import ch.puzzle.pcts.model.degree.Degree;
import ch.puzzle.pcts.model.experience.Experience;
import ch.puzzle.pcts.service.persistence.ExperienceCalculationPersistenceService;
import ch.puzzle.pcts.service.validation.ExperienceCalculationValidationService;
import ch.puzzle.pcts.util.DateRange;
import ch.puzzle.pcts.util.DateRanges;
import java.math.BigDecimal;
import java.math.MathContext;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;

@Service
public class ExperienceCalculationBusinessService extends BusinessBase<ExperienceCalculation> {
    private static final BigDecimal DAYS_PER_YEAR = BigDecimal.valueOf(365);
    private static final BigDecimal LIFE_EXPERIENCE_POINTS = BigDecimal.ONE; // Relevancy of life experience is always
                                                                             // poorly
    private static final ZoneId ZURICH_ZONE = ZoneId.of("Europe/Zurich");

    private final ExperienceCalculationPersistenceService experienceCalculationPersistenceService;
    private final ExperienceCalculationValidationService experienceCalculationValidationService;
    private final DegreeBusinessService degreeBusinessService;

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

        if (experienceCalculations.isEmpty()) {
            return BigDecimal.ZERO;
        }

        List<Degree> degrees = degreeBusinessService.findAllByMember(calculation.getMember());
        DateRanges degreeRanges = new DateRanges(degrees.stream().map(this::toDateRange).toList());

        BigDecimal experiencePoints = experienceCalculations
                .stream()
                .map(ec -> calculateExperiencePoints(ec, degreeRanges, calculation))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal gapPoints = calculateGapPoints(experienceCalculations, degreeRanges, calculation);

        return experiencePoints.add(gapPoints);
    }

    private BigDecimal calculateExperiencePoints(ExperienceCalculation experienceCalculation, DateRanges degreeRanges,
                                                 Calculation calculation) {
        Experience experience = experienceCalculation.getExperience();
        DateRange experienceRange = toDateRange(experience, calculation);

        BigDecimal workPercentFactor = BigDecimal.valueOf(experience.getPercent(), 2);
        BigDecimal relevancyPoints = experience.getType().getPointsByRelevancy(experienceCalculation.getRelevancy());
        BigDecimal workPoints = pointsForDays(relevancyPoints, workPercentFactor, experienceRange.days());

        BigDecimal lifeExperienceFactor = BigDecimal.ONE.subtract(workPercentFactor).max(BigDecimal.ZERO);
        long lifeExperienceDays = getUncoveredDays(experienceRange, degreeRanges);
        BigDecimal lifePoints = pointsForDays(LIFE_EXPERIENCE_POINTS, lifeExperienceFactor, lifeExperienceDays);

        return workPoints.add(lifePoints);
    }

    private BigDecimal calculateGapPoints(List<ExperienceCalculation> experienceCalculations, DateRanges degreeRanges,
                                          Calculation calculation) {
        LocalDate startDate = calculation.getMember().getFifteenthBirthday();
        LocalDate endDate = getCalculationEndDate(calculation);
        DateRange calculationWindow = new DateRange(startDate, endDate);

        List<DateRange> coveredRanges = Stream
                .concat(experienceCalculations.stream().map(ec -> toDateRange(ec.getExperience(), calculation)),
                        degreeRanges.dateRanges().stream())
                .toList();

        long daysInGap = getUncoveredDays(calculationWindow, new DateRanges(coveredRanges));
        return pointsForDays(LIFE_EXPERIENCE_POINTS, BigDecimal.ONE, daysInGap);
    }

    private static long getUncoveredDays(DateRange window, DateRanges coveredRanges) {
        List<DateRange> overlappingRanges = coveredRanges
                .dateRanges()
                .stream()
                .map(window::intersection)
                .flatMap(Optional::stream)
                .toList();

        return window.days() - new DateRanges(overlappingRanges).unionDays();
    }

    private static BigDecimal pointsForDays(BigDecimal basePoints, BigDecimal factor, long days) {
        BigDecimal years = BigDecimal.valueOf(days).divide(DAYS_PER_YEAR, MathContext.DECIMAL128);
        return basePoints.multiply(factor).multiply(years);
    }

    private DateRange toDateRange(Experience experience, Calculation calculation) {
        LocalDate endDate = calculation.getState() == CalculationState.ARCHIVED ? calculation.getDateOfArchival()
                : getOrToday(experience.getEndDate());
        return new DateRange(experience.getStartDate(), endDate);
    }

    private DateRange toDateRange(Degree degree) {
        return new DateRange(degree.getStartDate(), getOrToday(degree.getEndDate()));
    }

    private LocalDate getCalculationEndDate(Calculation calculation) {
        return calculation.getState() == CalculationState.ARCHIVED ? calculation.getDateOfArchival()
                : LocalDate.now(ZURICH_ZONE);
    }

    private LocalDate getOrToday(LocalDate date) {
        return date != null ? date : LocalDate.now(ZURICH_ZONE);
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
