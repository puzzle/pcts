package ch.puzzle.pcts.service.business;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ch.puzzle.pcts.model.certificate.Certificate;
import ch.puzzle.pcts.model.member.Member;
import ch.puzzle.pcts.service.persistence.CertificatePersistenceService;
import ch.puzzle.pcts.service.validation.CertificateValidationService;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CertificateBusinessServiceTest
        extends
            BaseBusinessTest<Certificate, CertificatePersistenceService, CertificateValidationService, CertificateBusinessService> {

    @Mock
    private Certificate certificate;

    @Mock
    private CertificatePersistenceService persistenceService;

    @Mock
    private CertificateValidationService validationService;

    @Mock
    private Member member;

    @InjectMocks
    private CertificateBusinessService businessService;

    @Override
    Certificate getModel() {
        return certificate;
    }

    @Override
    CertificatePersistenceService getPersistenceService() {
        return persistenceService;
    }

    @Override
    CertificateValidationService getValidationService() {
        return validationService;
    }

    @Override
    CertificateBusinessService getBusinessService() {
        return businessService;
    }

    @Test
    @DisplayName("getAll delegates to persistenceService and returns all certificates")
    void getAll() {
        List<Certificate> expected = List.of(certificate);
        when(persistenceService.getAll()).thenReturn(expected);

        List<Certificate> result = businessService.getAll();

        assertEquals(expected, result);
        verify(persistenceService).getAll();
    }

    @Test
    @DisplayName("findAllByMember delegates to persistenceService and returns matching certificates")
    void findAllByMember() {
        List<Certificate> expected = List.of(certificate);
        when(persistenceService.findAllByMember(member)).thenReturn(expected);

        List<Certificate> result = businessService.findAllByMember(member);

        assertEquals(expected, result);
        verify(persistenceService).findAllByMember(member);
    }

    @Test
    @DisplayName("getByIdIncludingDeleted delegates to persistenceService and returns certificate")
    void getByIdIncludingDeleted() {
        Long id = 1L;
        when(persistenceService.getByIdIncludingDeleted(id)).thenReturn(certificate);

        Certificate result = businessService.getByIdIncludingDeleted(id);

        assertEquals(certificate, result);
        verify(persistenceService).getByIdIncludingDeleted(id);
    }
}