package ch.puzzle.pcts.service.business;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ch.puzzle.pcts.model.experience.Experience;
import ch.puzzle.pcts.model.member.Member;
import ch.puzzle.pcts.service.persistence.ExperiencePersistenceService;
import ch.puzzle.pcts.service.validation.ExperienceValidationService;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ExperienceBusinessServiceTest
        extends
            BaseBusinessTest<Experience, ExperiencePersistenceService, ExperienceValidationService, ExperienceBusinessService> {

    @Mock
    private Experience experience;

    @Mock
    private Member member;

    @Mock
    private ExperiencePersistenceService persistenceService;

    @Mock
    private ExperienceValidationService validationService;

    @InjectMocks
    private ExperienceBusinessService businessService;

    @Override
    Experience getModel() {
        return experience;
    }

    @Override
    ExperiencePersistenceService getPersistenceService() {
        return persistenceService;
    }

    @Override
    ExperienceValidationService getValidationService() {
        return validationService;
    }

    @Override
    ExperienceBusinessService getBusinessService() {
        return businessService;
    }

    @Test
    @DisplayName("getAll delegates to persistenceService and returns all experiences")
    void getAll() {
        List<Experience> expected = List.of(experience);
        when(persistenceService.getAll()).thenReturn(expected);

        List<Experience> result = businessService.getAll();

        assertEquals(expected, result);
        verify(persistenceService).getAll();
    }

    @Test
    @DisplayName("findAllByMember delegates to persistenceService and returns matching experiences")
    void findAllByMember() {
        List<Experience> expected = List.of(experience);
        when(persistenceService.findAllByMember(member)).thenReturn(expected);

        List<Experience> result = businessService.findAllByMember(member);

        assertEquals(expected, result);
        verify(persistenceService).findAllByMember(member);
    }

    @Test
    @DisplayName("getByIdIncludingDeleted delegates to persistenceService and returns experience")
    void getByIdIncludingDeleted() {
        Long id = 1L;
        when(persistenceService.getByIdIncludingDeleted(id)).thenReturn(experience);

        Experience result = businessService.getByIdIncludingDeleted(id);

        assertEquals(experience, result);
        verify(persistenceService).getByIdIncludingDeleted(id);
    }
}