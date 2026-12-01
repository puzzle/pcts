package ch.puzzle.pcts.repository;

import ch.puzzle.pcts.model.degree.Degree;
import ch.puzzle.pcts.model.member.Member;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface DegreeRepository extends SoftDeleteRepository<Degree, Long> {
    @Query("SELECT d from Degree d where d.member = :member AND d.deletedAt IS NULL")
    List<Degree> findAllByMember(Member member);

    @Query("SELECT d FROM Degree d WHERE d.id = :id")
    Optional<Degree> findByIdIncludingDeleted(Long id);

    @Query("SELECT COUNT(d) > 0 FROM Degree d WHERE d.id = :id AND d.deletedAt IS NOT NULL")
    boolean isDeleted(Long id);
}
