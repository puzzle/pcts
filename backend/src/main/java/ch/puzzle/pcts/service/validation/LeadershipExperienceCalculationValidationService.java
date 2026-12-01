package ch.puzzle.pcts.service.validation;

import static ch.puzzle.pcts.Constants.EXPERIENCE;
import static ch.puzzle.pcts.Constants.LEADERSHIP_EXPERIENCE;

import ch.puzzle.pcts.dto.error.ErrorKey;
import ch.puzzle.pcts.dto.error.FieldKey;
import ch.puzzle.pcts.dto.error.GenericErrorDto;
import ch.puzzle.pcts.exception.PCTSException;
import ch.puzzle.pcts.model.calculation.leadershipexperiencecalculation.LeadershipExperienceCalculation;
import ch.puzzle.pcts.service.persistence.LeadershipExperiencePersistenceService;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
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
        if (leadershipExperiencePersistenceService.isDeleted(model.getLeadershipExperience().getId())) {
            GenericErrorDto error = new GenericErrorDto(ErrorKey.NOT_FOUND,
                                                        Map
                                                                .of(FieldKey.ENTITY,
                                                                    EXPERIENCE,
                                                                    FieldKey.FIELD,
                                                                    "deletedAt",
                                                                    FieldKey.IS,
                                                                    "NOT_NULL"));

            throw new PCTSException(HttpStatus.BAD_REQUEST, List.of(error));
        }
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
