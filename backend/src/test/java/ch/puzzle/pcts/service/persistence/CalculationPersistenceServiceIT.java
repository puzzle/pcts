package ch.puzzle.pcts.service.persistence;

import static ch.puzzle.pcts.util.TestData.*;
import static ch.puzzle.pcts.util.TestDataModels.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import ch.puzzle.pcts.model.calculation.Calculation;
import ch.puzzle.pcts.model.calculation.CalculationState;
import ch.puzzle.pcts.model.member.Member;
import ch.puzzle.pcts.model.role.Role;
import ch.puzzle.pcts.repository.CalculationRepository;
import ch.puzzle.pcts.service.JwtService;
import jakarta.transaction.Transactional;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collections;
import java.util.List;
import org.junit.Before;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

class CalculationPersistenceServiceIT
        extends
            PersistenceBaseIT<Calculation, CalculationRepository, CalculationPersistenceService> {

    @MockitoBean
    private JwtService jwtService;

    @Autowired
    CalculationPersistenceServiceIT(CalculationPersistenceService service) {
        super(service);
    }

    @Mock
    private Clock clock;

    private Clock fixedClock;

    private final static LocalDate LOCAL_DATE = LocalDate.of(1989, 01, 13);

    @Before
    public void initMocks() {
        MockitoAnnotations.initMocks(this);

        fixedClock = Clock.fixed(LOCAL_DATE.atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        when(clock.instant()).thenReturn(fixedClock.instant());
        when(clock.getZone()).thenReturn(fixedClock.getZone());
    }

    @Override
    Calculation getModel() {
        return Calculation.Builder
                .builder()
                .withMember(MEMBER_2)
                .withRole(ROLE_2)
                .withState(CalculationState.ACTIVE)
                .withPublicationDate(LocalDate.of(2021, 12, 9))
                .withPublicizedBy("Ldap User")
                .withDegreeCalculations(Collections.emptyList())
                .withExperienceCalculations(Collections.emptyList())
                .withCertificateCalculations(Collections.emptyList())
                .build();
    }

    @Override
    List<Calculation> getAll() {
        return CALCULATIONS;
    }

    @Override
    void shouldDelete() {
        // no delete function because we archive instead of deleting
    }

    @DisplayName("Should only have one active Calculation after save when member already has active Calculation for the same role.")
    @Transactional
    @Test
    void shouldOnlyHaveOneActiveCalculationAfterSave() {
        when(jwtService.getDisplayName()).thenReturn("PersistenceIT User");
        Calculation oldActiveCalculation = getModel();
        Calculation activeCalculation = getModel();
        activeCalculation.setPublicationDate(null);
        activeCalculation.setPublicizedBy(null);

        persistenceService.save(oldActiveCalculation);

        Calculation result = persistenceService.save(activeCalculation);

        assertEquals(LocalDate.now(), result.getPublicationDate());
        assertEquals("PersistenceIT User", result.getPublicizedBy());
        assertThat(getActiveCalculationsOfMember(activeCalculation.getRole(), activeCalculation.getMember()))
                .containsExactly(activeCalculation);
    }

    @DisplayName("Should only have one active Calculation after save when member already has active Calculation for the same role.")
    @Transactional
    @Test
    void shouldOnlyHaveOneActiveCalculationAfterUpdate() {
        when(jwtService.getDisplayName()).thenReturn("PersistenceIT User");
        Calculation oldActiveCalculation = getModel();
        Calculation activeCalculation = getModel();
        activeCalculation.setPublicationDate(null);
        activeCalculation.setPublicizedBy(null);

        oldActiveCalculation.setId(CALCULATION_2_ID);
        persistenceService.save(oldActiveCalculation);

        activeCalculation.setId(CALCULATION_3_ID);
        Calculation result = persistenceService.save(activeCalculation);

        assertEquals(LocalDate.now(), result.getPublicationDate());
        assertEquals("PersistenceIT User", result.getPublicizedBy());
        assertThat(getActiveCalculationsOfMember(activeCalculation.getRole(), activeCalculation.getMember()))
                .containsExactly(result);
    }

    @DisplayName("Should get all Calculations for a given Member")
    @Transactional
    @Test
    void shouldGetAllByMember() {
        List<Calculation> results = persistenceService.getAllByMember(MEMBER_1);
        assertThat(results).isNotEmpty().allMatch(c -> c.getMember().equals(MEMBER_1));
    }

    @DisplayName("Should get all Calculations for a given Member and Role")
    @Transactional
    @Test
    void shouldGetAllByMemberAndRole() {
        List<Calculation> results = persistenceService.getAllByMemberAndRole(MEMBER_2, ROLE_2);
        assertThat(results).isNotEmpty().allMatch(c -> c.getMember().equals(MEMBER_2) && c.getRole().equals(ROLE_2));
    }

    @DisplayName("Should get all Calculations for a given Member and State")
    @Transactional
    @Test
    void shouldGetAllByMemberAndState() {
        Calculation activeCalculation = getModel();
        activeCalculation.setState(CalculationState.ACTIVE);
        activeCalculation.setMember(MEMBER_1);

        persistenceService.save(activeCalculation);

        List<Calculation> results = persistenceService.getAllByMemberAndState(MEMBER_1, CalculationState.ACTIVE);

        assertThat(results)
                .hasSize(1)
                .allMatch(c -> c.getMember().equals(MEMBER_1) && c.getState() == CalculationState.ACTIVE);
    }

    @DisplayName("Should return empty list when no Calculations exist for given Member and State")
    @Transactional
    @Test
    void shouldReturnEmptyListWhenNoCalculationsForMemberAndState() {
        List<Calculation> results = persistenceService.getAllByMemberAndState(MEMBER_1, CalculationState.ARCHIVED);

        assertThat(results).isEmpty();
    }

    private List<Calculation> getActiveCalculationsOfMember(Role role, Member member) {
        return persistenceService
                .getAll()
                .stream()
                .filter(c -> c.getState() == CalculationState.ACTIVE && c.getRole().equals(role)
                             && c.getMember().equals(member))
                .toList();
    }

    @DisplayName("Should set dateOfArchival to today when saving an ARCHIVED calculation with null as dateOfArchival")
    @Transactional
    @Test
    void shouldSetDateOfArchivalWhenArchivedAndNull() {
        Calculation archivedCalculation = getModel();
        archivedCalculation.setState(CalculationState.ARCHIVED);
        archivedCalculation.setDateOfArchival(null);

        Calculation result = persistenceService.save(archivedCalculation);

        assertThat(result.getState()).isEqualTo(CalculationState.ARCHIVED);
        assertThat(result.getDateOfArchival()).isEqualTo(LOCAL_DATE);
    }

    @DisplayName("Should keep existing dateOfArchival when saving an ARCHIVED calculation")
    @Transactional
    @Test
    void shouldKeepExistingDateOfArchivalWhenArchived() {
        LocalDate existingDate = LocalDate.of(2009, 11, 12);
        Calculation archivedCalculation = getModel();
        archivedCalculation.setState(CalculationState.ARCHIVED);
        archivedCalculation.setDateOfArchival(existingDate);

        Calculation result = persistenceService.save(archivedCalculation);

        assertThat(result.getState()).isEqualTo(CalculationState.ARCHIVED);
        assertThat(result.getDateOfArchival()).isEqualTo(existingDate);
    }
}
