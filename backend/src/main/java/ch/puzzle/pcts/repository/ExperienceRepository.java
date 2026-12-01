package ch.puzzle.pcts.repository;

import ch.puzzle.pcts.model.experience.Experience;
import ch.puzzle.pcts.model.member.Member;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface ExperienceRepository extends SoftDeleteRepository<Experience, Long> {
    @Query("SELECT e from Experience e where e.member = :member AND e.deletedAt IS NULL")
    List<Experience> findAllByMember(Member member);

    @Query("SELECT e FROM Experience e WHERE e.id = :id")
    Optional<Experience> findByIdIncludingDeleted(Long id);

    @Query("SELECT COUNT(e) > 0 FROM Experience e WHERE e.id = :id AND e.deletedAt IS NOT NULL")
    boolean isDeleted(Long id);
}
