package ch.puzzle.pcts.service.business;

import static ch.puzzle.pcts.util.TestData.*;
import static ch.puzzle.pcts.util.TestDataModels.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

import ch.puzzle.pcts.exception.PCTSException;
import ch.puzzle.pcts.mapper.CalculationMapper;
import ch.puzzle.pcts.model.calculation.Calculation;
import ch.puzzle.pcts.model.calculation.CalculationState;
import ch.puzzle.pcts.model.member.Member;
import ch.puzzle.pcts.model.role.Role;
import ch.puzzle.pcts.service.JwtService;
import ch.puzzle.pcts.service.persistence.MemberPersistenceService;
import ch.puzzle.pcts.service.validation.MemberValidationService;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class MemberBusinessServiceTest
        extends
            BaseBusinessTest<Member, MemberPersistenceService, MemberValidationService, MemberBusinessService> {

    @Mock
    private Member member;

    @Mock
    private List<Member> members;

    @Mock
    private JwtService jwtService;

    @Mock
    private MemberValidationService validationService;

    @Mock
    private RoleBusinessService roleBusinessService;

    @Mock
    private CalculationBusinessService calculationBusinessService;

    @Mock
    private CalculationMapper calculationMapper;

    @Mock
    private List<Calculation> calculations;

    @Mock
    private Role role;

    @Mock
    private MemberPersistenceService persistenceService;

    @InjectMocks
    @Spy
    private MemberBusinessService businessService;

    @Override
    Member getModel() {
        return Mockito.spy(MEMBER_1);
    }

    @Override
    MemberPersistenceService getPersistenceService() {
        return persistenceService;
    }

    @Override
    MemberValidationService getValidationService() {
        return validationService;
    }

    @Override
    MemberBusinessService getBusinessService() {
        return businessService;
    }

    @DisplayName("Should get all")
    @Test
    void shouldGetAll() {
        when(persistenceService.getAll()).thenReturn(MEMBERS);

        List<Member> result = businessService.getAll();

        assertEquals(7, result.size());
        assertEquals(MEMBERS, result);
        verify(persistenceService).getAll();
    }

    @DisplayName("Should get empty list")
    @Test
    void shouldGetEmptyList() {
        when(persistenceService.getAll()).thenReturn(Collections.emptyList());

        List<Member> result = businessService.getAll();

        assertEquals(0, result.size());
    }

    @DisplayName("Should find member if it exists")
    @Test
    void shouldFindIfExists() {
        when(persistenceService.findById(1L)).thenReturn(Optional.of(member));

        Optional<Member> result = businessService.findIfExists(1L);

        assertTrue(result.isPresent());
        assertEquals(member, result.get());
        verify(persistenceService).findById(1L);
    }

    @DisplayName("Should return empty optional if member does not exist")
    @Test
    void shouldReturnEmptyIfDoesNotExist() {
        when(persistenceService.findById(1L)).thenReturn(Optional.empty());

        Optional<Member> result = businessService.findIfExists(1L);

        assertFalse(result.isPresent());
        verify(persistenceService).findById(1L);
    }

    @DisplayName("Should get calculations by memberId and roleId")
    @Test
    void shouldGetCalculationsByMemberIdAndRoleId() {
        when(businessService.getById(MEMBER_1_ID)).thenReturn(MEMBER_1);
        when(roleBusinessService.getById(ROLE_2_ID)).thenReturn(ROLE_2);
        when(calculationBusinessService.getAllByMemberAndRole(MEMBER_1, ROLE_2)).thenReturn(CALCULATIONS);

        List<Calculation> result = businessService.getAllCalculationsByMemberIdAndRoleId(MEMBER_1_ID, ROLE_2_ID);

        assertEquals(4, result.size());
        assertEquals(CALCULATIONS, result);

        verify(persistenceService).getById(MEMBER_1_ID);
        verify(roleBusinessService).getById(ROLE_2_ID);
        verify(calculationBusinessService).getAllByMemberAndRole(MEMBER_1, ROLE_2);
    }

    @DisplayName("Should get calculations by memberId only when roleId is null")
    @Test
    void shouldGetCalculationsByMemberIdOnly() {
        when(businessService.getById(MEMBER_1_ID)).thenReturn(MEMBER_1);
        when(calculationBusinessService.getAllByMember(MEMBER_1)).thenReturn(CALCULATIONS);
        List<Calculation> result = businessService.getAllCalculationsByMemberIdAndRoleId(MEMBER_1_ID, null);

        assertEquals(4, result.size());
        assertEquals(CALCULATIONS, result);

        verify(persistenceService).getById(MEMBER_1_ID);
        verify(calculationBusinessService).getAllByMember(MEMBER_1);
    }

    @DisplayName("Should return empty list when no calculations found")
    @Test
    void shouldReturnEmptyListWhenNoCalculationsFound() {
        Long memberId = 1L;

        when(businessService.getById(memberId)).thenReturn(MEMBER_1);
        when(calculationBusinessService.getAllByMember(MEMBER_1)).thenReturn(Collections.emptyList());

        List<Calculation> result = businessService.getAllCalculationsByMemberIdAndRoleId(memberId, null);

        assertEquals(0, result.size());
    }

    @DisplayName("Should get all active calculations by memberId")
    @Test
    void shouldGetAllActiveCalculationsByMemberId() {
        when(businessService.getById(MEMBER_1_ID)).thenReturn(MEMBER_1);
        when(calculationBusinessService.getAllByMemberAndState(MEMBER_1, CalculationState.ACTIVE))
                .thenReturn(CALCULATIONS);

        List<Calculation> result =
                businessService.getAllActiveCalculationsByMemberId(MEMBER_1_ID);

        assertEquals(CALCULATIONS, result);

        verify(businessService).getById(MEMBER_1_ID);
        verify(calculationBusinessService)
                .getAllByMemberAndState(MEMBER_1, CalculationState.ACTIVE);
    }

    @DisplayName("Should return empty list when no active calculations exist")
    @Test
    void shouldReturnEmptyListWhenNoActiveCalculationsExist() {
        when(businessService.getById(MEMBER_1_ID)).thenReturn(MEMBER_1);
        when(calculationBusinessService.getAllByMemberAndState(MEMBER_1, CalculationState.ACTIVE))
                .thenReturn(Collections.emptyList());

        List<Calculation> result =
                businessService.getAllActiveCalculationsByMemberId(MEMBER_1_ID);

        Assertions.assertTrue(result.isEmpty());

        verify(businessService).getById(MEMBER_1_ID);
        verify(calculationBusinessService)
                .getAllByMemberAndState(MEMBER_1, CalculationState.ACTIVE);
    }

    @DisplayName("Should delegate the finding of a member using the ptimeId to the persistence service")
    @Test
    void shouldDelegateFindByPtimeIdToPersistenceService() {
        businessService.findByPtimeId(1L);

        when(persistenceService.findByPtimeId(1L)).thenReturn(Optional.of(MEMBER_1));

        assertEquals(Optional.of(MEMBER_1), businessService.findByPtimeId(1L));
    }

    @DisplayName("Should delegate the finding of a member using the abbreviation to the persistence service")
    @Test
    void shouldDelegateFindByAbbreviationToPersistenceService() {
        businessService.findByAbbreviation("M1");

        when(persistenceService.findByAbbreviation("M1")).thenReturn(Optional.of(MEMBER_1));

        assertEquals(Optional.of(MEMBER_1), businessService.findByAbbreviation("M1"));
    }

    @DisplayName("Should update the ptime meta data")
    @Test
    void shouldUpdatePtimeMetaData() {
        when(persistenceService.getById(10L)).thenReturn(MEMBER_1);

        LocalDateTime now = LocalDateTime.now();
        businessService.updateSyncMetadata(10L, 2L, now, 5);

        assertEquals(2L, MEMBER_1.getPtimeId());
        assertEquals(now, MEMBER_1.getLastSuccessfulSync());
        assertEquals(5, MEMBER_1.getSyncErrorCount());

        verify(persistenceService).save(MEMBER_1);
    }

    @DisplayName("Should throw exception if no user for ldap name can be found")
    @Test
    void shouldThrowExceptionIfNoUserForLdapNameCanBeFound() {
        String ldapName = "mtest1";
        when(jwtService.getLdapName()).thenReturn(ldapName);
        when(persistenceService.getByLdapName(ldapName)).thenThrow(new PCTSException(HttpStatus.NOT_FOUND, List.of()));

        assertThrows(PCTSException.class, () -> businessService.getLoggedInMember());

        verify(jwtService).getLdapName();
        verify(persistenceService).getByLdapName(ldapName);
    }

    @DisplayName("Should return current user")
    @Test
    void shouldReturnCurrentUser() {
        String ldapName = "mtest1";
        when(jwtService.getLdapName()).thenReturn(ldapName);
        when(persistenceService.getByLdapName(ldapName)).thenReturn(member);

        Member result = businessService.getLoggedInMember();

        assertEquals(member, result);
        verify(jwtService).getLdapName();
        verify(persistenceService).getByLdapName(ldapName);
    }

    @DisplayName("Should get all roles by member id")
    @Test
    void shouldGetAllRolesByMemberId() {
        when(businessService.getById(MEMBER_1_ID)).thenReturn(MEMBER_1);

        Set<Role> result = businessService.getAllRolesByMemberId(MEMBER_1_ID);

        assertEquals(MEMBER_1.getRoles(), result);
    }

    @DisplayName("Should return active calculation points for assigned roles and zero for roles without active calculation")
    @Test
    void shouldReturnActivePointsForAssignedRolesAndZeroOtherwise() {
        when(persistenceService.getById(MEMBER_1_ID)).thenReturn(member);
        when(member.getRoles()).thenReturn(Set.of(ROLE_2, ROLE_3));

        Calculation activeCalcForRole2 = Calculation.Builder.builder()
                .withRole(ROLE_2)
                .withState(CalculationState.ACTIVE)
                .withPoints(BigDecimal.valueOf(15.5))
                .build();

        when(calculationBusinessService.getAllByMemberAndState(member, CalculationState.ACTIVE))
                .thenReturn(List.of(activeCalcForRole2));

        Map<Role, BigDecimal> result = businessService.getDeduplicatedRolePoints(MEMBER_1_ID);

        Map<Role, BigDecimal> expected = Map.of(
                ROLE_2, BigDecimal.valueOf(15.5),
                ROLE_3, BigDecimal.ZERO
        );
        assertEquals(expected, result);
        verify(calculationBusinessService).getAllByMemberAndState(member, CalculationState.ACTIVE);
        verifyNoMoreInteractions(calculationBusinessService);
    }

    @DisplayName("Should return empty map when member has no assigned roles")
    @Test
    void shouldReturnEmptyMapWhenMemberHasNoRoles() {
        when(persistenceService.getById(MEMBER_1_ID)).thenReturn(member);
        when(member.getRoles()).thenReturn(Set.of());

        Calculation activeCalcForUnassignedRole = Calculation.Builder.builder()
                .withRole(ROLE_2)
                .withState(CalculationState.ACTIVE)
                .withPoints(BigDecimal.TEN)
                .build();

        when(calculationBusinessService.getAllByMemberAndState(member, CalculationState.ACTIVE))
                .thenReturn(List.of(activeCalcForUnassignedRole));

        Map<Role, BigDecimal> result = businessService.getDeduplicatedRolePoints(MEMBER_1_ID);

        assertEquals(Map.of(), result);
    }

    @DisplayName("Should ignore active calculations for roles not assigned to the member without archiving them")
    @Test
    void shouldIgnoreActiveCalculationsForUnassignedRoles() {
        Role unassignedRole = mock(Role.class);
        when(persistenceService.getById(MEMBER_1_ID)).thenReturn(member);
        when(member.getRoles()).thenReturn(Set.of(ROLE_2));

        Calculation assignedCalc = Calculation.Builder
                .builder()
                .withRole(ROLE_2)
                .withState(CalculationState.ACTIVE)
                .withPoints(BigDecimal.TEN)
                .build();
        Calculation unassignedCalc = Calculation.Builder
                .builder()
                .withRole(unassignedRole)
                .withState(CalculationState.ACTIVE)
                .withPoints(BigDecimal.valueOf(25))
                .build();

        when(calculationBusinessService.getAllByMemberAndState(member, CalculationState.ACTIVE))
                .thenReturn(List.of(assignedCalc, unassignedCalc));

        Map<Role, BigDecimal> result = businessService.getDeduplicatedRolePoints(MEMBER_1_ID);

        assertEquals(Map.of(ROLE_2, BigDecimal.TEN), result);
        assertFalse(result.containsKey(unassignedRole));
        assertEquals(CalculationState.ACTIVE, unassignedCalc.getState());
        verifyNoMoreInteractions(calculationBusinessService);
    }

    @DisplayName("Should count active calculation again when a previously removed role is reassigned")
    @Test
    void shouldCountActiveCalculationAgainWhenRoleIsReassigned() {
        when(persistenceService.getById(MEMBER_1_ID)).thenReturn(member);

        Calculation calcRole2 = Calculation.Builder.builder()
                .withRole(ROLE_2)
                .withState(CalculationState.ACTIVE)
                .withPoints(BigDecimal.TEN)
                .build();
        Calculation calcRole3 = Calculation.Builder.builder()
                .withRole(ROLE_3)
                .withState(CalculationState.ACTIVE)
                .withPoints(BigDecimal.valueOf(20))
                .build();

        when(calculationBusinessService.getAllByMemberAndState(member, CalculationState.ACTIVE))
                .thenReturn(List.of(calcRole2, calcRole3));

        when(member.getRoles()).thenReturn(Set.of(ROLE_2));
        assertEquals(Map.of(ROLE_2, BigDecimal.TEN), businessService.getDeduplicatedRolePoints(MEMBER_1_ID));

        when(member.getRoles()).thenReturn(Set.of(ROLE_2, ROLE_3));
        Map<Role, BigDecimal> expectedAfterReassign = Map.of(
                ROLE_2, BigDecimal.TEN,
                ROLE_3, BigDecimal.valueOf(20)
        );
        assertEquals(expectedAfterReassign, businessService.getDeduplicatedRolePoints(MEMBER_1_ID));
    }
}
