package ch.puzzle.pcts.service.validation;

import static ch.puzzle.pcts.Constants.CALCULATION;
import static ch.puzzle.pcts.util.TestData.*;
import static ch.puzzle.pcts.util.TestDataModels.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import ch.puzzle.pcts.dto.error.ErrorKey;
import ch.puzzle.pcts.dto.error.FieldKey;
import ch.puzzle.pcts.exception.PCTSException;
import ch.puzzle.pcts.model.calculation.Calculation;
import ch.puzzle.pcts.model.calculation.Relevancy;
import ch.puzzle.pcts.model.calculation.degreecalculation.DegreeCalculation;
import ch.puzzle.pcts.service.persistence.DegreePersistenceService;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;

class DegreeCalculationValidationServiceTest
        extends
            ValidationBaseServiceTest<DegreeCalculation, DegreeCalculationValidationService> {

    private final DegreePersistenceService degreePersistenceService = mock(DegreePersistenceService.class);

    @Override
    DegreeCalculationValidationService getService() {
        return new DegreeCalculationValidationService(degreePersistenceService);
    }

    @Override
    DegreeCalculation getValidModel() {
        return new DegreeCalculation(null,
                                     CALCULATION_1,
                                     DEGREE_1,
                                     Map.of(Relevancy.STRONGLY, DEGREE_RELEVANCIES_VALID_WEIGHT),
                                     VALID_STRING);
    }

    static Stream<Arguments> invalidModelProvider() {
        return Stream
                .of(Arguments
                        .of(new DegreeCalculation(null,
                                                  null,
                                                  DEGREE_1,
                                                  Map.of(Relevancy.STRONGLY, DEGREE_RELEVANCIES_VALID_WEIGHT),
                                                  VALID_STRING),
                            List.of(Map.of(FieldKey.CLASS, "DegreeCalculation", FieldKey.FIELD, "calculation"))),
                    Arguments
                            .of(new DegreeCalculation(null,
                                                      CALCULATION_1,
                                                      null,
                                                      Map.of(Relevancy.STRONGLY, DEGREE_RELEVANCIES_VALID_WEIGHT),
                                                      VALID_STRING),
                                List.of(Map.of(FieldKey.CLASS, "DegreeCalculation", FieldKey.FIELD, "degree"))),
                    Arguments
                            .of(new DegreeCalculation(null, CALCULATION_1, DEGREE_1, null, VALID_STRING),
                                List.of(Map.of(FieldKey.IS, "must not be null")))

                );
    }

    @DisplayName("Should throw exception when members do not match")
    @Test
    void shouldThrowExceptionWhenMembersDoNotMatch() {
        DegreeCalculationValidationService spyService = spy(getService());
        DegreeCalculation dc = getValidModel();

        Calculation calculationForMember2 = new Calculation();
        calculationForMember2.setMember(MEMBER_2);
        dc.setCalculation(calculationForMember2);

        PCTSException exception = assertThrows(PCTSException.class, () -> spyService.validateMemberForCalculation(dc));

        assertEquals(ErrorKey.ATTRIBUTE_DOES_NOT_MATCH, exception.getErrorKeys().getFirst());
        assertEquals(Map.of(FieldKey.ENTITY, CALCULATION, FieldKey.FIELD, "degree", FieldKey.CONDITION_FIELD, "member"),
                     exception.getErrorAttributes().getFirst());
    }

    @DisplayName("Should throw exception on duplicate degree ID")
    @Test
    void shouldThrowExceptionOnDuplicateDegreeId() {
        DegreeCalculationValidationService spyService = spy(getService());
        DegreeCalculation dc = getValidModel();
        DegreeCalculation existingDc = getValidModel();
        existingDc.setId(DEGREE_CALC_1_ID);

        List<DegreeCalculation> existing = List.of(existingDc);

        PCTSException exception = assertThrows(PCTSException.class,
                                               () -> spyService.validateDuplicateDegreeId(dc, existing));

        assertEquals(ErrorKey.DUPLICATE_CALCULATION, exception.getErrorKeys().getFirst());
        assertEquals(Map.of(FieldKey.ENTITY, CALCULATION, FieldKey.FIELD, "degree", FieldKey.IS, DEGREE_1.getName()),
                     exception.getErrorAttributes().getFirst());
    }

    @DisplayName("Should not throw exception when only same entity exists")
    @Test
    void shouldNotThrowWhenOnlySameEntityExists() {
        DegreeCalculationValidationService spyService = spy(getService());
        DegreeCalculation dc = getValidModel();
        dc.setId(DEGREE_CALC_1.getId());

        List<DegreeCalculation> existing = List.of(dc);

        assertDoesNotThrow(() -> spyService.validateDuplicateDegreeId(dc, existing));
    }

    @DisplayName("Should call validateMemberForCalculation on validateOnCreate")
    @Test
    void shouldCallValidateMemberForCalculationOnCreate() {
        DegreeCalculationValidationService spyService = spy(getService());
        DegreeCalculation dc = getValidModel();

        doNothing().when(spyService).validateMemberForCalculation(dc);

        spyService.validateOnCreate(dc);

        verify(spyService).validateMemberForCalculation(dc);
    }

    @ParameterizedTest
    @ValueSource(ints = { 49, 51 })
    @DisplayName("Should throw exception when relevancies do not add up to 100")
    void shouldThrowExceptionWhenRelevanciesDoNotAddUpTo100(int poorRelevancy) {
        DegreeCalculationValidationService spyService = spy(getService());
        DegreeCalculation degreeCalculation = getValidModel();
        degreeCalculation
                .setRelevancies(Map
                        .of(Relevancy.STRONGLY,
                            BigDecimal.valueOf(50),
                            Relevancy.POORLY,
                            BigDecimal.valueOf(poorRelevancy)));

        PCTSException exception = assertThrows(PCTSException.class,
                                               () -> spyService.validateWeightsForCalculation(degreeCalculation));

        assertEquals(ErrorKey.ATTRIBUTES_NOT_ADDING_UP_TO_100, exception.getErrorKeys().getFirst());
        assertEquals(Map
                .of(FieldKey.ENTITY,
                    CALCULATION,
                    FieldKey.FIELD,
                    "relevancies",
                    FieldKey.IS,
                    BigDecimal.valueOf(50 + poorRelevancy).toString()), exception.getErrorAttributes().getFirst());
    }

    @DisplayName("Should not throw exception when relevancies add up to 100")
    @Test
    void shouldNotThrowExceptionWhenRelevanciesAddUpTo100() {
        DegreeCalculationValidationService spyService = spy(getService());
        DegreeCalculation degreeCalculation = getValidModel();
        assertDoesNotThrow(() -> spyService.validateWeightsForCalculation(degreeCalculation));
    }

    @DisplayName("Should not throw exception when degree is not deleted")
    @Test
    void shouldNotThrowExceptionWhenDegreeIsNotDeleted() {
        DegreeCalculationValidationService Spyservice = spy(getService());
        DegreeCalculation calculation = getValidModel();

        assertDoesNotThrow(() -> Spyservice
                .validateChildNotDeleted(calculation,
                                         "degree",
                                         degreeCalculation -> degreeCalculation.getDegree().getDeletedAt() != null));
    }

    @DisplayName("Should throw exception when degree is deleted")
    @Test
    void shouldThrowExceptionWhenDegreeIsDeleted() {
        DegreeCalculationValidationService Spyservice = spy(getService());
        DegreeCalculation calculation = getValidModel();

        PCTSException exception = assertThrows(PCTSException.class,
                                               () -> Spyservice
                                                       .validateChildNotDeleted(calculation,
                                                                                "degree",
                                                                                degreeCalculation -> true));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertEquals(ErrorKey.ENTITY_ALREADY_DELETED, exception.getErrorKeys().getFirst());
        assertEquals(Map.of(FieldKey.ENTITY, "degree", FieldKey.FIELD, "deletedAt", FieldKey.IS, "NOT_NULL"),
                     exception.getErrorAttributes().getFirst());
    }
}