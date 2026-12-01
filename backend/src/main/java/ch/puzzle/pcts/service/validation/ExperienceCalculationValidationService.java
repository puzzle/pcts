package ch.puzzle.pcts.service.validation;

import static ch.puzzle.pcts.Constants.*;

import ch.puzzle.pcts.dto.error.ErrorKey;
import ch.puzzle.pcts.dto.error.FieldKey;
import ch.puzzle.pcts.dto.error.GenericErrorDto;
import ch.puzzle.pcts.exception.PCTSException;
import ch.puzzle.pcts.model.calculation.experiencecalculation.ExperienceCalculation;
import ch.puzzle.pcts.service.persistence.ExperiencePersistenceService;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class ExperienceCalculationValidationService extends CalculationChildValidationBase<ExperienceCalculation> {
    private final ExperiencePersistenceService experiencePersistenceService;

    public ExperienceCalculationValidationService(ExperiencePersistenceService experiencePersistenceService) {
        this.experiencePersistenceService = experiencePersistenceService;
    }

    @Override
    public void validateOnCreate(ExperienceCalculation model) {
        super.validateOnCreate(model);
        validateMemberForCalculation(model);
        validateExperienceNotDeleted(model);
    }

    @Override
    public void validateOnUpdate(Long id, ExperienceCalculation model) {
        super.validateOnUpdate(id, model);
        validateMemberForCalculation(model);
    }

    public void validateExperienceNotDeleted(ExperienceCalculation model) {
        if (experiencePersistenceService.isDeleted(model.getExperience().getId())) {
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

    public void validateDuplicateExperienceId(ExperienceCalculation experienceCalculation,
                                              List<ExperienceCalculation> experienceCalculationList) {
        validateNoDuplicate(experienceCalculation,
                            experienceCalculationList,
                            EXPERIENCE,
                            calculationChild -> calculationChild.getExperience().getName());
    }

    public void validateMemberForCalculation(ExperienceCalculation model) {
        validateMemberMatchesCalculation(model,
                                         EXPERIENCE,
                                         calculationChild -> calculationChild.getExperience().getMember());
    }
}
