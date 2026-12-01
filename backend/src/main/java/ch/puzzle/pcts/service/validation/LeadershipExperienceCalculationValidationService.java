package ch.puzzle.pcts.service.validation;

import static ch.puzzle.pcts.Constants.LEADERSHIP_EXPERIENCE;

import ch.puzzle.pcts.model.calculation.leadershipexperiencecalculation.LeadershipExperienceCalculation;
import ch.puzzle.pcts.service.persistence.LeadershipExperiencePersistenceService;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class LeadershipExperienceCalculationValidationService
        extends
            CalculationChildValidationBase<LeadershipExperienceCalculation> {

    private final LeadershipExperiencePersistenceService leadershipExperiencePersistenceService;

    public LeadershipExperienceCalculationValidationService(LeadershipExperiencePersistenceService leadershipExperiencePersistenceService) {
        this.leadershipExperiencePersistenceService = leadershipExperiencePersistenceService;
    }

    @Override
    public void validateOnCreate(LeadershipExperienceCalculation model) {
        super.validateOnCreate(model);
        validateMemberForCalculation(model);
        validateLeadershipExperienceNotDeleted(model);
    }

    @Override
    public void validateOnUpdate(Long id, LeadershipExperienceCalculation model) {
        super.validateOnUpdate(id, model);
        validateMemberForCalculation(model);
    }

    public void validateLeadershipExperienceNotDeleted(LeadershipExperienceCalculation model) {
        validateChildNotDeleted(model,
                                LEADERSHIP_EXPERIENCE,
                                child -> leadershipExperiencePersistenceService
                                        .isDeleted(child.getLeadershipExperience().getId()));
    }

    public void validateDuplicateLeadershipExperienceId(LeadershipExperienceCalculation leadershipExperienceCalculation,
                                                        List<LeadershipExperienceCalculation> leadershipExperienceCalculationList) {
        validateNoDuplicate(leadershipExperienceCalculation,
                            leadershipExperienceCalculationList,
                            LEADERSHIP_EXPERIENCE,
                            calculationChild -> calculationChild
                                    .getLeadershipExperience()
                                    .getLeadershipExperienceType()
                                    .getName());
    }

    public void validateMemberForCalculation(LeadershipExperienceCalculation model) {
        validateMemberMatchesCalculation(model,
                                         LEADERSHIP_EXPERIENCE,
                                         calculationChild -> calculationChild.getLeadershipExperience().getMember());
    }
}
