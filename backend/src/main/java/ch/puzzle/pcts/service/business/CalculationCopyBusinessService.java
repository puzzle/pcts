package ch.puzzle.pcts.service.business;

import ch.puzzle.pcts.model.Model;
import ch.puzzle.pcts.model.calculation.Calculation;
import ch.puzzle.pcts.model.calculation.degreecalculation.DegreeCalculation;
import ch.puzzle.pcts.model.calculation.experiencecalculation.ExperienceCalculation;
import ch.puzzle.pcts.model.member.Member;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import org.springframework.stereotype.Service;

@Service
public class CalculationCopyBusinessService {
    private final CalculationBusinessService calculationBusinessService;
    private final CalculationTemplateBusinessService calculationTemplateBusinessService;

    public CalculationCopyBusinessService(CalculationBusinessService calculationBusinessService,
                                          CalculationTemplateBusinessService calculationTemplateBusinessService) {
        this.calculationBusinessService = calculationBusinessService;
        this.calculationTemplateBusinessService = calculationTemplateBusinessService;
    }

    public Calculation getCopyById(Long id, Long roleId) {
        Calculation ratedCalculation = calculationBusinessService.getById(id);
        Member member = ratedCalculation.getMember();
        Calculation unratedCalculation = calculationTemplateBusinessService
                .getCalculationTemplate(member.getId(), roleId);

        List<ExperienceCalculation> experienceCalculations = copyExperienceRatings(unratedCalculation,
                                                                                   ratedCalculation);
        List<DegreeCalculation> degreeCalculations = copyDegreeRatings(unratedCalculation, ratedCalculation);

        unratedCalculation.setExperienceCalculations(experienceCalculations);
        unratedCalculation.setDegreeCalculations(degreeCalculations);

        return unratedCalculation;
    }

    private List<ExperienceCalculation> copyExperienceRatings(Calculation unratedCalculation,
                                                              Calculation ratedCalculation) {
        List<ExperienceCalculation> unratedExperienceCalculations = unratedCalculation.getExperienceCalculations();
        List<ExperienceCalculation> ratedExperienceCalculations = ratedCalculation.getExperienceCalculations();
        return unratedExperienceCalculations
                .stream()
                .map(unratedExperienceCalculation -> copyCommentAndRelevancy(ratedExperienceCalculations,
                                                                             unratedExperienceCalculation))
                .toList();
    }

    private List<DegreeCalculation> copyDegreeRatings(Calculation unratedCalculation, Calculation ratedCalculation) {
        List<DegreeCalculation> unratedDegreeCalculations = unratedCalculation.getDegreeCalculations();
        List<DegreeCalculation> ratedDegreeCalculations = ratedCalculation.getDegreeCalculations();
        return unratedDegreeCalculations
                .stream()
                .map(unratedDegreeCalculation -> copyCommentAndRelevancies(ratedDegreeCalculations,
                                                                           unratedDegreeCalculation))
                .toList();
    }

    private ExperienceCalculation copyCommentAndRelevancy(List<ExperienceCalculation> existingExperienceCalculations,
                                                          ExperienceCalculation unratedExperienceCalculation) {

        Function<ExperienceCalculation, ? extends Model> getExperience = ExperienceCalculation::getExperience;
        Optional<ExperienceCalculation> match = findRatedCalculation(existingExperienceCalculations,
                                                                     unratedExperienceCalculation.getExperience(),
                                                                     getExperience);
        match.ifPresent(experienceCalculation -> {
            unratedExperienceCalculation.setComment(experienceCalculation.getComment());
            unratedExperienceCalculation.setRelevancy(experienceCalculation.getRelevancy());
        });
        return unratedExperienceCalculation;
    }

    private DegreeCalculation copyCommentAndRelevancies(List<DegreeCalculation> existingDegreeCalculations,
                                                        DegreeCalculation unratedDegreeCalculation) {

        Function<DegreeCalculation, ? extends Model> getDegree = DegreeCalculation::getDegree;
        Optional<DegreeCalculation> match = findRatedCalculation(existingDegreeCalculations,
                                                                 unratedDegreeCalculation.getDegree(),
                                                                 getDegree);
        match.ifPresent(degreeCalculation -> {
            unratedDegreeCalculation.setComment(degreeCalculation.getComment());
            unratedDegreeCalculation.setRelevancies(degreeCalculation.getRelevancies());
        });
        return unratedDegreeCalculation;
    }

    private <T> Optional<T> findRatedCalculation(List<T> existingCalculations, Model target,
                                                 Function<T, ? extends Model> function) {
        return existingCalculations
                .stream()
                .filter((ratedCalculation -> Objects.equals(function.apply(ratedCalculation).getId(), target.getId())))
                .findFirst();
    }
}
