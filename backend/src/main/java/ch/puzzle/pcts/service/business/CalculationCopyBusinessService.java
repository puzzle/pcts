package ch.puzzle.pcts.service.business;

import static ch.puzzle.pcts.Constants.*;

import ch.puzzle.pcts.dto.error.ErrorKey;
import ch.puzzle.pcts.dto.error.FieldKey;
import ch.puzzle.pcts.dto.error.GenericErrorDto;
import ch.puzzle.pcts.exception.PCTSException;
import ch.puzzle.pcts.model.calculation.Calculation;
import ch.puzzle.pcts.model.calculation.certificatecalculation.CertificateCalculation;
import ch.puzzle.pcts.model.calculation.degreecalculation.DegreeCalculation;
import ch.puzzle.pcts.model.calculation.experiencecalculation.ExperienceCalculation;
import ch.puzzle.pcts.model.calculation.leadershipexperiencecalculation.LeadershipExperienceCalculation;
import ch.puzzle.pcts.model.member.Member;
import ch.puzzle.pcts.model.role.Role;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class CalculationCopyBusinessService {
    private final CalculationBusinessService calculationBusinessService;
    private final CalculationTemplateBusinessService calculationTemplateBusinessService;
    private final LeadershipExperienceBusinessService leadershipExperienceBusinessService;
    private final CertificateBusinessService certificateBusinessService;
    private final MemberBusinessService memberBusinessService;
    private final RoleBusinessService roleBusinessService;

    public CalculationCopyBusinessService(CalculationBusinessService calculationBusinessService,
                                          CalculationTemplateBusinessService calculationTemplateBusinessService,
                                          LeadershipExperienceBusinessService leadershipExperienceBusinessService,
                                          CertificateBusinessService certificateBusinessService,
                                          MemberBusinessService memberBusinessService,
                                          RoleBusinessService roleBusinessService) {
        this.calculationBusinessService = calculationBusinessService;
        this.calculationTemplateBusinessService = calculationTemplateBusinessService;
        this.leadershipExperienceBusinessService = leadershipExperienceBusinessService;
        this.certificateBusinessService = certificateBusinessService;
        this.memberBusinessService = memberBusinessService;
        this.roleBusinessService = roleBusinessService;
    }

    public Calculation getCopyById(Long id, Long roleId) {
        if (id == null) {
            return null;
        }

        Calculation existingCalculation = calculationBusinessService.getById(id);
        Calculation unratedCalculation = calculationTemplateBusinessService
                .getCalculationTemplate(existingCalculation.getMember().getId(), existingCalculation.getRole().getId());
        // Todo: replace the get Role call from existing Calculation with the id which
        // gets transmitted from Frontend

        Member member = existingCalculation.getMember();

        Role role = roleBusinessService.getById(roleId);

        List<LeadershipExperienceCalculation> leadershipCalculations = this
                .fetchLeadershipexperienceCalculations(role, member);

        List<CertificateCalculation> certificateCalculations = this.fetchCertificateCalculations(member);

        List<ExperienceCalculation> experienceCalculations = this
                .transferExperienceRatings(unratedCalculation.getExperienceCalculations(),
                                           existingCalculation.getExperienceCalculations());

        List<DegreeCalculation> degreeCalculations = this
                .transferDegreeRatings(unratedCalculation.getDegreeCalculations(),
                                       existingCalculation.getDegreeCalculations());

        existingCalculation.setLeadershipExperienceCalculations(leadershipCalculations);
        existingCalculation.setCertificateCalculations(certificateCalculations);
        existingCalculation.setExperienceCalculations(experienceCalculations);
        existingCalculation.setDegreeCalculations(degreeCalculations);
        existingCalculation.setPoints(BigDecimal.ZERO);

        Set<Role> memberRoles = memberBusinessService.getAllRolesByMemberId(member.getId());
        if (!memberRoles.contains(role)) {
            Map<FieldKey, String> attributes = Map
                    .of(FieldKey.ENTITY, MEMBER, FieldKey.FIELD, "role", FieldKey.IS, role.getId().toString());

            throw new PCTSException(HttpStatus.BAD_REQUEST,
                                    List.of(new GenericErrorDto(ErrorKey.NOT_FOUND, attributes)));
        }

        existingCalculation.setRole(role);

        return existingCalculation;
    }

    private List<LeadershipExperienceCalculation> fetchLeadershipexperienceCalculations(Role role, Member member) {
        List<LeadershipExperienceCalculation> leadershipCalculations = new ArrayList<>();
        if (role.getIsManagement()) {
            leadershipCalculations = leadershipExperienceBusinessService
                    .findAllByMember(member)
                    .stream()
                    .map(leadershipExperience -> LeadershipExperienceCalculation.Builder
                            .builder()
                            .withLeadershipExperience(leadershipExperience)
                            .build())
                    .toList();
        }
        return leadershipCalculations;
    }

    private List<CertificateCalculation> fetchCertificateCalculations(Member member) {
        return certificateBusinessService
                .findAllByMember(member)
                .stream()
                .map(certificate -> CertificateCalculation.Builder.builder().withCertificate(certificate).build())
                .toList();
    }

    private List<ExperienceCalculation> transferExperienceRatings(List<ExperienceCalculation> unratedExperienceCalculations,
                                                                  List<ExperienceCalculation> existingExperienceCalculations) {
        return unratedExperienceCalculations.stream().map((ratedExperienceCalculation -> {
            Long experienceId = ratedExperienceCalculation.getExperience().getId();
            Optional<ExperienceCalculation> foundMatch = existingExperienceCalculations
                    .stream()
                    .filter((unratedExperienceCalculation -> Objects
                            .equals(unratedExperienceCalculation.getExperience().getId(), experienceId)))
                    .findFirst();
            if (foundMatch.isEmpty()) {
                return ratedExperienceCalculation;
            }
            ratedExperienceCalculation.setComment(foundMatch.get().getComment());
            ratedExperienceCalculation.setRelevancy(foundMatch.get().getRelevancy());
            return ratedExperienceCalculation;
        })).toList();
    }

    private List<DegreeCalculation> transferDegreeRatings(List<DegreeCalculation> unratedDegreeCalculations,
                                                          List<DegreeCalculation> existingDegreeCalculations) {
        return unratedDegreeCalculations.stream().map((ratedDegreeCalculation -> {
            Long degreeId = ratedDegreeCalculation.getDegree().getId();
            Optional<DegreeCalculation> foundMatch = existingDegreeCalculations
                    .stream()
                    .filter((unratedDegreeCalculation -> Objects
                            .equals(unratedDegreeCalculation.getDegree().getId(), degreeId)))
                    .findFirst();

            if (foundMatch.isEmpty()) {
                return ratedDegreeCalculation;
            }

            ratedDegreeCalculation.setComment(foundMatch.get().getComment());
            ratedDegreeCalculation.setRelevancies(foundMatch.get().getRelevancies());
            return ratedDegreeCalculation;
        })).toList();
    }
}
