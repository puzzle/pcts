package ch.puzzle.pcts.service.business;

import static ch.puzzle.pcts.Constants.MEMBER;

import ch.puzzle.pcts.dto.error.ErrorKey;
import ch.puzzle.pcts.dto.error.FieldKey;
import ch.puzzle.pcts.dto.error.GenericErrorDto;
import ch.puzzle.pcts.exception.PCTSException;
import ch.puzzle.pcts.model.calculation.Calculation;
import ch.puzzle.pcts.model.calculation.CalculationState;
import ch.puzzle.pcts.model.member.Member;
import ch.puzzle.pcts.model.role.Role;
import ch.puzzle.pcts.service.JwtService;
import ch.puzzle.pcts.service.persistence.MemberPersistenceService;
import ch.puzzle.pcts.service.validation.MemberValidationService;
import jakarta.annotation.Nullable;
import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class MemberBusinessService extends BusinessBase<Member> {
    private final JwtService jwtService;
    private final MemberPersistenceService memberPersistenceService;
    private final RoleBusinessService roleBusinessService;
    private final CalculationBusinessService calculationBusinessService;

    public MemberBusinessService(MemberValidationService validationService,
                                 MemberPersistenceService memberPersistenceService,
                                 RoleBusinessService roleBusinessService,
                                 CalculationBusinessService calculationBusinessService, JwtService jwtService) {
        super(validationService, memberPersistenceService);
        this.jwtService = jwtService;
        this.roleBusinessService = roleBusinessService;
        this.calculationBusinessService = calculationBusinessService;
        this.memberPersistenceService = memberPersistenceService;
    }

    public Optional<Member> findIfExists(Long id) {
        return memberPersistenceService.findById(id);
    }

    public List<Member> getAll() {
        return persistenceService.getAll();
    }

    public Member getLoggedInMember() {
        return memberPersistenceService.getByLdapName(jwtService.getLdapName());
    }

    public Set<Role> getAllRolesByMemberId(Long memberId) {
        return this.getById(memberId).getRoles();
    }

    public List<Calculation> getAllCalculationsByMemberIdAndRoleId(Long memberId, Long roleId) {
        Member member = this.getById(memberId);
        if (roleId != null) {
            Role role = roleBusinessService.getById(roleId);
            return calculationBusinessService.getAllByMemberAndRole(member, role);
        } else {
            return calculationBusinessService.getAllByMember(member);
        }
    }

    public List<Calculation> getAllActiveCalculationsByMemberId(Long memberId) {
        Member member = getById(memberId);
        return calculationBusinessService.getAllByMemberAndState(member, CalculationState.ACTIVE);
    }

    @Override
    public Member update(Long id, Member member) {
        validationService.validateOnUpdate(id, member);

        Member oldEntry = getById(id);
        member.setId(id);
        member
                .keepSyncData(oldEntry.getPtimeId(),
                              oldEntry.getLastSuccessfulSync(),
                              oldEntry.getSyncErrorCount(),
                              oldEntry.getLdapName());

        return persistenceService.save(member);
    }

    @Transactional
    public void updateSyncMetadata(Long id, @Nullable Long ptimeId, @Nullable LocalDateTime lastSuccessfulSync,
                                   int syncErrorCount) {
        Member member = getById(id);

        if (ptimeId != null) {
            member.setPtimeId(ptimeId);
        }

        if (lastSuccessfulSync != null) {
            member.setLastSuccessfulSync(lastSuccessfulSync);
        }

        member.setSyncErrorCount(syncErrorCount);

        persistenceService.save(member);
    }

    public Optional<Member> findByPtimeId(Long id) {
        return memberPersistenceService.findByPtimeId(id);
    }

    public Optional<Member> findByAbbreviation(String abbreviation) {
        return memberPersistenceService.findByAbbreviation(abbreviation);
    }

    /**
     * We need to deduplicate because a member can have a calculation and a matching
     * role. Without deduplicating there would be the same role twice, one without
     * and one with the points.
     * 
     * @param memberId
     *            the id of the rolepoints we want to fetch
     * @return a map of the rolepoints
     */
    public Map<Role, BigDecimal> getDeduplicatedRolePoints(Long memberId) {
        List<Calculation> calculations = getAllActiveCalculationsByMemberId(memberId);

        Map<Role, BigDecimal> rolePoints = new HashMap<>();
        // First we assign every role zero points as that's the default value
        getAllRolesByMemberId(memberId).forEach(role -> rolePoints.put(role, BigDecimal.ZERO));
        // Then we overwrite those which have an active calculation
        calculations.forEach(calculation -> rolePoints.put(calculation.getRole(), calculation.getPoints()));
        return rolePoints;
    }

    public Role getRoleIfMemberHasIt(Long memberId, Long roleId) {
        Role role = roleBusinessService.getById(roleId);

        if (!getAllRolesByMemberId(memberId).contains(role)) {
            Map<FieldKey, String> attributes = Map
                    .of(FieldKey.ENTITY, MEMBER, FieldKey.FIELD, "role", FieldKey.IS, role.getId().toString());

            throw new PCTSException(HttpStatus.BAD_REQUEST,
                                    List.of(new GenericErrorDto(ErrorKey.NOT_FOUND, attributes)));
        }

        return role;
    }
}