package ch.puzzle.pcts.service.business;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ch.puzzle.pcts.model.degree.Degree;
import ch.puzzle.pcts.model.member.Member;
import ch.puzzle.pcts.service.persistence.DegreePersistenceService;
import ch.puzzle.pcts.service.validation.DegreeValidationService;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DegreeBusinessServiceTest
        extends
            BaseBusinessTest<Degree, DegreePersistenceService, DegreeValidationService, DegreeBusinessService> {

    @Mock
    private Degree degree;

    @Mock
    private Member member;

    @Mock
    private DegreePersistenceService persistenceService;

    @Mock
    private DegreeValidationService validationService;

    @InjectMocks
    private DegreeBusinessService businessService;

    @Override
    Degree getModel() {
        return degree;
    }

    @Override
    DegreePersistenceService getPersistenceService() {
        return persistenceService;
    }

    @Override
    DegreeValidationService getValidationService() {
        return validationService;
    }

    @Override
    DegreeBusinessService getBusinessService() {
        return businessService;
    }

    @Test
    @DisplayName("findAllByMember delegates to persistenceService and returns matching degrees")
    void findAllByMember() {
        List<Degree> expected = List.of(degree);
        when(persistenceService.findAllByMember(member)).thenReturn(expected);

        List<Degree> result = businessService.findAllByMember(member);

        assertEquals(expected, result);
        verify(persistenceService).findAllByMember(member);
    }

    @Test
    @DisplayName("getByIdIncludingDeleted delegates to persistenceService and returns degree")
    void getByIdIncludingDeleted() {
        Long id = 1L;
        when(persistenceService.getByIdIncludingDeleted(id)).thenReturn(degree);

        Degree result = businessService.getByIdIncludingDeleted(id);

        assertEquals(degree, result);
        verify(persistenceService).getByIdIncludingDeleted(id);
    }
}