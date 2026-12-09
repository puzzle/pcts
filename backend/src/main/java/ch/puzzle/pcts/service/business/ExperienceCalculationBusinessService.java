package ch.puzzle.pcts.service.business;

import ch.puzzle.pcts.model.calculation.Calculation;
import ch.puzzle.pcts.model.calculation.Relevancy;
import ch.puzzle.pcts.model.calculation.experiencecalculation.ExperienceCalculation;
import ch.puzzle.pcts.model.degree.Degree;
import ch.puzzle.pcts.model.experience.Experience;
import ch.puzzle.pcts.model.experiencetype.ExperienceType;
import ch.puzzle.pcts.service.persistence.ExperienceCalculationPersistenceService;
import ch.puzzle.pcts.service.validation.ExperienceCalculationValidationService;
import java.math.BigDecimal;
import java.math.MathContext;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class ExperienceCalculationBusinessService extends BusinessBase<ExperienceCalculation> {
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

    public BigDecimal getExperiencePoints(Long id) {
        List<ExperienceCalculation> experienceCalculations = getByCalculationId(id);
        return experienceCalculations.stream().map(this::calculatePoints).reduce(BigDecimal.ZERO, BigDecimal::add);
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
    private BigDecimal calculatePoints(ExperienceCalculation calculation) {
        Experience experience = calculation.getExperience();
        ExperienceType type = experience.getType();
        Relevancy relevancy = calculation.getRelevancy();

        BigDecimal workExperienceBasePoints = type.getPointsByRelevancy(relevancy);

        // LifeExperience Base points are always one for Berufserfahrung,
        // value for Praktika and similar are tbd
        BigDecimal lifeBasePoints = type.getLittleRelevantPoints();
        BigDecimal workPercentFactor = BigDecimal
                .valueOf(experience.getPercent())
                .divide(BigDecimal.valueOf(100), MathContext.DECIMAL128);

        BigDecimal lifePercentFactor = BigDecimal.ONE.subtract(workPercentFactor);

        long days = experience
                .getStartDate()
                .until(getDateOrTodayIfDateIsNull(experience.getEndDate()), ChronoUnit.DAYS);

        BigDecimal years = BigDecimal.valueOf(days).divide(BigDecimal.valueOf(365), MathContext.DECIMAL128);

        BigDecimal workExperience = workExperienceBasePoints.multiply(workPercentFactor).multiply(years);

        LocalDate startDate = experience.getStartDate();
        LocalDate endDate = getDateOrTodayIfDateIsNull(experience.getEndDate());

        List<Degree> degrees = degreeBusinessService.findAllByMember(experience.getMember());

        long lifeExperienceDays = getLifeExperienceApplicableDays(startDate, endDate, degrees);

        BigDecimal lifeYears = BigDecimal
                .valueOf(lifeExperienceDays)
                .divide(BigDecimal.valueOf(365), MathContext.DECIMAL128);

        BigDecimal lifeExperience = lifeBasePoints.multiply(lifePercentFactor).multiply(lifeYears);

        return workExperience.add(lifeExperience);
    }

    private LocalDate getDateOrTodayIfDateIsNull(LocalDate date) {
        if (date == null) {
            return LocalDate.now();
        }
        return date;
    }

    private long getDaysWithDegreeWork(LocalDate experienceStart, LocalDate experienceEnd, List<Degree> degrees) {

        long daysWithDegree = 0;
        LocalDate currentDate = experienceStart;

        while (currentDate.isBefore(experienceEnd)) {
            boolean hasDegree = false;

            for (Degree degree : degrees) {
                LocalDate degreeStart = degree.getStartDate();
                LocalDate degreeEnd = getDateOrTodayIfDateIsNull(degree.getEndDate());

                if (!currentDate.isBefore(degreeStart) && currentDate.isBefore(degreeEnd)) {
                    hasDegree = true;
                    break;
                }
            }

            if (hasDegree) {
                daysWithDegree++;
            }

            currentDate = currentDate.plusDays(1);
        }

        return daysWithDegree;
    }

    private long getLifeExperienceApplicableDays(LocalDate experienceStart, LocalDate experienceEnd,
                                                 List<Degree> degrees) {

        if (!experienceStart.isBefore(experienceEnd)) {
            return 0;
        }

        long totalDays = ChronoUnit.DAYS.between(experienceStart, experienceEnd);
        long daysWithDegree = getDaysWithDegreeWork(experienceStart, experienceEnd, degrees);

        return totalDays - daysWithDegree;
    }
}
