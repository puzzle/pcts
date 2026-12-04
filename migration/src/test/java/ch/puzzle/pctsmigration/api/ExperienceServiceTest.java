package ch.puzzle.pctsmigration.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.openapitools.client.ApiException;
import org.openapitools.client.api.ExperiencesApi;
import org.openapitools.client.model.ExperienceDto;
import org.openapitools.client.model.ExperienceInputDto;

@ExtendWith(MockitoExtension.class)
public class ExperienceServiceTest {

    @Mock
    private ExperiencesApi experiencesApi;

    @InjectMocks
    private ExperienceService experienceService;

    @Test
    void testExecuteCreate() throws ApiException {
        ExperienceInputDto input = new ExperienceInputDto();
        ExperienceDto expectedOutput = new ExperienceDto();
        when(experiencesApi.createExperience(input)).thenReturn(expectedOutput);

        ExperienceDto result = experienceService.executeCreate(input);

        assertEquals(expectedOutput, result);
        verify(experiencesApi).createExperience(input);
    }

    @Test
    void testExecuteDelete() throws ApiException {
        Long id = 123L;

        experienceService.executeDelete(id);

        verify(experiencesApi).deleteExperience(id);
    }

    @Test
    void testExtractId() {
        ExperienceDto entity = mock(ExperienceDto.class);
        when(entity.getId()).thenReturn(99L);

        Long result = experienceService.extractId(entity);

        assertEquals(99L, result);
    }
}
