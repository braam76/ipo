package ru.reservio;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;

interface VisitRepository extends JpaRepository<Visit, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Visit> findForUpdateById(Long id);
}

interface RevisionRepository extends JpaRepository<UsageRevision, Long> {
    Optional<UsageRevision> findFirstByVisitOrderByRevisionDesc(Visit visit);

    @Query("""
        select r from UsageRevision r join fetch r.visit v
        left join fetch r.lines l left join fetch l.resource
        where r.revision = (select max(x.revision) from UsageRevision x where x.visit = v)
        """)
    List<UsageRevision> latest();
}
