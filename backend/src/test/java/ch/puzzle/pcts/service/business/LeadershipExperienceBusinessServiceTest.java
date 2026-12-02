package ch.puzzle.pcts.service.business;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ch.puzzle.pcts.model.leadershipexperience.LeadershipExperience;
import ch.puzzle.pcts.model.member.Member;
import ch.puzzle.pcts.service.persistence.LeadershipExperiencePersistenceService;
import ch.puzzle.pcts.service.validation.LeadershipExperienceValidationService;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class LeadershipExperienceBusinessServiceTest
        extends
            BaseBusinessTest<LeadershipExperience, LeadershipExperiencePersistenceService, LeadershipExperienceValidationService, LeadershipExperienceBusinessService> {

    @Mock
    private LeadershipExperience leadershipExperience;

    @Mock
    private Member member;

    @Mock
    private LeadershipExperiencePersistenceService persistenceService;

    @Mock
    private LeadershipExperienceValidationService validationService;

    @InjectMocks
    private LeadershipExperienceBusinessService businessService;

    @Override
    LeadershipExperience getModel() {
        return leadershipExperience;
    }

    @Override
    LeadershipExperiencePersistenceService getPersistenceService() {
        return persistenceService;
    }

    @Override
    LeadershipExperienceValidationService getValidationService() {
        return validationService;
    }

    @Override
    LeadershipExperienceBusinessService getBusinessService() {
        return businessService;
    }

    @Test
    @DisplayName("getAll delegates to persistenceService and returns all leadership experiences")
    void getAll() {
        List<LeadershipExperience> expected = List.of(leadershipExperience);
        when(persistenceService.getAll()).thenReturn(expected);

        List<LeadershipExperience> result = businessService.getAll();

        assertEquals(expected, result);
        verify(persistenceService).getAll();
    }

    @Test
    @DisplayName("findAllByMember delegates to persistenceService and returns matching leadership experiences")
    void findAllByMember() {
        List<LeadershipExperience> expected = List.of(leadershipExperience);
        when(persistenceService.findAllByMember(member)).thenReturn(expected);

        List<LeadershipExperience> result = businessService.findAllByMember(member);

        assertEquals(expected, result);
        verify(persistenceService).findAllByMember(member);
    }

    @Test
    @DisplayName("getByIdIncludingDeleted delegates to persistenceService and returns leadership experience")
    void getByIdIncludingDeleted() {
        Long id = 1L;
        when(persistenceService.getByIdIncludingDeleted(id)).thenReturn(leadershipExperience);

        LeadershipExperience result = businessService.getByIdIncludingDeleted(id);

        assertEquals(leadershipExperience, result);
        verify(persistenceService).getByIdIncludingDeleted(id);
    }
}