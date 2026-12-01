package ch.puzzle.pcts.service.persistence;

import static ch.puzzle.pcts.util.TestData.*;
import static ch.puzzle.pcts.util.TestDataModels.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import ch.puzzle.pcts.dto.error.ErrorKey;
import ch.puzzle.pcts.dto.error.FieldKey;
import ch.puzzle.pcts.exception.PCTSException;
import ch.puzzle.pcts.model.certificate.Certificate;
import ch.puzzle.pcts.repository.CertificateRepository;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.test.annotation.DirtiesContext;

class CertificatePersistenceServiceIT
        extends
            PersistenceBaseIT<Certificate, CertificateRepository, CertificatePersistenceService> {

    @Autowired
    CertificatePersistenceServiceIT(CertificatePersistenceService service) {
        super(service);
    }

    @Override
    Certificate getModel() {
        return CERTIFICATE_2;
    }

    @Override
    List<Certificate> getAll() {
        return CERTIFICATES;
    }

    @DisplayName("Should return false when certificate is not deleted")
    @Test
    void shouldReturnFalseWhenNotDeleted() {
        Certificate certificate = persistenceService.getById(GENERIC_2_ID);

        assertThat(persistenceService.isDeleted(certificate)).isFalse();
    }

    @DisplayName("Should return true when certificate is deleted")
    @DirtiesContext
    @Test
    void shouldReturnTrueWhenDeleted() {
        Certificate certificate = persistenceService.getById(GENERIC_2_ID);
        persistenceService.delete(GENERIC_2_ID);

        assertThat(persistenceService.isDeleted(certificate)).isTrue();
    }

    @DisplayName("Should get active certificate by id including deleted")
    @Test
    void shouldGetActiveByIdIncludingDeleted() {
        Certificate result = persistenceService.getByIdIncludingDeleted(GENERIC_2_ID);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(GENERIC_2_ID);
    }

    @DisplayName("Should get deleted certificate by id including deleted")
    @DirtiesContext
    @Test
    void shouldGetDeletedByIdIncludingDeleted() {
        persistenceService.delete(GENERIC_2_ID);

        Certificate result = persistenceService.getByIdIncludingDeleted(GENERIC_2_ID);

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