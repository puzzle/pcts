package ch.puzzle.pcts.service.persistence;

import static ch.puzzle.pcts.util.TestData.*;
import static ch.puzzle.pcts.util.TestDataModels.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import ch.puzzle.pcts.dto.error.ErrorKey;
import ch.puzzle.pcts.dto.error.FieldKey;
import ch.puzzle.pcts.exception.PCTSException;
import ch.puzzle.pcts.model.experience.Experience;
import ch.puzzle.pcts.repository.ExperienceRepository;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.test.annotation.DirtiesContext;

public class ExperiencePersistenceServiceIT
        extends
            PersistenceBaseIT<Experience, ExperienceRepository, ExperiencePersistenceService> {

    @Autowired
    ExperiencePersistenceServiceIT(ExperiencePersistenceService service) {
        super(service);
    }

    @Override
    Experience getModel() {
        return EXPERIENCE_2;
    }

    @Override
    List<Experience> getAll() {
        return EXPERIENCES;
    }

    @DisplayName("Should return false when experience is not deleted")
    @Test
    void shouldReturnFalseWhenNotDeleted() {
        Experience experience = persistenceService.getById(GENERIC_2_ID);

        assertThat(persistenceService.isDeleted(experience)).isFalse();
    }

    @DisplayName("Should return true when experience is deleted")
    @DirtiesContext
    @Test
    void shouldReturnTrueWhenDeleted() {
        Experience experience = persistenceService.getById(GENERIC_2_ID);
        persistenceService.delete(GENERIC_2_ID);

        assertThat(persistenceService.isDeleted(experience)).isTrue();
    }

    @DisplayName("Should get active experience by id including deleted")
    @Test
    void shouldGetActiveByIdIncludingDeleted() {
        Experience result = persistenceService.getByIdIncludingDeleted(GENERIC_2_ID);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(GENERIC_2_ID);
    }

    @DisplayName("Should get deleted experience by id including deleted")
    @DirtiesContext
    @Test
    void shouldGetDeletedByIdIncludingDeleted() {
        persistenceService.delete(GENERIC_2_ID);

        Experience result = persistenceService.getByIdIncludingDeleted(GENERIC_2_ID);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(GENERIC_2_ID);
    }

    @DisplayName("Should throw exception when id is not found including deleted")
    @Test
    void shouldThrowExceptionWhenIdNotFoundIncludingDeleted() {
        Map<FieldKey, String> expectedAttributes = Map
                .of(FieldKey.FIELD,
                    "id",
                    FieldKey.IS,
                    String.valueOf(INVALID_ID),
                    FieldKey.ENTITY,
                    persistenceService.entityName());

        PCTSException exception = assertThrows(PCTSException.class,
                                               () -> persistenceService.getByIdIncludingDeleted(INVALID_ID));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals(List.of(ErrorKey.NOT_FOUND), exception.getErrorKeys());
        assertEquals(List.of(expectedAttributes), exception.getErrorAttributes());
    }
}