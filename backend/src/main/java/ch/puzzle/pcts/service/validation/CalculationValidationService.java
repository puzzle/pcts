package ch.puzzle.pcts.service.validation;

import static ch.puzzle.pcts.Constants.CALCULATION;

import ch.puzzle.pcts.dto.error.ErrorKey;
import ch.puzzle.pcts.dto.error.FieldKey;
import ch.puzzle.pcts.exception.PCTSException;
import ch.puzzle.pcts.model.calculation.Calculation;
import ch.puzzle.pcts.model.calculation.CalculationState;
import ch.puzzle.pcts.service.persistence.CalculationPersistenceService;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class CalculationValidationService extends ValidationBase<Calculation> {
    private final CalculationPersistenceService persistenceService;

    public CalculationValidationService(CalculationPersistenceService persistenceService) {
        this.persistenceService = persistenceService;
    }

    @Override
    public void validateOnUpdate(Long id, Calculation model) {
        super.validateOnUpdate(id, model);
        CalculationState oldModelState = persistenceService.getById(id).getState();

        if (!oldModelState.isUpdatable()) {
            throw new PCTSException(HttpStatus.BAD_REQUEST,
                                    buildGenericErrorDto(ErrorKey.ARCHIVED_CALCULATION_NOT_EDITABLE,
                                                         Map
                                                                 .of(FieldKey.ENTITY,
                                                                     CALCULATION,
                                                                     FieldKey.FIELD,
                                                                     "state",
                                                                     FieldKey.IS,
                                                                     oldModelState.toString())));
        }
    }

    @Override
    public void validateOnDelete(Long id) {
        super.validateOnDelete(id);
        CalculationState state = persistenceService.getById(id).getState();

        if (!state.isDeletable()) {
            throw new PCTSException(HttpStatus.BAD_REQUEST,
                                    buildGenericErrorDto(ErrorKey.DELETE_CALCULATION_IS_NOT_DRAFT,
                                                         Map
                                                                 .of(FieldKey.ENTITY,
                                                                     CALCULATION,
                                                                     FieldKey.FIELD,
                                                                     "state",
                                                                     FieldKey.IS,
                                                                     state.toString())));
        }

    }
}
