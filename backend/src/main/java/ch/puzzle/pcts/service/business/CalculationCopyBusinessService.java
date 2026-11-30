package ch.puzzle.pcts.service.business;

import ch.puzzle.pcts.model.calculation.Calculation;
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
import org.springframework.stereotype.Service;

@Service
public class CalculationCopyBusinessService {
    private final CalculationBusinessService calculationBusinessService;
    private final CalculationTemplateBusinessService calculationTemplateBusinessService;
    private final LeadershipExperienceBusinessService leadershipExperienceBusinessService;
    private final CertificateBusinessService certificateBusinessService;

    public CalculationCopyBusinessService(CalculationBusinessService calculationBusinessService,
                                          CalculationTemplateBusinessService calculationTemplateBusinessService,
                                          LeadershipExperienceBusinessService leadershipExperienceBusinessService,
                                          CertificateBusinessService certificateBusinessService) {
        this.calculationBusinessService = calculationBusinessService;
        this.calculationTemplateBusinessService = calculationTemplateBusinessService;
        this.leadershipExperienceBusinessService = leadershipExperienceBusinessService;
        this.certificateBusinessService = certificateBusinessService;
    }

    public Calculation getCopyById(Long id) {
        if (id == null) {
            return null;
        }

        Calculation calculation = calculationBusinessService.getById(id);
        Calculation calculationTemplate = calculationTemplateBusinessService
                .getCalculationTemplate(calculation.getMember().getId(), calculation.getRole().getId());

        Member member = calculation.getMember();
        Role role = calculation.getRole();

        calculation
                .setDegreeCalculations(calculationTemplate.getDegreeCalculations().stream().map((degreeCalculation -> {
                    Long degreeId = degreeCalculation.getDegree().getId();
                    Optional<DegreeCalculation> first = calculation
                            .getDegreeCalculations()
                            .stream()
                            .filter((degreeCalculation1 -> Objects
                                    .equals(degreeCalculation1.getDegree().getId(), degreeId)))
                            .findFirst();
                    if (first.isEmpty()) {
                        return degreeCalculation;
                    }
                    degreeCalculation.setComment(first.get().getComment());
                    degreeCalculation.setRelevancies(first.get().getRelevancies());
                    return degreeCalculation;
                })).toList());

        calculation
                .setExperienceCalculations(calculationTemplate
                        .getExperienceCalculations()
                        .stream()
                        .map((experienceCalculation -> {
                            Long degreeId = experienceCalculation.getExperience().getId();
                            Optional<ExperienceCalculation> first = calculation
                                    .getExperienceCalculations()
                                    .stream()
                                    .filter((experienceCalculation1 -> Objects
                                            .equals(experienceCalculation1.getExperience().getId(), degreeId)))
                                    .findFirst();
                            if (first.isEmpty()) {
                                return experienceCalculation;
                            }
                            experienceCalculation.setComment(first.get().getComment());
                            experienceCalculation.setRelevancy(first.get().getRelevancy());
                            return experienceCalculation;
                        }))
                        .toList());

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

        List<CertificateCalculation> certificateCalculations = certificateBusinessService
                .findAllByMember(member)
                .stream()
                .map(certificate -> CertificateCalculation.Builder.builder().withCertificate(certificate).build())
                .toList();

        calculation.setLeadershipExperienceCalculations(leadershipCalculations);
        calculation.setCertificateCalculations(certificateCalculations);
        calculation.setPoints(BigDecimal.ZERO);
        return calculation;
    }
}
