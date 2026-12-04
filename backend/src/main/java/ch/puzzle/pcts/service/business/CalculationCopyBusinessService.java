package ch.puzzle.pcts.service.business;

import ch.puzzle.pcts.model.calculation.Calculation;
import ch.puzzle.pcts.model.calculation.CalculationState;
import ch.puzzle.pcts.model.calculation.certificatecalculation.CertificateCalculation;
import ch.puzzle.pcts.model.calculation.degreecalculation.DegreeCalculation;
import ch.puzzle.pcts.model.calculation.experiencecalculation.ExperienceCalculation;
import ch.puzzle.pcts.model.calculation.leadershipexperiencecalculation.LeadershipExperienceCalculation;
import ch.puzzle.pcts.model.member.Member;
import ch.puzzle.pcts.model.role.Role;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.ToLongFunction;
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
        Calculation ratedCalculation = calculationBusinessService.getById(id);
        Member member = ratedCalculation.getMember();
        Calculation unratedCalculation = calculationTemplateBusinessService
                .getCalculationTemplate(member.getId(), roleId);
        Role role = roleBusinessService.getById(roleId);

        List<LeadershipExperienceCalculation> leadershipCalculations = fetchLeadershipExperienceCalculations(role,
                                                                                                             member);
        List<CertificateCalculation> certificateCalculations = fetchCertificateCalculations(member);

        List<ExperienceCalculation> experienceCalculations = copyExperienceRatings(unratedCalculation,
                                                                                   ratedCalculation);

        List<DegreeCalculation> degreeCalculations = copyDegreeRatings(unratedCalculation, ratedCalculation);

        ratedCalculation.setLeadershipExperienceCalculations(leadershipCalculations);
        ratedCalculation.setCertificateCalculations(certificateCalculations);
        ratedCalculation.setExperienceCalculations(experienceCalculations);
        ratedCalculation.setDegreeCalculations(degreeCalculations);
        ratedCalculation.setPoints(BigDecimal.ZERO);
        ratedCalculation.setState(CalculationState.DRAFT); // We define the state as 'draft' since new calculations are
                                                           // always a draft
        ratedCalculation.setRole(memberBusinessService.getRoleIfMemberHasIt(member.getId(), roleId));

        return ratedCalculation;
    }

    private List<ExperienceCalculation> copyExperienceRatings(Calculation unratedCalculation,
                                                              Calculation ratedCalculation) {
        List<ExperienceCalculation> unratedExperienceCalculations = unratedCalculation.getExperienceCalculations();
        List<ExperienceCalculation> ratedExperienceCalculations = ratedCalculation.getExperienceCalculations();
        return unratedExperienceCalculations
                .stream()
                .map(unratedExperienceCalculation -> copyCommentAndRelevancy(ratedExperienceCalculations,
                                                                             unratedExperienceCalculation))
                .toList();
    }

    private List<DegreeCalculation> copyDegreeRatings(Calculation unratedCalculation, Calculation ratedCalculation) {
        List<DegreeCalculation> unratedDegreeCalculations = unratedCalculation.getDegreeCalculations();
        List<DegreeCalculation> ratedDegreeCalculations = ratedCalculation.getDegreeCalculations();
        return unratedDegreeCalculations
                .stream()
                .map(unratedDegreeCalculation -> copyCommentAndRelevancies(ratedDegreeCalculations,
                                                                           unratedDegreeCalculation))
                .toList();
    }

    private List<LeadershipExperienceCalculation> fetchLeadershipExperienceCalculations(Role role, Member member) {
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

    private ExperienceCalculation copyCommentAndRelevancy(List<ExperienceCalculation> existingExperienceCalculations,
                                                          ExperienceCalculation unratedExperienceCalculation) {
        Long experienceId = unratedExperienceCalculation.getExperience().getId();

        ToLongFunction<ExperienceCalculation> getExperienceId = a -> a.getExperience().getId();
        Optional<ExperienceCalculation> match = findRatedCalculation(existingExperienceCalculations,
                                                                     experienceId,
                                                                     getExperienceId);
        if (match.isEmpty()) {
            return unratedExperienceCalculation;
        }

        unratedExperienceCalculation.setComment(match.get().getComment());
        unratedExperienceCalculation.setRelevancy(match.get().getRelevancy());
        return unratedExperienceCalculation;
    }

    private DegreeCalculation copyCommentAndRelevancies(List<DegreeCalculation> existingDegreeCalculations,
                                                        DegreeCalculation unratedDegreeCalculation) {
        Long degreeId = unratedDegreeCalculation.getDegree().getId();

        ToLongFunction<DegreeCalculation> getDegreeId = a -> a.getDegree().getId();
        Optional<DegreeCalculation> match = findRatedCalculation(existingDegreeCalculations, degreeId, getDegreeId);
        if (match.isEmpty()) {
            return unratedDegreeCalculation;
        }

        unratedDegreeCalculation.setComment(match.get().getComment());
        unratedDegreeCalculation.setRelevancies(match.get().getRelevancies());
        return unratedDegreeCalculation;
    }

    private <T> Optional<T> findRatedCalculation(List<T> existingCalculations, Long targetId,
                                                 ToLongFunction<T> function) {
        return existingCalculations
                .stream()
                .filter((ratedCalculation -> Objects.equals(function.applyAsLong(ratedCalculation), targetId)))
                .findFirst();
    }
}
