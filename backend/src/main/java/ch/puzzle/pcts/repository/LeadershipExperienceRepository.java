package ch.puzzle.pcts.repository;

import ch.puzzle.pcts.model.leadershipexperience.LeadershipExperience;
import ch.puzzle.pcts.model.member.Member;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface LeadershipExperienceRepository extends SoftDeleteRepository<LeadershipExperience, Long> {
    @Query("SELECT l from LeadershipExperience l where l.member = :member AND l.deletedAt IS NULL")
    List<LeadershipExperience> findAllByMember(Member member);

    @Query("SELECT l FROM LeadershipExperience l WHERE l.id = :id")
    Optional<LeadershipExperience> findByIdIncludingDeleted(Long id);

    @Query("SELECT COUNT(l) > 0 FROM LeadershipExperience l WHERE l.id = :id AND l.deletedAt IS NOT NULL")
    boolean isDeleted(Long id);
}
