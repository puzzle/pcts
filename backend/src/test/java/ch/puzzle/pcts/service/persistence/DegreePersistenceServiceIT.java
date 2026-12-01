package ch.puzzle.pcts.service.persistence;

import static ch.puzzle.pcts.util.TestData.*;
import static ch.puzzle.pcts.util.TestDataModels.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import ch.puzzle.pcts.dto.error.ErrorKey;
import ch.puzzle.pcts.dto.error.FieldKey;
import ch.puzzle.pcts.exception.PCTSException;
import ch.puzzle.pcts.model.degree.Degree;
import ch.puzzle.pcts.repository.DegreeRepository;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.test.annotation.DirtiesContext;

public class DegreePersistenceServiceIT extends PersistenceBaseIT<Degree, DegreeRepository, DegreePersistenceService> {

    @Autowired
    DegreePersistenceServiceIT(DegreePersistenceService service) {
        super(service);
    }

    @Override
    Degree getModel() {
        return DEGREE_2;
    }

    @Override
    List<Degree> getAll() {
        return DEGREES;
    }

    @DisplayName("Should return false when degree is not deleted")
    @Test
    void shouldReturnFalseWhenNotDeleted() {
        Degree degree = persistenceService.getById(GENERIC_2_ID);

        assertThat(persistenceService.isDeleted(degree)).isFalse();
    }

    @DisplayName("Should return true when degree is deleted")
    @DirtiesContext
    @Test
    void shouldReturnTrueWhenDeleted() {
        Degree degree = persistenceService.getById(GENERIC_2_ID);
        persistenceService.delete(GENERIC_2_ID);

        assertThat(persistenceService.isDeleted(degree)).isTrue();
    }

    @DisplayName("Should get active degree by id including deleted")
    @Test
    void shouldGetActiveByIdIncludingDeleted() {
        Degree result = persistenceService.getByIdIncludingDeleted(GENERIC_2_ID);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(GENERIC_2_ID);
    }

    @DisplayName("Should get deleted degree by id including deleted")
    @DirtiesContext
    @Test
    void shouldGetDeletedByIdIncludingDeleted() {
        persistenceService.delete(GENERIC_2_ID);

        Degree result = persistenceService.getByIdIncludingDeleted(GENERIC_2_ID);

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