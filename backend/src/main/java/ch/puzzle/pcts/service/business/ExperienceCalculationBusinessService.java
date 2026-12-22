package ch.puzzle.pcts.service.business;

import ch.puzzle.pcts.model.calculation.Calculation;
import ch.puzzle.pcts.model.calculation.CalculationState;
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

    public List<ExperienceCalculation> getByCalculationId(Long calculationId) {
        return experienceCalculationPersistenceService.getByCalculationId(calculationId);
    }

    public List<ExperienceCalculation> getByExperienceId(Long experienceId) {
        return experienceCalculationPersistenceService.getByExperienceId(experienceId);
    }

    public BigDecimal getExperiencePoints(Calculation calculation) {
        List<ExperienceCalculation> experienceCalculations = calculation.getExperienceCalculations();

        if (experienceCalculations.isEmpty()) {
            return BigDecimal.ZERO;
        }

        Member member = calculation.getMember();
        DateRanges degreeRanges = toDegreeDateRanges(degreeBusinessService.findAllByMember(member));

        BigDecimal mostlyWorkExperience = experienceCalculations
                .stream()
                .map(experienceCalculation -> calculatePoints(experienceCalculation, degreeRanges, calculation))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal lifeExperienceInGap = calculatePointsInGap(experienceCalculations,
                                                              degreeRanges,
                                                              member.getFifteenthBirthday(),
                                                              calculation);

        return mostlyWorkExperience.add(lifeExperienceInGap);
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
        // remove all created/updated experience calculations from the list
        existing.removeAll(updated);

        // delete the remaining, which are unused
        experienceCalculationPersistenceService
                .deleteAllById(existing.stream().map(ExperienceCalculation::getId).toList());
    }

    private BigDecimal calculatePoints(ExperienceCalculation experienceCalculation, DateRanges degreeRanges,
                                       Calculation calculation) {
        Experience experience = experienceCalculation.getExperience();
        BigDecimal workPercentFactor = getWorkPercentFactor(experience);
        BigDecimal relevancyPoints = experience.getType().getPointsByRelevancy(experienceCalculation.getRelevancy());

        DateRange experienceRange = toDateRange(experience, calculation);
        BigDecimal workExperience = pointsForDays(relevancyPoints, workPercentFactor, experienceRange.days());

        BigDecimal lifeExperienceFactor = BigDecimal.ONE.subtract(workPercentFactor).max(BigDecimal.ZERO);
        long lifeExperienceDays = getUncoveredDays(experienceRange, degreeRanges);
        BigDecimal lifeExperience = pointsForDays(LIFE_EXPERIENCE_POINTS, lifeExperienceFactor, lifeExperienceDays);

        return workExperience.add(lifeExperience);
    }

    private BigDecimal calculatePointsInGap(List<ExperienceCalculation> experienceCalculations, DateRanges degreeRanges,
                                            LocalDate startDate, Calculation calculation) {
        LocalDate windowEndDate = endDateOfCalculationWindow(calculation);

        DateRange calculationWindow = toDateRange(startDate, windowEndDate);
        DateRanges coveredRanges = combineCoveredRanges(experienceCalculations, degreeRanges, calculation);
        long daysInGap = getUncoveredDays(calculationWindow, coveredRanges);

        return pointsForDays(LIFE_EXPERIENCE_POINTS, BigDecimal.ONE, daysInGap);
    }

    private DateRanges combineCoveredRanges(List<ExperienceCalculation> experienceCalculations, DateRanges degreeRanges,
                                            Calculation calculation) {
        Stream<DateRange> experienceRanges = experienceCalculations
                .stream()
                .map(ExperienceCalculation::getExperience)
                .map(experience -> toDateRange(experience, calculation));

        return new DateRanges(Stream.concat(experienceRanges, degreeRanges.dateRanges().stream()).toList());
    }

    private DateRanges toDegreeDateRanges(List<Degree> degrees) {
        return new DateRanges(degrees.stream().map(this::toDateRange).toList());
    }

    private static long getUncoveredDays(DateRange range, DateRanges coveredRanges) {
        List<DateRange> overlappingRanges = filterIntersections(range, coveredRanges);
        return range.days() - new DateRanges(overlappingRanges).unionDays();
    }

    private static List<DateRange> filterIntersections(DateRange range, DateRanges ranges) {
        return ranges.dateRanges().stream().map(range::intersection).flatMap(Optional::stream).toList();
    }

    private static BigDecimal pointsForDays(BigDecimal basePoints, BigDecimal factor, long days) {
        BigDecimal years = BigDecimal.valueOf(days).divide(DAYS_PER_YEAR, MathContext.DECIMAL128);
        return basePoints.multiply(factor).multiply(years);
    }

    private DateRange toDateRange(Experience experience, Calculation calculation) {
        return toDateRange(experience.getStartDate(), decideEndDateByState(calculation, experience));
    }

    private DateRange toDateRange(Degree degree) {
        return toDateRange(degree.getStartDate(), degree.getEndDate());
    }

    private DateRange toDateRange(LocalDate startDate, LocalDate endDate) {
        return new DateRange(startDate, endDate != null ? endDate : today());
    }

    private static LocalDate endDateOfCalculationWindow(Calculation calculation) {
        return calculation.getState() == CalculationState.ARCHIVED ? calculation.getDateOfArchival() : today();
    }

    private static LocalDate decideEndDateByState(Calculation calculation, Experience experience) {
        if (calculation.getState() == CalculationState.ARCHIVED) {
            return calculation.getDateOfArchival();
        }

        return experience.getEndDate() != null ? experience.getEndDate() : today();
    }

    private static LocalDate today() {
        return LocalDate.now(ZURICH_ZONE);
    }

    private static BigDecimal getWorkPercentFactor(Experience experience) {
        return BigDecimal.valueOf(experience.getPercent(), 2);
    }
}
