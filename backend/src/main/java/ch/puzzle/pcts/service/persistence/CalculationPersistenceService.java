package ch.puzzle.pcts.service.persistence;

import static ch.puzzle.pcts.Constants.CALCULATION;

import ch.puzzle.pcts.model.calculation.Calculation;
import ch.puzzle.pcts.model.calculation.CalculationState;
import ch.puzzle.pcts.model.member.Member;
import ch.puzzle.pcts.model.role.Role;
import ch.puzzle.pcts.repository.CalculationRepository;
import ch.puzzle.pcts.service.JwtService;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class CalculationPersistenceService extends PersistenceBase<Calculation, CalculationRepository> {
    private final JwtService jwtService;
    private final CalculationRepository calculationRepository;

    private final Clock clock;

    public CalculationPersistenceService(JwtService jwtService, CalculationRepository calculationRepository,
                                         Clock clock) {
        super(calculationRepository);
        this.jwtService = jwtService;
        this.calculationRepository = calculationRepository;
        this.clock = clock;
    }

    @Override
    public Calculation save(Calculation calculation) {
        applyStateRules(calculation);
        return super.save(calculation);
    }

    private void applyStateRules(Calculation calculation) {
        switch (calculation.getState()) {
            case ACTIVE -> {
                setPublicationFields(calculation);
                setStateOfOldActiveCalculationsToArchived(calculation);
            }
            case ARCHIVED -> updateDateOfArchival(calculation);
            case DRAFT -> {
                // There are no state rules for drafts.
            }
        }
    }

    @Override
    public String entityName() {
        return CALCULATION;
    }

    private void setPublicationFields(Calculation calculation) {
        calculation.setPublicationDate(LocalDate.now(clock));
        calculation.setPublicizedBy(this.jwtService.getDisplayName());
    }

    private void setStateOfOldActiveCalculationsToArchived(Calculation calculation) {
        List<Calculation> activeCalculations = calculationRepository
                .getAllByMemberIdAndRoleIdAndState(calculation.getMember().getId(),
                                                   calculation.getRole().getId(),
                                                   CalculationState.ACTIVE);
        activeCalculations.forEach(activeCalculation -> {
            if (!activeCalculation.getId().equals(calculation.getId())) {
                activeCalculation.setState(CalculationState.ARCHIVED);
                calculationRepository.saveAndFlush(activeCalculation);
            }
        });
    }

    private void updateDateOfArchival(Calculation calculation) {
        if (calculation.getDateOfArchival() == null) {
            calculation.setDateOfArchival(LocalDate.now(clock));
        }
    }

    public List<Calculation> getAllByMember(Member member) {
        return calculationRepository.findAllByMember(member);
    }

    public List<Calculation> getAllByMemberAndState(Member member, CalculationState state) {
        return calculationRepository.findAllByMemberAndState(member, state);
    }

    public List<Calculation> getAllByMemberAndRole(Member member, Role role) {
        return calculationRepository.findAllByMemberAndRole(member, role);
    }
}
