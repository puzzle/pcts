package ch.puzzle.pcts.service.business;

import static ch.puzzle.pcts.util.TestData.MEMBER_1_ID;
import static ch.puzzle.pcts.util.TestData.ROLE_1_ID;
import static ch.puzzle.pcts.util.TestDataModels.*;
import static ch.puzzle.pcts.util.TestDataModels.CERTIFICATE_1;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

import ch.puzzle.pcts.model.calculation.Calculation;
import ch.puzzle.pcts.model.member.Member;
import ch.puzzle.pcts.model.role.Role;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CalculationCopyBusinessServiceTest {
    @Mock
    private CalculationBusinessService calculationBusinessService;
    @Mock
    private CalculationTemplateBusinessService calculationTemplateBusinessService;
    @Mock
    private LeadershipExperienceBusinessService leadershipExperienceBusinessService;
    @Mock
    private CertificateBusinessService certificateBusinessService;
    @Mock
    private MemberBusinessService memberBusinessService;
    @Mock
    private RoleBusinessService roleBusinessService;

    @InjectMocks
    private CalculationCopyBusinessService calculationCopyBusinessService;

    @DisplayName("Should get Calculation copy by calculation id and role id")
    @Test
    void shouldGetCopy() {
        Long memberId = MEMBER_1_ID;
        Long roleId = ROLE_1_ID;
        Member member = MEMBER_1;
        Role role = ROLE_1;

        Calculation calculation = CALCULATION_1;
        calculation.setRole(role);
        calculation.setDegreeCalculations(List.of(DEGREE_CALC_1));
        calculation.setExperienceCalculations(List.of(EXP_CALC_1));
        calculation.setLeadershipExperienceCalculations(List.of(LEADERSHIP_EXPERIENCE_CALC_1));
        calculation.setCertificateCalculations(List.of(CERT_CALC_1));

        when(memberBusinessService.getAllRolesByMemberId(memberId)).thenReturn(Set.of(ROLE_1));
        when(roleBusinessService.getById(roleId)).thenReturn(role);

        when(leadershipExperienceBusinessService.findAllByMember(member)).thenReturn(List.of(LEADERSHIP_EXPERIENCE_1));
        when(certificateBusinessService.findAllByMember(member)).thenReturn(List.of(CERTIFICATE_1));
        when(calculationBusinessService.getById(anyLong())).thenReturn(calculation);
        when(calculationTemplateBusinessService.getCalculationTemplate(anyLong(), anyLong())).thenReturn(calculation);

        Calculation result = calculationCopyBusinessService.getCopyById(memberId, roleId);

        assertNotNull(result);
        assertEquals(member, result.getMember());
        assertEquals(role, result.getRole());
        assertEquals(BigDecimal.ZERO, result.getPoints());
    }
}