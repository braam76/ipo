package ru.reservio.repository;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import ru.reservio.entity.Template;

public interface TemplateRepository extends Repository<Template, Long> {
    @EntityGraph(attributePaths = "norms")
    List<Template> findByEnterpriseIdOrderByNameAscIdAsc(long enterpriseId);

    @EntityGraph(attributePaths = "norms")
    Optional<Template> findByEnterpriseIdAndId(long enterpriseId, long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Template t where t.enterprise.id = :company and t.id = :id")
    Optional<Template> lock(long company, long id);

    Template save(Template template);
    void delete(Template template);
}
