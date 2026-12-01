package ch.puzzle.pcts.repository;

import ch.puzzle.pcts.model.certificate.Certificate;
import ch.puzzle.pcts.model.member.Member;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface CertificateRepository extends SoftDeleteRepository<Certificate, Long> {
    @Query("SELECT c from Certificate c where c.member = :member AND c.deletedAt IS NULL")
    List<Certificate> findAllByMember(Member member);

    @Query("SELECT c FROM Certificate c WHERE c.id = :id")
    Optional<Certificate> findByIdIncludingDeleted(Long id);

    @Query("SELECT COUNT(c) > 0 FROM Certificate c WHERE c.id = :id AND c.deletedAt IS NOT NULL")
    boolean isDeleted(Long id);
}
