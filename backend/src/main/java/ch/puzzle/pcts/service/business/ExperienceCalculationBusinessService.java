package ch.puzzle.pcts.service.business;

import ch.puzzle.pcts.model.calculation.Calculation;
import ch.puzzle.pcts.model.calculation.experiencecalculation.ExperienceCalculation;
import ch.puzzle.pcts.model.degree.Degree;
import ch.puzzle.pcts.model.experience.Experience;
import ch.puzzle.pcts.model.member.Member;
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
import org.springframework.stereotype.Service;

@Service
public class ExperienceCalculationBusinessService extends BusinessBase<ExperienceCalculation> {
    private final ExperienceCalculationPersistenceService experienceCalculationPersistenceService;
    private final ExperienceCalculationValidationService experienceCalculationValidationService;
    private final DegreeBusinessService degreeBusinessService;

    private static final BigDecimal DAYS_PER_YEAR = BigDecimal.valueOf(365);

    protected ExperienceCalculationBusinessService(ExperienceCalculationValidationService validationService,
                                                   ExperienceCalculationPersistenceService persistenceService,
                                                   DegreeBusinessService degreeBusinessService) {
        super(validationService, persistenceService);
        this.experienceCalculationPersistenceService = persistenceService;
        this.experienceCalculationValidationService = validationService;
        this.degreeBusinessService = degreeBusinessService;
    }

    public List<ExperienceCalculation> getByCalculationId(Long calculationId) {
        return experienceCalculationPersistenceService.getByCalculationId(calculationId);
    }

    public List<ExperienceCalculation> getByExperienceId(Long experienceId) {
        return experienceCalculationPersistenceService.getByExperienceId(experienceId);
    }

    public BigDecimal getExperiencePoints(Long id) {
        List<ExperienceCalculation> experienceCalculations = getByCalculationId(id);

        if (experienceCalculations.isEmpty()) {
            return BigDecimal.ZERO;
        }

        Member member = experienceCalculations.getFirst().getCalculation().getMember();
        List<Degree> degrees = degreeBusinessService.findAllByMember(member);

        return experienceCalculations
                .stream()
                .map(experienceCalculation -> calculatePoints(experienceCalculation, degrees))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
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

        List<ExperienceCalculation> experienceCalculations = calculation
                .getExperienceCalculations()
                .stream()
                .map(exp -> {
                    exp.setCalculation(calculation);
                    return exp.getId() == null ? this.create(exp) : this.update(exp.getId(), exp);
                })
                .toList();
        deleteUnusedExperienceCalculations(existing, experienceCalculations);

        return experienceCalculations;
    }

    private void deleteUnusedExperienceCalculations(List<ExperienceCalculation> existing,
                                                    List<ExperienceCalculation> updated) {
        // remove all created/updated degree calculations from the list
        existing.removeAll(updated);

        // delete the remaining, which are unused
        experienceCalculationPersistenceService
                .deleteAllById(existing.stream().map(ExperienceCalculation::getId).toList());
    }

    private BigDecimal calculatePoints(ExperienceCalculation experienceCalculation, List<Degree> degrees) {
        Experience experience = experienceCalculation.getExperience();
        BigDecimal workPercentFactor = getWorkPercentFactor(experience);

        BigDecimal experienceCalculationRelevancyPoints = experience
                .getType()
                .getPointsByRelevancy(experienceCalculation.getRelevancy());

        DateRange experienceRange = toDateRange(experience);
        BigDecimal workExperience = pointsForDays(experienceCalculationRelevancyPoints,
                                                  workPercentFactor,
                                                  experienceRange.days());

        BigDecimal lifeExperiencePoints = BigDecimal.ONE; // Relevancy of life experience is always poorly
        BigDecimal lifeExperienceFactor = BigDecimal.ONE.subtract(workPercentFactor).max(BigDecimal.ZERO);
        DateRanges degreeRanges = new DateRanges(degrees.stream().map(this::toDateRange).toList());
        BigDecimal lifeExperience = pointsForDays(lifeExperiencePoints,
                                                  lifeExperienceFactor,
                                                  getLifeExperienceApplicableDays(experienceRange, degreeRanges));

        return workExperience.add(lifeExperience);
    }

    private static BigDecimal pointsForDays(BigDecimal basePoints, BigDecimal factor, long days) {
        BigDecimal years = BigDecimal.valueOf(days).divide(DAYS_PER_YEAR, MathContext.DECIMAL128);
        return basePoints.multiply(factor).multiply(years);
    }

    private long getLifeExperienceApplicableDays(DateRange experienceRange, DateRanges degreeRanges) {
        if (experienceRange.start().isAfter(experienceRange.end())) {
            return 0;
        }

        List<DateRange> overlappingDegrees = filterIntersections(experienceRange, degreeRanges);

        return experienceRange.days() - new DateRanges(overlappingDegrees).unionDays();
    }

    private static List<DateRange> filterIntersections(DateRange range, DateRanges ranges) {
        return ranges.dateRanges().stream().map(range::intersection).flatMap(Optional::stream).toList();
    }

    private DateRange toDateRange(Experience experience) {
        return toDateRange(experience.getStartDate(), experience.getEndDate());
    }

    private DateRange toDateRange(Degree degree) {
        return toDateRange(degree.getStartDate(), degree.getEndDate());
    }

    private DateRange toDateRange(LocalDate startDate, LocalDate endDate) {
        return new DateRange(startDate, endDate != null ? endDate : LocalDate.now(ZoneId.of("Europe/Zurich")));
    }

    private static BigDecimal getWorkPercentFactor(Experience experience) {
        return BigDecimal.valueOf(experience.getPercent(), 2);
    }
}
