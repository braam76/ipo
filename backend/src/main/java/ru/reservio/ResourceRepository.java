package ru.reservio;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

interface ResourceRepository extends Repository<Resource, Long> {
    List<Resource> findByEnterpriseIdOrderById(long enterpriseId);
    Optional<Resource> findByEnterpriseIdAndId(long enterpriseId, long id);
    Resource save(Resource resource);
    void delete(Resource resource);

    @Query(value = "select id from resource where enterprise_id = :enterpriseId and id = :id for update", nativeQuery = true)
    Optional<Long> lockId(long enterpriseId, long id);

    @Query(value = """
        select id, archived from resource
        where enterprise_id = :enterpriseId and id in (:ids) order by id for update
        """, nativeQuery = true)
    List<Availability> lockRows(long enterpriseId, Collection<Long> ids);

    interface Availability {
        long getId();
        boolean getArchived();
    }
}
