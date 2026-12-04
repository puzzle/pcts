package ch.puzzle.pctsmigration.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;
import static org.mockito.Mockito.times;

import ch.puzzle.pctsmigration.exception.MigrationException;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.openapitools.client.ApiException;
import org.openapitools.client.api.ExperienceTypesApi;
import org.openapitools.client.model.ExperienceTypeDto;

@ExtendWith(MockitoExtension.class)
public class ExperienceTypeServiceTest {

    @Mock
    private ExperienceTypesApi experienceTypesApi;

    @InjectMocks
    private ExperienceTypeService experienceTypeService;

    @Test
    @DisplayName("getExperienceTypes should retrieve and return the list of experience types from the API")
    void getExperienceTypes_returnsListFromApi() throws Exception {
        ExperienceTypeDto type1 = new ExperienceTypeDto();
        type1.setName("Smth");

        ExperienceTypeDto type2 = new ExperienceTypeDto();
        type2.setName("Smth else");

        List<ExperienceTypeDto> expectedTypes = List.of(type1, type2);

        when(experienceTypesApi.getExperienceTypes()).thenReturn(expectedTypes);

        List<ExperienceTypeDto> actualTypes = experienceTypeService.getExperienceTypes();

        assertThat(actualTypes).isNotNull().hasSize(2).containsExactlyElementsOf(expectedTypes);

        verify(experienceTypesApi, times(1)).getExperienceTypes();
    }

    @Test
    @DisplayName("getExperienceTypes should rethrow an `ApiException` if the API call fails")
    void getExperienceTypes_whenApiThrowsException_throwsApiException() throws Exception {
        ApiException apiException = new ApiException("HTTP 500: Internal Server Error");
        when(experienceTypesApi.getExperienceTypes()).thenThrow(apiException);

        assertThatThrownBy(() -> experienceTypeService.getExperienceTypes())
                .isInstanceOf(MigrationException.class)
                .hasMessage("HTTP 500: Internal Server Error");

        verify(experienceTypesApi, times(1)).getExperienceTypes();
    }
}
