package ru.reservio.repository;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import ru.reservio.entity.Visit;

public interface VisitRepository extends Repository<Visit, Long> {
    @EntityGraph(attributePaths = "usages")
    List<Visit> findByEnterpriseIdOrderByDateDescIdDesc(long enterpriseId);

    @EntityGraph(attributePaths = "usages")
    Optional<Visit> findByEnterpriseIdAndId(long enterpriseId, long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from Visit v where v.enterprise.id = :company and v.id = :id")
    Optional<Visit> lock(long company, long id);

    boolean existsByEnterpriseIdAndTemplate_Id(long enterpriseId, long templateId);
    Visit save(Visit visit);
    void delete(Visit visit);
}
