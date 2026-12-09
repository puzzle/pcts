package ch.puzzle.pcts.service.business;

import ch.puzzle.pcts.model.experiencetype.ExperienceType;
import ch.puzzle.pcts.service.persistence.ExperienceTypePersistenceService;
import ch.puzzle.pcts.service.validation.ExperienceTypeValidationService;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class ExperienceTypeBusinessService extends BusinessBase<ExperienceType> {

    private final ExperienceTypePersistenceService experienceTypePersistenceService;

    public ExperienceTypeBusinessService(ExperienceTypeValidationService validationService,
                                         ExperienceTypePersistenceService persistenceService) {
        super(validationService, persistenceService);
        this.experienceTypePersistenceService = persistenceService;
    }

    public List<ExperienceType> getAll() {
        return persistenceService.getAll();
    }

    public Optional<ExperienceType> getByName(String name) {
        return experienceTypePersistenceService.getByName(name);
    }
}