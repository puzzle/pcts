package ch.puzzle.pcts.controller;

import static ch.puzzle.pcts.util.TestData.*;
import static ch.puzzle.pcts.util.TestDataDTOs.CALCULATION_DTO_1;
import static ch.puzzle.pcts.util.TestDataDTOs.CALCULATION_INPUT_DTO_1;
import static ch.puzzle.pcts.util.TestDataModels.CALCULATION_1;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ch.puzzle.pcts.dto.calculation.CalculationInputDto;
import ch.puzzle.pcts.mapper.CalculationMapper;
import ch.puzzle.pcts.model.calculation.Calculation;
import ch.puzzle.pcts.service.business.CalculationBusinessService;
import ch.puzzle.pcts.service.business.CalculationCopyBusinessService;
import ch.puzzle.pcts.service.business.CalculationTemplateBusinessService;
import ch.puzzle.pcts.util.JsonDtoMatcher;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

@ControllerIT(CalculationController.class)
class CalculationControllerIT extends ControllerITBase {

    private static final String BASEURL = "/api/v1/calculations";

    @MockitoBean
    private CalculationBusinessService businessService;
    @MockitoBean
    private CalculationTemplateBusinessService templateBusinessService;
    @MockitoBean
    private CalculationMapper mapper;
    @MockitoBean
    private CalculationCopyBusinessService calculationCopyBusinessService;
    @Autowired
    private MockMvc mvc;
    @Autowired
    private JsonMapper jsonMapper;

    @DisplayName("Should successfully get calculation by ID")
    @Test
    void shouldGetCalculationById() throws Exception {
        when(businessService.getById(CALCULATION_1_ID)).thenReturn(CALCULATION_1);
        when(mapper.toDto(any(Calculation.class))).thenReturn(CALCULATION_DTO_1);

        mvc
                .perform(get(BASEURL + "/{id}", CALCULATION_1_ID).with(csrf()).with(adminJwt()))
                .andExpect(status().isOk())
                .andExpect(JsonDtoMatcher.matchesDto(CALCULATION_DTO_1, "$"));

        verify(businessService, times(1)).getById(CALCULATION_1_ID);
        verify(mapper, times(1)).toDto(any(Calculation.class));
    }

    @DisplayName("Should successfully create new calculation")
    @Test
    void shouldCreateCalculation() throws Exception {
        when(mapper.fromDto(any(CalculationInputDto.class))).thenReturn(CALCULATION_1);
        when(businessService.create(any(Calculation.class))).thenReturn(CALCULATION_1);
        when(mapper.toDto(any(Calculation.class))).thenReturn(CALCULATION_DTO_1);

        mvc
                .perform(post(BASEURL)
                        .content(jsonMapper.writeValueAsString(CALCULATION_INPUT_DTO_1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(csrf())
                        .with(adminJwt()))
                .andExpect(status().isCreated())
                .andExpect(JsonDtoMatcher.matchesDto(CALCULATION_DTO_1, "$"));

        verify(mapper, times(1)).fromDto(any(CalculationInputDto.class));
        verify(businessService, times(1)).create(any(Calculation.class));
        verify(mapper, times(1)).toDto(any(Calculation.class));
    }

    @DisplayName("Should successfully update calculation")
    @Test
    void shouldUpdateCalculation() throws Exception {
        when(mapper.fromDto(any(CalculationInputDto.class))).thenReturn(CALCULATION_1);
        when(businessService.update(eq(CALCULATION_1_ID), any(Calculation.class))).thenReturn(CALCULATION_1);
        when(mapper.toDto(any(Calculation.class))).thenReturn(CALCULATION_DTO_1);

        mvc
                .perform(put(BASEURL + "/{id}", CALCULATION_1_ID)
                        .content(jsonMapper.writeValueAsString(CALCULATION_INPUT_DTO_1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(csrf())
                        .with(adminJwt()))
                .andExpect(status().isOk())
                .andExpect(JsonDtoMatcher.matchesDto(CALCULATION_DTO_1, "$"));

        verify(mapper, times(1)).fromDto(any(CalculationInputDto.class));
        verify(businessService, times(1)).update(eq(CALCULATION_1_ID), any(Calculation.class));
        verify(mapper, times(1)).toDto(any(Calculation.class));
    }

    @DisplayName("Should successfully return a Calculation Template for the Role and Member ID")
    @Test
    void shouldGetCalculationTemplate() throws Exception {
        when(mapper.toDto(any(Calculation.class))).thenReturn(CALCULATION_DTO_1);
        when(templateBusinessService.getCalculationTemplate(MEMBER_1_ID, ROLE_1_ID)).thenReturn(CALCULATION_1);

        mvc
                .perform(get(BASEURL + "/template/{memberId}/{roleId}", MEMBER_1_ID, ROLE_1_ID).with(csrf()).with(adminJwt()))
                .andExpect(status().isOk())
                .andExpect(JsonDtoMatcher.matchesDto(CALCULATION_DTO_1, "$"));

        verify(mapper, times(1)).toDto(any(Calculation.class));
        verify(templateBusinessService, times(1)).getCalculationTemplate(MEMBER_1_ID, ROLE_1_ID);
    }

    @DisplayName("Should successfully return a copied Calculation")
    @Test
    void shouldGetCalculationCopy() throws Exception {
        when(mapper.toDto(any(Calculation.class))).thenReturn(CALCULATION_DTO_1);
        when(calculationCopyBusinessService.getCopyById(MEMBER_1_ID, ROLE_1_ID)).thenReturn(CALCULATION_1);

        mvc
                .perform(get(BASEURL + "/{calculationId}/copy?roleId={roleId}", CALCULATION_1.getId(), ROLE_1_ID).with(csrf()).with(adminJwt()))
                .andExpect(status().isOk())
                .andExpect(JsonDtoMatcher.matchesDto(CALCULATION_DTO_1, "$"));

        verify(mapper, times(1)).toDto(any(Calculation.class));
        verify(calculationCopyBusinessService, times(1)).getCopyById(MEMBER_1_ID, ROLE_1_ID);
    }

    @DisplayName("Should successfully delete calculation")
    @Test
    void shouldDeleteCalculation() throws Exception {
        doNothing().when(businessService).delete(CALCULATION_1_ID);

        mvc
                .perform(delete(BASEURL + "/{id}", CALCULATION_1_ID).with(csrf()).with(adminJwt()))
                .andExpect(status().isNoContent());

        verify(businessService, times(1)).delete(CALCULATION_1_ID);
    }
}
