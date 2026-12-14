package ch.puzzle.pcts.service.business;

import static org.apache.commons.lang3.ObjectUtils.max;
import static org.apache.commons.lang3.ObjectUtils.min;

import ch.puzzle.pcts.model.calculation.Calculation;
import ch.puzzle.pcts.model.calculation.Relevancy;
import ch.puzzle.pcts.model.calculation.experiencecalculation.ExperienceCalculation;
import ch.puzzle.pcts.model.degree.Degree;
import ch.puzzle.pcts.model.experience.Experience;
import ch.puzzle.pcts.model.member.Member;
import ch.puzzle.pcts.service.persistence.ExperienceCalculationPersistenceService;
import ch.puzzle.pcts.service.validation.ExperienceCalculationValidationService;
import java.math.BigDecimal;
import java.math.MathContext;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class ExperienceCalculationBusinessService extends BusinessBase<ExperienceCalculation> {
    private final ExperienceCalculationPersistenceService experienceCalculationPersistenceService;
    private final ExperienceCalculationValidationService experienceCalculationValidationService;
    private final DegreeBusinessService degreeBusinessService;

    private static final BigDecimal DAYS_PER_YEAR = BigDecimal.valueOf(365);

    private record DegreeOverlapContext(LocalDate experienceStart, LocalDate experienceEnd, List<Degree> degrees) {
    }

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

    /*
     * The divisions are rounded to a DECIMAL128 digit because numbers with a
     * infinite amount of digits could cause a ArithmeticException
     */
    private BigDecimal calculatePoints(ExperienceCalculation calculation, List<Degree> degrees) {
        Experience experience = calculation.getExperience();
        Relevancy relevancy = calculation.getRelevancy();

        BigDecimal workExperience = getWorkExperience(experience, relevancy);

        BigDecimal lifeExperience = getLifeExperience(experience, degrees);

        return workExperience.add(lifeExperience);
    }

    private BigDecimal getLifeExperience(Experience experience, List<Degree> degrees) {
        BigDecimal lifeBasePoints = experience.getType().getLittleRelevantPoints();
        BigDecimal workPercentFactor = getWorkPercentFactor(experience);
        BigDecimal lifePercentFactor = BigDecimal.ONE.subtract(workPercentFactor);

        LocalDate startDate = experience.getStartDate();
        LocalDate endDate = getDateOrTodayIfDateIsNull(experience.getEndDate());

        long lifeExperienceDays = getLifeExperienceApplicableDays(new DegreeOverlapContext(startDate,
                                                                                           endDate,
                                                                                           degrees));

        BigDecimal lifeYears = BigDecimal.valueOf(lifeExperienceDays).divide(DAYS_PER_YEAR, MathContext.DECIMAL128);

        return lifeBasePoints.multiply(lifePercentFactor).multiply(lifeYears);
    }

    private static BigDecimal getWorkExperience(Experience experience, Relevancy relevancy) {
        BigDecimal workExperienceBasePoints = experience.getType().getPointsByRelevancy(relevancy);

        BigDecimal workPercentFactor = getWorkPercentFactor(experience);

        long days = experience
                .getStartDate()
                .until(getDateOrTodayIfDateIsNull(experience.getEndDate()), ChronoUnit.DAYS);

        BigDecimal years = BigDecimal.valueOf(days).divide(DAYS_PER_YEAR, MathContext.DECIMAL128);

        return workExperienceBasePoints.multiply(workPercentFactor).multiply(years);
    }

    private static BigDecimal getWorkPercentFactor(Experience experience) {
        return BigDecimal.valueOf(experience.getPercent(), 2);
    }

    private static LocalDate getDateOrTodayIfDateIsNull(LocalDate date) {
        if (date == null) {
            return LocalDate.now();
        }
        return date;
    }

    private static long getDaysWithDegreeWork(DegreeOverlapContext degreeOverlapContext) {
        if (degreeOverlapContext.degrees().isEmpty()) {
            return 0;
        }

        List<Degree> relevantDegrees = overlappingDegrees(degreeOverlapContext)
                .stream()
                .sorted(Comparator.comparing(Degree::getStartDate))
                .toList();

        long days = 0;
        LocalDate countedUpTo = degreeOverlapContext.experienceStart();
        for (Degree degree : relevantDegrees) {
            LocalDate degreeEnd = getDateOrTodayIfDateIsNull(degree.getEndDate());

            LocalDate maxDate = max(degree.getStartDate(), countedUpTo);
            LocalDate minDate = min(degreeEnd, degreeOverlapContext.experienceEnd());

            if (minDate.isAfter(maxDate)) {
                days += ChronoUnit.DAYS.between(maxDate, minDate);
                countedUpTo = max(countedUpTo, minDate);
            }
        }

        return days;
    }

    private static long getLifeExperienceApplicableDays(DegreeOverlapContext degreeOverlapContext) {
        if (!degreeOverlapContext.experienceStart().isBefore(degreeOverlapContext.experienceEnd())) {
            return 0;
        }

        long totalDays = ChronoUnit.DAYS
                .between(degreeOverlapContext.experienceStart(), degreeOverlapContext.experienceEnd());
        long daysWithDegree = getDaysWithDegreeWork(degreeOverlapContext);

        return totalDays - daysWithDegree;
    }

    private static List<Degree> overlappingDegrees(DegreeOverlapContext degreeOverlapContext) {
        return degreeOverlapContext.degrees().stream().filter(degree -> {
            LocalDate end = getDateOrTodayIfDateIsNull(degree.getEndDate());
            return !degree.getStartDate().isAfter(degreeOverlapContext.experienceEnd())
                   && !end.isBefore(degreeOverlapContext.experienceStart());
        }).toList();
    }
}
